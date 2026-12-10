# WearCast 1.3.0 acceptance

Release package is com.wearcast.app, version name 1.3.0 and version code 7. Minimum OS is Android 10. The official v1.0.1 APK is version code 6. Keep release signing on the existing persistent key and compare the signing certificate to v1.0.1 before distributing a signed build.

The owner approved the automated and emulator results for v1.3.0. This checklist supports subsequent regression checks.

## Device checks

- On an isolated Android 10 installation and a recent Android device, seed v1.0.1 with a city, forecast, custom appearance, sensitivity, notification time and original widget. Upgrade in place with an APK signed by the same key. Verify forecast and preferences before reconnecting to the network.
- Add two cities in different timezones and two homonyms. Switch cities quickly while requests are pending. Star a different default, reorder entries, remove selected and default cities and restart. Repeat in airplane mode. Compare weather, AQI and timestamps against each selected city.
- Deny approximate location, enable it later, then disable the system location provider. Verify the last-known and empty states. Deny notification permission and verify that foreground behavior is unaffected. Enable notifications and check delivery and advice on the next scheduled run.
- Expand all four periods on two days. Compare local timestamps, including a half-hour timezone and both DST transitions. Check missing AQI and UV values. Compare Celsius and Fahrenheit, all detail levels, sharing, dark, light, AMOLED and dynamic colors.
- Try each activity and subtype with different intensities, durations and temperature sensitivities. Check essential gear in hot and missing forecasts. Inspect an overnight activity and a forecast with missing or stale fields. Check thunderstorm wording and that suggested windows fit their selected duration.
- Add two widgets with different cities, layouts, activity and units. Change one widget's colors and font. Verify tap navigation, explicit refresh, failed refresh, independence and display at the recommended dimensions. Check launcher support for resizing, especially Minimal and Transparent Compact. Remove all widgets and verify periodic work cancellation.
- Use TalkBack and large fonts. Check focus order, labels, scroll access, contrast, small-screen wrapping, loading and offline states.
- Run the local test suite and instrumentation tests. Use a test device with a debug install for instrumentation. A debug-signed APK cannot upgrade the official installation.

```sh
gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:lintRelease
gradle :app:connectedDebugAndroidTest
```

Launcher dimensions are approximate. Optional forecast fields depend on model and region. Recommendations are rules of thumb for clothing and equipment. Forecast windows compare general conditions at the selected coordinates and do not provide route, ice, trail or avalanche assessments.
