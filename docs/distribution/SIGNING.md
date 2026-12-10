# Owner-controlled signing and verification

The new store builds are unsigned. Sign only the approved reviewed candidate using the existing WearCast keystore in the owner’s secure environment. The registered package is `com.wearcast.app`. The fingerprint below is public. The GitHub v1.4.0 binary already has this certificate. Keep one monotonic version-code sequence across public channels.

For Galaxy Store and F-Droid, after building the appropriate release APK, set `$sourceApk` and `$outputApk` locally. Keep the outputs in the ignored `dist/samsung/` and `dist/fdroid/` directories or an equivalent private workspace. The F-Droid draft expects the approved asset to be named `WearCast-FOSS-v1.5.0.apk`. Let `apksigner` prompt for passwords. Do not add keystore contents or passwords to shell arguments, repository files or upload packages. Sign once the [candidate meets the readiness checks](ACCEPTANCE.md).

```powershell
$buildTools = Join-Path $env:ANDROID_HOME 'build-tools/35.0.0'
& "$buildTools/zipalign.exe" -c -P 16 4 $sourceApk
if ($LASTEXITCODE -ne 0) { throw 'Unsigned APK alignment failed; correct and rebuild before signing' }
& "$buildTools/apksigner.bat" sign --alignment-preserved --ks $env:WEARCAST_KEYSTORE --ks-key-alias wearcast --out $outputApk $sourceApk
if ($LASTEXITCODE -ne 0) { throw 'APK signing failed' }
$signature = & "$buildTools/apksigner.bat" verify --verbose --print-certs $outputApk
if ($LASTEXITCODE -ne 0 -or -not ($signature -match '^Signer #1 certificate SHA-256 digest: 478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb$')) {
    throw 'APK signature or signing identity verification failed'
}
& "$buildTools/aapt.exe" dump badging $outputApk
& "$buildTools/zipalign.exe" -c -P 16 4 $outputApk
if ($LASTEXITCODE -ne 0) { throw 'Signed APK alignment failed' }
Get-FileHash -Algorithm SHA256 $outputApk
```

Verify that the store APK lacks `REQUEST_INSTALL_PACKAGES`, version and package match the approved release, and its certificate matches the official release. Save the checksum and signer output with the release evidence. Build-tools 35 can replace ZIP padding during signing. The command checks 16 KiB alignment first and specifies `--alignment-preserved` so the rebuild retains replayable ZIP padding. Confirm actual signature replay before distributing the FOSS binary. [Acceptance plan](ACCEPTANCE.md) · [F-Droid reproducible builds](https://f-droid.org/docs/Reproducible_Builds/) · [Signing tool behavior](https://github.com/obfusk/apksigcopier/issues/105).
