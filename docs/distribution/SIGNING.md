# Owner-controlled signing and verification

### Frozen v1.5.1 source

The candidate app source is commit `fc4d51b`. Run the following only after the owner explicitly authorizes production signing and the required unsigned runtime checks are accepted. The detached source directory is the clean checkout prepared for the frozen-build hashes.

```powershell
$workspacePath = 'C:\Users\rosha\WearCast'
$checkoutPath = Join-Path $workspacePath '.gradle\v151-frozen-fc4d51b-source'
$env:ANDROID_HOME = Join-Path $workspacePath '.gradle\android-sdk'
$env:GRADLE_USER_HOME = Join-Path $workspacePath '.gradle'
$env:JAVA_HOME = (Get-ChildItem 'C:\Program Files\Eclipse Adoptium' -Directory |
    Where-Object Name -Like 'jdk-17*' | Select-Object -First 1).FullName
$keyPath = 'C:\Users\rosha\WearCast-Signing\wearcast.p12'
$candidatePath = Join-Path (Split-Path $keyPath -Parent) ("v1.5.1-rc-fc4d51b-" + (Get-Date -Format 'yyyyMMdd-HHmmss'))
Set-Location -LiteralPath $checkoutPath
if ((git rev-parse --short=7 HEAD).Trim() -ne 'fc4d51b' -or (git status --porcelain)) {
    throw 'Expected the clean frozen candidate source at fc4d51b.'
}
pwsh -NoProfile -File tools/sign_release_candidate.ps1 -Keystore $keyPath -OutputDirectory $candidatePath
```

Use the existing password at the private prompt. For F-Droid replay, add `-FossReplayInput` and `-FossReplaySha256` using the matching independently reproduced Linux file and hash. The frozen Windows FOSS APK serves as local package evidence. Keep Linux replay input separate.

## Private v1.5 release candidate

For the reviewed v1.5.1 candidate on the WearCast development workstation, run this from the repository root after the branch is ready for signing. The output path includes the source commit and a timestamp so it can be matched to the acceptance matrix.

```powershell
$env:ANDROID_HOME = (Resolve-Path '.gradle/android-sdk').Path
$sourceCommit = (git rev-parse --short HEAD).Trim()
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$signingFolder = Join-Path $env:USERPROFILE 'WearCast-Signing'
$keyPath = Join-Path $signingFolder 'wearcast.p12'
$candidatePath = Join-Path $signingFolder "v1.5.1-rc-$sourceCommit-$stamp"
pwsh -NoProfile -File tools/sign_release_candidate.ps1 -Keystore $keyPath -OutputDirectory $candidatePath
```

Enter the existing password only at the private prompt. For F-Droid signature replay, use the Linux-reproduced input and hash form below when the matching Linux output is available. The procedure creates APKs for private acceptance. The Play AAB remains unsigned.

Use PowerShell 7 on the owner-controlled machine with JDK 17 and Android SDK Build Tools 35.0.0. From the clean, reviewed checkout, set `ANDROID_HOME` to the SDK and run:

```powershell
pwsh -File tools/sign_release_candidate.ps1 -Keystore '<existing permanent keystore path>' -OutputDirectory '<new private directory>'
```

The script builds the three unsigned APKs and future Play bundle, prompts locally for the existing key, verifies package and version, release certificate, signature schemes and 16 KiB ZIP alignment, and creates checksums. A package is moved into the requested output directory only after all three APK checks pass. A failed run may leave a private `.pending-` directory. The Play bundle is unsigned. For signed F-Droid replay, use a clean matching Linux build and the [F-Droid procedure](fdroid/SUBMISSION.md).

The script explicitly requests APK Signature Scheme v2, matching the five official releases. Two initial partial runs produced valid GitHub APKs with the same production certificate and v3 only. The old verifier reported its v2 policy failure as a signing identity failure. Use a new private output directory with the corrected script. Keep previous partial APKs out of the acceptance and distribution folders.

On the v1.5.1 development branch, the private signer can accept the exact independently reproduced Linux FOSS unsigned input. Use the reviewed source checkout and take the expected hash from the second verified Linux build. No local Windows FOSS build is substituted when this input is supplied.

```powershell
pwsh -NoProfile -File tools/sign_release_candidate.ps1 -Keystore '<existing permanent keystore>' `
  -OutputDirectory '<new private directory>' -FossReplayInput '<verified unsigned Linux FOSS APK>' `
  -FossReplaySha256 '<independently verified 64-character SHA-256>'
```

