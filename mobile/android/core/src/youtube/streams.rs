//! Ad-free direct stream resolution for Android Media3 ExoPlayer.
//! Mirrors YTRust desktop (`src/api/streams.rs`): VisionOS (HLS up to 4K + audio tracks)
//! -> iOS (HLS, also supports YouTube Kids) -> ANDROID_VR -> ANDROID muxed fallback.
use super::is_video_id;
use crate::{
    entities::{CaptionTrack, Chapter, ResolvedStream, StreamFormat},
    i18n::Language,
};
use serde_json::{Value, json};
use std::{
    collections::HashMap,
    sync::{Arc, Mutex, OnceLock},
    time::{Duration, Instant},
};

const WEB_VERSION: &str = "2.20251120.01.00";
const VISION_VERSION: &str = "1.02";
const VISION_UA: &str = "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15";
const IOS_VERSION: &str = "20.10.4";
const IOS_UA: &str = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)";
const VR_VERSION: &str = "1.65.10";
const VR_UA: &str = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip";
const ANDROID_VERSION: &str = "20.10.38";
const ANDROID_UA: &str = "com.google.android.youtube/20.10.38 (Linux; U; Android 11) gzip";

const MAX_PLAYER_BYTES: u64 = 4 * 1024 * 1024;
const CACHE_TTL: Duration = Duration::from_secs(4 * 3600);

type StreamCache = HashMap<String, (ResolvedStream, Instant)>;

fn cache() -> &'static Mutex<StreamCache> {
    static CACHE: OnceLock<Mutex<StreamCache>> = OnceLock::new();
    CACHE.get_or_init(Default::default)
}

fn inflight_lock(id: &str) -> Arc<Mutex<()>> {
    static LOCKS: OnceLock<Mutex<HashMap<String, Arc<Mutex<()>>>>> = OnceLock::new();
    let mut guard = LOCKS.get_or_init(Default::default).lock().unwrap();
    if guard.len() > 128 {
        guard.retain(|_, v| Arc::strong_count(v) > 1);
    }
    guard.entry(id.to_owned()).or_default().clone()
}

pub fn invalidate(id: &str) {
    if let Ok(mut guard) = cache().lock() {
        guard.remove(id);
    }
}

pub fn clear_cache() {
    if let Ok(mut guard) = cache().lock() {
        guard.clear();
    }
}

pub fn resolve(video_id: &str, language: Language) -> Result<ResolvedStream, String> {
    if !is_video_id(video_id) {
        return Err("Invalid video identifier".into());
    }
    if let Some(hit) = cache_get(video_id) {
        return Ok(hit);
    }
    let lock = inflight_lock(video_id);
    let _guard = lock.lock().unwrap();
    if let Some(hit) = cache_get(video_id) {
        return Ok(hit);
    }

    let resolved = resolve_uncached(video_id, language)?;
    if !resolved.is_live {
        if let Ok(mut guard) = cache().lock() {
            guard.retain(|_, (_, t)| t.elapsed() < CACHE_TTL);
            guard.insert(video_id.to_owned(), (resolved.clone(), Instant::now()));
        }
    }
    Ok(resolved)
}

fn cache_get(id: &str) -> Option<ResolvedStream> {
    let guard = cache().lock().ok()?;
    guard
        .get(id)
        .filter(|(_, t)| t.elapsed() < CACHE_TTL)
        .map(|(s, _)| s.clone())
}

fn resolve_uncached(video_id: &str, language: Language) -> Result<ResolvedStream, String> {
    let hl = language.code();
    let gl = match language {
        Language::Indonesian => "ID",
        Language::Azerbaijani => "AZ",
        Language::German => "DE",
        Language::French => "FR",
        Language::Turkish => "TR",
        Language::Russian => "RU",
        Language::Ukrainian => "UA",
        Language::Kazakh => "KZ",
        Language::Japanese => "JP",
        Language::ChineseSimplified => "CN",
        Language::ChineseTraditional => "TW",
        Language::System | Language::English => "US",
    };

    let mut errors = Vec::new();
    match visionos(video_id, hl, gl) {
        Ok(info) => return Ok(info),
        Err(e) => errors.push(e),
    }
    match ios(video_id, hl, gl) {
        Ok(info) => return Ok(info),
        Err(e) => errors.push(e),
    }
    match android_vr(video_id, hl, gl) {
        Ok(info) if !info.video.is_empty() || !info.muxed.is_empty() || info.hls_url.is_some() => {
            return Ok(info);
        }
        Ok(_) => errors.push("ANDROID_VR: no playable formats".into()),
        Err(e) => errors.push(e),
    }
    match android_muxed(video_id, hl, gl) {
        Ok(info) => return Ok(info),
        Err(e) => errors.push(e),
    }
    Err(errors.join(" | "))
}

