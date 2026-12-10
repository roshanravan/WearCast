#!/usr/bin/env bash
set -euo pipefail

serial="emulator-${EMULATOR_PORT:-5554}"
fixture_log="$RUNNER_TEMP/wearcast-fixture.log"
trap 'if [[ "$?" != 0 ]]; then timeout 20 adb -s "$serial" logcat -b crash -d || true; fi' EXIT

test "$(adb -s "$serial" shell getconf PAGE_SIZE | tr -d '\r')" = 16384
adb -s "$serial" install app/build/outputs/apk/github/debug/app-github-debug.apk
adb -s "$serial" install app/build/outputs/apk/androidTest/github/debug/app-github-debug-androidTest.apk
observed="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
adb -s "$serial" shell am instrument -w -r \
  -e class 'com.wearcast.app.VisualFixtureProbe#seedEmptyDebugEmulator' \
  -e visualFixture manual -e fixtureObservedAt "$observed" \
  com.wearcast.app.test/androidx.test.runner.AndroidJUnitRunner | tee "$fixture_log"
grep -F 'OK (1 test)' "$fixture_log"
if grep -F 'INSTRUMENTATION_STATUS_CODE: -4' "$fixture_log"; then exit 1; fi
python3 tools/verify_emulator_stability.py --serial "$serial" --require-16k
