# Galaxy Store submission package

Use **WearCast**, English, free, with **Weather** if available in the dashboard or the closest general utility category. Select no exclusives category. The [listing packet](../LISTING.md) contains description, icon, graphics, screenshots, release notes, license, support, privacy, rating and permission declarations. Samsung’s published icon format is 512 × 512 PNG. Confirm the exact cover and image requirements in Seller Portal. Keep listing text and screenshots free of other store promotions. [Samsung metadata requirements](https://developer.samsung.com/galaxy-store/distribution-guide.html) · [Graphic sizes and fields](https://developer.samsung.com/galaxy-store/galaxy-store-developer-api/content-publish-api/reference.html)

Use the [form answers and asset paths](FORM_ANSWERS.md) for the official developer identity, support contact, Data Safety form and uploads.

The Samsung edition includes a voluntary external Ko-fi link in About and Help & Support. WearCast grants no digital goods or features for contributions and integrates no payment SDK. The app prepares feedback locally. A user can choose to hand optional diagnostics and a selected screenshot to their email client. Review the final portal disclosure and external link placement with the exact APK. [Help & Support](../../V1.5_HELP_SUPPORT.md).

Samsung's published API reference, checked December 10, 2026, specifies 4–8 listing screenshots as JPEG or PNG, with dimensions from 320 to 3840 pixels and an aspect ratio no greater than 2:1. Confirm Seller Portal's current placement rules after signing in. For a tall phone capture, preserve the raw screenshot in the archive and use an approved padded derivative if needed to satisfy the ratio. The short description field is limited to 40 bytes, and the description and update notes fields each allow up to 4,000 bytes. [Samsung content metadata and screenshots](https://developer.samsung.com/galaxy-store/galaxy-store-developer-api/content-publish-api/reference.html#screenshots-parameters).

## Binary and Fold support

The private `WearCast-Samsung-v1.5.0.apk` is production-signed and ready for the [physical-device checklist](../PHYSICAL_DEVICE_ACCEPTANCE.md). SHA-256 `da13dff3ad81eecc783fcb9ca29d4d57fb6acab7b762ef01b6b224fb3dd6fa81`. All five official-baseline upgrades, a fresh install and the 16 KiB emulator cold-start checks passed. Physical Galaxy/One UI acceptance and listing review remain open.

The draft Galaxy Store media uses the Samsung edition on a landscape tablet emulator. Review [Today](../../screenshots/v1.5/development/raw-screenshots/samsung-freeze-tablet-today.png), [Wardrobe](../../screenshots/v1.5/development/raw-screenshots/samsung-freeze-tablet-wardrobe.png) and the [promotional banner](../../media/v1.5/draft/samsung-banner.png). The final listing still needs complete captures from the accepted build and Galaxy Fold/One UI evidence.

The dedicated `samsung` flavor uses the common store implementation and adds no Samsung SDK or different application ID. APK is preferred because it lets WearCast sign the artifact with the existing permanent certificate without transferring the key to the store. Samsung’s AAB process requires store key management. The published FAQ specifies target API 33 or above and a 64-bit binary. The candidate targets 35 with ARM64 and x86-64 alongside the 32-bit ABIs. Confirm newer dashboard requirements before upload. [Samsung FAQ](https://developer.samsung.com/galaxy-store/faq.html) · [APK/AAB registration](https://developer.samsung.com/galaxy-store/launch.html)

Open-Meteo's hosted free service is limited to noncommercial use. WearCast is free and has no ads, but the platform's corporate seller classification and the weather provider's use terms are separate. Confirm that the planned distribution under Rayan Gems Inc. fits the provider's terms before upload. [Open-Meteo terms](https://open-meteo.com/en/terms).

Build with `gradle :app:assembleSamsungRelease :app:lintSamsungRelease :app:testSamsungDebugUnitTest`. The unsigned APK is in `app/build/outputs/apk/samsung/release/`. Use the [owner-side signing and verification steps](../SIGNING.md).

The Samsung debug edition displayed **Updates for this edition are managed through Galaxy Store** on the tablet emulator. [Managed update screen](../../screenshots/v1.5/development/raw-screenshots/samsung-tablet-managed-updates.png).

The public v1.4 installation analysis verified production installs on an AOSP foldable profile and a separate 16 KiB system image. Neither proves compatibility on the reported Z Fold or current Samsung firmware. Before selecting models, test cold launch, installation and upgrade, compact cover screen, unfolded display, posture and rotation, state restoration, split screen, widgets and background refresh on physical Fold and Galaxy Tab hardware. If an installation fails, capture the exact package manager reason with the [existing ADB procedure](../../INSTALL_COMPATIBILITY_V1.4.0.md).

## Owner upload sequence

1. Log in to [Seller Portal](https://seller.samsungapps.com/). Confirm commercial seller status and identity. Use Farshid Roshanravan, username `roshanravan`, and the public support email [roshanravan@omg.lol](mailto:roshanravan@omg.lol). Review and accept applicable agreements personally.
2. Choose **Add New App**, Android. In **App Information**, enter the approved listing and language, upload the icon and representative screenshot set, add privacy and support information, select category and complete age rating. Save the tab.
3. In **Binary**, choose APK. Upload the verified production-signed Samsung APK and confirm package, version, supported Android versions, device models and ARM64 compatibility. Select only device groups covered by the compatibility results. Save.
4. Under **Country/Region & Price**, set Free and choose approved territories. In **Publication**, choose manual release and review the export acknowledgement. In **Data Safety**, enter the verified disclosures for the exact signed binary. Save each tab.
5. In **Review**, add the no-login reviewer steps below, attach compatibility notes if useful, and verify there are no advertisements or purchases. Review the final preview and submit for review only after owner approval. If desired, run Samsung’s closed beta first and record Fold/Tab results. Publish only after a separate owner decision.

Reviewer instructions. Open the app, select a city manually or grant optional approximate location, review Today, then open Activities and select an activity and time. Open Settings to inspect units and provider choices. Android can add a WearCast widget from the launcher. No account is required. Forecast availability depends on network and location.

**Prepared here** · Source flavor, build and inspection instructions, official support identity, shared listing and compliance answers. **Owner** · Seller status, secure signing environment, physical-device acceptance, territories, final portal declarations, agreements, review submission and publication.

[Seller workflow](https://developer.samsung.com/galaxy-store/launch.html) · [Commercial seller status](https://developer.samsung.com/galaxy-store/prepare.html) · [Self-check list](https://developer.samsung.com/galaxy-store/self-check-list-galaxy.html)
