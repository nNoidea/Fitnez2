#!/usr/bin/env bash
#
# Captures the 4 Fastlane/README screenshots (1=timeline, 2=monthly, 3=graph,
# 4=settings) at a standard 1080x2400 portrait phone resolution in dark mode
# with Material You dynamic colors. Uses the app's first-start seed on a
# temporary emulator user. The Android CLI opens one of the two press groups.
#
# Usage: make screenshots
#        SCREENSHOT_AVD=Medium_Phone_API_36.1 make screenshots
#        ANDROID_SERIAL=emulator-5554 make screenshots   (when several devices)
#
# If no device is attached, a headless emulator is started automatically.
# Screenshots land directly in fastlane/metadata/android/en-US/images/phoneScreenshots/
# (the single source of truth for both F-Droid/Fastlane and README.md).
# A temporary emulator user keeps existing app data untouched.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
PKG="com.nnoidea.fitnez2.dev"
ACTIVITY="$PKG/com.nnoidea.fitnez2.MainActivity"
OUT_REL="fastlane/metadata/android/en-US/images/phoneScreenshots"
OUT="$ROOT/$OUT_REL"
SCREENSHOT_AVD="${SCREENSHOT_AVD:-Medium_Phone_API_36.1}"
STARTED_EMULATOR=0
USER_ID=""

adb_() {
    if [ -n "${ANDROID_SERIAL:-}" ]; then
        adb -s "$ANDROID_SERIAL" "$@"
    else
        adb "$@"
    fi
}

if ! adb_ get-state >/dev/null 2>&1; then
    if ! command -v android >/dev/null 2>&1; then
        echo "error: no emulator/device found and the 'android' CLI is missing." >&2
        exit 1
    fi
    echo "No device attached; starting headless emulator '$SCREENSHOT_AVD'..."
    android emulator start --headless "$SCREENSHOT_AVD"
    STARTED_EMULATOR=1
fi

