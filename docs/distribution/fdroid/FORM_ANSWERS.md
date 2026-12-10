# F-Droid form answers

Use these entries in the Request for Packaging and fdroiddata merge request after owner approval. Keep the disabled build recipe pending until the source revision and signed upstream artifact are verifiable.

| Packaging field | Copy-ready value |
| --- | --- |
| App name | WearCast |
| Summary | Weather-based clothing and gear advice for daily life and outdoor activities. |
| Package | com.wearcast.app |
| Developer and public username | Farshid Roshanravan (roshanravan) |
| Author email / support | roshanravan@omg.lol |
| App license | Apache-2.0 |
| Proposed category | Science & Education |
| Website and source | https://github.com/roshanravan/WearCast |
| Issue tracker | https://github.com/roshanravan/WearCast/issues |
| Privacy policy | https://github.com/roshanravan/WearCast/blob/main/PRIVACY.md |
| Build | Gradle `foss` flavor in `app`, checksum-pinned Gradle 8.13, JDK 17, Android SDK 35 |
| Signing | Developer-signed reproducible APK. Public certificate SHA-256 `478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb`. |
| Anti-Features | Proposed `NonFreeNet` for optional hosted Open-Meteo and NOAA/NWS services, subject to maintainer review. Local wardrobe and advice do not require a hosted AI service. |
| Ads / purchases / account / age questionnaire | No ads, purchases or sign-in in the assessed checkpoint. The packaging workflow does not use a separate commercial store rating form. |
| AI development disclosure | OpenAI Codex contributed production source and documentation under developer direction. Review the public source history. Revalidate any future runtime provider for the exact FOSS build. |

## Files

| Material | Exact location |
| --- | --- |
| Recipe and request | [fdroiddata YAML](com.wearcast.app.yml) · [Request for Packaging and merge request text](SUBMISSION.md) |
| Listing | [Title](../../../fastlane/metadata/android/en-US/title.txt) · [Summary](../../../fastlane/metadata/android/en-US/short_description.txt) · [v1.5 full description draft](../LISTING.md#v15-listing-draft) |
| Art and stable screenshots | [Icon](../../../fastlane/metadata/android/en-US/images/icon.png) · [Promotional graphic](../../../fastlane/metadata/android/en-US/images/featureGraphic.png) · [Phone](../../../fastlane/metadata/android/en-US/images/phoneScreenshots) · [Tablet](../../../fastlane/metadata/android/en-US/images/tenInchScreenshots) |
| Development APK | `app/build/outputs/apk/foss/release/app-foss-release-unsigned.apk` |
| Signed upstream APK | Owner-only output `dist/fdroid/WearCast-FOSS-v1.5.0.apk`. Pending signed replay. Public artifact naming is defined in the YAML and the release requires separate authorization. |
| Version notes | [Version code 10 draft](10.txt). After approval, copy it to `fastlane/metadata/android/en-US/changelogs/10.txt` in the tagged tree. [Historical changelogs](../../../fastlane/metadata/android/en-US/changelogs). |
| Privacy, dependencies and acceptance | [Privacy policy source](../../../PRIVACY.md) · [Permissions and data use](../LISTING.md#permissions) · [Dependency inventory](../DEPENDENCIES.md) · [Signed verification](../ACCEPTANCE.md) |

[Metadata field reference](https://f-droid.org/docs/Build_Metadata_Reference/) · [Quick start](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/)
