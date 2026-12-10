# App Update Manager development preview

In v1.5, open **Settings → App updates** to check the latest official Stable release. The app uses GitHub's fixed WearCast endpoint, checks exact asset URLs and rejects drafts, prereleases and unknown tag formats. The release panel shows installed and available versions, publication date, APK size and release notes.

| Setting | Behavior in this checkpoint |
| --- | --- |
| Frequency | Daily by default on official GitHub installations. Also supports on launch, every 6 or 12 hours, weekly and manual only. WorkManager timing is approximate. |
| Notifications | Default on, subject to Android permissions. Available and verified-ready notifications are deduplicated by version. |
| Automatic downloads | Off by default. Turn on explicitly. Background downloading uses WorkManager and normally requires an unmetered connection. |
| Metered downloads / charging | Metered downloads off by default. Charging-only is optional. |
| Skip or remind later | Skip suppresses automatic actions for that version. Remind later defers background update actions for a day. |

The updater downloads into private storage over HTTPS, verifies size and the published SHA-256, then validates package ID, version name, increasing version code, minimum Android SDK and the pinned production signing certificate against the installed app. It rechecks a saved file before opening the Android system installer. On retry, an incomplete download can resume if the published checksum and returned byte range match. A server returning the full APK starts the transfer from zero. Staging files are never handed to Android until verification succeeds. Production signing is required to unlock installation.

The app requests installation permission when you choose to open Android's installer. You still approve or cancel through Android. The GitHub updater also excludes known Galaxy Store, Play and F-Droid installers. Their dedicated editions omit the updater and use their respective managed channels.

[Android 15 development screenshot of the production-signature gate](screenshots/v1.5/app-updates-debug.png).

**View update history** shows the last 20 local events. WearCast records verified APKs and requests sent to Android's installer. It confirms an installed update by reading its running package version on the next start, since Android installers may report different activity results. Use Android’s installer message for an exact rejection reason. Richer reminders, live notification progress, physical One UI acceptance and a newer production-signed end-to-end upgrade remain outstanding. [Installation troubleshooting](INSTALL_TROUBLESHOOTING.md).

References: [GitHub release API](https://docs.github.com/en/rest/releases/releases#get-the-latest-release) · [Android installer permission](https://developer.android.com/reference/android/content/pm/PackageManager#canRequestPackageInstalls()) · [PackageInstaller sessions](https://developer.android.com/reference/android/content/pm/PackageInstaller.Session) · [Google Play policy](https://support.google.com/googleplay/android-developer/answer/12085295).