adb_ wait-for-device
until [ "$(adb_ shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do
    sleep 2
done

# Removing a running user fails, so stop it first.
remove_user() {
    adb_ shell am stop-user "$1" >/dev/null 2>&1 || true
    sleep 1
    adb_ shell pm remove-user "$1" >/dev/null 2>&1 || true
}

cleanup() {
    adb_ shell settings put global window_animation_scale 1 >/dev/null 2>&1 || true
    adb_ shell settings put global transition_animation_scale 1 >/dev/null 2>&1 || true
    adb_ shell settings put global animator_duration_scale 1 >/dev/null 2>&1 || true
    adb_ shell wm size reset >/dev/null 2>&1 || true
    adb_ shell wm density reset >/dev/null 2>&1 || true
    if [ "$USER_ID" != "0" ] && [ -n "$USER_ID" ]; then
        adb_ shell am switch-user 0 >/dev/null 2>&1 || true
        sleep 1
        remove_user "$USER_ID"
    fi
    # Only shut down what we started; a pre-existing device is left running.
    if [ "$STARTED_EMULATOR" = "1" ]; then
        echo "Stopping headless emulator..."
        adb_ emu kill >/dev/null 2>&1 || true
        # 'emu kill' is asynchronous; wait until the device is really gone.
        for _ in $(seq 1 15); do
            adb_ get-state >/dev/null 2>&1 || break
            sleep 2
        done
    fi
}
trap cleanup EXIT

# Standard portrait phone geometry so screenshots are neither tiny nor stretched.
adb_ shell wm size 1080x2400 >/dev/null
adb_ shell wm density 420 >/dev/null

# Headless emulators often sit with the display OFF, which screencaps as a
# black frame. Wake it and keep it on while capturing.
wake() {
    adb_ shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1 || true
    adb_ shell wm dismiss-keyguard >/dev/null 2>&1 || true
    adb_ shell svc power stayon true >/dev/null 2>&1 || true
    sleep 1
}

# Calm the UI for deterministic captures.
adb_ shell settings put global window_animation_scale 0 >/dev/null 2>&1 || true
adb_ shell settings put global transition_animation_scale 0 >/dev/null 2>&1 || true
adb_ shell settings put global animator_duration_scale 0 >/dev/null 2>&1 || true
adb_ shell wm dismiss-keyguard >/dev/null 2>&1 || true

# Build the current debug APK and install it onto the targeted device.
# On an emulator, automatically replace an incompatible (e.g. release-signed) install;
# on a physical device, refuse to auto-uninstall so user data is never wiped.
"$ROOT/gradlew" -p "$ROOT" assembleDebug
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
if ! INSTALL_OUT="$(adb_ install -r "$APK" 2>&1)"; then
    if echo "$INSTALL_OUT" | grep -q "INSTALL_FAILED_UPDATE_INCOMPATIBLE" && \
       [ "$(adb_ shell getprop ro.kernel.qemu 2>/dev/null | tr -d '\r')" = "1" ]; then
        echo "Signature mismatch on emulator (release build installed); uninstalling $PKG and reinstalling debug APK..."
        adb_ uninstall "$PKG" >/dev/null
        adb_ install "$APK"
    else
        echo "$INSTALL_OUT" >&2
        exit 1
    fi
fi

# Temporary user: seeding wipes the database, so isolate it from real data.
# Purge leftovers from interrupted runs (all ours by name) so we never hit
# the system's max-users limit.
adb_ shell pm list users 2>/dev/null | grep -oE "UserInfo\{[0-9]+:Screenshot" | grep -oE "[0-9]+" | while read -r stale; do
    [ -n "$stale" ] && remove_user "$stale"
done || true
if CREATE_OUT="$(adb_ shell pm create-user Screenshot 2>&1 | tr -d '\r')"; then
    USER_ID="$(echo "$CREATE_OUT" | grep -oE '[0-9]+' | tail -n 1)"
fi
if [ -z "$USER_ID" ]; then
    echo "warning: could not create a temporary user; falling back to 'pm clear' on the current user." >&2
    adb_ shell pm clear "$PKG" >/dev/null 2>&1 || true
    USER_ID=0
else
    adb_ shell pm install-existing --user "$USER_ID" "$PKG" >/dev/null 2>&1 || true
    adb_ shell am switch-user "$USER_ID" >/dev/null 2>&1 || true
    sleep 2
fi

# Dark mode AFTER switching users: ui_night_mode is per-user, so the temporary
# user needs it set explicitly. Material You dynamic colors then follow
# automatically on Android 12+ via dynamicDarkColorScheme().
adb_ shell cmd uimode night yes >/dev/null 2>&1 || true
adb_ shell settings put secure ui_night_mode 2 >/dev/null 2>&1 || true

mkdir -p "$OUT"
wake

# First launch triggers the first-start seed (Squat climbing 60 -> 70 kg).
adb_ shell am start --user "$USER_ID" -n "$ACTIVITY" \
    --es extra_page_route timeline \
    --activity-clear-task >/dev/null
sleep 5

shot() {
    wake
    adb_ shell am start --user "$USER_ID" -n "$ACTIVITY" \
        --es extra_page_route "$1" \
        --activity-clear-task >/dev/null
    sleep "${3:-2}"
    if [ "$1" = timeline ] && command -v android >/dev/null 2>&1; then
        # Show expanded sets next to the collapsed Bench Press stack.
        android input --device "$(adb_ get-serialno)" tap --wait=5000 'txt=Overhead Press' >/dev/null
        sleep 6  # Let the five-second timestamp disappear.
    fi
    adb_ exec-out screencap -p > "$OUT/$2"
    echo "captured $2"
}

shot timeline 1.png 3
shot monthly 2.png 2
shot graph 3.png 2
shot settings 4.png 2

# The README references the Fastlane screenshots directly; verify links stay in sync.
missing=0
for f in 1 2 3 4; do
    if ! grep -q "$OUT_REL/$f.png" "$ROOT/README.md"; then
        echo "warning: README.md does not reference $OUT_REL/$f.png" >&2
        missing=1
    fi
done
if [ "$missing" = "0" ]; then
    echo "README.md references all 4 Fastlane screenshots."
fi
