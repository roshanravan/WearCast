# Google Play submission package

**Registration pending.** The local `play` edition excludes the GitHub updater and builds an unsigned technical AAB. The current binary targets API 35. Play requires API 36 or higher for a new phone app or an update at the date of this review. The current AAB is for validation only. [Target API requirements](https://support.google.com/googleplay/android-developer/answer/11926878)

Use **WearCast**, Apps → **Weather**, Free. Start with the [shared listing packet](../LISTING.md) for icon, feature graphic, screenshots, support, privacy, ratings, notes and permissions. Confirm current field limits and submit all declarations based on the exact candidate.

1. Complete Play developer registration and verification. Check the testing and device-verification gates for the account, including the closed testing requirement if the account qualifies.
2. Prepare an approved API 36 migration. Test system behavior and 16 KiB page-size compatibility. Build with `gradle :app:bundlePlayRelease :app:lintPlayRelease :app:testPlayDebugUnitTest`.
3. Before the first rollout, resolve signing. Play signs the final delivered APKs. With default Google-generated keys the installed app will have a different signing identity. If continuity is mandatory, the owner must assess the existing-key import and separate upload-key route. Verify the delivered APK certificate, including device-specific signing behavior, before rolling out. Leave the release blocked if key custody or identity is unacceptable.
4. Create the app in Play Console. Enter Store Listing and Support, upload media, publish an accessible privacy policy suitable for Play, and complete App Content, Data safety, target audience, ads declaration, content rating and app access. Indicate no login is required. Examine the location disclosures and data processing definitions in the actual console.
5. Upload the upload-key signed AAB to the permitted test track. Use Play-generated APKs to validate upgrades from official GitHub or Samsung and verify the package name, version, certificate and channel behavior. Add approved release notes, satisfy the testing gate and request production rollout only after approval.

**Prepared** · Build flavor, locally compiled technical bundle and listing material. **Owner** · Account verification, final declarations and public contacts, signing custody decision, applicable testing and production authorization.

[Console testing](https://support.google.com/googleplay/android-developer/answer/14151465) · [App signing](https://support.google.com/googleplay/android-developer/answer/9842756) · [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469) · [Installer permission policy](https://support.google.com/googleplay/android-developer/answer/12085295)
