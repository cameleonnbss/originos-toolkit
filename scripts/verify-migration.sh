#!/usr/bin/env bash
#
# Real 1.30.4 -> 1.30.5 data migration check on a USB test phone.
#
# It installs a debuggable build of 1.30.4, writes the exact SharedPreferences
# files a 1.30.4 install keeps (same fixture as Migration1305Test), launches
# the old app, installs 1.30.5 over it with `adb install -r`, launches the new
# app, and checks that every preference, journal row, snapshot, history row and
# failure row is unchanged and visible in the new app's History screen.
#
# This changes the phone's installed app and wipes this package's data. Use a
# test phone.
set -euo pipefail

PACKAGE="dev.cameleonnbss.originostoolkit"
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
FIXTURES="$REPO_ROOT/app/src/test/resources/migration/v1304/shared_prefs"

OLD_REF="v1.30.4"
NEW_REF="v1.30.5"
OLD_APK=""
NEW_APK=""
SERIAL=""
EXPECT_OLD_CODE="47"
EXPECT_OLD_NAME="1.30.4"
EXPECT_CODE="48"
EXPECT_NAME="1.30.5"
UI_CHECK=1

usage() {
    cat <<'EOF'
Usage:
  scripts/verify-migration.sh [options]

One command, from the repository root (debug builds are built from the two git
tags, installed on the USB phone, then the old data is checked after upgrade):

  ./scripts/verify-migration.sh

Options:
  --old-ref REF           Git ref for the 1.30.4 APK (default: v1.30.4).
  --new-ref REF           Git ref for the 1.30.5 APK (default: v1.30.5).
  --old-apk FILE          Already-built debug APK instead of --old-ref.
  --new-apk FILE          Already-built debug APK instead of --new-ref.
  --serial SERIAL         adb device serial (default: the only device).
  --expect-code CODE      Expected versionCode after upgrade (default: 48).
  --expect-name NAME      Expected versionName after upgrade (default: 1.30.5).
  --skip-ui               Skip the History-screen check (if uiautomator is
                          unavailable on the phone).
  -h, --help              Show this help.

Requirements:
  - adb on PATH, one authorised USB device, screen unlocked.
  - git, python3, and a working Android SDK / Gradle for debug builds.
  - The previous and new APKs must be debug builds: Android only lets `run-as`
    read the app's private SharedPreferences when debuggable. The storage code
    and files are the same as in the signed release builds.
EOF
}

while (($#)); do
    case "$1" in
        --old-ref) OLD_REF="${2:-}"; shift 2 ;;
        --new-ref) NEW_REF="${2:-}"; shift 2 ;;
        --old-apk) OLD_APK="${2:-}"; shift 2 ;;
        --new-apk) NEW_APK="${2:-}"; shift 2 ;;
        --serial) SERIAL="${2:-}"; shift 2 ;;
        --expect-code) EXPECT_CODE="${2:-}"; shift 2 ;;
        --expect-name) EXPECT_NAME="${2:-}"; shift 2 ;;
        --skip-ui) UI_CHECK=0; shift ;;
        -h|--help) usage; exit 0 ;;
        *) echo "unknown option: $1" >&2; usage >&2; exit 2 ;;
    esac
done

fail() {
    echo "FAIL: $*" >&2
    exit 1
}

command -v adb >/dev/null || fail "adb is not on PATH"
command -v git >/dev/null || fail "git is not on PATH"
command -v python3 >/dev/null || fail "python3 is not on PATH"
[[ -d "$FIXTURES" ]] || fail "fixture directory not found: $FIXTURES"

ADB=(adb)
if [[ -n "$SERIAL" ]]; then
    ADB+=(-s "$SERIAL")
else
    devices="$(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }')"
    count="$(printf '%s\n' "$devices" | sed '/^$/d' | wc -l | tr -d ' ')"
    if [[ "$count" != "1" ]]; then
        echo "expected one authorised device, found $count" >&2
        echo "use --serial SERIAL, or run: adb devices" >&2
        printf '%s\n' "$devices" >&2
        exit 1
    fi
    ADB+=(-s "$(printf '%s\n' "$devices" | head -n1)")
fi

