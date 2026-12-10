# Official WearCast v1.4.0 installation compatibility audit

**Verified December 10, 2026.** The audited file was freshly downloaded from the [public v1.4.0 release](https://github.com/roshanravan/WearCast/releases/tag/v1.4.0). The reported filename and rounded size agree with the public asset. They cannot identify the exact bytes on the affected phone.

## Published files and signing continuity

Each release APK was freshly downloaded with its published `SHA256SUMS.txt`. All five matched. Android Build Tools 35.0.0 `apksigner verify --verbose --print-certs` verified one v2 signer in each. All five have the same signing certificate SHA-256:

```text
478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb
```

| Official release | Version code | APK bytes | Verified APK SHA-256 |
| --- | ---: | ---: | --- |
| v1.4.0 | 9 | 19,596,570 | `96cde403cb7496aa07c9707a253442e01d863579b12e6d35d9b33ed6bb03a4fd` |
| v1.3.1 | 8 | 19,432,726 | `bbe21c7814cc98fbe8e8927833e683c368ed202c0c43f68439cc6d70d353c9ab` |
| v1.3.0 | 7 | 19,337,781 | `a156b53b19c07d32881efa8493e8e06890c9f4c5ce7ecf381facf2267943e952` |
| v1.0.1 | 6 | 19,162,020 | `a63388f498ded8502a45d2e08829707cd9a932aa849eef9eafd4d9eae854b6b9` |
| v1.0.0 | 5 | 19,129,252 | `43e4aae2a886afdffe96c5329a4d206c7a4484308a4802763b1b3beb12da3411` |

[Release archive and checksum links](RELEASE_HISTORY.md) · [APK signature scheme v2](https://source.android.com/docs/security/features/apksigning/v2).

## Comparative forensics after the v1.0.1 success report

The affected Fold reportedly installs v1.0.1, rejects v1.4.0, has Auto Blocker disabled, and was restarted after the prior app was removed. The tablet result is pending. This makes a general inability to sideload an unlikely explanation. The device's copy of each APK and exact installation result have yet to be verified.

All five APKs use the same package ID, SDK bounds and certificate, with APK Signature Scheme v2 verified in each. None showed a verified v1, v3, v3.1 or v4 signature in the public APK set. All five use minSdk 29, targetSdk 35 and compileSdk 35, and declare the same screen support and implicit features. No split, new hardware requirement, SDK increase, changed provider authority or shared user ID was found in the compared manifests.

| Release | Code | ZIP entries (stored / deflated) | `res/` entries | `resources.arsc` bytes | `classes2.dex` bytes |
| --- | ---: | ---: | ---: | ---: | ---: |
| v1.0.0 | 5 | 114 / 40 | 77 | 416,224 | 4,995,868 |
| v1.0.1 | 6 | 114 / 40 | 77 | 416,224 | 5,022,700 |
| v1.3.0 | 7 | 114 / 50 | 86 | 418,560 | 5,185,624 |
| v1.3.1 | 8 | 114 / 132 | 168 | 424,700 | 5,244,200 |
| v1.4.0 | 9 | 114 / 132 | 168 | 424,700 | 5,408,356 |

- **Native code and alignment.** In every APK, the four ABI copies of `libandroidx.graphics.path.so` match the corresponding v1.0.1 libraries byte for byte. All are stored, start on a 16 KiB ZIP boundary and have 16 KiB load-segment alignment with matching file/virtual-address residues modulo 16 KiB. This satisfies the 4 KiB alignment boundary too. All five passed `zipalign -c -P 16 4` and ZIP CRC checks. No duplicate ZIP entries were found.
- **Runtime dependencies.** All 54 embedded dependency-version files are identical between releases, including Graphics Path 1.0.1, Activity Compose 1.10.1, Compose Foundation 1.7.8, Material 3 1.3.2 and WorkManager 2.10.0. The source build declarations confirm the same production dependencies. The added test runner, JUnit and test JSONObject dependency are test-scoped. The release workflow's only change after v1.0.1 was how GitHub release notes and titles were supplied.
- **v1.3.0 manifest and resources.** This is the only substantive manifest change after v1.0.1. It adds RTL support, explicit backup configuration, an exported widget configuration activity with an intent filter, and a package-replacement action on the existing non-exported widget receiver. The existing startup provider and permissions are unchanged. The build adds nine `res/` entries and the clothing catalog asset. All five keep `resources.arsc` uncompressed and four-byte-aligned, as Android 11 and later require for this target.
- **v1.3.1 visuals.** Adds 82 resource entries, with nine existing resource entries also changed. The normalized manifest changes only the version name and code. It adds no native library or ABI.
- **v1.4.0 weather release.** Relative to v1.3.1, the ZIP entry names, all `res/` files, resource table, catalog asset, and libraries are byte-for-byte unchanged. The only changed entries are the binary manifest's version fields, `classes2.dex`, the two baseline-profile files and build version-control metadata. Both DEX files in each of the five releases verify against their embedded DEX SHA-1 and Adler-32 values.

The newer APK is **434,550 bytes larger** than v1.0.1. Changes to code, resources and the package metadata can be presented to Android's parser and verifier, but these comparisons found no corresponding syntax, SDK, ABI, signing, alignment or resource-packaging failure. The widget configuration activity declares `android:exported` explicitly. The manifest and resource additions successfully passed installation on both test images. Weather requests run after installation.

[Android 11 resource-table packaging requirement](https://developer.android.com/about/versions/11/behavior-changes-11#app-packaging) · [Android's 16 KB binary checks](https://developer.android.com/guide/practices/page-sizes).

## Manifest, ABI and packaging

| Check | Verified v1.4.0 result |
| --- | --- |
| Package and SDK | `com.wearcast.app`, version name `1.4.0`, code `9`, minSdk `29` (Android 10), target and compile SDK `35` (Android 15), no manifest maximum SDK. |
| Package format | Single installable APK with a launchable `com.wearcast.app.MainActivity`. ZIP CRC checks passed for all entries. No required external splits were observed. |
| Native code | One library, `libandroidx.graphics.path.so`, packaged for `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64`. Galaxy Z Fold should be checked against the actual `ro.product.cpu.abilist`; the package contains the ARM64 build. |
| ZIP alignment | `zipalign -c -P 16 4 WearCast-v1.4.0.apk` returned success. Each native library is stored without ZIP compression, starts at an offset divisible by 16,384 and is packaged with `extractNativeLibs=false`. |
| ELF alignment | Every ELF `PT_LOAD` segment in all four libraries has `p_align=0x4000` (16 KiB). This verifies the binary checks for 16 KB devices. A runtime test on a 16 KB system image is separate evidence. |
| Hardware | No explicit mandatory `uses-feature` element in the APK manifest. `aapt` reports implied faketouch and location based on defaults and the coarse-location permission. These matter for distribution filtering and do not establish a Fold-specific install rejection. No camera, hinge or secondary-display requirement. |
| Screens and resizing | `aapt` reports small, normal, large and xlarge screen support across densities. No fixed orientation or explicit resizability opt-out was found. This is ordinary large-screen compatibility. Samsung-specific continuity, hinge-aware placement and third-party launcher behavior require separate device testing. |

[Android 16 KB page size guidance](https://developer.android.com/guide/practices/page-sizes) · [Android feature declarations and filtering](https://developer.android.com/guide/topics/manifest/uses-feature-element) · [Android foldables guidance](https://developer.android.com/develop/adaptive-apps/guides/foldables/learn-about-foldables).

Reproduce basic checks with the Android SDK tools:

```sh
apksigner verify --verbose --print-certs WearCast-v1.4.0.apk
aapt dump badging WearCast-v1.4.0.apk
aapt dump xmltree WearCast-v1.4.0.apk AndroidManifest.xml
zipalign -c -P 16 4 WearCast-v1.4.0.apk
```

## Install and upgrade tests

The positive tests used the downloaded public assets. The debug APK was used only for negative controls. We repeated a fresh install and launch of each of the five APKs on both Android 10 and Android 15. We then explicitly repeated a direct v1.0.1 → v1.4.0 upgrade on both, using `adb install -r` with no intermediate version. Both preserved the first-install timestamp and launched v1.4.0. The first audit also tested direct upgrades from the other older releases on the Fold AVD.

| Environment | Verified result |
| --- | --- |
| Android 10/API 29, x86_64, 4 KB pages | All five fresh installs passed. Direct upgrades from v1.0.1 and v1.3.1 to v1.4.0 passed. |
| Android 15/API 35 Pixel Fold AVD, x86_64, 4 KB pages | Fresh v1.4.0 install and launch passed. Direct upgrades from v1.0.0, v1.0.1, v1.3.0 and v1.3.1 passed. App launches succeeded with the emulator closed at 1080×2092 and open at 2208×1840. |
| Android 15/API 35 Google APIs x86-64 AVD, measured 16 KB pages | On the official 16 KB image, `adb shell getconf PAGE_SIZE` returned `16384`. All five fresh installs and launches passed with normal ABI selection. Direct v1.0.1 → v1.4.0 upgrade and launch passed with the original install timestamp preserved. |
| Same 16 KB AVD, forced ARM64 through Android's native bridge | Repeated all five fresh installs and the direct v1.0.1 → v1.4.0 upgrade with `adb install --abi arm64-v8a`. All installed and launched. Package Manager reported `primaryCpuAbi=arm64-v8a` in each case. The emulator uses `libndk_translation.so`; this covers ABI selection and translated launch while physical ARM64 hardware remains outside the test. |
| Official downgrade, Android 15 | Installing v1.3.1 over v1.4.0 returned `INSTALL_FAILED_VERSION_DOWNGRADE`: version code 8 is older than 9. |
| Debug collision, Android 15 | Installing official v1.4.0 over a same-package, same-code debug APK returned `INSTALL_FAILED_UPDATE_INCOMPATIBLE` and reported a signature mismatch. |
| Secondary-user debug collision, Android 15 | With the debug APK installed only in a secondary user and absent from the owner, installing official v1.4.0 for the owner still returned `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. This verifies the scenario on AOSP. It does not establish how the affected Secure Folder is configured. |

The foldable AVD is a Pixel profile running AOSP. The separate 16 KB system image verifies runtime behavior on that emulator. Physical ARM64 and Samsung One UI remain untested. ABI and 16 KB packaging evidence above comes from the actual binary.

## Samsung and Android policy

Samsung Auto Blocker can block APK installs outside authorized stores on supported One UI versions. Maximum restrictions and the chosen installer's Android permission are additional checks. Work profiles and Secure Folder have separate app visibility and data. Investigate copies across profiles before any uninstall, especially where a test build may use the same package ID. A dev APK can also have code 10 while official v1.4.0 is code 9. Certificate and version mismatches are separate checks. [Samsung Auto Blocker](https://www.samsung.com/us/support/answer/ANS10003636/) · [Samsung Secure Folder](https://www.samsung.com/us/support/answer/ANS10001401/).

The public APK checks reveal no application-side defect that explains the reported rejection. The strongest remaining test is to verify both files on the affected device, then attempt the in-place update from its working official v1.0.1 install in the same profile. If that succeeds, compare the original file-manager attempt and its logs. If it fails, use the package-manager failure text to select the next diagnostic step. A different signing certificate would generally also block the verified official v1.0.1 file under the same package state and user.

A same-device result for v1.3.0 or v1.3.1 could narrow the release boundary. The Fold model and One UI version, tablet result and exact installer failure line remain unknown. No v1.4.1 APK change was justified by this evidence. [Steps to capture the exact code](INSTALL_TROUBLESHOOTING.md).

The owner subsequently reported that Sia installed an APK received through Telegram. The file checksum and installer logs for that attempt were unavailable. The successful installation is a user report and does not establish the cause of the earlier rejection. The public GitHub asset remains the basis for the integrity and upgrade results above.
