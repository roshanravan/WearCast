# Official releases

For WearCast updates, use the existing persistent release key and follow the [acceptance checks](docs/RELEASE_ACCEPTANCE.md). The key generation command below is for initial setup only.

1. Generate a persistent PKCS12 signing key locally using JDK keytool:
   `keytool -genkeypair -keystore wearcast.p12 -storetype PKCS12 -alias wearcast -keyalg RSA -keysize 3072 -validity 10000`
2. Back up the keystore and password securely. Never commit either.
3. Base64-encode the keystore (PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path wearcast.p12)))`).
4. In repository Settings > Secrets and variables > Actions, create WEARCAST_KEYSTORE_BASE64 and WEARCAST_STORE_PASSWORD. Use the same password for the store and key.
5. Verify the main-branch build and test on a device or representative emulator. Review changes for secrets and third-party licensing.
6. After owner acceptance, create and push the matching release tag on the verified commit (or create the tag using GitHub's release UI). The release workflow requires signing secrets, builds and lints, verifies APK signature, and publishes APK and SHA256SUMS.txt.
7. Keep the same signing key for all future releases. Increment versionCode and versionName together before tagging.

A debug-signed installation may require uninstalling once before switching to the official key. Do not distribute debug artifacts as official releases.

## WearCast v1.6.0 GitHub-only acceptance

Apply the [v1.6.0 gates](docs/V1.6.0_DEVELOPMENT.md) to the exact candidate. Defer the store-specific checklist items for this version. The official tag workflow publishes when signing, checksum and package checks pass. Keep it idle while signed upgrades or physical acceptance are open. If a signed package is required for private acceptance before tagging, `tools/sign_release_candidate.ps1 -GitHubOnly` signs the GitHub artifact with the existing local key and verifies the same production certificate and APK alignment. Its output must stay private until acceptance. See the [v1.6.0 device checklist](docs/V1.6.0_USER_GUIDE.md#physical-acceptance-for-the-reviewed-github-candidate).

On the owner's Windows checkout, use PowerShell 7 from the clean, frozen candidate revision, with JDK 17 and Android Build Tools 35.0.0 available. Run this only when a private candidate is needed for acceptance. Enter the existing password in the local signing prompt.

```powershell
$revision = (git rev-parse --short HEAD).Trim()
$output = Join-Path "$env:USERPROFILE\WearCast-Signing" "v1.6.0-rc-$revision"
pwsh -NoProfile -File ./tools/sign_release_candidate.ps1 -GitHubOnly `
  -Keystore "$env:USERPROFILE\WearCast-Signing\wearcast.p12" -OutputDirectory $output
```

The private output includes the GitHub APK, its checksum and the verification report. For each official baseline, use `adb install -r <verified-candidate.apk>` on the chosen test device and record the observed version and retention checks. Ensure the latest stable release remains unchanged throughout private acceptance.

## Permanent release checklist

- [ ] Confirm explicit publication authorization and the reviewed release commit. Keep development candidates on their branch.
- [ ] Verify version name/code, package ID, supported Android versions and preference migration. Run debug and release compilation, lint, automated tests and available device checks.
- [ ] Verify the signing certificate against the preceding official APK and test an in-place upgrade with retained settings.
- [ ] Build and inspect the GitHub, FOSS, Galaxy Store and Play editions. Verify installer permission and the APK updater are limited to GitHub. For a store artifact, verify fresh installation, same-signer cross-channel upgrades, scheduler migration, offline features and the store-managed update path.
- [ ] Record resolved runtime, test and build-tool dependencies and their licenses. Review new SDKs, native libraries, network services, attribution and platform policy changes. Verify APK alignment and document size deltas.
- [ ] Rebuild the FOSS candidate from two clean checkouts of the same commit. Compare unsigned artifacts, record the toolchain and validate a developer-signed FOSS binary with fdroidserver before proposing publication. See the [distribution gates](docs/distribution/READINESS.md).
- [ ] Update Fastlane listing text and the changelog named for the official version code. Reuse genuine store screenshots unless the permanent screenshot policy or platform requirements warrant an affected capture update. Confirm channel, compatibility, feature and signing claims against this release. Keep previous screenshots and changelogs archived.
- [ ] Prepare the README stable release block, APK/checksum links, badges, compatibility, change summary and prior-release comparison.
- [ ] Update affected guides, settings, feature matrix, examples, FAQ, widget reference, roadmap, changelog, technical docs, and privacy and license notices.
- [ ] Apply the [permanent screenshot and website maintenance policy](docs/DOCUMENTATION_POLICY.md#permanent-screenshot-and-website-maintenance-policy). Reuse existing genuine screenshots for routine releases. Update only affected screenshots for qualifying major changes or obsolete images. Preserve the gallery, website presentation, history and original creator story.
- [ ] Review existing screenshot accuracy and links on the accepted build. For qualifying new captures only, verify provenance, review derived graphics and update the visual manifest. Internal acceptance captures are not automatically published. [Visual production workflow](docs/V1.5_VISUAL_PRODUCTION.md)
- [ ] Run `python tools/check_docs.py`. Review the rendered GitHub homepage, guide links, screenshots and documentation.
- [ ] After approval, publish using the existing production-signing workflow. Verify workflow success and download the public APK to verify its metadata, signature and published checksum.
- [ ] Verify the public release date and history row after publication. Record unresolved limitations alongside release evidence.

See [documentation and archive policy](docs/DOCUMENTATION_POLICY.md).

## v1.6.1 owner-approved exception

For v1.6.1 only, the project owner explicitly accepted the remaining risk and deferred physical-device acceptance until after publication. Physical testing remains outstanding. All signing, security and automated upgrade requirements remain in force. The tag workflow must match the [accepted digest](docs/V1.6.1_ACCEPTED_APK_SHA256.txt).
