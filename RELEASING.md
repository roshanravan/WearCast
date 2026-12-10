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

## Permanent release checklist

- [ ] Confirm explicit publication authorization and the reviewed release commit. Keep development candidates on their branch.
- [ ] Verify version name/code, package ID, supported Android versions and preference migration. Run debug and release compilation, lint, automated tests and available device checks.
- [ ] Verify the signing certificate against the preceding official APK and test an in-place upgrade with retained settings.
- [ ] Prepare the README stable release block, APK/checksum links, badges, compatibility, change summary and prior-release comparison.
- [ ] Update affected guides, settings, feature matrix, examples, FAQ, widget reference, roadmap, changelog, technical docs, and privacy and license notices.
- [ ] Capture and label app screenshots. Promote verified preview material, preserve previous versions in the archive and update the release history. Preserve the original creator story.
- [ ] Run `python tools/check_docs.py`. Review the rendered GitHub homepage, guide links, screenshots and documentation.
- [ ] After approval, publish using the existing production-signing workflow. Verify workflow success and download the public APK to verify its metadata, signature and published checksum.
- [ ] Verify the public release date and history row after publication. Record unresolved limitations alongside release evidence.

See [documentation and archive policy](docs/DOCUMENTATION_POLICY.md).