adb_cmd() { "${ADB[@]}" "$@"; }

version_code() {
    adb_cmd shell dumpsys package "$PACKAGE" \
        | tr -d '\r' \
        | sed -n 's/.*versionCode=\([0-9][0-9]*\).*/\1/p' \
        | awk 'NR == 1'
}

version_name() {
    adb_cmd shell dumpsys package "$PACKAGE" \
        | tr -d '\r' \
        | sed -n 's/.*versionName=\([^ ]*\).*/\1/p' \
        | awk 'NR == 1'
}

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

build_debug_apk() {
    local ref="$1" destination="$2"
    git -C "$REPO_ROOT" rev-parse --verify --quiet "$ref^{commit}" >/dev/null \
        || fail "git ref not found: $ref (run: git fetch --tags origin)"
    local slug src log
    slug="$(printf '%s' "$ref" | tr -c 'A-Za-z0-9._-' '_')"
    src="$tmp/src-$slug"
    log="$tmp/build-$slug.log"
    mkdir -p "$src"
    echo "Extracting $ref..."
    git -C "$REPO_ROOT" archive "$ref" | tar -x -C "$src"
    if [[ -f "$REPO_ROOT/local.properties" && ! -f "$src/local.properties" ]]; then
        cp "$REPO_ROOT/local.properties" "$src/local.properties"
    fi
    echo "Building debug APK from $ref (this can take a few minutes)..."
    if ! (cd "$src" && ./gradlew --no-daemon --console=plain :app:assembleDebug) >"$log" 2>&1; then
        echo "--- last 30 lines of $log ---" >&2
        tail -n 30 "$log" >&2
        fail "debug build failed for $ref"
    fi
    cp "$src/app/build/outputs/apk/debug/app-debug.apk" "$destination"
}

if [[ -z "$OLD_APK" ]]; then
    OLD_APK="$tmp/old-debug.apk"
    build_debug_apk "$OLD_REF" "$OLD_APK"
else
    [[ -f "$OLD_APK" ]] || fail "old APK not found: $OLD_APK"
fi
if [[ -z "$NEW_APK" ]]; then
    NEW_APK="$tmp/new-debug.apk"
    build_debug_apk "$NEW_REF" "$NEW_APK"
else
    [[ -f "$NEW_APK" ]] || fail "new APK not found: $NEW_APK"
fi

echo "Device: $(adb_cmd get-serialno)"
echo "Package: $PACKAGE"
echo

echo "Installing the old release..."
adb_cmd install -r -d "$OLD_APK" >/dev/null \
    || fail "could not install the old APK (a release-signed install may conflict: uninstall it once on this test phone)"
adb_cmd shell pm clear "$PACKAGE" >/dev/null
adb_cmd shell pm grant "$PACKAGE" android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true

echo "Writing the 1.30.4 data fixture (settings, journal, snapshots, history, failures)..."
for name in settings journal config_snapshots modification_history failures; do
    [[ -f "$FIXTURES/$name.xml" ]] || fail "missing fixture $FIXTURES/$name.xml"
    adb_cmd shell "run-as $PACKAGE sh -c 'mkdir -p shared_prefs && cat > shared_prefs/$name.xml'" \
        < "$FIXTURES/$name.xml"
done
adb_cmd shell "run-as $PACKAGE sh -c 'rm -f files/last-crash.txt'" >/dev/null

launch_and_check() {
    local label="$1"
    adb_cmd shell am force-stop "$PACKAGE"
    adb_cmd shell am start -W -n "$PACKAGE/.MainActivity" >/dev/null \
        || fail "$label did not start"
    sleep 2
    local pid crash
    pid="$(adb_cmd shell pidof "$PACKAGE" | tr -d '\r' || true)"
    [[ -n "$pid" ]] || fail "$label stopped right after launch"
    crash="$(adb_cmd shell "run-as $PACKAGE sh -c 'cat files/last-crash.txt 2>/dev/null'" 2>/dev/null | tr -d '\r' || true)"
    if [[ -n "$crash" ]]; then
        echo "$crash" >&2
        fail "$label recorded a crash on launch"
    fi
}

