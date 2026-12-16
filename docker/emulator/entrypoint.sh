#!/usr/bin/env bash
#
# Starts the headless emulator, builds the debug + androidTest APKs from the
# mounted checkout, and runs the real journey. Requires /dev/kvm on the host.
set -euo pipefail

if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then
    echo "No readable/writable /dev/kvm." >&2
    echo "Run on a Linux host with KVM using: docker run --rm --device /dev/kvm -v \"\$PWD\":/workspace originos-emulator" >&2
    echo "See docs/EMULATOR.md for the no-KVM options." >&2
    exit 1
fi

if [[ ! -x ./gradlew ]]; then
    echo "Mount the repository at /workspace (./gradlew not found)." >&2
    exit 1
fi

echo "Building debug and instrumented test APKs..."
./gradlew --no-daemon -PemulatorAbi=true :app:assembleDebug :app:assembleDebugAndroidTest

echo "Starting headless emulator..."
emulator -avd journey \
    -no-window \
    -no-audio \
    -no-boot-anim \
    -no-snapshot \
    -camera-back none \
    -gpu swiftshader_indirect \
    -cores 4 \
    -memory 4096 \
    -accel on > /tmp/emulator.log 2>&1 &
EMULATOR_PID=$!

cleanup() {
    adb emu kill >/dev/null 2>&1 || true
    kill "$EMULATOR_PID" >/dev/null 2>&1 || true
}
trap cleanup EXIT

./scripts/emulator-journey.sh
