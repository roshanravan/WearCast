# Distribution audit

v1.6.7 (19) targets GitHub and Obtainium. Store publication, physical acceptance and store-specific compatibility remain separate. [Build evidence](../V1.6.7_DEVELOPMENT.md).

See the [account status and submission packages](../../DISTRIBUTION_READINESS.md). Policies reviewed December 10, 2026. Verify dashboard-only terms and regional availability at submission.

Active preparation is Samsung Galaxy Store followed by F-Droid, with continued GitHub and Obtainium support. Google Play and IzzyOnDroid are deferred. The older build figures below are comparative baseline evidence. Use the [current development checkpoint](../../DEVELOPMENT_CHECKPOINT.md#v15-distribution-checkpoint--december-10-2026) with the [signed acceptance checklist](ACCEPTANCE.md).

## Eligibility and blockers

| Channel | Assessment | Remaining work |
| --- | --- | --- |
| GitHub Releases | Existing official channel and compatible with Obtainium. The v1.5 GitHub flavor retains the opt-in APK downloader and system installer handoff. | Verify the next authorized release’s certificate and checksum using the existing workflow. |
| Samsung Galaxy Store | Candidate meets the publicly documented API 33 and 64-bit baseline. Samsung prohibits app downloads from within distributed apps. The `samsung` flavor removes the GitHub downloader and installer permission. | Confirm Seller Portal commercial seller status, current model eligibility, physical Fold and tablet behavior, and the production-signed APK. |
| F-Droid | Candidate has no identified proprietary APK dependency. Approval of hosted weather disclosures, FOSS build recipe and developer-signed reproducibility remains with maintainers. Public F-Droid inclusion guidance did not identify a blanket prohibition on externally developed AI-assisted source. Disclose Codex contributions in the request. | Confirm exact Linux build-tool versions and run fdroidserver against an immutable signed FOSS binary. Review optional network service declarations. |
| IzzyOnDroid | Ineligible under the current published policy because WearCast includes application code produced or changed with Codex. Its restrictions also cover integrations with named major LLM platforms. Optional user keys or a separate flavor would not resolve the source provenance issue. | No application request prepared for this channel. |
| Google Play | Future candidate only. As of December 2026, Google requires API 36 for new phone app submissions and updates. The current flavor targets API 35. App Bundles, Play App Signing, Data safety, account verification and the applicable testing gates also remain open. | Migrate and test API 36, validate 16 KiB compatibility, decide signing continuity before enrollment and complete the account-specific dashboard requirements. |

[GitHub releases](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases) · [Samsung distribution guide](https://developer.samsung.com/galaxy-store/distribution-guide.html) · [Samsung FAQ](https://developer.samsung.com/galaxy-store/faq.html) · [F-Droid inclusion policy](https://f-droid.org/docs/Inclusion_Policy/) · [IzzyOnDroid inclusion policy](https://izzyondroid.org/docs/general/AppInclusionPolicy/) · [Play API targets](https://support.google.com/googleplay/android-developer/answer/11926878) · [Play installer permission](https://support.google.com/googleplay/android-developer/answer/12085295) · [Play signing](https://support.google.com/googleplay/android-developer/answer/9842756)

## Editions and dependency boundaries

### v1.5.1 channel verification

See the [frozen unsigned candidate](../V1.5.1_DEVELOPMENT.md#frozen-clean-source-unsigned-package), [GitHub release assessment](../V1.5.1_GITHUB_RELEASE_READINESS.md) and [device-specific owner checklist](PHYSICAL_DEVICE_ACCEPTANCE.md) for the current acceptance status.

On December 11, 2026, the anonymous GitHub release feed returned stable v1.5.0 and exactly one installable APK, `WearCast-v1.5.0.apk`. The public checksum and API digest matched the archived production APK. Android build tools verified package `com.wearcast.app`, version 1.5.0 (10), and the permanent certificate. Obtainium 1.7.5 on an Android 15 emulator accepted the public GitHub repository without credentials and displayed v1.5.0 as latest, with the exact APK filename. WearCast's live updater probe discovered the same tag and asset. This was a read-only discovery check. No newer signed update was available for installer handoff.

All four v1.5.1 (11) debug editions passed package identity, alignment and signature checks. Only the GitHub edition declared the APK installation permission, updater FileProvider class and provider authority. CI checks all three boundaries. Play preparation remains deferred. Google currently requires target API 36 for new Play mobile submissions and updates, while the WearCast Play flavor targets API 35. IzzyOnDroid remains deferred under its current AI and source-provenance criteria. These findings close the channel review gate without changing the separate signed FOSS, Samsung and updater handoff gates. [Official stable release](https://github.com/roshanravan/WearCast/releases/latest) · [Obtainium upstream](https://github.com/ImranR98/Obtainium) · [Play API targets](https://support.google.com/googleplay/android-developer/answer/11926878) · [IzzyOnDroid inclusion policy](https://izzyondroid.org/docs/general/AppInclusionPolicy/)

~~~mermaid
flowchart TD
  Shared["Shared app, settings, data and migrations"] --> Github["github"]
  Shared --> Managed["Store-managed update screen"]
  Github --> Updater["GitHub APK updater, verifier and installer permission"]
  Managed --> Foss["foss"]
  Managed --> Samsung["samsung"]
  Managed --> Play["play"]
~~~

| Component | GitHub | F-Droid | Galaxy Store | Google Play |
| --- | --- | --- | --- | --- |
| Package and candidate version | `com.wearcast.app`, 1.5.0 / 10 | Same | Same | Same |
| Minimum Android and target | API 29 / 35 | Same | Same | Same in local build |
| Weather, activities, motorcycle planning, wardrobe foundation, native widgets | Shared | Shared | Shared | Shared |
| Family profiles, travel packing, advanced wardrobe features | Development status applies equally in all editions | Same | Same | Same |
| Update installer permission and GitHub background jobs | Included | Excluded | Excluded | Excluded |
| Future cloud AI or proprietary OCR | Unimplemented | Exclude pending compliance review | Unimplemented | Unimplemented |

The managed flavors cancel inherited GitHub update jobs after app launch and provide store-specific update guidance. Same-package switching requires a compatible signer and a new version the installed package will accept. Preserve a shared monotonic version-code sequence. Keep the source [feature matrix](../V1.5_FEATURE_IMPLEMENTATION_MATRIX.md) as the authority on unfinished features.

The [resolved dependency inventory](DEPENDENCIES.md) separates runtime, unit tests, instrumentation and build plugins. AndroidX, Kotlin and ZXing form the key on-device FOSS dependencies. The Android platform location/geocoder facility varies by device. Its presence does not imply a bundled Google Play Services SDK. The TensorFlow metadata component is tooling-only and requires exact upstream license confirmation. No OCR model, proprietary SDK or LLM dependency appeared in the release graph. There is no production Kustom sender in this checkpoint. Keep native widgets independent and treat Kustom as an optional external app whose future integration needs a separate protocol and compliance review.

ZXing handles offline barcode decoding under Apache-2.0. A future OCR evaluation could compare Tesseract with separately audited traineddata against the proprietary terms and model delivery of ML Kit. For Gemini, OpenRouter or Groq, re-review the provider’s terms, selected model, jurisdiction, telemetry, retention, costs and redistribution. User-provided keys avoid a bundled credential, while requests still go to an external service. Keep such clients out of FOSS by default and require affirmative disclosure and opt-in in any future edition. [ZXing](https://github.com/zxing/zxing) · [Tesseract](https://github.com/tesseract-ocr/tesseract) · [ML Kit terms](https://developers.google.com/ml-kit/terms) · [Gemini API terms](https://ai.google.dev/gemini-api/terms) · [OpenRouter terms](https://openrouter.ai/terms) · [Groq terms](https://groq.com/terms-of-use/)

Open-Meteo data requires CC BY 4.0 attribution and its free hosted API has service and noncommercial conditions. An app’s free price alone does not settle endpoint-use eligibility. Keep attribution and reassess service terms if reach, monetization or traffic changes. Optional National Weather Service requests are limited to supported US locations. Weather and geocoding operations can transmit coordinates or query text. Local data and forecast cache do not constitute an analytics backend. The draft F-Droid recipe flags optional hosted services for maintainer review. [Open-Meteo terms](https://open-meteo.com/en/terms) · [NWS API](https://www.weather.gov/documentation/services-web-api) · [F-Droid Anti-Features](https://f-droid.org/docs/Anti-Features/)

## Build size and verification

| APK | Bytes | Status |
| --- | ---: | --- |
| Public GitHub v1.4.0 | 19,596,570 | Production signature independently verified |
| v1.5 GitHub | 20,447,750 | Unsigned development build |
| v1.5 FOSS | 20,365,362 | Unsigned development build |
| v1.5 Play | 20,365,362 | Unsigned development build |
| v1.5 Galaxy Store | 20,365,362 | Unsigned development build |
| v1.5 Play AAB | 7,049,838 | Unsigned upload-format test bundle. Size is distinct from delivered or installed APK size. |

The GitHub updater accounts for 82,388 bytes relative to the FOSS APK. Compressed DEX in the FOSS build accounts for 19,739,008 bytes. Compiled `res/` uses 69,723 bytes, the separate resource table uses 425,312 bytes, the whole bundled asset catalog uses 14,058 bytes, and the four stored copies of `libandroidx.graphics.path.so` total 37,392 bytes. The motorcycling addition includes source catalog records, Kotlin behavior and vector icons. The aggregate asset and compiled-resource increases from v1.4.0 were 2,912 and 2,635 bytes respectively. Those deltas include other changes. No precise motorcycle-specific DEX attribution or barcode code isolation was measured. OCR, AI SDKs and bundled models account for zero shipped bytes in this checkpoint. Their eventual cost depends on the selected library, model and delivery scheme.

Preserve vector art and the compressed catalog. R8 has the largest likely opportunity because DEX dominates, but its benefit requires a controlled, tested comparison with keep rules for workers, widgets and reflection. Universal packaging is useful for direct APKs. An ABI split could save only the unused part of the 37,392 native bytes plus padding for this app. Keep native libraries page-aligned and resource table requirements intact. GitHub permits assets below 2 GiB and IzzyOnDroid ordinarily limits APKs to about 30 MB. Samsung documents large uploads and Google Play applies compressed delivery limits by module and delivery method. [GitHub limits](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases) · [IzzyOnDroid limits](https://izzyondroid.org/docs/general/AppInclusionPolicy/) · [Samsung upload FAQ](https://developer.samsung.com/galaxy-store/faq.html) · [Play size limits](https://support.google.com/googleplay/android-developer/answer/9859372) · [Android page size guidance](https://developer.android.com/guide/practices/page-sizes)

All four editions passed release compilation, lint, debug unit tests and APK alignment checks. Binary manifests showed the same package, version, SDKs and ABIs. Installer permission and GitHub updater classes were present only in GitHub. All four native binaries inspected had 16 KiB ELF load-segment alignment. These checks complement the [official v1.4 installation audit](../INSTALL_COMPATIBILITY_V1.4.0.md).

## Signing and reproducibility

The public v1.4.0 APK verifies with certificate SHA-256 `478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb`. Its SHA-256 is `96cde403cb7496aa07c9707a253442e01d863579b12e6d35d9b33ed6bb03a4fd`. Use the established production key for the Samsung APK and the proposed reproducible FOSS APK. F-Droid default repository signing would block seamless upgrades from official GitHub APKs. Samsung’s AAB route requires Galaxy Store key management, so use a developer-signed APK. Play App Signing offers a route to provide an existing signing key before rollout. The owner must resolve Play key custody before authorizing that path.

Two independent clean Git checkouts of `7409f2ee0f86e91b48eeac0b97fdc189cb64d1c0` built byte-identical unsigned FOSS APKs at SHA-256 `4098e9966069afb22bb23442f28b322c1727debfbfd3aae358981c23da4f7af8`. Windows, Temurin 17.0.21.1, Gradle 8.13, AGP 8.7.3, Kotlin 2.0.21 and Android SDK 35 were used with a shared dependency cache, clean workspaces and build cache disabled. An earlier two-copy experiment without Git metadata also matched. Its only entry difference against the corresponding Git-worktree build was `META-INF/version-control-info.textproto`. Keep the commit and repository URL consistent. The checksum-pinned [Gradle wrapper](../../gradle/wrapper/gradle-wrapper.properties) lets local FOSS builds use the measured Gradle version. The existing GitHub Actions toolchain uses 8.9. The two-build result still needs independent Linux replication and fdroidserver signed replay from the actual tag. The draft YAML passed PyYAML parsing. Native fdroidserver and WSL were unavailable on this host.

The signed stable APK installed and launched on Android 15 Pixel Tablet and Fold profiles. The Samsung debug APK freshly installed and launched on the Pixel Tablet. The debug-signed GitHub → Samsung → FOSS sequence used in-place installs without losing the installation timestamp. The system reported installer permission for the GitHub package only. This sequence exercised edition replacement under a shared debug certificate. Production-signed cross-channel upgrades, Samsung firmware and wardrobe data/migration behavior still require candidate acceptance.

[F-Droid reproducibility](https://f-droid.org/docs/Reproducible_Builds/) · [Samsung binary registration](https://developer.samsung.com/galaxy-store/launch.html) · [Play App Signing](https://support.google.com/googleplay/android-developer/answer/9842756)

## v1.6.1 development

GitHub and Obtainium remain the active channels. [Open gates](../development/experience-personalization/ACCEPTANCE.md) include signed upgrades, runtime and physical acceptance. Store submissions and production signing are outside this authorization. Public metadata remains on the released version.

## v1.6.8

GitHub only. All fourteen official upgrades and fresh signed installation passed on a 16 KiB Android 16 emulator using the permanent certificate and preserved synthetic data. [Acceptance](../V1.6.8_DEVELOPMENT.md). Alternate store submissions remain deferred.