fn http_agent(timeout: Duration) -> ureq::Agent {
    ureq::Agent::config_builder()
        .timeout_global(Some(timeout))
        .max_redirects(2)
        .build()
        .into()
}

fn post_json(url: &str, body: &Value, headers: &[(&str, &str)]) -> Result<Value, String> {
    let mut req = http_agent(Duration::from_secs(8))
        .post(url)
        .header("Content-Type", "application/json");
    for (k, v) in headers {
        req = req.header(*k, *v);
    }
    let bytes = req
        .send(body.to_string().as_bytes())
        .map_err(|e| e.to_string())?
        .body_mut()
        .with_config()
        .limit(MAX_PLAYER_BYTES)
        .read_to_vec()
        .map_err(|e| e.to_string())?;
    serde_json::from_slice(&bytes).map_err(|e| e.to_string())
}

fn get_text(url: &str) -> Result<String, String> {
    http_agent(Duration::from_secs(8))
        .get(url)
        .call()
        .map_err(|e| e.to_string())?
        .body_mut()
        .with_config()
        .limit(MAX_PLAYER_BYTES)
        .read_to_string()
        .map_err(|e| e.to_string())
}

fn visitor_data() -> Option<String> {
    static VD: OnceLock<Mutex<Option<(String, Instant)>>> = OnceLock::new();
    let cell = VD.get_or_init(Default::default);
    if let Ok(guard) = cell.lock() {
        if let Some((v, t)) = guard.as_ref() {
            if t.elapsed() < Duration::from_secs(6 * 3600) {
                return Some(v.clone());
            }
        }
    }
    let body = json!({
        "context": {
            "client": {
                "clientName": "WEB",
                "clientVersion": WEB_VERSION,
                "hl": "en",
                "gl": "US"
            }
        }
    });
    let r = post_json(
        "https://www.youtube.com/youtubei/v1/visitor_id?prettyPrint=false",
        &body,
        &[],
    )
    .ok()?;
    let v = r
        .pointer("/responseContext/visitorData")?
        .as_str()?
        .to_owned();
    if let Ok(mut guard) = cell.lock() {
        *guard = Some((v.clone(), Instant::now()));
    }
    Some(v)
}

fn visionos(video_id: &str, hl: &str, gl: &str) -> Result<ResolvedStream, String> {
    let vd = visitor_data().unwrap_or_default();
    let mut client = json!({
        "clientName": "VISIONOS",
        "clientVersion": VISION_VERSION,
        "deviceMake": "Apple",
        "deviceModel": "RealityDevice17,1",
        "osName": "visionOS",
        "osVersion": "26.5.23O471",
        "userAgent": VISION_UA,
        "hl": hl,
        "gl": gl,
    });
    if !vd.is_empty() {
        client["visitorData"] = json!(vd);
    }
    let body = json!({
        "videoId": video_id,
        "contentCheckOk": true,
        "racyCheckOk": true,
        "context": { "client": client }
    });
    let mut headers = vec![
        ("User-Agent", VISION_UA),
        ("X-YouTube-Client-Name", "101"),
        ("X-YouTube-Client-Version", VISION_VERSION),
        ("Origin", "https://www.youtube.com"),
    ];
    if !vd.is_empty() {
        headers.push(("X-Goog-Visitor-Id", &vd));
    }
    let r = post_json(
        "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
        &body,
        &headers,
    )?;
    if let Some(err) = playability_error(&r, "visionOS") {
        return Err(err);
    }
    finish_hls_stream("visionos", r)
}

