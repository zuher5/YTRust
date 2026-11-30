//! YouTube TV device OAuth flow (compatible with de-Googled / non-GMS Android devices).
//! Uses the same public YouTube TV activation flow as YTRust Desktop (`src/api/auth.rs`).
use crate::entities::{AuthAccount, Channel, DeviceCode, StoredAuth, Video};
use crate::i18n::Language;
use crate::youtube;
use serde_json::{Value, json};
use sha2::{Digest, Sha256};
use std::time::{Duration, SystemTime, UNIX_EPOCH};
use url::Url;

const CLIENT_ID: &str = "861556708454-d6dlm3lh05idd8npek18k6be8ba3oc68.apps.googleusercontent.com";
const CLIENT_SECRET: &str = "SboVhoG9s0rNafixCSGGKXAT";
const SCOPE: &str = "http://gdata.youtube.com https://www.googleapis.com/auth/youtube-paid-content";
const TV_VERSION: &str = "7.20251120.13.00";
const ACTIVATE_URL: &str = "https://www.youtube.com/activate";
const TV_UA: &str = "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/25.lts.30.1034943-gold (unlike Gecko), Unknown_TV_Unknown_0/Unknown (Unknown, Unknown)";
const MAX_BODY_BYTES: u64 = 2 * 1024 * 1024;

pub enum PollResult {
    Pending,
    SlowDown,
    Approved(StoredAuth),
    Failed(String),
}

pub fn sign_in_url(user_code: &str) -> String {
    let mut url = Url::parse(ACTIVATE_URL).expect("valid activation URL");
    url.query_pairs_mut().append_pair("user_code", user_code);
    url.into()
}

fn unix_now() -> i64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .unwrap_or_default()
        .as_secs() as i64
}

fn pseudo_device_id() -> String {
    let nanos = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .unwrap_or_default()
        .as_nanos();
    let local = 0u8;
    let addr = (&local as *const u8) as usize;
    let mut hasher = Sha256::new();
    hasher.update(nanos.to_le_bytes());
    hasher.update(addr.to_le_bytes());
    let digest = hasher.finalize();
    digest[..16].iter().map(|b| format!("{b:02x}")).collect()
}

fn http_agent() -> ureq::Agent {
    ureq::Agent::config_builder()
        .timeout_global(Some(Duration::from_secs(10)))
        .http_status_as_error(false)
        .build()
        .into()
}

fn oauth_post(url: &str, body: &Value) -> Result<(u16, Value), String> {
    let mut resp = http_agent()
        .post(url)
        .header("User-Agent", TV_UA)
        .header("Content-Type", "application/json")
        .send(body.to_string().as_bytes())
        .map_err(|e| e.to_string())?;
    let status = resp.status().as_u16();
    let bytes = resp
        .body_mut()
        .with_config()
        .limit(MAX_BODY_BYTES)
        .read_to_vec()
        .map_err(|e| e.to_string())?;
    let parsed: Value = serde_json::from_slice(&bytes).map_err(|e| e.to_string())?;
    Ok((status, parsed))
}

/// Step 1: request a device/user code to approve at `youtube.com/activate`.
pub fn start_login() -> Result<DeviceCode, String> {
    let (_, v) = oauth_post(
        "https://www.youtube.com/o/oauth2/device/code",
        &json!({
            "client_id": CLIENT_ID,
            "scope": SCOPE,
            "device_id": pseudo_device_id(),
            "device_model": "ytlr::"
        }),
    )?;
    let s = |k: &str| v.get(k).and_then(Value::as_str).map(str::to_owned);
    let user_code = s("user_code").ok_or_else(|| "Missing user_code".to_owned())?;
    Ok(DeviceCode {
        device_code: s("device_code").ok_or_else(|| "Missing device_code".to_owned())?,
        verification_url: sign_in_url(&user_code),
        user_code,
        interval: v.get("interval").and_then(Value::as_u64).unwrap_or(5).max(2),
        expires_in: v.get("expires_in").and_then(Value::as_u64).unwrap_or(1800),
    })
}

