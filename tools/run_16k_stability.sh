#!/usr/bin/env bash
set -euo pipefail

serial="emulator-${EMULATOR_PORT:-5554}"
fixture_log="$RUNNER_TEMP/wearcast-fixture.log"
suite_log="$RUNNER_TEMP/wearcast-instrumentation.log"
phase="Android preflight"

diagnose_failure() {
  status=$?
  if (( status != 0 )); then
    echo "::error::Failure during $phase (exit $status)"
    timeout 20 adb -s "$serial" logcat -b crash -d || true
    timeout 20 adb -s "$serial" logcat -b main -b system -d -t 800 | \
      grep -Ei 'WearCast|AndroidRuntime|FATAL|Abort message|am_crash|SIG(SEGV|ABRT)|ReferenceQueueDaemon' | tail -n 140 || true
    timeout 15 adb -s "$serial" shell dumpsys window | grep -E 'mCurrentFocus|mFocusedApp|Keyguard' | head -n 30 || true
  fi
}
trap diagnose_failure EXIT

run_suite() {
  phase="WearCast instrumentation suite"
  timeout 180 adb -s "$serial" shell am instrument -w -r \
    com.wearcast.app.test/androidx.test.runner.AndroidJUnitRunner | tee "$suite_log"
  grep -E '^OK \([1-9][0-9]* tests?\)' "$suite_log"
  grep -Fx 'INSTRUMENTATION_CODE: -1' "$suite_log"
  if grep -E '^INSTRUMENTATION_(FAILED|RESULT: shortMsg=)' "$suite_log"; then exit 1; fi
}

run_clothing_alert_probe() {
  phase="WearCast synthetic clothing-alert delivery"
  local probe='com.wearcast.app.ClothingAlertProbe#quietHoursSuppressDeliveryAndAdvanceTheBaseline'
  local expected='OK (1 test)'
  local args=(-e clothingAlerts fixture)
  if (( $1 >= 33 )); then
    adb -s "$serial" shell pm grant com.wearcast.app android.permission.POST_NOTIFICATIONS
    probe='com.wearcast.app.ClothingAlertProbe'
    expected='OK (2 tests)'
    args+=(-e liveAdvice fixture)
  fi
  local result="$RUNNER_TEMP/wearcast-clothing-alerts.log"
  timeout 90 adb -s "$serial" shell am instrument -w -r \
    -e class "$probe" "${args[@]}" \
    com.wearcast.app.test/androidx.test.runner.AndroidJUnitRunner | tee "$result"
  grep -F "$expected" "$result"
  grep -Fx 'INSTRUMENTATION_CODE: -1' "$result"
  if grep -E '^INSTRUMENTATION_(FAILED|RESULT: shortMsg=|STATUS_CODE: -4)' "$result"; then exit 1; fi
}

if [[ "${1:-}" == 29 ]]; then
  test "$(adb -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r')" = 29
  phase="WearCast APK installation"
  adb -s "$serial" install app/build/outputs/apk/github/debug/app-github-debug.apk
  adb -s "$serial" install app/build/outputs/apk/androidTest/github/debug/app-github-debug-androidTest.apk
  run_suite
  run_clothing_alert_probe 29
  phase="WearCast launch"
  timeout 45 adb -s "$serial" shell am start -W -n com.wearcast.app/.MainActivity | grep -F 'Status: ok'
  exit 0
fi

test "$(adb -s "$serial" shell getprop sys.boot_completed | tr -d '\r')" = 1
echo "Emulator image: $(adb -s "$serial" shell getprop ro.build.fingerprint)"
echo "Page size: $(adb -s "$serial" shell getconf PAGE_SIZE)"
test "$(adb -s "$serial" shell getconf PAGE_SIZE | tr -d '\r')" = 16384
system_server="$(adb -s "$serial" shell pidof system_server)"
test -n "$system_server"
adb -s "$serial" shell svc power stayon true
adb -s "$serial" shell input keyevent KEYCODE_WAKEUP
adb -s "$serial" shell wm dismiss-keyguard
adb -s "$serial" shell cmd statusbar collapse
timeout 45 adb -s "$serial" shell am start -W -a android.settings.SETTINGS | grep -F 'Status: ok'
consecutive=0
launcher_recovered=false
for attempt in 1 2 3 4 5 6; do
  adb -s "$serial" shell rm -f /sdcard/wearcast-preflight.xml
  test "$(adb -s "$serial" shell pidof system_server)" = "$system_server"
  if timeout 20 adb -s "$serial" shell uiautomator dump /sdcard/wearcast-preflight.xml &&
     hierarchy="$(timeout 10 adb -s "$serial" shell cat /sdcard/wearcast-preflight.xml)" &&
     grep -q 'package="com.android.settings"' <<< "$hierarchy"; then
    consecutive=$((consecutive + 1))
    echo "Android Settings and UiAutomation preflight $consecutive passed"
    if (( consecutive == 3 )); then break; fi
  else
    echo "Settings did not provide a fresh hierarchy on probe $attempt"
    consecutive=0
    if (( attempt < 6 )); then
      focus="$(timeout 15 adb -s "$serial" shell dumpsys window)"
      if [[ "$launcher_recovered" == false ]] && grep -Eq 'mCurrentFocus=.*Application Not Responding: com\.google\.android\.apps\.nexuslauncher' <<< "$focus"; then
        echo "::warning::Restarting the unresponsive emulator launcher once before retesting Settings"
        adb -s "$serial" shell am force-stop com.google.android.apps.nexuslauncher
        launcher_recovered=true
      fi
      # The launcher or a system dialog can take focus during initial setup.
      # Restore the preflight activity before asking UiAutomation for a new tree.
      adb -s "$serial" shell wm dismiss-keyguard
      adb -s "$serial" shell cmd statusbar collapse
      timeout 30 adb -s "$serial" shell am start -W -a android.settings.SETTINGS
    fi
  fi
  sleep 2
done
test "$consecutive" = 3
test "$(adb -s "$serial" shell pidof system_server)" = "$system_server"

phase="WearCast APK installation"
adb -s "$serial" install app/build/outputs/apk/github/debug/app-github-debug.apk
adb -s "$serial" install app/build/outputs/apk/androidTest/github/debug/app-github-debug-androidTest.apk
phase="WearCast synthetic fixture setup"
observed="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
timeout 120 adb -s "$serial" shell am instrument -w -r \
  -e class 'com.wearcast.app.VisualFixtureProbe#seedEmptyDebugEmulator' \
  -e visualFixture manual -e fixtureObservedAt "$observed" \
  com.wearcast.app.test/androidx.test.runner.AndroidJUnitRunner | tee "$fixture_log"
grep -F 'OK (1 test)' "$fixture_log"
grep -Fx 'INSTRUMENTATION_CODE: -1' "$fixture_log"
if grep -F 'INSTRUMENTATION_STATUS_CODE: -4' "$fixture_log"; then exit 1; fi
phase="WearCast cold launches and two-city packing"
python3 tools/verify_emulator_stability.py --serial "$serial" --require-16k
run_suite
run_clothing_alert_probe "${1:?Android API level is required}"
test "$(adb -s "$serial" shell pidof system_server)" = "$system_server"
