#!/usr/bin/env bash
#
# Install the previous release, then the new one, over it. Checks the version
# code and name that Android reports after each install.
#
# This changes the phone's installed app. Use a test phone.
set -euo pipefail

PACKAGE="dev.cameleonnbss.originostoolkit"
NEW_APK=""
PREVIOUS_APK=""
SERIAL=""
PREVIOUS_VERSION="1.25.0"
EXPECT_CODE="39"
EXPECT_NAME="1.26.0"

usage() {
    cat <<'EOF'
Usage:
  scripts/verify-install.sh --apk FILE [options]

Options:
  --apk FILE              New signed release APK to install (required).
  --previous FILE         Previous release APK. Default: download 1.25.0.
  --previous-version TAG  Version label for the default download (default: 1.25.0).
  --serial SERIAL         adb device serial. Default: the only connected device.
  --expect-code CODE      Expected versionCode after the new install (default: 39).
  --expect-name NAME      Expected versionName after the new install (default: 1.26.0).
  -h, --help              Show this help.

One command, from the repository root:
  ./scripts/verify-install.sh --apk ~/Downloads/originos-toolkit-1.26.0-release.apk

The script uses `adb install -r` so app data is kept. It installs the previous
APK first with `-d` only to allow a downgrade when a newer build is already on
the phone. It does not uninstall the app.
EOF
}

while (($#)); do
    case "$1" in
        --apk) NEW_APK="${2:-}"; shift 2 ;;
        --previous) PREVIOUS_APK="${2:-}"; shift 2 ;;
        --previous-version) PREVIOUS_VERSION="${2:-}"; shift 2 ;;
        --serial) SERIAL="${2:-}"; shift 2 ;;
        --expect-code) EXPECT_CODE="${2:-}"; shift 2 ;;
        --expect-name) EXPECT_NAME="${2:-}"; shift 2 ;;
        -h|--help) usage; exit 0 ;;
        *) echo "unknown option: $1" >&2; usage >&2; exit 2 ;;
    esac
done

[[ -n "$NEW_APK" ]] || { echo "--apk is required" >&2; usage >&2; exit 2; }
[[ -f "$NEW_APK" ]] || { echo "new APK not found: $NEW_APK" >&2; exit 1; }
command -v adb >/dev/null || { echo "adb is not on PATH" >&2; exit 1; }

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

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

if [[ -z "$PREVIOUS_APK" ]]; then
    PREVIOUS_APK="$tmp/previous.apk"
    url="https://github.com/cameleonnbss/originos-toolkit/releases/download/v${PREVIOUS_VERSION}/originos-toolkit-${PREVIOUS_VERSION}-release.apk"
    echo "Downloading previous release: $PREVIOUS_VERSION"
    curl --fail --location --silent --show-error "$url" --output "$PREVIOUS_APK"
fi
[[ -f "$PREVIOUS_APK" ]] || { echo "previous APK not found: $PREVIOUS_APK" >&2; exit 1; }

version_code() {
    "${ADB[@]}" shell dumpsys package "$PACKAGE" \
        | sed -n 's/.*versionCode=\([0-9][0-9]*\).*/\1/p' \
        | awk 'NR == 1' | tr -d '\r'
}

version_name() {
    "${ADB[@]}" shell dumpsys package "$PACKAGE" \
        | sed -n 's/.*versionName=\([^ ]*\).*/\1/p' \
        | awk 'NR == 1' | tr -d '\r'
}

install_apk() {
    local label="$1" apk="$2"
    shift 2
    echo "Installing $label..."
    if ! "${ADB[@]}" install "$@" "$apk"; then
        echo "install failed for $label" >&2
        exit 1
    fi
}

echo "Device: $("${ADB[@]}" get-serialno)"
echo "Package: $PACKAGE"
echo

# Stage the previous version. -d is needed only when a newer build is already
# installed; on a phone running an older build this is still a normal -r update.
install_apk "previous release" "$PREVIOUS_APK" -r -d
previous_code="$(version_code)"
previous_name="$(version_name)"
[[ -n "$previous_code" ]] || { echo "could not read the old versionCode" >&2; exit 1; }
[[ -n "$previous_name" ]] || { echo "could not read the old versionName" >&2; exit 1; }
echo "Baseline: versionCode=$previous_code versionName=$previous_name"
echo

# The real upgrade: no uninstall, no data wipe, no -d.
install_apk "new release over it" "$NEW_APK" -r
new_code="$(version_code)"
new_name="$(version_name)"

apk_path="$("${ADB[@]}" shell pm path "$PACKAGE" | awk 'NR == 1' | tr -d '\r')"
apk_path="${apk_path#package:}"
if [[ -z "$apk_path" ]]; then
    echo "FAIL: package is not installed after the upgrade" >&2
    exit 1
fi
[[ "$new_code" == "$EXPECT_CODE" ]] || {
    echo "FAIL: versionCode is '$new_code', expected '$EXPECT_CODE'" >&2
    exit 1
}
[[ "$new_name" == "$EXPECT_NAME" ]] || {
    echo "FAIL: versionName is '$new_name', expected '$EXPECT_NAME'" >&2
    exit 1
}
if ((new_code <= previous_code)); then
    echo "FAIL: versionCode did not increase ($previous_code -> $new_code)" >&2
    exit 1
fi

cat <<EOF

PASS
  baseline: $previous_code / $previous_name
  after:    $new_code / $new_name
  package:  $apk_path

The app was updated with \`adb install -r\`; it was not uninstalled.
EOF
