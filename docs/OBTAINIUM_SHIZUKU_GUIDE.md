# Install and update WearCast with Obtainium

**Stable WearCast source:** https://github.com/roshanravan/WearCast

**Official releases:** https://github.com/roshanravan/WearCast/releases/latest

**Obtainium:** https://github.com/ImranR98/Obtainium

**Optional Shizuku:** https://github.com/RikkaApps/Shizuku

Obtainium tracks APK releases directly from the official WearCast GitHub repository. It does **not** require an F-Droid or Google Play listing for WearCast. The standard System installer is recommended for most people. Shizuku is an optional advanced installation method, not a requirement for WearCast.

> Important: Install only official production-signed WearCast releases. A debug-signed WearCast APK cannot normally update the same package in place. Obtainium and Shizuku cannot fix a corrupt APK, incompatible Android version, or mismatched signing certificate.

## A. Install Obtainium

1. Open the [official Obtainium GitHub repository](https://github.com/ImranR98/Obtainium) and select **Releases** to download the appropriate official installer for your device. You may also use its documented trusted distribution channels.
2. Open the downloaded Obtainium APK on your Android device and follow Android's installation prompts. If prompted, permit **Install unknown apps** for the app used to open that APK.
3. Open Obtainium. If asked, allow notifications for update alerts.

Obtainium's interface can vary by version. Follow the names nearest to **Add App**, **Settings** and **Updates**.

## B. Add WearCast from GitHub

1. Open **Obtainium → Add App** (usually the **+** button).
2. Paste this **repository URL**, not the direct APK download URL:

   `https://github.com/roshanravan/WearCast`

3. Confirm the detected source is **GitHub**.
4. Keep the **stable/latest releases** option and do not enable prerelease tracking unless you explicitly want test versions. For normal WearCast installations, leave **Track-only** turned **off**.
5. If Obtainium asks you to choose among assets, select the production APK named like `WearCast-v1.4.0.apk` (the version number changes with new releases), **not** source archives, checksums, or workflow debug artifacts.
6. Select **Add**, then open the newly tracked WearCast entry.
7. Select **Install** or the offered download/install action, and approve Android's installation confirmation if prompted.
8. Launch WearCast, add a city, and refresh the forecast.

There is normally no need for a custom APK regex when a release has one installable APK. If future releases include multiple APKs, use Obtainium's **Filter APKs by Regular Expression** only after checking the actual asset names. Avoid filtering out newer legitimate releases.

## C. Recommended Obtainium update settings

Open **Obtainium → Settings → Updates**.

| Setting | Recommendation | Why |
| --- | --- | --- |
| Check for updates | Enable background checks | Notify users of new signed GitHub releases |
| Update interval | Daily | Practical without excessive polling |
| Check on start | Optional | Useful for occasional users |
| Network restrictions | Prefer unmetered/Wi-Fi for downloads | Save mobile data |
| Background silent installs | Off initially | Standard Android installation prompts are easier to understand |
| Installation method | **System** | Recommended for most users |
| Minimum update age | Optional, e.g. one day | Allow time to spot a faulty release |
| Prereleases | Off | Follow only approved public WearCast releases |
| Source credentials | Leave empty for this public repository | No GitHub token normally needed |

After new official releases appear, Obtainium can detect them and offer installation. The exact level of unattended updating depends on the Android version, installation history, permissions and selected installer.

## D. Optional advanced mode: Shizuku installation without root

Shizuku lets compatible apps call certain Android system services using an ADB-started helper. With an authorized Shizuku service, Obtainium can use its **Shizuku** installer, including silent updates under supported conditions.

**Before you start:** Use the default System installer unless you specifically want to experiment with Shizuku-based installation. Developer options and wireless debugging give apps additional capabilities. Grant Shizuku access only to trusted apps; do not enable debugging on untrusted networks.

### D1. Install Shizuku

1. Download Shizuku from its [official site](https://shizuku.rikka.app/) or [official GitHub](https://github.com/RikkaApps/Shizuku).
2. Install and open Shizuku.
3. On Android 11 or later, use **Start via Wireless debugging**. Android 10 and below generally require the computer/ADB method described in the official Shizuku manual.

### D2. Enable Developer options

On Samsung Galaxy devices, open **Settings → About phone → Software information**, then tap **Build number** seven times and complete any requested device authentication.

On other Android phones the Build number is often under **Settings → About phone** or **About device**.

Return to **Settings → Developer options** and enable **Wireless debugging** while connected to a trusted Wi-Fi network. Android may ask you to authorize the current network. Menu wording varies with Android and One UI.

### D3. Pair Shizuku

1. Open Shizuku and choose **Pairing** under **Start via Wireless debugging**.
2. Follow its instructions and allow notifications if needed for the pairing-code flow.
3. In Android **Developer options → Wireless debugging**, select **Pair device with pairing code**.
4. Enter the displayed pairing code using Shizuku's pairing notification or the input it provides.
5. Return to Shizuku and tap **Start** under wireless debugging.
6. Confirm Shizuku reports **running**.

Pairing and starting are separate steps. On many unrooted devices, Shizuku must be started again after a reboot; pairing typically does not have to be repeated.

### D4. Connect Obtainium

1. Open **Obtainium → Settings → Updates**.
2. Find **Installation method** and select **Shizuku**. Some Obtainium releases also offer a per-app installation method inside the tracked app's source-specific settings.
3. When Shizuku requests authorization for Obtainium, verify the app identity and select **Allow**.
4. Confirm **WearCast** remains configured for normal stable GitHub releases.
5. Use **Check for updates** or **Install** for the WearCast entry. Test installation behavior while Shizuku is running.
6. If you deliberately want unattended updates, review Obtainium's **background silent installs** setting and network constraints. This capability is best-effort and depends on Shizuku remaining available.

Do not confuse Shizuku's authorization with WearCast permissions. WearCast itself does not require Shizuku.

### D5. Troubleshooting Shizuku mode

| Symptom | What to check |
| --- | --- |
| Shizuku not running | Open Shizuku; reconnect to trusted Wi-Fi and use **Start** |
| Pairing fails | Recheck Wireless debugging, pairing code, and Shizuku notifications; follow official device-specific guidance |
| Works until reboot | Restart Shizuku after restarting the phone |
| Obtainium cannot access Shizuku | Review Shizuku's authorized applications and the selected installation method |
| Update is not silent | Verify background silent installs, app-level exemptions, asset selection and Shizuku state |
| App not installed | Check package signature, version ordering, Android compatibility and installer error; Shizuku cannot make an incompatible APK valid |

### Security considerations

- Shizuku and wireless debugging are **optional** and meant for advanced users.
- Grant Shizuku privileges only to apps you trust.
- Do not use root, modify APK signatures, bypass Android protections or masquerade as a different installer to force WearCast installations.
- Consider switching back to Obtainium's **System** installer if you do not need advanced functionality.
- Official help: [Shizuku setup manual](https://shizuku.rikka.app/guide/setup/) and [Obtainium updates](https://wiki.obtainium.imranr.dev/app_tracking/).

## E. Existing WearCast installation and upgrade safety

Obtainium can track WearCast even if an earlier official release is already installed. For an in-place update, Android still requires a compatible package identity and signing certificate, and the new APK must have a valid higher version code.

If you previously installed a **debug build**, its signature may differ from the official release. Do **not** uninstall a data-bearing installation before backing it up. If installation fails on a particular device, obtain the actual Android installer error instead of repeatedly uninstalling and reinstalling. See [installation troubleshooting](INSTALL_TROUBLESHOOTING.md).

For GitHub release integrity, use the published SHA-256 file. Obtainium also offers optional signing-certificate pinning; if you enable it, obtain the expected fingerprint from a verified official APK, not from an untrusted message or arbitrary website.

## F. What Obtainium does versus WearCast

- **WearCast:** weather forecasts, clothing recommendations, activity planning, settings and native widgets.
- **Obtainium:** discovers official GitHub APK releases and handles downloading/installing updates.
- **Shizuku (optional):** provides an advanced installation backend for Obtainium.

Obtaining updates with Obtainium does not require enabling any proposed future WearCast built-in updater, personal wardrobe, AI provider or Kustom integration.

---

**References:** [Obtainium UI](https://wiki.obtainium.imranr.dev/ui_overview/), [GitHub source and APK selection](https://wiki.obtainium.imranr.dev/sources/), [Update tracking and silent installation](https://wiki.obtainium.imranr.dev/app_tracking/), and [Shizuku official setup](https://shizuku.rikka.app/guide/setup/).

[WearCast homepage](../README.md) · [Getting started](GETTING_STARTED.md) · [User guide](USER_GUIDE.md)