fn ios(video_id: &str, hl: &str, gl: &str) -> Result<ResolvedStream, String> {
    static IOS_VISITOR: OnceLock<Mutex<String>> = OnceLock::new();
    let store = IOS_VISITOR.get_or_init(Default::default);
    let mut last = None;
    for attempt in 0..4 {
        let kept = store.lock().map(|g| g.clone()).unwrap_or_default();
        let vd = if attempt % 2 == 0 { kept.clone() } else { String::new() };
        let mut client = json!({
            "clientName": "IOS",
            "clientVersion": IOS_VERSION,
            "deviceMake": "Apple",
            "deviceModel": "iPhone16,2",
            "osName": "iPhone",
            "osVersion": "18.3.2.22D82",
            "userAgent": IOS_UA,
            "hl": hl,
            "gl": gl,
        });
        if !vd.is_empty() {
            client["visitorData"] = json!(vd);
        }
        let body = json!({
            "videoId": video_id,
            "contentCheckOk": true,
            "racyCheckOk": true,
            "context": { "client": client }
        });
        let mut headers = vec![
            ("User-Agent", IOS_UA),
            ("X-YouTube-Client-Name", "5"),
            ("X-YouTube-Client-Version", IOS_VERSION),
            ("Origin", "https://www.youtube.com"),
        ];
        if !vd.is_empty() {
            headers.push(("X-Goog-Visitor-Id", &vd));
        }
        let r = post_json(
            "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
            &body,
            &headers,
        )?;
        if let Some(err) = playability_error(&r, "iOS") {
            return Err(err);
        }
        if r.pointer("/streamingData/hlsManifestUrl").is_some() {
            if vd.is_empty() {
                if let Some(v) = r.pointer("/responseContext/visitorData").and_then(Value::as_str) {
                    if let Ok(mut g) = store.lock() {
                        *g = v.to_owned();
                    }
                }
            }
            last = Some(r);
            break;
        }
        if !kept.is_empty() && vd == kept && attempt >= 2 {
            if let Ok(mut g) = store.lock() {
                g.clear();
            }
        }
        last = Some(r);
    }
    let r = last.ok_or_else(|| "iOS: no response".to_owned())?;
    finish_hls_stream("ios", r)
}

fn finish_hls_stream(source: &str, r: Value) -> Result<ResolvedStream, String> {
    let mut info = parse_player(&r);
    let hls = info
        .hls_url
        .clone()
        .ok_or_else(|| format!("{source}: no HLS manifest"))?;
    info.audio.clear();
    info.muxed.clear();
    if let Ok(master) = get_text(&hls) {
        let (video, audio) = parse_hls_master(&master);
        info.video = video;
        info.audio = audio;
    }
    info.source = source.to_owned();
    Ok(info)
}

fn android_vr(video_id: &str, hl: &str, gl: &str) -> Result<ResolvedStream, String> {
    let vd = visitor_data().unwrap_or_default();
    let body = json!({
        "videoId": video_id,
        "contentCheckOk": true,
        "racyCheckOk": true,
        "context": {
            "client": {
                "clientName": "ANDROID_VR",
                "clientVersion": VR_VERSION,
                "deviceMake": "Oculus",
                "deviceModel": "Quest 3",
                "androidSdkVersion": 32,
                "osName": "Android",
                "osVersion": "12L",
                "hl": hl,
                "gl": gl,
                "visitorData": vd
            }
        }
    });
    let r = post_json(
        "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
        &body,
        &[
            ("User-Agent", VR_UA),
            ("X-YouTube-Client-Name", "28"),
            ("X-YouTube-Client-Version", VR_VERSION),
            ("X-Goog-Visitor-Id", &vd),
        ],
    )?;
    if let Some(err) = playability_error(&r, "ANDROID_VR") {
        return Err(err);
    }
    let mut info = parse_player(&r);
    info.source = "android_vr".into();
    Ok(info)
}

