# Official production upgrade matrix

The five cached public release APKs were rechecked with Android SDK Build Tools 35.0.0. Each has package `com.wearcast.app`, min SDK 29, target SDK 35 and a valid v2 signature with certificate SHA-256 `478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb`.

| Official baseline | Code | APK SHA-256 | Direct upgrade to GitHub / Samsung / FOSS 1.5.0 |
| --- | ---: | --- | --- |
| [v1.0.0](https://github.com/roshanravan/WearCast/releases/tag/v1.0.0) | 5 | `43e4aae2a886afdffe96c5329a4d206c7a4484308a4802763b1b3beb12da3411` | Pass / Pass / Pass |
| [v1.0.1](https://github.com/roshanravan/WearCast/releases/tag/v1.0.1) | 6 | `a63388f498ded8502a45d2e08829707cd9a932aa849eef9eafd4d9eae854b6b9` | Pass / Pass / Pass |
| [v1.3.0](https://github.com/roshanravan/WearCast/releases/tag/v1.3.0) | 7 | `a156b53b19c07d32881efa8493e8e06890c9f4c5ce7ecf381facf2267943e952` | Pass / Pass / Pass |
| [v1.3.1](https://github.com/roshanravan/WearCast/releases/tag/v1.3.1) | 8 | `bbe21c7814cc98fbe8e8927833e683c368ed202c0c43f68439cc6d70d353c9ab` | Pass / Pass / Pass |
| [v1.4.0](https://github.com/roshanravan/WearCast/releases/tag/v1.4.0) | 9 | `96cde403cb7496aa07c9707a253442e01d863579b12e6d35d9b33ed6bb03a4fd` | Pass / Pass / Pass |

The hashes above identify the inspected APKs. The 15 signed direct upgrades and three fresh installs passed on a dedicated Android 15 x86-64 foldable emulator with 4 KiB pages. Each upgrade retained its original install timestamp, both saved cities and Celsius. A separate signed same-version edition sequence retained SQLite profiles, garments, outfit joins, a synthetic JPEG, planner defaults and packing preferences. Keep a fresh emulator snapshot for each independent baseline/edition combination. Test a fresh installation of each signed edition too. On a baseline, seed the settings it provides, including saved city, units, weather choice, planner settings and a launcher widget. Confirm each before and after the upgrade. Compare the package's `firstInstallTime`, verify code 10 and cold-launch the app. Historical releases do not contain v1.5 wardrobe records. For those, separately seed a signed v1.5 test installation and verify a same-version signed edition switch, including photos and outfits. Record channel text before and after each switch. Keep the GitHub updater probe separate from the `adb` installation test.

Preliminary evidence is available for the valid v3-only GitHub APK from the first signing attempt. It passed the five direct upgrades with seeded cities and units. These results stay outside the final v2 candidate matrix. [Signing incident and preliminary tests](../V1.5_TEST_REPORT.md#private-signing-verification-incident).

```sh
adb -s DEVICE install BASELINE.apk
adb -s DEVICE shell dumpsys package com.wearcast.app
# Open the baseline and seed synthetic data before running the next command.
adb -s DEVICE install -r CANDIDATE.apk
adb -s DEVICE shell dumpsys package com.wearcast.app
```

If Android refuses installation, preserve the full Package Manager response before retrying. Keep tests on disposable profiles or devices when reproducing older versions. [Installer diagnostics](../INSTALL_COMPATIBILITY_V1.4.0.md) · [Phone checklist](PHYSICAL_DEVICE_ACCEPTANCE.md).
