# Shared store listing and declarations

| Field | Draft value |
| --- | --- |
| Title | WearCast |
| Short description | Weather-based clothing and gear advice for daily life and outdoor activities. |
| Long description | Use the v1.5 draft below for the reviewed candidate. [Stable listing copy](../../fastlane/metadata/android/en-US/full_description.txt). |
| Developer | Farshid Roshanravan |
| Developer username | `roshanravan` |
| Support | [GitHub issue tracker](https://github.com/roshanravan/WearCast/issues) |
| Public support email | [roshanravan@omg.lol](mailto:roshanravan@omg.lol) |
| Privacy policy | [Current public policy](https://github.com/roshanravan/WearCast/blob/main/PRIVACY.md). Publish the candidate disclosures below to the public policy before uploading v1.5. |
| License | [Apache License 2.0](../../LICENSE), with dependency notices and weather attribution |
| Price and access | Free, no ads, subscription, purchase, account or paywall |
| Store icon and graphic | [512 × 512 icon](../../fastlane/metadata/android/en-US/images/icon.png) · [1024 × 500 feature graphic](../../fastlane/metadata/android/en-US/images/featureGraphic.png). Check dashboard dimensions for alternative placements. |
| Screenshots | [Stable phone captures](../../fastlane/metadata/android/en-US/images/phoneScreenshots), [tablet captures](../../fastlane/metadata/android/en-US/images/tenInchScreenshots) and the [original archive](../screenshots/v1.4.0). Use only screenshots representative of the uploaded build. |
| Release notes | [Official stable notes](../RELEASE_NOTES_1.4.0.md) · [Draft v1.5 notes](../RELEASE_NOTES_1.5.0.md) |

## v1.5 listing draft

Know the weather. Dress accordingly.

WearCast combines local weather forecasts with practical clothing and equipment suggestions. Save multiple cities, compare available forecasts and see layers and gear for everyday plans, cycling, hiking, motorcycling and other outdoor activities. Use the activity planner to prepare for wind, precipitation and changing temperatures.

Build a private wardrobe on your device. Manage favorites, laundry and what you own across local household profiles. Read English clothing labels and receipts with offline SmartScan, review every suggested item, and pack for trips across multiple destinations. Choose from nine native Android widget layouts. No account, advertising or subscription.

WearCast is open source and developed by Farshid Roshanravan. Requires Android 10 or later. A connection is needed for fresh forecast and place search results.

The 2560 × 1600 tablet images were captured directly from the signed v1.4.0 APK on an Android 15 Pixel Tablet emulator. They show the Activities planner and Settings without a configured city. The promotional graphic uses actual stable phone captures. Capture seven-inch images if a chosen store placement requires them.

## Content rating

Classify the app as a general utility for weather and preparation. Answer the actual console questionnaire against the signed build. There are no games or simulated gambling, violent or sexual content, chat or public user-generated feeds, ads, purchases or accounts in the assessed candidate. It offers optional approximate device location and does not publicly expose the user’s location. Barcode input, local wardrobe records and the Android share sheet do not provide social networking. Target audience and territory declarations remain owner decisions. Submit the questionnaire to obtain the platform rating.

## Permissions

| Permission or capability | Purpose |
| --- | --- |
| `INTERNET` | Fetch weather, air quality and place-search results. GitHub builds can check official updates. |
| `ACCESS_COARSE_LOCATION` | Optional approximate location for forecasts. Manual cities remain available. |
| `POST_NOTIFICATIONS` | Optional weather reminders and warnings. GitHub can also notify about updates. |
| `RECORD_AUDIO` | Optional on-device dictation only. A microphone is not required for installation or typed entry. WearCast does not store audio. |
| `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE` | AndroidX scheduling for constrained background refresh and schedule restoration. KWGT Studio can also resend opted-in cached city values after boot without requesting a forecast. |
| `com.wearcast.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Signature-level AndroidX permission for internal registered receivers. |
| `REQUEST_INSTALL_PACKAGES` | GitHub only. Launches Android’s installer for a verified official APK after user action. Excluded from Galaxy Store, F-Droid and Play. |

## Data disclosure

Weather and air-quality requests transmit approximate or manually selected coordinates and related request metadata to Open-Meteo. Optional NWS requests send US location or grid details. Geocoding sends search text and can use the platform geocoder. Providers receive ordinary connection information such as IP addresses. Settings, forecasts and inventories stay in local storage by default. Android backup is disabled. Camera capture delegates to the system camera with a scoped URI. Users can choose local or cloud-backed destinations for exports, share through Android or clear app storage.

Optional manufacturer import contacts the selected public site. Optional KWGT broadcasts go to the installed KWGT app. The GitHub updater contacts GitHub for releases. The Samsung, Play and GitHub flavors include optional photo recognition with a user-supplied OpenRouter key and confirmation per image. The FOSS flavor omits this service. Review platform-specific disclosures with these distinctions before approval. [Privacy policy source](../../PRIVACY.md) · [Samsung form answers](samsung/FORM_ANSWERS.md) · [F-Droid form answers](fdroid/FORM_ANSWERS.md).

[Open-Meteo terms](https://open-meteo.com/en/terms) · [NWS documentation](https://www.weather.gov/documentation/services-web-api) · [Play Data safety guidance](https://support.google.com/googleplay/android-developer/answer/10787469)
