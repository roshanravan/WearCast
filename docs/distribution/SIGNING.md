# Owner-controlled signing and verification

The new store builds are unsigned. Sign only the approved reviewed candidate using the existing WearCast keystore in the owner’s secure environment. The registered package is `com.wearcast.app`. The fingerprint below is public. The GitHub v1.4.0 binary already has this certificate. Keep one monotonic version-code sequence across public channels.

For Galaxy Store and F-Droid, after building the appropriate release APK, set `$sourceApk` and `$outputApk` locally. Use a never-published versioned candidate name until approved. The F-Droid draft expects the actual approved asset to be named `WearCast-FOSS-v1.5.0.apk`. Let `apksigner` prompt for passwords. Do not add keystore contents or passwords to shell arguments, repository files or upload packages.

```powershell
$buildTools = Join-Path $env:ANDROID_HOME 'build-tools/35.0.0'
$alignedApk = Join-Path ([IO.Path]::GetTempPath()) ("WearCast-" + [guid]::NewGuid() + ".apk")
& "$buildTools/zipalign.exe" -P 16 -f 4 $sourceApk $alignedApk
if ($LASTEXITCODE -ne 0) { throw 'APK alignment failed' }
& "$buildTools/apksigner.bat" sign --ks $env:WEARCAST_KEYSTORE --ks-key-alias wearcast --out $outputApk $alignedApk
if ($LASTEXITCODE -ne 0) { throw 'APK signing failed' }
$signature = & "$buildTools/apksigner.bat" verify --verbose --print-certs $outputApk
if ($LASTEXITCODE -ne 0 -or -not ($signature -match '^Signer #1 certificate SHA-256 digest: 478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb$')) {
    throw 'APK signature or signing identity verification failed'
}
& "$buildTools/aapt.exe" dump badging $outputApk
& "$buildTools/zipalign.exe" -c -P 16 4 $outputApk
if ($LASTEXITCODE -ne 0) { throw 'Signed APK alignment failed' }
Get-FileHash -Algorithm SHA256 $outputApk
Remove-Item -LiteralPath $alignedApk
```

Verify that the store APK lacks `REQUEST_INSTALL_PACKAGES`, version and package match the approved release, and its certificate matches the official release. Save the checksum and signer output with the release evidence. Test fresh launch and direct upgrade with `adb install -r <candidate.apk>` from an official older APK on an isolated device, then inspect retained preferences, wardrobe and widgets. For F-Droid, compare independently built unsigned outputs and perform fdroidserver signed replay. Re-aligning may affect F-Droid replay. If the unsigned build is already correctly aligned, sign it directly to preserve its APK layout and confirm replay before distributing it.
