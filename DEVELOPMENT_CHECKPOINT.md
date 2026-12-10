# WearCast 1.3.0 development checkpoint

Candidate version 1.3.0, version code 7. Official baseline is v1.0.1, version code 6. The candidate has been built locally for review. Keep the official release tag and publication gated on owner acceptance.

## Baseline audit

- MainActivity mixed weather networking, location callbacks, preferences, forecast parsing, rules and rendering. Name-based caches could collide, and the fallback global cache could show a different city's forecast. Removing the selected city left its coordinates active.
- Daily, forecast-period and widget advice used different rules. Every widget read the last global forecast and shared one appearance. Fixed 24-hour slicing mishandled local clock changes and missing values.
- The app could refresh every time it resumed. The notification independently fetched weather. JSON parsing recurred during recomposition.
- The existing permissions were sufficient for the approved work. The package, Android 10 minimum, creator and Apache 2.0 license carry forward. The release workflow uses the existing persistent signing configuration. Candidate verification used the Android debug key.

## Implemented

- PlaceStore migrates old location and forecast data, then uses coordinate-based identities for saved cities and a separate live namespace. Default and active cities are independent. The UI can add, reorder and remove entries.
- WeatherService requests forecast timestamps as Unix epochs. ForecastData handles old ISO caches and missing values, and groups observations in the forecast's IANA timezone. Cached recommendation processing runs locally.
- The 131-item offline catalog covers 12 profiles and their subtypes. App, widget and notification use the same engine. Stable item IDs, a catalog interface and structured outfit outputs provide a boundary for future wardrobe matching. See [catalog coverage](docs/CATALOG.md) and [suggestions](SUGGESTIONS.md).
- Today uses three display modes and expandable local days. Activities offers subtype, exertion, duration and start date/time. The planner ranks contiguous forecast windows and reports favorable factors, weather concerns and missing data.
- Legacy plus eight configurable native widget layouts share cached weather and outfit logic. Options include per-widget location, activity, units, detail, colors, opacity and font size. Refresh uses WorkManager and saved coordinates.
- The vision, OCR, private wardrobe storage and provider concepts are documented for owner approval. They have no runtime implementation in this candidate.

## Verification

- JDK 17, local Gradle 8.13 and Android SDK 35 ran debug and unsigned release assembly, debug and release lint, JVM tests and instrumentation APK assembly. All 12 JVM tests passed. Debug and release lint each reported zero errors and 10 warnings covering dependency updates, API-specific widget sizing attributes and possible overdraw.
- Android 10 and 15 emulators passed three instrumentation tests each, covering migration, isolated caches and widget settings. On both versions, an in-place upgrade from the v1.0.1 source built with the same debug key preserved seeded preferences and the offline forecast. Today and the Cycling planner opened successfully.
- On the Android 10 launcher, Cycling in Fahrenheit and Minimal in Celsius rendered side by side. Tapping Cycling opened New York and the Cycling planner. After an APK replacement, both widgets redrew from cache without opening the app. Manual refresh fetched weather and advanced the cache timestamp.
- The live Open-Meteo query returned 168 hourly and seven daily records with all requested fields for the New York test coordinates. Optional fields can vary in other regions. The free endpoint terms and data attribution were reviewed. [Forecast API](https://open-meteo.com/en/docs) · [Service terms](https://open-meteo.com/en/terms)

## Remaining acceptance

Verify the production-signed in-place upgrade with the existing key, physical-device and launcher variations, and the extended TalkBack, location and scheduled notification checks. See [release acceptance](docs/RELEASE_ACCEPTANCE.md). Candidate APKs and SHA-256 checksums are under app/build/outputs/apk. The installable debug APK requires a clean test install or an existing build signed with the same debug key.
