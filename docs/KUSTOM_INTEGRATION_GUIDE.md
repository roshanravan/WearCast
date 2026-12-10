# Kustom Option A development test

On December 10, 2026, KWGT 3.82b619510aosp on an Android 15 emulator displayed a cached WearCast temperature in its live formula preview. The manually gated Android instrumentation test reads the active location from WearCast's local forecast cache and sends just the temperature to `org.kustom.widget`. The cache used a recorded Open-Meteo response for New York. The probe made no weather request and sent no wardrobe or credential data.

1. Install the official KWGT test edition and add an empty KWGT widget on the test launcher.
2. Create a blank preset, add a Text item, and open its formula editor.
3. Set the formula to `$br(wearcast_trial,temp_c)$`. Its value is empty until the probe runs.
4. Load a public forecast into the WearCast development app cache. Install its instrumentation APK.
5. Run the manual probe from the Android development harness.

```sh
adb shell am instrument -w -e class com.wearcast.app.KustomReceptionProbe \
  -e kustomReception manual com.wearcast.app.test/androidx.test.runner.AndroidJUnitRunner
```

The editor displayed `4.1` from the cached response. [Verified formula preview](screenshots/v1.5/kustom-option-a-formula.png).

This test establishes package-targeted variable reception for one build and one field. It does not establish multi-city, automatic refresh, battery or reboot behavior, revoked sharing, other KWGT editions, preset import compatibility or a production integration. [Kustom official broadcasts](https://docs.kustom.rocks/docs/developers/send_variables_broadcast/) · [Official downloads](https://docs.kustom.rocks/docs/downloads/download-kwgt/).

See the [draft variable reference](KUSTOM_VARIABLE_REFERENCE.md) for the opt-in manual bridge in the development app. The receiving-widget result above applies only to the Option A probe.
