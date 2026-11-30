#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MOBILE_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK" ]]; then
  echo "Error: ANDROID_HOME or ANDROID_SDK_ROOT must be set." >&2
  exit 1
fi

BUILD_TOOLS_VER="${ANDROID_BUILD_TOOLS_VERSION:-36.0.0}"
TOOLS_DIR="$SDK/build-tools/$BUILD_TOOLS_VER"
AAPT2="$TOOLS_DIR/aapt2"
ZIPALIGN="$TOOLS_DIR/zipalign"
APKSIGNER="$TOOLS_DIR/apksigner"
CARGO_FERRY="${CARGO_FERRY:-cargo-ferry}"
GRADLE="${GRADLE:-gradle}"

INPUTS_DIR="$MOBILE_DIR/target/google-play"
GOOGLE_PROJECT="$MOBILE_DIR/google-play"
mkdir -p "$INPUTS_DIR"
rm -rf "$MOBILE_DIR/target/ferry"

set +e
BUILD_JSON="$("$CARGO_FERRY" --json build android --release --project-dir "$MOBILE_DIR")"
BUILD_RC=$?
set -e
if [[ $BUILD_RC -ne 0 ]]; then
  echo "cargo-ferry build failed (exit $BUILD_RC): $BUILD_JSON" >&2
  find "$MOBILE_DIR/target/ferry" -name '*.log' -exec sh -c 'echo "=== $1 ==="; tail -n 100 "$1"' _ {} \; >&2 || true
  exit $BUILD_RC
fi

set +e
PLAN_JSON="$("$CARGO_FERRY" --json --dry-run build android --release --project-dir "$MOBILE_DIR")"
PLAN_RC=$?
set -e
if [[ $PLAN_RC -ne 0 ]]; then
  echo "cargo-ferry dry-run plan failed (exit $PLAN_RC): $PLAN_JSON" >&2
  exit $PLAN_RC
fi

eval "$(python3 - "$BUILD_JSON" "$PLAN_JSON" <<'PY'
import json, os, shlex, sys

build = json.loads(sys.argv[1])
plan = json.loads(sys.argv[2])
if build.get("status") != "ok":
    raise SystemExit("RustFerry build failed: " + str(build.get("error", {}).get("message")))
if plan.get("status") != "ok":
    raise SystemExit("Could not read RustFerry build plan")

manifest = None
for stage in plan["data"]["plan"]:
    if stage.get("stage") == "generate Android manifest and resources":
        manifest = stage["outputs"][0]
        break
if not manifest:
    raise SystemExit("Missing Android manifest stage output")

print("BASE_APK=" + shlex.quote(build["data"]["artifact"]))
print("MANIFEST_PATH=" + shlex.quote(manifest))
print("GENERATED_DIR=" + shlex.quote(os.path.dirname(manifest)))
PY
)"

python3 - "$MANIFEST_PATH" "$INPUTS_DIR/AndroidManifest.xml" <<'PY'
import sys, xml.etree.ElementTree as ET

ANDROID_NS = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", ANDROID_NS)
tree = ET.parse(sys.argv[1])
root = tree.getroot()
root.attrib.pop("package", None)

wake_perm = "android.permission.WAKE_LOCK"
existing_perms = {
    el.attrib.get(f"{{{ANDROID_NS}}}name")
    for el in root.findall("uses-permission")
}
if wake_perm not in existing_perms:
    perm_el = ET.SubElement(root, "uses-permission")
    perm_el.set(f"{{{ANDROID_NS}}}name", wake_perm)

app = root.find("application")
if app is not None:
    app.attrib.pop(f"{{{ANDROID_NS}}}debuggable", None)
    app.attrib.pop(f"{{{ANDROID_NS}}}extractNativeLibs", None)
    for act in app.findall("activity"):
        act.set(f"{{{ANDROID_NS}}}supportsPictureInPicture", "true")
        act.set(
            f"{{{ANDROID_NS}}}configChanges",
            "orientation|screenSize|smallestScreenSize|screenLayout|keyboardHidden",
        )
        act.set(f"{{{ANDROID_NS}}}exported", "true")
        intent = ET.SubElement(act, "intent-filter")
        action = ET.SubElement(intent, "action")
        action.set(f"{{{ANDROID_NS}}}name", "android.intent.action.VIEW")
        for cat_name in ("android.intent.category.DEFAULT", "android.intent.category.BROWSABLE"):
            cat = ET.SubElement(intent, "category")
            cat.set(f"{{{ANDROID_NS}}}name", cat_name)
        for host in ("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be"):
            data = ET.SubElement(intent, "data")
            data.set(f"{{{ANDROID_NS}}}scheme", "https")
            data.set(f"{{{ANDROID_NS}}}host", host)
        break
tree.write(sys.argv[2], encoding="utf-8", xml_declaration=True)
PY

