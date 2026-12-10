# Shared store listing and declarations

| Field | Draft value |
| --- | --- |
| Title | WearCast |
| Short description | Weather-based clothing and gear advice for daily life and outdoor activities. |
| Long description | [Stable listing copy](../../fastlane/metadata/android/en-US/full_description.txt) |
| Developer | Farshid Roshanravan |
| Support | [GitHub issue tracker](https://github.com/roshanravan/WearCast/issues) |
| Public support email | Owner to supply and confirm for consoles requiring an email. Use an address monitored for support. |
| Privacy policy | [Current public policy](https://github.com/roshanravan/WearCast/blob/main/PRIVACY.md). Publish the candidate disclosures below to the public policy before uploading v1.5. |
| License | [Apache License 2.0](../../LICENSE), with dependency notices and weather attribution |
| Price and access | Free, no ads, subscription, purchase, account or paywall |
| Store icon and graphic | [512 × 512 icon](../../fastlane/metadata/android/en-US/images/icon.png) · [1024 × 500 feature graphic](../../fastlane/metadata/android/en-US/images/featureGraphic.png). Check dashboard dimensions for alternative placements. |
| Screenshots | [Stable phone captures](../../fastlane/metadata/android/en-US/images/phoneScreenshots), [tablet captures](../../fastlane/metadata/android/en-US/images/tenInchScreenshots) and the [original archive](../screenshots/v1.4.0). Use only screenshots representative of the uploaded build. |
| Release notes | [Official stable notes](../RELEASE_NOTES_1.4.0.md) · [Unreleased feature status](../V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) |

**Candidate release note draft.** Adds a dedicated Motorcycling activity and planning guidance, expands the equipment catalog and continues the local wardrobe foundation. The store editions use their distribution channel for updates. Confirm the final feature set and version with the owner before adding this text to a live listing.

The 2560 × 1600 tablet images were captured directly from the signed v1.4.0 APK on an Android 15 Pixel Tablet emulator. They show the Activities planner and Settings without a configured city. The promotional graphic uses actual stable phone captures. Capture seven-inch images if a chosen store placement requires them.

## Content rating

Classify the app as a general utility for weather and preparation. Answer the actual console questionnaire against the signed build. There are no games or simulated gambling, violent or sexual content, chat or public user-generated feeds, ads, purchases or accounts in the assessed candidate. It offers optional approximate device location and does not publicly expose the user’s location. Barcode input, local wardrobe records and the Android share sheet do not provide social networking. Target audience and territory declarations remain owner decisions. Submit the questionnaire to obtain the platform rating.

## Permissions

| Permission or capability | Purpose |
| --- | --- |
| `INTERNET` | Fetch weather, air quality and place-search results. GitHub builds can check official updates. |
| `ACCESS_COARSE_LOCATION` | Optional approximate location for forecasts. Manual cities remain available. |
| `POST_NOTIFICATIONS` | Optional weather reminders and warnings. GitHub can also notify about updates. |
| `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE` | AndroidX scheduling and system capabilities for constrained background refresh, keeping scheduled work active and restoring schedules after a restart. |
| `com.wearcast.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Signature-level AndroidX permission for internal registered receivers. |
| `REQUEST_INSTALL_PACKAGES` | GitHub only. Launches Android’s installer for a verified official APK after user action. Excluded from Galaxy Store, F-Droid and Play. |

## Data disclosure

Weather and air-quality requests transmit approximate or manually selected coordinates and related request metadata to Open-Meteo. Optional NWS requests send US location or grid details. Geocoding sends search text and can use the platform geocoder. Providers receive ordinary connection information such as IP addresses. Settings, selected locations, forecast cache, local wardrobe records and user-selected wardrobe images are handled locally by the app. Android backup is disabled in the candidate manifest and the wardrobe provides user-initiated local export functions. User-initiated image capture delegates to the system camera app with a scoped storage URI. No account-based analytics, ad SDK or AI client is included. The GitHub updater contacts GitHub for metadata and downloads. Managed flavors exclude that code. Sharing occurs through an explicit system action. Users can clear app storage. Answer dashboard categories conservatively using the current definitions of collection, sharing, temporary processing and deletion, with final owner confirmation.

[Open-Meteo terms](https://open-meteo.com/en/terms) · [NWS documentation](https://www.weather.gov/documentation/services-web-api) · [Play Data safety guidance](https://support.google.com/googleplay/android-developer/answer/10787469)
