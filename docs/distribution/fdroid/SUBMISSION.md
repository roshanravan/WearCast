# F-Droid submission drafts

## Request for Packaging

The draft listing media uses the installed FOSS edition. Review [Today](../../screenshots/v1.5/development/raw-screenshots/foss-freeze-tablet-today.png), [Wardrobe](../../screenshots/v1.5/development/raw-screenshots/foss-freeze-tablet-wardrobe.png) and the [1024 × 500 feature graphic](../../media/v1.5/draft/foss-feature.png). Stage accepted phone and tablet originals in the [Fastlane metadata](../../../fastlane/metadata/android/en-US) before submission.

Use the [listing packet](../LISTING.md) for the title, descriptions, icon, graphic, phone and tablet captures, support, license, privacy, permissions and rating guidance. The proposed category in fdroiddata is **Science & Education**. F-Droid’s packaging workflow does not request a separate commercial store content rating.

**Title** · WearCast — weather and activity clothing recommendations

WearCast is a free Android app by Farshid Roshanravan (`roshanravan`) for deciding what to wear and what equipment to take based on forecast conditions and planned activities. It supports local settings, activity planning and native Android widgets. WearCast is licensed Apache-2.0. The public repository includes source, build instructions and release history. The Android application ID is `com.wearcast.app`. The public author and support email is [roshanravan@omg.lol](mailto:roshanravan@omg.lol). [Form answers and files](FORM_ANSWERS.md)

The proposed F-Droid flavor uses the shared WearCast source and excludes the GitHub APK downloader, installer permission and updater worker. It uses AndroidX and ZXing. Live weather uses the hosted Open-Meteo API and optional NOAA/NWS forecasts in the United States. Please review the proposed `NonFreeNet` disclosure. No external AI client or proprietary OCR SDK ships in this build. Codex contributed application source and documentation under the creator's direction. The source history is public.

We request a reproducible build review for the developer-signed FOSS APK so existing WearCast installations can retain their data when switching channels. We welcome feedback about the toolchain, network disclosures and packaging.

The FOSS edition’s voluntary external Ko-fi link is recorded in the upstream README and GitHub funding metadata for maintainer review. Help & Support creates local drafts and only hands information to another app when the user asks. [Help & Support](../../V1.5_HELP_SUPPORT.md) · [F-Droid donation link policy](https://f-droid.org/docs/Inclusion_Policy/#security--legal-compliance).

The FOSS debug edition displayed **Updates for this edition are managed through F-Droid** on the tablet emulator. [Managed update screen](../../screenshots/v1.5/development/raw-screenshots/foss-tablet-managed-updates.png).

[Source code](https://github.com/roshanravan/WearCast) · [Issues](https://github.com/roshanravan/WearCast/issues) · [Official packaging guide](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/) · [RFP tracker](https://gitlab.com/fdroid/rfp/-/issues)

## fdroiddata merge request

**Title** · Add WearCast (`com.wearcast.app`)

This adds the Apache-2.0 WearCast application using the store-managed `foss` flavor. The recipe uses the production public certificate fingerprint and a versioned FOSS APK asset. Please review the source, declared weather services and reproducible signature verification evidence attached to the merge request.

1. After owner authorization, obtain a reviewed tag and separately signed, verified FOSS APK. Confirm the literal `Binaries` URL returns that artifact. Copy the YAML to `metadata/com.wearcast.app.yml` in an fdroiddata checkout. Update version and commit if they changed. Keep Fastlane text and screenshots tied to the actual tagged functionality.
2. Build the unsigned upstream artifact with `./gradlew --no-build-cache :app:assembleFossRelease` from a clean checkout of the approved tag. The checksum-pinned wrapper selects Gradle 8.13. Use an F-Droid build environment and remove the draft `disable` entry only when the tagged source and binary match. Run `fdroid readmeta`, `fdroid lint com.wearcast.app`, then `fdroid build --test com.wearcast.app:10` and `fdroid verify com.wearcast.app:10` in the appropriate repository workspace. Capture the upstream SHA-256, public certificate and reproducibility output. Follow the maintainer's verification instructions if the local layout requires different inputs.
3. Test a fresh install and an in-place upgrade from the official GitHub APK, including persisted settings, wardrobe data and widgets. Record the exact SDK, Build Tools, JDK and Gradle versions.
4. Ask maintainers to approve the Anti-Feature declaration, the signing strategy and automatic update configuration. The tag regex discovers stable-looking version tags. After the first reviewed build, enable `AutoUpdateMode: Version` only if an exact matching FOSS binary is produced for each scanned tag. `AutoUpdateMode: None` keeps recipe changes under review until then.

[Draft metadata](com.wearcast.app.yml) · [Metadata reference](https://f-droid.org/docs/Build_Metadata_Reference/) · [Reproducible builds](https://f-droid.org/docs/Reproducible_Builds/) · [fdroiddata](https://gitlab.com/fdroid/fdroiddata)

### Private Linux verification before submission

The locally signed Windows FOSS APK passed byte-for-byte signature replay against its own unsigned Windows input. Two independent [Linux CI builds](https://github.com/roshanravan/WearCast/actions/runs/48663036606) matched each other at SHA-256 `00f18fcd22c51996fffa8ed7d6bd3f6aa57e78234e6394d21a629a85768a7809`. The Windows signature replay onto that Linux input failed Android's v2 `CHUNKED_SHA256` integrity check. ZIP entry comparison found CRLF differences in two assets plus differences in build provenance, baseline profile and `classes2.dex`. Keep the Windows-signed build for private testing. Before proposing F-Droid, independently reproduce the exact recipe output on Linux, sign those exact bytes with the permanent key in the private environment, then replay and compare against the second Linux output. Keep the signing key with the owner.

The branch’s **Verify unsigned FOSS reproducibility** workflow compares bytes from two clean Linux checkouts without keys or uploaded APKs. For the reviewed candidate, run the F-Droid recipe on Linux and compare its unsigned output to the original upstream unsigned APK. After signing with the existing certificate and preserved alignment, replay that signature on the F-Droid rebuild in a private workspace:

```sh
apksigcopier copy "$signed_foss_apk" "$fdroid_unsigned_apk" "$replayed_apk"
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose --print-certs "$replayed_apk"
cmp "$signed_foss_apk" "$replayed_apk"
sha256sum "$signed_foss_apk" "$replayed_apk"
```

Record the exact source revision, tool versions, SHA-256 values and production certificate. The signed comparison and F-Droid recipe acceptance are separate from the unsigned Linux job. [Private signing procedure](../SIGNING.md) · [F-Droid signature verification](https://f-droid.org/docs/Reproducible_Builds/).

**Prepared here** · Shared listing, candidate flavor, build recipe, Request for Packaging and merge request text. **Owner** · Approve the exact signed FOSS binary, provide the approved signing environment, authorize the GitLab request and approve any declarations or distribution terms. See the [signing guide](../SIGNING.md).