/// Step 2: poll once for user approval.
pub fn poll_login(dc: &DeviceCode) -> PollResult {
    let Ok((_, v)) = oauth_post(
        "https://www.youtube.com/o/oauth2/token",
        &json!({
            "client_id": CLIENT_ID,
            "client_secret": CLIENT_SECRET,
            "code": dc.device_code,
            "grant_type": "http://oauth.net/grant_type/device/1.0"
        }),
    ) else {
        return PollResult::Pending;
    };

    if let Some(err) = v.get("error").and_then(Value::as_str) {
        return match err {
            "authorization_pending" => PollResult::Pending,
            "slow_down" => PollResult::SlowDown,
            "expired_token" => PollResult::Failed("The code expired. Try again.".into()),
            "access_denied" => PollResult::Failed("Sign-in cancelled".into()),
            other => PollResult::Failed(format!("Sign-in failed: {other}")),
        };
    }

    let Some(access) = v.get("access_token").and_then(Value::as_str) else {
        return PollResult::Failed("Missing access token".into());
    };
    let Some(refresh) = v
        .get("refresh_token")
        .and_then(Value::as_str)
        .filter(|t| !t.is_empty())
    else {
        return PollResult::Failed("Missing refresh token".into());
    };
    let expires = v.get("expires_in").and_then(Value::as_i64).unwrap_or(3600);
    let account = fetch_account(access).unwrap_or(AuthAccount {
        name: "YouTube account".into(),
        handle: None,
    });
    PollResult::Approved(StoredAuth {
        access_token: access.to_owned(),
        refresh_token: refresh.to_owned(),
        expires_at: unix_now() + expires - 60,
        account: Some(account),
    })
}

/// Returns a valid access token, refreshing it if expired.
/// Returns `Ok(None)` when revoked by Google (400/401) so caller can clear stored auth.
pub fn refresh_if_needed(auth: &mut StoredAuth) -> Result<Option<String>, String> {
    if auth.expires_at > unix_now() && !auth.access_token.is_empty() {
        return Ok(Some(auth.access_token.clone()));
    }
    if auth.refresh_token.is_empty() {
        return Ok(None);
    }
    let (status, v) = oauth_post(
        "https://www.youtube.com/o/oauth2/token",
        &json!({
            "client_id": CLIENT_ID,
            "client_secret": CLIENT_SECRET,
            "refresh_token": auth.refresh_token,
            "grant_type": "refresh_token"
        }),
    )?;
    if let Some(tok) = v.get("access_token").and_then(Value::as_str) {
        let exp = v.get("expires_in").and_then(Value::as_i64).unwrap_or(3600);
        auth.access_token = tok.to_owned();
        auth.expires_at = unix_now() + exp - 60;
        return Ok(Some(tok.to_owned()));
    }
    if status == 400 || status == 401 {
        return Ok(None);
    }
    Err(format!("Token refresh failed ({status})"))
}

fn tv_post(endpoint: &str, token: &str, body: Value) -> Option<Value> {
    let mut payload = body;
    payload["context"] = json!({
        "client": {
            "clientName": "TVHTML5",
            "clientVersion": TV_VERSION,
            "hl": "en",
            "gl": "US"
        }
    });
    let mut resp = http_agent()
        .post(&format!(
            "https://www.youtube.com/youtubei/v1/{endpoint}?prettyPrint=false"
        ))
        .header("User-Agent", TV_UA)
        .header("Authorization", &format!("Bearer {token}"))
        .header("X-YouTube-Client-Name", "7")
        .header("X-YouTube-Client-Version", TV_VERSION)
        .header("Origin", "https://www.youtube.com")
        .header("Content-Type", "application/json")
        .send(payload.to_string().as_bytes())
        .ok()?;
    if resp.status().as_u16() != 200 {
        return None;
    }
    let bytes = resp
        .body_mut()
        .with_config()
        .limit(MAX_BODY_BYTES)
        .read_to_vec()
        .ok()?;
    serde_json::from_slice(&bytes).ok()
}

