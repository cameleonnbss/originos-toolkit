#!/usr/bin/env bash
#
# Print the measurable release facts: APK bytes, SHA-256, dex classes, entries
# and the build seconds measured by the caller. No phone is involved.
set -euo pipefail

APK=""
BUILD_SECONDS=""

usage() {
    cat <<'EOF'
Usage:
  scripts/release-metrics.sh [--apk FILE] [--build-seconds N]

Without --apk, the newest APK under app/build/outputs/apk/release is used.
EOF
}

while (($#)); do
    case "$1" in
        --apk) APK="${2:-}"; shift 2 ;;
        --build-seconds) BUILD_SECONDS="${2:-}"; shift 2 ;;
        -h|--help) usage; exit 0 ;;
        *) echo "unknown option: $1" >&2; usage >&2; exit 2 ;;
    esac
done

if [[ -z "$APK" ]]; then
    APK="$(find app/build/outputs/apk/release -maxdepth 1 -name '*.apk' -printf '%T@ %p\n' \
        | sort -nr | awk 'NR == 1 { sub(/^[^ ]+ /, ""); print }')"
fi
[[ -n "$APK" && -f "$APK" ]] || { echo "release APK not found; build it first" >&2; exit 1; }

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
DEXDUMP="${DEXDUMP:-}"
if [[ -z "$DEXDUMP" && -n "$sdk" ]]; then
    DEXDUMP="$(find "$sdk/build-tools" -type f -name dexdump 2>/dev/null | sort -V | tail -n1)"
fi
[[ -n "$DEXDUMP" && -x "$DEXDUMP" ]] || { echo "dexdump not found; set ANDROID_HOME" >&2; exit 1; }

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

classes=0
while IFS= read -r dex; do
    unzip -p "$APK" "$dex" > "$tmp/$dex"
    count="$("$DEXDUMP" -f "$tmp/$dex" | awk '/class_defs_size/ { print $3 }')"
    classes=$((classes + ${count:-0}))
done < <(unzip -Z1 "$APK" | grep -E '^classes[0-9]*\.dex$')

bytes="$(wc -c < "$APK" | tr -d ' ')"
sha="$(sha256sum "$APK" | awk '{ print $1 }')"
entries="$(unzip -Z1 "$APK" | wc -l | tr -d ' ')"
mib="$(awk -v b="$bytes" 'BEGIN { printf "%.2f", b / 1048576 }')"

echo "release_apk=$APK"
echo "release_apk_bytes=$bytes"
echo "release_apk_mib=$mib"
echo "release_apk_sha256=$sha"
echo "release_apk_entries=$entries"
echo "release_dex_classes=$classes"
echo "release_build_seconds=${BUILD_SECONDS:-not-measured}"
