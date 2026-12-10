# v1.5 distribution acceptance

This checklist applies to the Samsung and F-Droid APKs. Record the source commit, version, build-tool versions, device model, Android/One UI versions, install command or channel, checksum, signature and result per test. Keep evidence on the development branch with synthetic test data.

Use the [physical-device checklist](PHYSICAL_DEVICE_ACCEPTANCE.md) for the S25 Ultra, Z Fold and tablet, and the [official upgrade matrix](OFFICIAL_UPGRADE_MATRIX.md) for the five public baselines across all three signed editions.

## Candidate identity

1. Finish and verify the [approved v1.5 work](../V1.5_FEATURE_IMPLEMENTATION_MATRIX.md). Update each listing, capture new screenshots for the tested build and record which assets are stable archive material.
2. Build the release flavors from the same clean revision. Confirm `com.wearcast.app`, the approved version code and name, hardware support and 16 KiB APK/ELF alignment. Compare the full merged permissions and confirm the store builds omit the APK updater, its FileProvider and `REQUEST_INSTALL_PACKAGES`.
3. Sign in the existing owner-controlled environment using the [signing instructions](SIGNING.md). Verify each APK against the production fingerprint and record its SHA-256. Save the signed outputs to the locations in each platform package. Treat all unsigned or debug-signed builds as development evidence.

## Samsung installation and preservation

| Run | Verify |
| --- | --- |
| Fresh Samsung candidate on a Galaxy Z Fold and Galaxy Tab | Installation using the intended authorized test mechanism, first launch, compact cover display, unfolding, rotation, large-screen text and control fit, activity planner, weather and native widgets. Record the exact device and Android/One UI versions. |
| Official v1.0.1 and v1.4.0 → signed Samsung candidate | Run separate direct `adb install -r <candidate.apk>` tests with each official baseline on isolated test profiles. Verify unchanged first-install timestamp and the saved city, units, weather source, forecast cache, activity settings and widgets present in each baseline. Keep the exact Package Manager output if it fails. |
| Lower version production candidate → next higher version store candidate | Seed local profiles, garments, fields, quantities, photos and outfits before upgrading. Verify the same records, image contents, profile isolation and widget configuration afterward. Verify newly scheduled weather work and removal of inherited GitHub update jobs on the managed edition. |

Use a device or emulator dedicated to acceptance. Avoid replacing or clearing a real user’s data. Version 1.4.0 has no wardrobe to migrate, so use two different versions of a production-signed v1.5 build to exercise wardrobe migration. [Existing installer diagnostics](../INSTALL_COMPATIBILITY_V1.4.0.md)

## F-Droid signing and reproducibility

1. Build `./gradlew --no-build-cache :app:assembleFossRelease` twice from independently prepared clean Linux environments with the same commit, public origin and documented toolchain. Compare SHA-256 and inspect APK differences if needed. The prior Windows reproduction is a baseline.
2. Sign one of the matching inputs using the permanent WearCast certificate. In a private verification workspace, use `apksigcopier copy <signed.apk> <rebuilt-unsigned.apk> <replayed.apk>` and compare the signed and replayed APKs with the approved verifier, including strict SHA-256 comparison and Android signature verification. Resolve any mismatch or explain it with upstream verification evidence before proposing submission.
3. Check the metadata via fdroidserver and repeat signature replay against its builder output. A private workspace can use a local verification recipe pinned to the candidate commit. The public `Binaries` URL and tag can be exercised after explicit owner approval. [Reproducible builds](https://f-droid.org/docs/Reproducible_Builds/) · [apksigcopier usage](https://github.com/obfusk/apksigcopier)
4. Install the signed FOSS APK fresh and as an in-place upgrade from the last production-signed GitHub release. Verify settings, retained data and managed updates as above. Also test the approved Samsung/FOSS cross-channel path after both editions have eligible versions. Capture production signature and install evidence.