echo "Launching 1.30.4 on the seeded data..."
launch_and_check "old app"
old_code="$(version_code)"
old_name="$(version_name)"
[[ "$old_code" == "$EXPECT_OLD_CODE" ]] || fail "old versionCode is '$old_code', expected '$EXPECT_OLD_CODE'"
[[ "$old_name" == "$EXPECT_OLD_NAME" ]] || fail "old versionName is '$old_name', expected '$EXPECT_OLD_NAME'"
adb_cmd shell am force-stop "$PACKAGE"

pull_prefs() {
    local destination="$1"
    mkdir -p "$destination"
    for name in settings journal config_snapshots modification_history failures; do
        adb_cmd exec-out "run-as $PACKAGE cat shared_prefs/$name.xml" > "$destination/$name.xml"
        [[ -s "$destination/$name.xml" ]] || fail "could not read shared_prefs/$name.xml after upgrade point ($destination)"
    done
}
pull_prefs "$tmp/before"

echo "Installing the new release over it (adb install -r, no uninstall, no clear)..."
if ! adb_cmd install -r "$NEW_APK" >/dev/null; then
    fail "update install failed; versionCode must increase and both APKs must use the same debug key"
fi
new_code="$(version_code)"
new_name="$(version_name)"
[[ "$new_code" == "$EXPECT_CODE" ]] || fail "new versionCode is '$new_code', expected '$EXPECT_CODE'"
[[ "$new_name" == "$EXPECT_NAME" ]] || fail "new versionName is '$new_name', expected '$EXPECT_NAME'"
((new_code > old_code)) || fail "versionCode did not increase ($old_code -> $new_code)"
adb_cmd shell pm grant "$PACKAGE" android.permission.POST_NOTIFICATIONS >/dev/null 2>&1 || true

echo "Launching $EXPECT_NAME on the upgraded data..."
launch_and_check "new app"
pull_prefs "$tmp/after"

echo "Comparing the data before and after the upgrade..."
python3 - "$tmp/before" "$tmp/after" <<'PY'
import json
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

before_dir, after_dir = Path(sys.argv[1]), Path(sys.argv[2])
STORES = ("settings", "journal", "config_snapshots", "modification_history", "failures")


def load_store(directory, name):
    root = ET.parse(directory / f"{name}.xml").getroot()
    values = {}
    for node in root:
        tag = node.tag
        key = node.attrib["name"]
        if tag == "string":
            values[key] = node.text or ""
        elif tag == "boolean":
            values[key] = node.attrib["value"] == "true"
        elif tag == "int":
            values[key] = int(node.attrib["value"])
        elif tag == "long":
            values[key] = int(node.attrib["value"])
        elif tag == "float":
            values[key] = float(node.attrib["value"])
        elif tag == "set":
            values[key] = sorted(child.text or "" for child in node)
        else:
            raise AssertionError(f"unexpected preference type {tag} in {name}:{key}")
    return values


def load_payload(directory, name):
    raw = load_store(directory, name)["payload"]
    return json.loads(raw)


def require(condition, message):
    if not condition:
        raise AssertionError(message)


before = {name: load_store(before_dir, name) for name in STORES}
after = {name: load_store(after_dir, name) for name in STORES}

# The exact 1.30.4 values must still be there after the upgrade.
settings = after["settings"]
require(settings["theme_style"] == "expressive", "theme_style lost")
require(settings["theme_mode"] == "dark", "theme_mode lost")
require(settings["interface_language"] == "fr", "interface_language lost")
require(settings["default_refresh_rate"] == 144, "default_refresh_rate lost")
require(json.loads(settings["per_app_rates"]) == {"com.example.game": 144, "com.android.settings": 60},
        "per_app_rates lost")
require(settings["favorite_tweaks"] == ["clock-24-hour", "show-touches"], "favorite_tweaks lost")
require(settings["dismissed_suggestions"] == ["pin-refresh-120"], "dismissed_suggestions lost")
require(settings["refresh_watcher_enabled"] is True, "refresh_watcher_enabled lost")
require(settings["overlay_enabled"] is True, "overlay_enabled lost")
require(settings["watcher_original_peak"] == "120.0", "watcher_original_peak lost")
require(settings["watcher_original_min"] == "60.0", "watcher_original_min lost")
require(settings["legacy_unknown_key"] == "keep-me",
        "unknown legacy preference was dropped")