pub fn fetch_account(token: &str) -> Option<AuthAccount> {
    let v = tv_post("account/account_menu", token, json!({}))?;
    let name = find_str(&v, "accountName")?;
    let handle = find_str(&v, "channelHandle");
    Some(AuthAccount { name, handle })
}

pub fn fetch_subscriptions(token: &str) -> Vec<Channel> {
    let Some(v) = tv_post("browse", token, json!({ "browseId": "FEchannels" })) else {
        return Vec::new();
    };
    let mut channels = Vec::new();
    collect_channels(&v, &mut channels);
    channels
}

pub fn fetch_tv_home(token: &str, language: Language) -> Option<Vec<Video>> {
    let mut payload = json!({ "browseId": "FEwhat_to_watch" });
    payload["context"] = json!({
        "client": {
            "clientName": "TVHTML5",
            "clientVersion": TV_VERSION,
            "hl": language.code(),
            "gl": "US"
        }
    });
    let mut resp = http_agent()
        .post("https://www.youtube.com/youtubei/v1/browse?prettyPrint=false")
        .header("User-Agent", TV_UA)
        .header("Authorization", &format!("Bearer {token}"))
        .header("X-YouTube-Client-Name", "7")
        .header("X-YouTube-Client-Version", TV_VERSION)
        .header("Origin", "https://www.youtube.com")
        .header("Content-Type", "application/json")
        .send(payload.to_string().as_bytes())
        .ok()?;
    if resp.status().as_u16() != 200 {
        return None;
    }
    let bytes = resp
        .body_mut()
        .with_config()
        .limit(MAX_BODY_BYTES)
        .read_to_vec()
        .ok()?;
    let val: Value = serde_json::from_slice(&bytes).ok()?;
    youtube::parse_tv_videos(&val)
}

fn find_str(v: &Value, key: &str) -> Option<String> {
    match v {
        Value::Object(map) => {
            if let Some(found) = map.get(key) {
                if let Some(s) = found.get("simpleText").and_then(Value::as_str) {
                    return Some(s.to_owned());
                }
                if let Some(runs) = found.get("runs").and_then(Value::as_array) {
                    let joined: String = runs
                        .iter()
                        .filter_map(|r| r.get("text").and_then(Value::as_str))
                        .collect();
                    if !joined.is_empty() {
                        return Some(joined);
                    }
                }
                if let Some(s) = found.as_str() {
                    return Some(s.to_owned());
                }
            }
            map.values().find_map(|child| find_str(child, key))
        }
        Value::Array(items) => items.iter().find_map(|child| find_str(child, key)),
        _ => None,
    }
}

fn collect_channels(v: &Value, out: &mut Vec<Channel>) {
    match v {
        Value::Object(map) => {
            if let Some(r) = map.get("gridChannelRenderer").or_else(|| map.get("channelRenderer")) {
                if let Some(id) = r.get("channelId").and_then(Value::as_str).filter(|id| youtube::is_channel_id(id)) {
                    let name = find_str(r, "title").unwrap_or_default();
                    if !name.is_empty() && !out.iter().any(|c| c.id == id) {
                        out.push(Channel {
                            id: id.to_owned(),
                            name,
                        });
                    }
                }
            }
            for child in map.values() {
                collect_channels(child, out);
            }
        }
        Value::Array(items) => {
            for item in items {
                collect_channels(item, out);
            }
        }
        _ => {}
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn builds_activation_url_with_user_code() {
        assert_eq!(
            sign_in_url("HDZ-QKX-JSMD"),
            "https://www.youtube.com/activate?user_code=HDZ-QKX-JSMD"
        );
    }

    #[test]
    fn generates_32_hex_char_device_id() {
        let id = pseudo_device_id();
        assert_eq!(id.len(), 32);
        assert!(id.chars().all(|c| c.is_ascii_hexdigit()));
    }
}
