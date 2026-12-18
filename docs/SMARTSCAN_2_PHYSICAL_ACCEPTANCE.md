# SmartScan 2.0 private physical acceptance

This is an incremental, non-public development candidate derived from WearCast v1.6.2. The owner has supplied Gemini and OpenAI credentials already stored in WearCast on the Galaxy S25 Ultra. Do not retrieve, export, print, log or transfer those credentials. Use the normal WearCast provider settings and credential vault through the app.

## Before physical tests

1. Obtain separate owner approval for a production-signed private candidate and potentially billable API requests. The established permanent signing identity is required for an in-place update. No tag, public release, or store submission is authorized.
2. Verify the source revision, clean working tree, candidate SHA-256, package name com.wearcast.app, Android compatibility, 16 KiB ZIP alignment and production certificate. The earlier physical development candidate retained v1.6.2/code 14. The frozen release candidate uses v1.6.3/code 15.
3. If using private local signing, from PowerShell 7 in the repository run the existing secure procedure after checking the current revision:
   
   ```powershell
   cd C:\Users\rosha\WearCast
   git status --short
   git rev-parse --short HEAD
   $env:ANDROID_HOME = (Resolve-Path .gradle/android-sdk).Path
   $revision = git rev-parse --short HEAD
   .\tools\sign_release_candidate.ps1 -GitHubOnly -Keystore 'C:\Users\rosha\WearCast-Signing\wearcast.p12' -OutputDirectory "C:\Users\rosha\WearCast-Signing\smartscan-2.0-rc-$revision"
   ```
   
   Enter the password privately into the existing signer prompt. Do not record it or disclose it to the coding agent. The script will reject an unexpected identity and refuses an existing output directory. The APK remains private.
4. The owner may privately export settings and wardrobe backups using WearCast as an additional recovery aid. API keys remain in the device vault and should never be exported. Do not transfer personal backups to the agent unless expressly requested and necessary.
5. Connect the Galaxy S25 Ultra by USB, unlock it, enable USB debugging, and accept the host prompt if shown. Use ADB to identify the connected device and inspect the existing WearCast package version. Perform only an in-place install with the verified permanent signer and versionCode at least equal to the installed app. Use adb install -r with the explicit device serial. Do not uninstall, clear app data or use downgrade flags. If the installed version is newer, stop and resolve versioning.
6. The owner verifies the existing cities, settings, profiles, wardrobe, photos and outfits remain intact. Avoid reading unrelated apps or personal records. Record counts or owner confirmation, not names or private screenshots.

## Minimal live request budget

Ask for explicit approval for the following maximum before submitting any inference/search request:

| Provider | Authentication/model list | Text | Single photo | Multi-photo | Web research |
| --- | --- | --- | --- | --- | --- |
| Gemini | 1 | 1 | 1 | 1 | 1 |
| OpenAI | 1 | 1 | 1 | 1 | 1 |

At most eight inference/search requests, plus one model-list request per provider. Search tools can run multiple upstream searches inside one call and bill independently. Actual token, image and search fees depend on the owner's account and selected models. No retries after a failure unless the owner consents to a revised request. Approve each request in the application; do not change billing settings. Do not send photos or other wardrobe data in product searches.

Use two garment-only photographs of the same sweatshirt (front and back or detail), with no people, labels containing personal information, background identifiers or unrelated photos. The owner may supply neutral test photos on the phone. WearCast normalizes selected photos and strips metadata before transmission.

## Tests

- **Authentication:** Settings → AI Intelligence → Recognition diagnostics. Choose the provider and current account-supported model, then Test connection and list models. Record whether authentication/model discovery succeeds. Model listing alone cannot prove image or search capability.
- **Text, image and multiple photos:** In Recognition diagnostics, use the text-only input for Columbia Hart Mountain II Half-Zip or Tommy Hilfiger Mens Midweight Crewneck Sweatshirt. Test one nonprivate photograph and then two views of the same garment. Authorize the exact input and route for each request; inspect the transient parsed result. Diagnostic provider/model selections are temporary and do not modify saved recognition defaults. Diagnostic results do not save wardrobe records. Actual request counters/history will reflect operations and must not be reset to conceal costs.
- **Structured AutoFill and editor:** For one of the approved text requests, use the normal garment editor's Optional AI recognition instead of the diagnostic screen to confirm suggested fields, provenance and category flow into the unsaved editor. Confirm field-by-field acceptance, reject unsupported technical claims, then cancel without saving. If switching recognition settings in this path, capture and restore the original nonsecret selections afterwards.
- **Research:** Open Wardrobe → Import manufacturer page or the editor's Research product / import URL. Select Gemini Google Search and then OpenAI web search independently using their configured models and saved credentials. Gemini displays the grounded response and search suggestions without turning links into automated import targets. OpenAI citation links are candidates for independent source retrieval. Verify the separate cost confirmation each time. Test offline text, direct URL and configured automatic fallback without incurring new bills.
- **Manufacturer source:** Use the known Columbia URL for style 1411621 and check returned published shared style specifications: 60% cotton / 40% polyester sueded fleece, 280 gsm, medium warmth, regular fit, long sleeve, with variant SKU/color/size unassigned. Use the Tommy Hilfiger generic text example without assigning exact material or style; an exact candidate URL/style must be confirmed separately by the owner. If a site refuses robots or HTTPS access, record the denial and use a permissible manual entry.
- **Recommendations:** Confirm that Middle is proposed for both sweatshirts. Apply reviewed attributes in an unsaved editor. If a persisted match is needed, create a disposable test profile and item only, verify owned-layer suggestion with explicitly equivalent warmth and subtype, then delete that test profile and restore the active original profile. A manufacturer's medium warmth is not automatically equivalent to the catalog's warm classification. Protection requirements and generic catalog recommendations remain authoritative.
- **Evidence:** Record provider/model, input mode, result stage, success/failure, elapsed time and whether the actual response populated expected fields. Do not include raw provider bodies, screenshots with credentials, photos, private wardrobe records or query history in the public report. Keep any necessary temporary acceptance media private.

## Release decision

The production signature, in-place physical upgrade, owner-confirmed personal data preservation and ten authorized authenticated inference/search attempts are recorded in the [development tracker](SMARTSCAN_2_DEVELOPMENT.md). Gemini text revalidation passed. Gemini Search grounding remains HTTP 429 and optional; the owner has explicitly authorized v1.6.3 publication once mandatory candidate checks pass. No further billable requests are authorized.
