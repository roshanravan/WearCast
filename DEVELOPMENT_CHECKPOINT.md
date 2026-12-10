# WearCast 1.3.0 development checkpoint

Release version 1.3.0, version code 7. The owner authorized publication using the existing production signing workflow. See the [release notes](docs/RELEASE_NOTES_1.3.0.md).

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

## Follow-up coverage

Physical-device, extended TalkBack and notification timing checks remain available for future regression testing. The owner accepted emulator and automated verification for this release. [Device checklist](docs/RELEASE_ACCEPTANCE.md)

## v1.4 development checkpoint

Debug APK and instrumentation APK compiled. All 21 JVM tests and Android lint passed. The candidate is debug-signed, package com.wearcast.app, version 1.4.0, version code 9, minimum API 29. Keep the stable branch and release unchanged. See the guide for deferred sources, data gaps and unverified accuracy. Wardrobe research is on codex/wearcast-wardrobe-research.

Android 15 emulator passed all three existing migration instrumentation tests. The debug build installs separately from a production-signed upgrade path and requires a test device or profile without the official signed app.

## v1.5 distribution checkpoint · December 10, 2026

Samsung Galaxy Store and F-Droid are the active submission preparations. GitHub Releases and Obtainium remain supported. Developer Farshid Roshanravan (`roshanravan`) uses [roshanravan@omg.lol](mailto:roshanravan@omg.lol) for support and privacy contact. The app About and Privacy dialogs and the documentation use the same public details.

Named wardrobe profiles have independent manual temperature sensitivity in Today and Activities. The original preference key stays with the default profile and continues feeding widgets and reminders. Deleting a named profile clears its sensitivity and wardrobe-personalization preferences. This checkpoint does not add those settings to wardrobe exports.

The GitHub, Samsung and FOSS active editions passed release build, release lint, unit tests and APK alignment checks. Samsung and FOSS each passed six migration, wardrobe, photo and barcode tests on Android 15 emulator profiles. These results are development evidence. Current store release APKs are unsigned. Finish the outstanding features, then run [distribution acceptance](docs/distribution/ACCEPTANCE.md) for production signature replay, physical Samsung behavior and data preservation. The [readiness index](DISTRIBUTION_READINESS.md) links both submission directories and the intended private artifact locations.

Two clean Windows checkouts of `c7e9a339d922f95daf913dd79688ce92874c6a5e` built identical unsigned FOSS APKs with SHA-256 `2d34270fc3f5930c33b9d8be5e5ab07310cf96a48ecd0392bf46f562b5d4c000`. The Android 15 Pixel Fold emulator displayed the developer information and support contact in both About and Privacy. The production key environment and physical Samsung hardware were unavailable.

On that Fold emulator, an in-place Samsung → FOSS replacement using the existing shared debug signer retained the original install timestamp, a synthetic named wardrobe profile, and separate default and named-profile temperature settings. The signed official v1.4.0 APK checksum still matches its published checksum, and its certificate matches the permanent fingerprint in the draft F-Droid recipe. A production-signed v1.5 upgrade remains a separate acceptance check.

## v1.5 app development continuation

Implemented offline travel packing with multiple saved-city stops, scoped wardrobe profiles, activity variants, laundry quantities, coverage labeling, checklist edits and persistence, and text share/export. The Fold emulator generated, saved and reopened a checklist. JVM tests cover forecast freshness and local date bounds, wardrobe quantities, a motorcycle variant and serialization.

Activities now provides opt-in per-profile comfort reports with confirmation, repeated-vote matching, disable and reset. The feedback suggests optional layering changes without changing the underlying safety rules. Wardrobe backups retain older schemas and can include labeled photographs by explicit opt-in. Android tests verified idempotent photo restoration and profile isolation alongside the existing migration and barcode tests.