require(settings["island_apps"] == '["com.tencent.mm","com.android.settings"]', "island_apps lost")
require(json.loads(settings["island_app_templates"]) == {"com.tencent.mm": 2, "com.android.settings": 1},
        "island_app_templates lost")
require(json.loads(settings["recent_searches"]) == ["appuis", "frequence"], "recent_searches lost")
require(json.loads(settings["console_history"])[0]["command"] == "dumpsys SurfaceFlinger --latency",
        "console_history lost")

journal = load_payload(after_dir, "journal")
require(len(journal["entries"]) == 2, "journal row lost")
require(journal["entries"][0]["tweakId"] == "show-touches", "first journal row lost")
require(journal["entries"][0]["inverse"][0]["value"] == "0", "journal inverse lost")
require(journal["entries"][1]["tweakId"] == "clock-24-hour", "second journal row lost")

snapshots = load_payload(after_dir, "config_snapshots")
require(len(snapshots["snapshots"]) == 1, "snapshot lost")
require(snapshots["snapshots"][0]["id"] == "11111111-1111-4111-8111-111111111111", "snapshot id changed")

history = load_payload(after_dir, "modification_history")
require(len(history["entries"]) == 2, "history row lost")
require(history["entries"][0]["newValue"] == "1", "history value lost")
require(history["entries"][1]["kind"] == "undo", "history undo row lost")

failures = load_payload(after_dir, "failures")
require(len(failures["entries"]) == 1, "failure row lost")
require(failures["entries"][0]["message"] == "Settings write refused", "failure message lost")

# Nothing was lost or rewritten by either launch.
# (The payload strings are compared as parsed JSON so harmless XML escaping
# differences do not hide a lost value, while every key is compared.)
for name in STORES:
    require(before[name] == after[name], f"{name} changed during the upgrade")

print(f"Data kept: {len(settings)} settings, {len(journal['entries'])} journal rows, "
          f"{len(snapshots['snapshots'])} snapshot, {len(history['entries'])} history rows, "
          f"{len(failures['entries'])} failure row")
PY

if ((UI_CHECK)); then
    echo "Checking that the new app shows the old journal data..."
    adb_cmd shell am force-stop "$PACKAGE"
    adb_cmd shell am start -W -a android.intent.action.VIEW \
        -d "originostoolkit://shortcut/journal" -n "$PACKAGE/.MainActivity" >/dev/null
    sleep 2
    size="$(adb_cmd shell wm size | tr -d '\r' | sed -n 's/.*Physical size: \([0-9]*\)x\([0-9]*\).*/\1 \2/p' | head -n1)"
    if [[ -n "$size" ]]; then
        width="${size% *}"
        height="${size#* }"
        x=$((width / 2))
        y1=$((height * 3 / 4))
        y2=$((height / 4))
        for _ in 1 2 3; do
            adb_cmd shell input swipe "$x" "$y1" "$x" "$y2" 300 >/dev/null 2>&1 || true
            sleep 1
        done
    fi
    remote_dump="/sdcard/originos-migration-window.xml"
    if ! adb_cmd shell uiautomator dump "$remote_dump" >/dev/null 2>&1; then
        fail "uiautomator dump failed; rerun with --skip-ui if this phone blocks uiautomator"
    fi
    adb_cmd exec-out cat "$remote_dump" > "$tmp/window.xml"
    adb_cmd shell rm -f "$remote_dump" >/dev/null 2>&1 || true
    if ! grep -Fq "Afficher les appuis tactiles" "$tmp/window.xml"; then
        fail "the History screen did not show the migrated journal row (rerun with --skip-ui only to bypass a phone without uiautomator)"
    fi
    echo "History screen shows the migrated row."
fi

cat <<EOF

PASS
  baseline: $old_code / $old_name, seeded with the real 1.30.4 data formats
  after:    $new_code / $new_name, installed with \`adb install -r\` (data kept)
  checked:  settings, journal, snapshots, modification history, failures
  package:  $PACKAGE
EOF