The script verifies the input hash and APK metadata and records the Linux input hash in the private signer report. Complete [signature replay](fdroid/SUBMISSION.md#private-linux-verification-before-submission) against the independent Linux rebuild before relying on the FOSS candidate.

The production GitHub workflow only runs on version tags and proceeds to public release. A manually dispatched signer can use a separate, private GitHub Actions setup with privately scoped artifacts. See the [Actions signing decision and owner instructions](PRIVATE_ACTIONS_SIGNING.md).

The five historical APKs from v1.0.0 through v1.4.0 were rechecked with Build Tools 35.0.0 and matched the fingerprint below. The archived official v1.5.0 APK also verifies under APK Signature Scheme v2 with the same fingerprint. Use the official v1.5.0 APK as the baseline for wardrobe data and update-channel preservation. Signing and production upgrade acceptance remain open for v1.5.1.

Run the upgrade check on a disposable emulator or spare test device. Start with the official v1.0.1 and v1.4.0 APKs, then repeat from v1.0.0, v1.3.0 and v1.3.1. For each independent baseline, install that official APK, launch it and record test preferences and saved locations. Seed settings that the baseline supports. Install the candidate in place and keep the installer output.

```text
adb -s <test-device> install <official-baseline.apk>
adb -s <test-device> install -r <production-signed-candidate.apk>
adb -s <test-device> shell dumpsys package com.wearcast.app
```

For v1.5.1, verify version 1.5.1 (11), retained data, successful cold start and the edition's update channel. Capture any `INSTALL_FAILED_*` result before retrying. Repeat for the supported signed editions and add a separate v1.5.0 baseline that exercises synthetic profiles, wardrobe items, saved outfits, travel checklists and widgets. The [distribution acceptance checklist](ACCEPTANCE.md) tracks the remaining physical and signer checks.

The new store builds are unsigned. Sign only the approved reviewed candidate using the existing WearCast keystore in the owner’s secure environment. The registered package is `com.wearcast.app`. The fingerprint below is public. The GitHub v1.4.0 binary already has this certificate. Keep one monotonic version-code sequence across public channels.

For Galaxy Store and F-Droid, after building the appropriate release APK, set `$sourceApk` and `$outputApk` locally. Keep the outputs in the ignored `dist/samsung/` and `dist/fdroid/` directories or an equivalent private workspace. The F-Droid draft expects the approved asset to be named `WearCast-FOSS-v1.5.0.apk`. Let `apksigner` prompt for passwords. Do not add keystore contents or passwords to shell arguments, repository files or upload packages. Sign once the [candidate meets the readiness checks](ACCEPTANCE.md).

```powershell
$buildTools = Join-Path $env:ANDROID_HOME 'build-tools/35.0.0'
& "$buildTools/zipalign.exe" -c -P 16 4 $sourceApk
if ($LASTEXITCODE -ne 0) { throw 'Unsigned APK alignment failed; correct and rebuild before signing' }
& "$buildTools/apksigner.bat" sign --alignment-preserved --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled false --v4-signing-enabled false --ks $env:WEARCAST_KEYSTORE --ks-key-alias wearcast --out $outputApk $sourceApk
if ($LASTEXITCODE -ne 0) { throw 'APK signing failed' }
$signature = & "$buildTools/apksigner.bat" verify --verbose --print-certs $outputApk
if ($LASTEXITCODE -ne 0 -or -not ($signature -match '^Signer #1 certificate SHA-256 digest: 478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb$') -or
    $signature -notcontains 'Number of signers: 1' -or
    $signature -notcontains 'Verified using v2 scheme (APK Signature Scheme v2): true') {
    throw 'APK signature or signing identity verification failed'
}
& "$buildTools/aapt.exe" dump badging $outputApk
& "$buildTools/zipalign.exe" -c -P 16 4 $outputApk
if ($LASTEXITCODE -ne 0) { throw 'Signed APK alignment failed' }
Get-FileHash -Algorithm SHA256 $outputApk
```

Verify that the store APK lacks `REQUEST_INSTALL_PACKAGES`, version and package match the approved release, and its certificate matches the official release. Save the checksum and signer output with the release evidence. Build-tools 35 can replace ZIP padding during signing. The command checks 16 KiB alignment first and specifies `--alignment-preserved` so the rebuild retains replayable ZIP padding. Confirm actual signature replay before distributing the FOSS binary. [Acceptance plan](ACCEPTANCE.md) · [F-Droid reproducible builds](https://f-droid.org/docs/Reproducible_Builds/) · [Signing tool behavior](https://github.com/obfusk/apksigcopier/issues/105).
