# GitHub Releases and Obtainium

**Stable artifact** · [GitHub v1.4.0](https://github.com/roshanravan/WearCast/releases/tag/v1.4.0) · [Production APK](https://github.com/roshanravan/WearCast/releases/download/v1.4.0/WearCast-v1.4.0.apk) · [SHA256SUMS.txt](https://github.com/roshanravan/WearCast/releases/download/v1.4.0/SHA256SUMS.txt)

**Prepared** · Existing tag-driven production release workflow, explicit GitHub flavor and update installer, [listing, capability, rating, privacy, support and media packet](../LISTING.md). GitHub has no separate store classification or content-rating questionnaire. Use Weather, Android and open-source as relevant repository topics.

**Owner steps**

1. Review v1.5’s verified behavior and authorize a stable release. Follow the [release checklist](../../../RELEASING.md) and approve the exact commit and tagged version.
2. Use the existing production workflow to compile, lint, sign and upload `WearCast-v<version>.apk` and `SHA256SUMS.txt`. Verify the published file using the official fingerprint and checksum.
3. Check the download link, release notes and direct upgrade from an existing official installation. Keep preview releases labeled separately and avoid ambiguous APK asset names.
4. In Obtainium, add `https://github.com/roshanravan/WearCast` as the app source, choose stable releases and select the normal WearCast APK if prompted. Use the Android system installation flow. Use either Obtainium or WearCast’s optional GitHub scheduler for regular checks to avoid duplicate notifications. No developer submission to Obtainium is required.

[Obtainium setup and Samsung troubleshooting](../../OBTAINIUM_SHIZUKU_GUIDE.md) · [GitHub release documentation](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases)