fn android_muxed(video_id: &str, hl: &str, gl: &str) -> Result<ResolvedStream, String> {
    let vd = visitor_data().unwrap_or_default();
    let body = json!({
        "videoId": video_id,
        "contentCheckOk": true,
        "racyCheckOk": true,
        "context": {
            "client": {
                "clientName": "ANDROID",
                "clientVersion": ANDROID_VERSION,
                "androidSdkVersion": 30,
                "osName": "Android",
                "osVersion": "11",
                "hl": hl,
                "gl": gl,
                "visitorData": vd
            }
        }
    });
    let r = post_json(
        "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
        &body,
        &[
            ("User-Agent", ANDROID_UA),
            ("X-YouTube-Client-Name", "3"),
            ("X-YouTube-Client-Version", ANDROID_VERSION),
            ("X-Goog-Visitor-Id", &vd),
        ],
    )?;
    if let Some(err) = playability_error(&r, "ANDROID") {
        return Err(err);
    }
    let mut info = parse_player(&r);
    info.video.clear();
    info.audio.clear();
    info.source = "android".into();
    if info.muxed.is_empty() && info.hls_url.is_none() {
        return Err("ANDROID: no playable formats".into());
    }
    Ok(info)
}

fn playability_error(r: &Value, label: &str) -> Option<String> {
    let status = r
        .pointer("/playabilityStatus/status")
        .and_then(Value::as_str)
        .unwrap_or("");
    if status == "OK" {
        return None;
    }
    let reason = r
        .pointer("/playabilityStatus/reason")
        .and_then(Value::as_str)
        .unwrap_or("");
    let detail = match (status.is_empty(), reason.is_empty()) {
        (_, true) => status.to_owned(),
        (true, false) => reason.to_owned(),
        (false, false) if reason.eq_ignore_ascii_case(status) => reason.to_owned(),
        (false, false) => format!("{reason} ({status})"),
    };
    Some(format!("{label}: {detail}"))
}

pub fn parse_player(r: &Value) -> ResolvedStream {
    let vd = r.get("videoDetails").unwrap_or(&Value::Null);
    let sd = r.get("streamingData").unwrap_or(&Value::Null);
    let s = |v: &Value, ptr: &str| v.pointer(ptr).and_then(Value::as_str).map(str::to_owned);
    let description = s(vd, "/shortDescription").unwrap_or_default();
    let chapters = parse_chapters(&description);
    let mut info = ResolvedStream {
        id: s(vd, "/videoId").unwrap_or_default(),
        title: s(vd, "/title").unwrap_or_default(),
        author: s(vd, "/author").unwrap_or_default(),
        channel_id: s(vd, "/channelId").unwrap_or_default(),
        length_secs: s(vd, "/lengthSeconds")
            .and_then(|x| x.parse().ok())
            .unwrap_or(0),
        chapters,
        description,
        is_live: vd.get("isLive").and_then(Value::as_bool).unwrap_or(false),
        hls_url: s(sd, "/hlsManifestUrl"),
        ..Default::default()
    };

    for f in sd
        .get("adaptiveFormats")
        .and_then(Value::as_array)
        .into_iter()
        .flatten()
    {
        if let Some(sf) = parse_format(f, false) {
            if sf.is_audio {
                info.audio.push(sf);
            } else {
                info.video.push(sf);
            }
        }
    }
    for f in sd
        .get("formats")
        .and_then(Value::as_array)
        .into_iter()
        .flatten()
    {
        if let Some(sf) = parse_format(f, true) {
            info.muxed.push(sf);
        }
    }
    for t in r
        .pointer("/captions/playerCaptionsTracklistRenderer/captionTracks")
        .and_then(Value::as_array)
        .into_iter()
        .flatten()
    {
        let Some(url) = s(t, "/baseUrl").filter(|u| !u.is_empty()) else {
            continue;
        };
        let name = t
            .pointer("/name/simpleText")
            .and_then(Value::as_str)
            .map(str::to_owned)
            .or_else(|| {
                t.pointer("/name/runs")
                    .and_then(Value::as_array)
                    .map(|runs| {
                        runs.iter()
                            .filter_map(|run| run.get("text").and_then(Value::as_str))
                            .collect()
                    })
            })
            .unwrap_or_default();
        info.captions.push(CaptionTrack {
            lang: s(t, "/languageCode").unwrap_or_default(),
            name,
            url: format!("{}&fmt=vtt", url.replace("&fmt=srv3", "")),
            auto: t.get("kind").and_then(Value::as_str) == Some("asr"),
        });
    }
    info.video
        .sort_by(|a, b| (b.height, b.fps, b.bitrate).cmp(&(a.height, a.fps, a.bitrate)));
    info.audio.sort_by(|a, b| b.bitrate.cmp(&a.bitrate));
    info
}

