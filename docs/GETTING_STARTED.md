# Getting started

**v1.6.5** · [Choose personal styles, coverage and occasions](PERSONAL_STYLE.md). Each profile can have its own preferences. The default profile supplies launcher widget clothing advice.

![WearCast dashboard concept](v13-dashboard-concept.svg)

## Google Play Closed Testing (Recommended for testers — v1.7.1, Build 22)

WearCast is live in **Google Play Closed Testing** with automatic Play Store updates. Complete these 3 steps using the same Google account used on the Google Play Store:

1. **Join the Google Group (Required first):** [groups.google.com/g/wearcast-closed-testers](https://groups.google.com/g/wearcast-closed-testers)
2. **Opt In as a Tester:** [play.google.com/apps/testing/com.wearcast.app](https://play.google.com/apps/testing/com.wearcast.app) — click **Become a tester**.
3. **Download WearCast on Google Play:** [play.google.com/store/apps/details?id=com.wearcast.app](https://play.google.com/store/apps/details?id=com.wearcast.app) — after joining the Google Group and opting in, access usually takes about **5–10 minutes** to propagate (occasionally longer depending on Play Store caching). Keep the app installed for **14 days** to help unlock the public Play Store release.
   - *Quick check:* Confirm the same Google account is used across the Group, opt-in link, and Play Store, and refresh or force-stop Play Store if the listing hasn't updated.

## Direct GitHub APK & First-Time Setup

1. Download the signed APK (`WearCast-v1.7.1.apk`) from the [official release](https://github.com/roshanravan/WearCast/releases/latest). Android 10 or newer is required. Verify the published checksum.
2. Open WearCast. Select **Current location** (allow approximate location if desired) or **+ Add city**. Search and select a city.
3. Open **Settings**. Choose Celsius or Fahrenheit, temperature sensitivity, appearance and display detail.
4. Return to **Today** and refresh. Read current conditions and **What to wear**.
5. Expand a forecast date to see morning, afternoon, evening and night advice.
6. Open **Activities** for a specific outdoor plan.

**Alternative:** [Install and automatically track WearCast GitHub releases using Obtainium](OBTAINIUM_SHIZUKU_GUIDE.md). The guide also documents the optional advanced Shizuku installation method.

## Make it yours

| Setting | Purpose |
|---|---|
| Feel Cold | Warmer clothing suggestions |
| Normal | Balanced suggestions |
| Feel Warm | Lighter clothing suggestions |
| Simple / Balanced / Detailed | Amount of information displayed |
| Light / Dark / AMOLED / dynamic colors | Appearance; dynamic colors require Android 12+ |
| Daily clothing advice | Optional notification at an approximate scheduled time |

Saved cities have independent cached forecasts. Check the update timestamp before relying on offline advice. Set a default city in location settings.

[User guide](USER_GUIDE.md)

## Optional weather source settings

Keep Automatic · Best Match to begin. Explore [Weather Intelligence](WEATHER_INTELLIGENCE.md) after saving your first city.

## Install or upgrade an official APK

1. Check that your device runs Android 10 or later. Download the [stable APK](https://github.com/roshanravan/WearCast/releases/download/v1.4.0/WearCast-v1.4.0.apk) and its [checksums](https://github.com/roshanravan/WearCast/releases/download/v1.4.0/SHA256SUMS.txt) from GitHub.
2. On Windows run `Get-FileHash -Algorithm SHA256 .\WearCast-v1.4.0.apk`. On Linux use `sha256sum WearCast-v1.4.0.apk`; on macOS use `shasum -a 256 WearCast-v1.4.0.apk`. Compare all 64 characters with the published line.
3. Open the file on Android. If Android blocks the installer, grant **Install unknown apps** to the browser or file manager you deliberately used. Turn that permission off again after installation if desired.
4. To update a previous official WearCast installation, open the newer official APK and select **Update**. The official v1.3.1-to-v1.4.0 upgrade was verified on Android 15. Leave the prior official app installed for an in-place update.
5. Debug APKs use a different signing certificate. Android can reject an update between debug and production APKs. Only remove a debug installation if its on-device data can be lost, or use a dedicated test device.

After your first refresh, use **Settings → Weather Intelligence** to review the source. In the launcher, long-press an empty space to add a [native widget](WIDGET_GUIDE.md). Enable daily advice in Settings if wanted and allow Android notifications when prompted.

If installation fails, check the checksum, Android version, free storage, signature channel and whether a newer version is already installed. [Release history](RELEASE_HISTORY.md) · [FAQ](FAQ.md).

For **App not installed** on Samsung or another Android device, see the [diagnostic steps and ADB failure codes](INSTALL_TROUBLESHOOTING.md). Keep any existing WearCast copy in place until the cause is known.
