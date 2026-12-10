# WearCast installation troubleshooting

Android can read the WearCast icon and still reject installation. The icon and the rounded download size are useful identifiers. The file checksum, Android's exact failure code, and the target profile are more useful for diagnosis.

## Start with the official APK

1. Note the Galaxy Z Fold model number, Android version and One UI version under **Settings → About phone → Software information**. Note whether you opened the APK in the main profile, a work profile or Secure Folder.
2. Download [WearCast-v1.4.0.apk](https://github.com/roshanravan/WearCast/releases/download/v1.4.0/WearCast-v1.4.0.apk) from the official release. It is exactly **19,596,570 bytes** and may appear as **19.60 MB**. Compare SHA-256 with [SHA256SUMS.txt](https://github.com/roshanravan/WearCast/releases/download/v1.4.0/SHA256SUMS.txt). If the hash differs, discard that copy and download it again.
3. Check whether WearCast is already listed in **Settings → Apps**, Secure Folder or a work/secondary profile. Note how it was installed and its version if shown. Keep existing installations and their data in place while diagnosing.
4. On Samsung, check **Settings → Security and privacy → Auto Blocker** and whether **Maximum restrictions** or workplace management applies. Also check **Install unknown apps** for the exact browser or file manager that opened the APK. These are separate controls. If the phone or administrator explicitly blocks sideloading or USB debugging, stop there and report the policy message. [Samsung Auto Blocker](https://www.samsung.com/us/support/answer/ANS10003636/) · [Samsung Secure Folder](https://www.samsung.com/us/support/answer/ANS10001401/).

On Windows, compute the checksum with:

```powershell
Get-FileHash -Algorithm SHA256 -LiteralPath .\WearCast-v1.4.0.apk
```

Expected SHA-256:

```text
96cde403cb7496aa07c9707a253442e01d863579b12e6d35d9b33ed6bb03a4fd
```

If **v1.0.1 works and v1.4.0 fails on the same device**, keep the working copy in place. Compare the actual downloaded file on each device before changing installation settings. If the file is in the standard Download folder and ADB is available:

```sh
adb shell toybox sha256sum /sdcard/Download/WearCast-v1.4.0.apk
```

Try a single direct in-place upgrade from the working official v1.0.1 through the same profile and capture the result below. If you are already testing on a separate clean device, the official v1.3.0 and v1.3.1 APKs can help locate the first failing release. Use the same installer and profile, stop at the first failure, and avoid repeated uninstalling. If v1.3.1 works but v1.4.0 fails, their embedded resources and native libraries are byte-identical, so the exact error is especially useful. [Official older builds and checksums](RELEASE_HISTORY.md) · [Comparative APK audit](INSTALL_COMPATIBILITY_V1.4.0.md).

## Get the exact Android failure code

Use [Android SDK Platform Tools](https://developer.android.com/tools/releases/platform-tools) on a trusted computer. This procedure assumes you control the phone and that your device policy permits debugging and installation. Authorize only your own computer. If multiple devices appear in `adb devices`, add `-s SERIAL` immediately after `adb` in each command. Keep the device serial and any profile names private.

```sh
adb devices
adb shell getprop ro.product.model
adb shell getprop ro.build.version.release
adb shell getprop ro.build.version.sdk
adb shell getprop ro.product.cpu.abilist
adb shell getconf PAGE_SIZE
adb shell am get-current-user
adb shell pm list users
adb shell dumpsys package com.wearcast.app
```

If policy allows you to proceed, substitute the intended numeric profile ID in the following command. Use the ID reported by the device for the owner profile or the selected user. An ADB install can succeed and install or update the app.

```sh
adb install --user USER_ID -r "WearCast-v1.4.0.apk"
```

`-r` is a normal in-place replacement and preserves existing app data when the update is accepted. The command leaves signature, downgrade and policy checks in place. Android may require authorization on the phone. The USB install path can differ from the file manager path. A successful ADB install alongside a failed file-manager install points toward an installer-specific permission or device policy. [ADB documentation](https://developer.android.com/tools/adb).

Check the `versionCode` and each `User … installed=` entry from `dumpsys package`. To check a visible profile, replace `USER_ID` below with the actual numeric ID reported by the phone:

```sh
adb shell pm list packages --user USER_ID com.wearcast.app
```

Some Samsung or managed profiles may be hidden from the shell or deny queries. Inspect their app list on the phone if you have access. A missing launcher icon in the main profile does not establish that the package is absent from every profile.

If the failure only happens through the file manager, reproduce it once and check recent installer messages. On PowerShell:

```powershell
adb logcat -d -t 1500 |
  Select-String 'INSTALL_FAILED|INSTALL_PARSE_FAILED|PackageInstaller|PackageManager|AutoBlocker|com.wearcast.app'
```

Share the relevant failure line only, along with the model, Android and One UI versions, the verified checksum, and whether an existing copy is official or debug. Avoid sending full logs, serial numbers or profile names.

| Failure or observation | What it indicates and what to check |
| --- | --- |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Check existing WearCast copies and how they were signed. Official builds share a certificate. A debug or repackaged build usually has a different certificate. A new download cannot replace that package in place. Do not uninstall before confirming which copy and data are affected. |
| `INSTALL_FAILED_VERSION_DOWNGRADE` | An installed package has a higher version code than the APK. Stable v1.4.0 is code **9**. A v1.5 development build can be code **10**. Review the installed code before choosing which build to keep. |
| `INSTALL_FAILED_USER_RESTRICTED`, a policy or verification failure, or a Samsung block message | Check installer-specific Android permissions, Samsung Auto Blocker, Maximum restrictions, Play Protect and work-profile policy. A package update cannot override those policies. |
| `INSTALL_FAILED_OLDER_SDK` | The device OS is below WearCast's minimum, Android 10/API 29. The target SDK is API 35 and does not require Android 15 to install. |
| `INSTALL_FAILED_NO_MATCHING_ABIS` | Compare `ro.product.cpu.abilist` with the four ABIs in the official APK. Verify that the file hash still matches the official release. |
| `INSTALL_FAILED_INVALID_APK`, `INSTALL_PARSE_FAILED_…`, or native-library extraction error | Compare the checksum, preserve the full failure line and collect the ABI and page-size value. ZIP integrity, signing and alignment checks passed for the published file. |
| `INSTALL_FAILED_DEXOPT` or an Android Runtime compiler failure | Save the exact failure line and device build. The two DEX files in all five official APKs passed their embedded integrity checks. Device compiler logs can distinguish a storage issue from a code-verification failure. |
| `INSTALL_FAILED_INSUFFICIENT_STORAGE` | Check free internal storage. Installation can require more space than the file's displayed size. |

For binary inspection details and emulator results, see the [official v1.4.0 compatibility audit](INSTALL_COMPATIBILITY_V1.4.0.md).
