# Samsung Galaxy Store form answers

Copy the approved values after v1.5 acceptance. The stable screenshots in Fastlane are source material. Replace them in the upload set with new captures of the submitted build.

| Seller Portal field | Value or decision |
| --- | --- |
| App name | WearCast |
| Public developer | Farshid Roshanravan |
| Commercial seller | Rayan Gems Inc. as reported by the owner. Confirm the legal seller name after approval. |
| Developer username | roshanravan |
| Support email / privacy contact | roshanravan@omg.lol |
| Support website | https://github.com/roshanravan/WearCast/issues |
| Privacy policy URL | https://github.com/roshanravan/WearCast/blob/main/PRIVACY.md |
| Language | English |
| General category | Weather if available. Otherwise choose the closest available utility category. Confirm the label in Seller Portal. |
| Short description | Weather, outfits and outdoor gear |
| Price | Free |
| Ads / in-app purchases / subscriptions | No / No / No |
| Login and reviewer access | No account or sign-in required. A connection is needed to fetch fresh weather. |
| Open-source license | Apache License 2.0 |
| Binary | `WearCast-Samsung-v1.5.0.apk`, package `com.wearcast.app`, proposed version code 10, minimum Android 10. Confirm these on the signed binary. |
| Device support | Select tested Android device groups for which the portal reports compatibility. Include appropriate Fold and Tab models after acceptance. The APK includes ARM64. |
| Publication mode | Manual publication after owner approval |
| Distribution countries and export declaration | Owner chooses territories and completes any legal declarations based on the final distribution. |
| Content rating | This is a weather and activity preparation utility. No ads, payments, accounts, chat, gambling, violence or sexual content in the assessed checkpoint. Optional approximate location is used to retrieve weather. The final store questionnaire determines the rating. |

**Data Safety answers.** The app uses approximate device location when the user permits it, or a manually selected city. It sends coordinates to Open-Meteo for weather and air quality and to NOAA/NWS when the US source or alerts are selected. Place searches use Open-Meteo or Android Geocoder. These services receive connection metadata for app functionality.

Wardrobe records and photos are local by default. Label and receipt OCR process images on the device. Optional dictation uses an installed on-device Android recognition service and WearCast does not retain audio. A user can direct an export to local or cloud storage through Android. An optional manufacturer import contacts the selected public site without the URL query string or wardrobe records. Optional KWGT broadcasts send only selected values to the installed KWGT app. Favorite garment names require separate confirmation.

The Samsung edition includes optional OpenRouter recognition. The user supplies a key and separately confirms each photo send. OpenRouter receives the selected normalized garment photo, app prompt, API key, and connection metadata. WearCast encrypts the locally stored key using Android Keystore. No account, advertising, analytics or developer-operated collection backend is included. Use the live Data Safety form to classify each optional transfer and confirm the final disclosable categories against the exact APK. [Privacy policy source](../../../PRIVACY.md).

**Reviewer notes.** Start WearCast and choose a city manually or grant approximate location. Open Today to see clothing advice, Activities to review forecast-based planning, and Settings → Privacy and licenses to review location and data use. Native widgets are available from the launcher. Core screens are available without a login. Updates for this edition are managed through Galaxy Store.

## Files

| Material | Exact location |
| --- | --- |
| Stable listing source | [Title](../../../fastlane/metadata/android/en-US/title.txt) · [Short](../../../fastlane/metadata/android/en-US/short_description.txt) · [Full](../../../fastlane/metadata/android/en-US/full_description.txt) |
| Icon and promotional graphic | [512 × 512 icon](../../../fastlane/metadata/android/en-US/images/icon.png) · [1024 × 500 graphic](../../../fastlane/metadata/android/en-US/images/featureGraphic.png). Verify placement-specific dimensions in Seller Portal. |
| Stable screenshots | [Phone](../../../fastlane/metadata/android/en-US/images/phoneScreenshots) · [Tablet](../../../fastlane/metadata/android/en-US/images/tenInchScreenshots) |
| v1.5 media in review | [Samsung debug tablet capture](../../screenshots/v1.5/development/raw-screenshots/samsung-tablet-motorcycling.png) · [Development graphics and media](../../screenshots/v1.5/development/README.md). Use accepted edition-specific captures for submission. |
| Development APK | `app/build/outputs/apk/samsung/release/app-samsung-release-unsigned.apk` |
| Signed upload APK | Owner-only output `dist/samsung/WearCast-Samsung-v1.5.0.apk`. Pending acceptance and signing. |
| Target release notes | [v1.5 draft release notes](../../RELEASE_NOTES_1.5.0.md). Use the final notes once the approved binary is signed. |
| Policy and submission | [Privacy policy source](../../../PRIVACY.md) · [Permission disclosures](../LISTING.md#permissions) · [Seller Portal steps](SUBMISSION.md) · [Verification](../ACCEPTANCE.md) |

[Seller Portal publishing fields](https://developer.samsung.com/galaxy-store/launch.html) · [Galaxy Store policies](https://developer.samsung.com/galaxy-store/distribution-guide.html)