Added a manual, opt-in KWGT bridge for cached weather and general activity advice. The development bridge detects KWGT, supports three saved-city slots and can request clearing previously shared fields. Android 15 showed KWGT installed, reported a successful send and recorded the targeted broadcast. Rendering of the new variable array inside the widget remains unverified. No private wardrobe data is sent. See the [draft variable contract](docs/KUSTOM_VARIABLE_REFERENCE.md) and [remaining feature matrix](docs/V1.5_FEATURE_IMPLEMENTATION_MATRIX.md). This is a development checkpoint. Complete the remaining app work before refreshing store listings or signing candidates.

Planner defaults now belong to individual wardrobe profiles. Save or clear activity, variant, exertion and duration from Activities. Widget deep links retain their configured activity. In the motorcycle planner, the default motorcycle continues to read legacy settings. Named motorcycles store separate setup values by riding variant, with optional rest, luggage and elevation reminders.

All four debug flavors built and passed their unit suites, GitHub debug lint passed, and nine Android instrumentation tests passed on the Android 15 Fold emulator. One same-debug-signer GitHub → Samsung replacement preserved the saved packing checklist. These are development results. Final production signing, device and upgrade acceptance, signed F-Droid reproducibility, and distribution package refresh remain release gates.

## v1.5 SmartScan and integration continuation

- SmartScan uses pinned English Tesseract data for private, offline labels and receipt suggestions. It processes up to eight images, preserves individual review and filters common payment lines. Existing garment photos can propose empty fields. Installed on-device Android speech recognition is the optional voice route.
- Manufacturer import reads one published structured product record. It uses public IPv4 through a constrained HTTPS client, no redirects, no query parameters, a conservative robots check and bounded responses. Fields retain source URL and date. The user reviews all proposals before saving.
- OpenRouter can discover free vision models, encrypt the owner-supplied key in Android Keystore and send one specially authorized garment image under strict free routing constraints. Unit tests cover accepted and rejected model responses, route caps and removal of unsafe inferred fields. Public model discovery was checked. Authenticated generation was not exercised. Gemini and Groq remain disabled pending reliable billing eligibility checks. FOSS omits all OpenRouter recognition code.
- Ready favorites lead exact wardrobe matches. Only limited ordinary layer alternatives can use the same catalog properties. Packing keeps custom rows, looks up the active cached weather source and shows per-profile comfort response totals.
- WearCast’s KWGT array rendered an actual launcher widget on Android 15 with 4.1 °C, and a second variant rendered 39.38 °F with a long-sleeve shirt suggestion. The opt-in forecast-cache hook supports auto updates without additional forecast requests. Private wardrobe sharing is still excluded, as is cross-edition preset portability verification.
- The app’s Android live probe read official v1.4.0 metadata and confirmed that a debug installation could not use the production installer. The public APK returned the requested HTTP 206 range. GitHub download resumption uses checksum-bound private staging. The final file still needs size, checksum, version and production certificate verification. Store APKs omit the downloader and permission.

All four unsigned release flavors compiled and passed lint and the unit suites. Ten Android instrumentation tests passed separately on measured 4 KiB and 16 KiB Android 15 images. APK ZIP alignment and flavor isolation passed. Native OCR raises universal APK size to about 52.6 MB. The package, version name, version code and minimum SDK remain unchanged. These are development results, with final app acceptance, store package refresh, production signing, and signed F-Droid reproducibility still pending.

## Visual production preparation

The owner added a [visual production brief](docs/V1.5_VISUAL_PRODUCTION.md) for the accepted v1.5 build. The capture recorder stores original PNGs with APK fingerprints and per-image provenance. Smoke tests on an Android 15 foldable profile checked display selection, verified PNG provenance, and rejected an unreviewed capture from the approved inventory. The test-only New York and Oslo demonstration fixture passed deterministic coverage and empty-emulator setup tests. These checks produce no approved release imagery. Run the full visual capture and platform export pass after the remaining application work and acceptance.
