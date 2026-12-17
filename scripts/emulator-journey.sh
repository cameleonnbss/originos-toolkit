#!/usr/bin/env bash
#
# Runs the real-device journey on an already booted Android emulator or phone.
# The CI emulator job calls this after android-emulator-runner has booted the
# device and built the debug + androidTest APKs.
set -euo pipefail

PACKAGE="dev.cameleonnbss.originostoolkit.debug"
APK="app/build/outputs/apk/debug/app-debug.apk"
TEST_APK="$(find app/build/outputs/apk/androidTest/debug -maxdepth 1 -name '*.apk' | head -n1)"
JOURNEY_CLASS="dev.cameleonnbss.originostoolkit.EmulatorJourneyTest"
JOURNEY_LOG="/tmp/emulator-journey.log"

[[ -f "$APK" ]] || { echo "debug APK not found: $APK (run ./gradlew :app:assembleDebug)" >&2; exit 1; }
[[ -f "$TEST_APK" ]] || { echo "androidTest APK not found (run ./gradlew :app:assembleDebugAndroidTest)" >&2; exit 1; }
command -v adb >/dev/null || { echo "adb is not on PATH" >&2; exit 1; }

on_exit() {
    status=$?
    if (( status != 0 )); then
        echo "--- journey failed (exit $status): device diagnostics ---" >> "$JOURNEY_LOG" 2>&1 || true
        adb shell dumpsys activity activities >> "$JOURNEY_LOG" 2>&1 || true
        echo "--- settings/appops ---" >> "$JOURNEY_LOG" 2>&1 || true
        adb shell settings get system time_12_24 >> "$JOURNEY_LOG" 2>&1 || true
        adb shell appops get "$PACKAGE" android:write_settings >> "$JOURNEY_LOG" 2>&1 || true
        echo "--- logcat tail ---" >> "$JOURNEY_LOG" 2>&1 || true
        adb logcat -d -t 5000 >> "$JOURNEY_LOG" 2>&1 || true
        # A picture of the screen is the quickest way to see a system dialog
        # that intercepted the journey.
        adb exec-out screencap -p > /tmp/emulator-journey.png 2>/dev/null || true
    fi
    exit "$status"
}
trap on_exit EXIT

echo "Waiting for the emulator to finish booting..."
adb wait-for-device
for _ in $(seq 1 120); do
    if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; then
        break
    fi
    sleep 2
done
[[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]] || {
    echo "emulator did not finish booting" >&2
    exit 1
}
adb shell input keyevent 82 || true
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true
# The google_apis image carries Google apps whose launcher can ANR while the
# emulator boots slowly; its "isn't responding" dialog sits above DocumentsUI
# and hides the Save button from the test. Suppress system error dialogs.
adb shell settings put global hide_error_dialogs 1 || true

echo "Installing the app and the instrumented journey APK..."
adb uninstall "$PACKAGE" >/dev/null 2>&1 || true
adb uninstall "$PACKAGE.test" >/dev/null 2>&1 || true
adb install "$APK" 2>&1 | tee -a "$JOURNEY_LOG"
adb install "$TEST_APK" 2>&1 | tee -a "$JOURNEY_LOG"

echo "Granting modify-system-settings, notifications and widget binding for the journey..."
adb shell pm clear "$PACKAGE" >/dev/null || true
# Without this grant Android 13+ puts the runtime notification permission
# dialog over the first screen at launch, and the journey would be testing
# the system dialog instead of the app.
adb shell pm grant "$PACKAGE" android.permission.POST_NOTIFICATIONS || true
if ! adb shell appops set "$PACKAGE" android:write_settings allow; then
    echo "error: could not grant modify-system-settings to $PACKAGE" >&2
    exit 1
fi
write_settings_op="$(adb shell appops get "$PACKAGE" android:write_settings 2>&1 | tr -d '\r')"
echo "write_settings appop: $write_settings_op"
if ! grep -q 'allow' <<<"$write_settings_op"; then
    echo "error: android:write_settings is not allowed for $PACKAGE" >&2
    exit 1
fi
if ! adb shell appwidget grantbind --package "$PACKAGE" --user 0; then
    echo "warning: appwidget grantbind failed; the journey will try shell permission adoption"
fi

adb logcat -c || true
echo "Running EmulatorJourneyTest..."
set +e
adb shell am instrument -w -r -e class "$JOURNEY_CLASS" \
    "$PACKAGE.test/androidx.test.runner.AndroidJUnitRunner" 2>&1 | tee -a "$JOURNEY_LOG"
instrument_status=${PIPESTATUS[0]}
set -e

# `am instrument` has returned exit code 0 even when JUnit printed FAILURES!!!
# in some emulator images. Read its report instead of trusting only the shell
# status, so a failed journey can never turn the CI job green.
if (( instrument_status != 0 )) \
    || grep -q 'FAILURES!!!' "$JOURNEY_LOG" \
    || grep -q 'INSTRUMENTATION_FAILED' "$JOURNEY_LOG" \
    || ! grep -Eq 'OK \([0-9]+ tests?\)' "$JOURNEY_LOG"; then
    echo "EmulatorJourneyTest did not pass (instrument exit $instrument_status)" >&2
    exit 1
fi

echo "Exported files on the emulator:"
adb shell 'ls -t /storage/emulated/0/Download/originos-journal-*.txt /storage/emulated/0/Documents/originos-journal-*.txt /storage/emulated/0/originos-journal-*.txt 2>/dev/null || true'

# A picture of the passing run, for the docs. The journey ends on the journal
# after the system picker returns, so bring the launcher activity back to the
# home dashboard first. Wait for the splash window to close, then give Compose
# two more seconds to draw the dashboard: a fixed short sleep once caught the
# launch icon on the slower 1.30.9 run.
adb shell monkey -p "$PACKAGE" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
for _ in $(seq 1 30); do
    windows="$(adb shell dumpsys window windows 2>/dev/null || true)"
    if grep -q "$PACKAGE" <<<"$windows" && ! grep -qi 'Splash Screen' <<<"$windows"; then
        break
    fi
    sleep 1
done
sleep 2
adb exec-out screencap -p > /tmp/emulator-journey.png 2>/dev/null || true
echo "Screenshot: /tmp/emulator-journey.png"