fn parse_format(f: &Value, is_muxed: bool) -> Option<StreamFormat> {
    let url = f.get("url")?.as_str()?.to_owned();
    let mime_full = f.get("mimeType").and_then(Value::as_str).unwrap_or("");
    let (mime, codecs) = match mime_full.split_once(';') {
        Some((m, c)) => (
            m.trim().to_owned(),
            c.trim()
                .trim_start_matches("codecs=")
                .trim_matches('"')
                .to_owned(),
        ),
        None => (mime_full.to_owned(), String::new()),
    };
    let is_audio = mime.starts_with("audio");
    Some(StreamFormat {
        url,
        mime,
        codecs,
        bitrate: f.get("bitrate").and_then(Value::as_u64).unwrap_or(0),
        width: f.get("width").and_then(Value::as_u64).unwrap_or(0) as u32,
        height: f.get("height").and_then(Value::as_u64).unwrap_or(0) as u32,
        fps: f.get("fps").and_then(Value::as_u64).unwrap_or(0) as u32,
        quality_label: f
            .get("qualityLabel")
            .and_then(Value::as_str)
            .unwrap_or("")
            .to_owned(),
        is_audio,
        is_muxed,
        audio_language: f
            .pointer("/audioTrack/displayName")
            .and_then(Value::as_str)
            .map(str::to_owned),
        audio_default: f
            .pointer("/audioTrack/audioIsDefault")
            .and_then(Value::as_bool)
            .unwrap_or(true),
    })
}

pub fn parse_hls_master(master: &str) -> (Vec<StreamFormat>, Vec<StreamFormat>) {
    let attr = |line: &str, key: &str| -> Option<String> {
        let rest = line.split(&format!("{key}=")).nth(1)?;
        Some(if let Some(q) = rest.strip_prefix('"') {
            q.split('"').next()?.to_owned()
        } else {
            rest.split(',').next()?.to_owned()
        })
    };
    let mut video = Vec::<StreamFormat>::new();
    let mut audio = Vec::<StreamFormat>::new();
    let mut lines = master.lines();
    while let Some(line) = lines.next() {
        if line.starts_with("#EXT-X-MEDIA") && line.contains("TYPE=AUDIO") {
            let lang = attr(line, "LANGUAGE").unwrap_or_default();
            let name = attr(line, "NAME").unwrap_or_else(|| lang.clone());
            let uri = attr(line, "URI").unwrap_or_default();
            let is_orig = line.contains("acont=original")
                || line.contains("acont%3Doriginal")
                || line.contains("DEFAULT=YES");
            if !name.is_empty() && !audio.iter().any(|a| a.audio_language.as_deref() == Some(&name)) {
                audio.push(StreamFormat {
                    url: uri,
                    mime: "audio/hls".into(),
                    quality_label: lang,
                    is_audio: true,
                    audio_language: Some(name),
                    audio_default: is_orig,
                    ..Default::default()
                });
            }
            continue;
        }
        if !line.starts_with("#EXT-X-STREAM-INF") {
            continue;
        }
        let Some(uri) = lines.next().map(str::trim).filter(|u| !u.is_empty()) else {
            continue;
        };
        let (width, height) = attr(line, "RESOLUTION")
            .and_then(|r| {
                let (w, h) = r.split_once('x')?;
                Some((w.parse().ok()?, h.parse().ok()?))
            })
            .unwrap_or((0, 0));
        let fps = attr(line, "FRAME-RATE")
            .and_then(|f| f.parse::<f64>().ok())
            .unwrap_or(0.0) as u32;
        let bitrate = attr(line, "BANDWIDTH")
            .and_then(|b| b.parse().ok())
            .unwrap_or(0);
        let codecs = attr(line, "CODECS").unwrap_or_default();
        let class = height.min(width.max(height));
        let label = if height > 0 {
            if fps > 30 {
                format!("{height}p{fps}")
            } else {
                format!("{height}p")
            }
        } else {
            String::new()
        };
        if let Some(existing) = video
            .iter_mut()
            .find(|v| v.height == height && v.fps == fps)
        {
            if bitrate > existing.bitrate {
                existing.bitrate = bitrate;
                existing.url = uri.to_owned();
                existing.codecs = codecs;
            }
            continue;
        }
        let _ = class;
        video.push(StreamFormat {
            url: uri.to_owned(),
            mime: "application/vnd.apple.mpegurl".into(),
            codecs,
            bitrate,
            width,
            height,
            fps,
            quality_label: label,
            ..Default::default()
        });
    }
    video.sort_by(|a, b| (b.height, b.fps, b.bitrate).cmp(&(a.height, a.fps, a.bitrate)));
    (video, audio)
}

