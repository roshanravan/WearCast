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

The positive tests used the downloaded public assets. The debug APK was used only for negative controls. On the Android 15 foldable AVD, each older version was installed independently, then updated directly to v1.4.0 with `adb install -r`. An unchanged first-install timestamp and a successful app launch verified in-place replacement.

| Environment | Verified result |
| --- | --- |
| Android 10/API 29, x86_64, 4 KB pages | Fresh v1.4.0 install and launch, and direct v1.3.1 → v1.4.0 upgrade and launch passed. |
| Android 15/API 35 Pixel Fold AVD, x86_64, 4 KB pages | Fresh v1.4.0 install and launch passed. Direct upgrades from v1.0.0, v1.0.1, v1.3.0 and v1.3.1 passed. App launches succeeded with the emulator closed at 1080×2092 and open at 2208×1840. |
| Official downgrade, Android 15 | Installing v1.3.1 over v1.4.0 returned `INSTALL_FAILED_VERSION_DOWNGRADE`: version code 8 is older than 9. |
| Debug collision, Android 15 | Installing official v1.4.0 over a same-package, same-code debug APK returned `INSTALL_FAILED_UPDATE_INCOMPATIBLE` and reported a signature mismatch. |
| Secondary-user debug collision, Android 15 | With the debug APK installed only in a secondary user and absent from the owner, installing official v1.4.0 for the owner still returned `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. This verifies the scenario on AOSP. It does not establish how the affected Secure Folder is configured. |

The foldable AVD is a Pixel profile running AOSP, not Samsung One UI. Both test AVDs used 4 KB x86_64 kernels. Physical ARM64, Samsung One UI and 16 KB runtime behavior remain untested. ABI and 16 KB packaging evidence above comes from the actual binary.

## Samsung and Android policy

Samsung Auto Blocker can block APK installs outside authorized stores on supported One UI versions. Maximum restrictions and the chosen installer's Android permission are additional checks. Work profiles and Secure Folder have separate app visibility and data. Investigate copies across profiles before any uninstall, especially where a test build may use the same package ID. A dev APK can also have code 10 while official v1.4.0 is code 9. Certificate and version mismatches are separate checks. [Samsung Auto Blocker](https://www.samsung.com/us/support/answer/ANS10003636/) · [Samsung Secure Folder](https://www.samsung.com/us/support/answer/ANS10001401/).

The public APK checks reveal no application-side cause for the reported rejection. The specific Galaxy Z Fold model, installed code and signing identity, profile, One UI policy, local SHA-256, and package installer failure line still need to be checked. No v1.4.1 APK change was justified by this evidence. [Steps to capture the exact code](INSTALL_TROUBLESHOOTING.md).
