#!/bin/bash
# UI tests, then a fake incoming call to check the Nobi call screen.
set -e
./gradlew connectedDebugAndroidTest
./gradlew installDebug

fail() { echo "::error::$1"; adb logcat -d | grep -E "AndroidRuntime|nobi|InCall" | tail -15 | while read -r l; do echo "::error::$l"; done; exit 1; }
pkg=com.nobi.launcher
for p in CALL_PHONE READ_CONTACTS READ_CALL_LOG READ_PHONE_STATE ANSWER_PHONE_CALLS POST_NOTIFICATIONS; do
  adb shell pm grant $pkg android.permission.$p
done
adb shell cmd role add-role-holder android.app.role.DIALER $pkg || fail "Could not become the phone app"
adb logcat -c
adb emu gsm call 9876543210
sleep 8
adb shell dumpsys activity activities | grep -q "InCallActivity" || fail "Call screen did not open"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null
adb shell cat /sdcard/ui.xml | grep -q "Answer" || fail "No Answer button on the call screen"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null
xy=$(adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep 'text="Answer"' | head -1 | sed -E 's/.*bounds="\[([0-9]+),([0-9]+)\]\[([0-9]+),([0-9]+)\]".*/\1 \2 \3 \4/')
read -r a b c d <<< "$xy"
adb shell input tap $(( (a + c) / 2 )) $(( (b + d) / 2 ))
sleep 4
adb shell dumpsys telecom | grep -q "ACTIVE" || fail "Call was not answered"
adb emu gsm cancel 9876543210
sleep 3
if adb logcat -d | grep -q "FATAL EXCEPTION"; then fail "The app crashed during the call"; fi
echo "::notice::Fake incoming call: screen opened, answered and ended without a crash"