/// Extracts timestamped chapters from a video description (e.g. `0:00 Intro`, `1:02:15 Ending`).
pub fn parse_chapters(description: &str) -> Vec<Chapter> {
    let mut chapters = Vec::new();
    for line in description.lines() {
        let trimmed = line.trim();
        if trimmed.is_empty() {
            continue;
        }
        if let Some((secs, title)) = parse_timestamp_line(trimmed) {
            if chapters.is_empty() || secs > chapters.last().map(|c: &Chapter| c.start_secs).unwrap_or(-1.0) {
                chapters.push(Chapter {
                    title,
                    start_secs: secs,
                });
            }
        }
    }
    if chapters.len() >= 2 && chapters[0].start_secs <= 10.0 {
        chapters
    } else {
        Vec::new()
    }
}

fn parse_timestamp_line(line: &str) -> Option<(f64, String)> {
    let mut tokens = line.split_whitespace();
    let first = tokens.next()?;
    let clean_ts = first.trim_matches(|c: char| matches!(c, '(' | ')' | '[' | ']' | '-' | '•'));
    let secs = parse_hms(clean_ts)?;
    let rest: Vec<&str> = tokens.collect();
    let title = rest
        .join(" ")
        .trim_start_matches(|c: char| matches!(c, '-' | '–' | '—' | ':' | '|' | ' '))
        .trim()
        .to_owned();
    (!title.is_empty()).then_some((secs, title))
}

fn parse_hms(ts: &str) -> Option<f64> {
    let parts: Vec<&str> = ts.split(':').collect();
    if parts.len() != 2 && parts.len() != 3 {
        return None;
    }
    let nums: Vec<u64> = parts
        .iter()
        .map(|p| {
            (!p.is_empty() && p.len() <= 2 && p.bytes().all(|b| b.is_ascii_digit()))
                .then(|| p.parse::<u64>().ok())
                .flatten()
        })
        .collect::<Option<Vec<_>>>()?;
    let total = match nums.as_slice() {
        [m, s] if *s < 60 => m * 60 + s,
        [h, m, s] if *m < 60 && *s < 60 => h * 3600 + m * 60 + s,
        _ => return None,
    };
    Some(total as f64)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_hls_master_variants_and_audio_tracks() {
        let master = "\
#EXTM3U
#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID=\"a\",NAME=\"English (original)\",LANGUAGE=\"en\",DEFAULT=YES,URI=\"https://example.com/audio_en.m3u8\"
#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID=\"a\",NAME=\"Indonesian\",LANGUAGE=\"id\",DEFAULT=NO,URI=\"https://example.com/audio_id.m3u8\"
#EXT-X-STREAM-INF:BANDWIDTH=2500000,RESOLUTION=1920x1080,FRAME-RATE=60,CODECS=\"avc1.64002a\"
https://example.com/1080p60.m3u8
#EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=1280x720,FRAME-RATE=30,CODECS=\"avc1.4d401f\"
https://example.com/720p.m3u8
";
        let (video, audio) = parse_hls_master(master);
        assert_eq!(video.len(), 2);
        assert_eq!(video[0].quality_label, "1080p60");
        assert_eq!(video[1].quality_label, "720p");
        assert_eq!(audio.len(), 2);
        assert!(audio[0].audio_default);
        assert_eq!(audio[1].quality_label, "id");
    }

    #[test]
    fn extracts_chapters_from_description() {
        let desc = "Intro text\n0:00 Opening\n02:15 - Main Topic\n1:01:05 Conclusion\n";
        let chapters = parse_chapters(desc);
        assert_eq!(chapters.len(), 3);
        assert_eq!(chapters[0].title, "Opening");
        assert_eq!(chapters[0].start_secs, 0.0);
        assert_eq!(chapters[1].title, "Main Topic");
        assert_eq!(chapters[1].start_secs, 135.0);
        assert_eq!(chapters[2].start_secs, 3665.0);
    }
}