SLINT_JAVA="$(cargo metadata --manifest-path "$MOBILE_DIR/Cargo.toml" --locked --filter-platform aarch64-linux-android --format-version 1 | python3 -c '
import json, os, sys
meta = json.load(sys.stdin)
for pkg in meta["packages"]:
    if pkg["name"] == "i-slint-backend-android-activity" and pkg["version"] == "1.17.1":
        print(os.path.join(os.path.dirname(pkg["manifest_path"]), "java"))
        sys.exit(0)
raise SystemExit("Could not resolve i-slint-backend-android-activity 1.17.1")
')"

mkdir -p "$INPUTS_DIR/jniLibs/arm64-v8a" "$INPUTS_DIR/jniLibs/x86_64"
cp "$MOBILE_DIR/target/aarch64-linux-android/release/libytrust_android.so" "$INPUTS_DIR/jniLibs/arm64-v8a/"
cp "$MOBILE_DIR/target/x86_64-linux-android/release/libytrust_android.so" "$INPUTS_DIR/jniLibs/x86_64/"

BADGING="$("$AAPT2" dump badging "$BASE_APK" | grep -m1 '^package:')"
VERSION_CODE="$(echo "$BADGING" | sed -n "s/.*versionCode='\([0-9]*\)'.*/\1/p")"
VERSION_NAME="$(echo "$BADGING" | sed -n "s/.*versionName='\([^']*\)'.*/\1/p")"
if [[ -z "$VERSION_CODE" || -z "$VERSION_NAME" ]]; then
  echo "Could not parse versionCode/versionName from $BASE_APK" >&2
  exit 1
fi

"$GRADLE" --no-daemon --project-dir "$GOOGLE_PROJECT" "--project-cache-dir=$INPUTS_DIR/gradle-cache" \
  "-PferryInputs=$INPUTS_DIR" "-PferryGenerated=$GENERATED_DIR" "-PslintJava=$SLINT_JAVA" \
  "-PytrustVersionCode=$VERSION_CODE" "-PytrustVersion=$VERSION_NAME" assembleRelease

UNSIGNED="$GOOGLE_PROJECT/build/outputs/apk/release/YTRust-release-unsigned.apk"
if [[ ! -f "$UNSIGNED" ]]; then
  echo "Missing unsigned APK at $UNSIGNED" >&2
  exit 1
fi

ALIGNED="$INPUTS_DIR/ytrust-aligned.apk"
RELEASE_APK="$INPUTS_DIR/YTRust-Android-${VERSION_NAME}.apk"
"$ZIPALIGN" -P 16 -f 4 "$UNSIGNED" "$ALIGNED"

if [[ -n "${ANDROID_KEYSTORE_PATH:-}" && -f "${ANDROID_KEYSTORE_PATH:-}" ]]; then
  "$APKSIGNER" sign \
    --ks "$ANDROID_KEYSTORE_PATH" \
    --ks-pass "env:ANDROID_KEYSTORE_PASS" \
    --ks-key-alias "${ANDROID_KEY_ALIAS:?ANDROID_KEY_ALIAS is required}" \
    --key-pass "env:ANDROID_KEY_PASS" \
    --out "$RELEASE_APK" \
    "$ALIGNED"
else
  FERRY_ID_DIR="$(find "${XDG_DATA_HOME:-$HOME/.local/share}" "${XDG_CONFIG_HOME:-$HOME/.config}" -type d -path '*/cargo-ferry/android' 2>/dev/null | head -n1 || true)"
  if [[ -n "$FERRY_ID_DIR" && -f "$FERRY_ID_DIR/debug.keystore" ]]; then
    "$APKSIGNER" sign \
      --ks "$FERRY_ID_DIR/debug.keystore" \
      --ks-pass "file:$FERRY_ID_DIR/debug-keystore.pass" \
      --ks-key-alias rustferrydebugkey \
      --out "$RELEASE_APK" \
      "$ALIGNED"
  else
    CI_KEYSTORE="$INPUTS_DIR/ci-debug.keystore"
    if [[ ! -f "$CI_KEYSTORE" ]]; then
      keytool -genkeypair -v -keystore "$CI_KEYSTORE" -storepass android -alias androiddebugkey \
        -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=YTRust,O=Android,C=ID"
    fi
    "$APKSIGNER" sign \
      --ks "$CI_KEYSTORE" \
      --ks-pass "pass:android" \
      --ks-key-alias androiddebugkey \
      --key-pass "pass:android" \
      --out "$RELEASE_APK" \
      "$ALIGNED"
  fi
fi

"$APKSIGNER" verify --verbose --print-certs "$RELEASE_APK"
"$ZIPALIGN" -c -P 16 4 "$RELEASE_APK"
echo "Built APK: $RELEASE_APK"
