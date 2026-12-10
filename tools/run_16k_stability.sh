#!/usr/bin/env bash
set -euo pipefail

serial="emulator-${EMULATOR_PORT:-5554}"
fixture_log="$RUNNER_TEMP/wearcast-fixture.log"

diagnose_failure() {
  status=$?
  if (( status != 0 )); then
    timeout 20 adb -s "$serial" logcat -b crash -d || true
    timeout 20 adb -s "$serial" logcat -b main -b system -d -t 800 | \
      grep -Ei 'WearCast|AndroidRuntime|FATAL|Abort message|am_crash|SIG(SEGV|ABRT)|ReferenceQueueDaemon' | tail -n 140 || true
    timeout 15 adb -s "$serial" shell dumpsys window | grep -E 'mCurrentFocus|mFocusedApp|Keyguard' | head -n 30 || true
  fi
}
trap diagnose_failure EXIT

if [[ "${1:-}" == 29 ]]; then
  test "$(adb -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r')" = 29
  adb -s "$serial" install app/build/outputs/apk/github/debug/app-github-debug.apk
  adb -s "$serial" install app/build/outputs/apk/androidTest/github/debug/app-github-debug-androidTest.apk
  timeout 180 adb -s "$serial" shell am instrument -w -r \
    com.wearcast.app.test/androidx.test.runner.AndroidJUnitRunner | tee "$fixture_log"
  grep -E '^OK \([1-9][0-9]* tests?\)' "$fixture_log"
  grep -F 'INSTRUMENTATION_STATUS_CODE: 0' "$fixture_log" >/dev/null
  timeout 45 adb -s "$serial" shell am start -W -n com.wearcast.app/.MainActivity | grep -F 'Status: ok'
  exit 0
fi

test "$(adb -s "$serial" shell getconf PAGE_SIZE | tr -d '\r')" = 16384
system_server="$(adb -s "$serial" shell pidof system_server)"
test -n "$system_server"
adb -s "$serial" shell svc power stayon true
adb -s "$serial" shell input keyevent KEYCODE_WAKEUP
adb -s "$serial" shell wm dismiss-keyguard
adb -s "$serial" shell cmd statusbar collapse
adb -s "$serial" install app/build/outputs/apk/github/debug/app-github-debug.apk
adb -s "$serial" install app/build/outputs/apk/androidTest/github/debug/app-github-debug-androidTest.apk
observed="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
timeout 120 adb -s "$serial" shell am instrument -w -r \
  -e class 'com.wearcast.app.VisualFixtureProbe#seedEmptyDebugEmulator' \
  -e visualFixture manual -e fixtureObservedAt "$observed" \
  com.wearcast.app.test/androidx.test.runner.AndroidJUnitRunner | tee "$fixture_log"
grep -F 'OK (1 test)' "$fixture_log"
if grep -F 'INSTRUMENTATION_STATUS_CODE: -4' "$fixture_log"; then exit 1; fi
python3 tools/verify_emulator_stability.py --serial "$serial" --require-16k
test "$(adb -s "$serial" shell pidof system_server)" = "$system_server"
