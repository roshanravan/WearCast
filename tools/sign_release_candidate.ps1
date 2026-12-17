[CmdletBinding()]
param(
    [Parameter(Mandatory)][string] $Keystore,
    [Parameter(Mandatory)][string] $OutputDirectory,
    [string] $FossReplayInput,
    [string] $FossReplaySha256,
    [switch] $GitHubOnly
)

$ErrorActionPreference = 'Stop'
$fingerprint = '478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb'
$repository = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$keystorePath = (Resolve-Path -LiteralPath $Keystore).Path
$destination = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutputDirectory)
if (-not $env:ANDROID_HOME) { throw 'Set ANDROID_HOME to the Android SDK directory.' }
$tools = Join-Path $env:ANDROID_HOME 'build-tools/35.0.0'
$signer = Join-Path $tools $(if ($IsWindows) { 'apksigner.bat' } else { 'apksigner' })
$aligner = Join-Path $tools $(if ($IsWindows) { 'zipalign.exe' } else { 'zipalign' })
$badging = Join-Path $tools $(if ($IsWindows) { 'aapt.exe' } else { 'aapt' })

if (Test-Path -LiteralPath $destination) { throw 'Choose a new private output directory.' }
if ($env:WEARCAST_KEYSTORE) { throw 'Unset WEARCAST_KEYSTORE so Gradle builds unsigned APKs.' }
if (-not (Test-Path -LiteralPath $signer)) { throw 'Install Android SDK Build Tools 35.0.0.' }
if ([IO.Path]::GetExtension($keystorePath) -eq '.apk') { throw 'Provide the permanent production keystore.' }

$fossInputPath = $null
if ($FossReplayInput -or $FossReplaySha256) {
    if ($GitHubOnly) { throw 'FOSS replay is unavailable for a GitHub-only candidate.' }
    if (-not $FossReplayInput -or $FossReplaySha256 -notmatch '^[a-fA-F0-9]{64}$') {
        throw 'Provide the exact Linux FOSS APK and its independently reproduced SHA-256 together.'
    }
    $fossInputPath = (Resolve-Path -LiteralPath $FossReplayInput).Path
    if ((Get-FileHash -LiteralPath $fossInputPath -Algorithm SHA256).Hash -ine $FossReplaySha256) {
        throw 'The Linux FOSS input does not match the reproduced SHA-256.'
    }
    & $signer verify $fossInputPath 2>$null | Out-Null
    if ($LASTEXITCODE -eq 0) { throw 'The Linux FOSS input must be unsigned.' }
}

Push-Location $repository
try {
    $changes = git status --porcelain
    if ($LASTEXITCODE -ne 0 -or $changes) { throw 'Use a clean, reviewed source checkout.' }
    $revision = git rev-parse HEAD
    if ($LASTEXITCODE -ne 0) { throw 'Could not identify the candidate revision.' }
    $gradleConfig = Get-Content -LiteralPath 'app/build.gradle.kts' -Raw
    $versionMatch = [regex]::Match($gradleConfig, '\bversionName\s*=\s*"(\d+\.\d+\.\d+)"')
    $codeMatch = [regex]::Match($gradleConfig, '\bversionCode\s*=\s*(\d+)\b')
    if (-not $versionMatch.Success -or -not $codeMatch.Success) { throw 'Could not determine candidate version.' }
    $version = $versionMatch.Groups[1].Value
    $versionCode = $codeMatch.Groups[1].Value
    $singleEdition = $GitHubOnly -or $version -eq '1.6.0'
    if ($singleEdition -and $fossInputPath) { throw 'FOSS replay is unavailable for a GitHub-only candidate.' }
    $identityPattern = "^package: name='com\.wearcast\.app' versionCode='$versionCode' versionName='$([regex]::Escape($version))'"
    $editions = @('github')
    $targets = @(':app:assembleGithubRelease')
    if (-not $singleEdition) {
        $editions += @('samsung', 'foss')
        $targets += @(':app:assembleSamsungRelease', ':app:assembleFossRelease', ':app:bundlePlayRelease')
    }
    if ($IsWindows) { & .\gradlew.bat @targets } else { & bash ./gradlew @targets }
    if ($LASTEXITCODE -ne 0) { throw 'Candidate build failed.' }

    $staging = "$destination.pending-$([guid]::NewGuid().ToString('N'))"
    New-Item -ItemType Directory -Path $staging | Out-Null
    $report = @("WearCast $version ($versionCode)", "Source revision $revision", "Production signer SHA-256 $fingerprint")
    foreach ($edition in $editions) {
        $unsigned = "app/build/outputs/apk/$edition/release/app-$edition-release-unsigned.apk"
        if ($edition -eq 'foss' -and $fossInputPath) {
            $unsigned = $fossInputPath
            if ((Get-FileHash -LiteralPath $unsigned -Algorithm SHA256).Hash -ine $FossReplaySha256) {
                throw 'The Linux FOSS input changed after verification.'
            }
            $inputMetadata = & $badging dump badging $unsigned
            if ($LASTEXITCODE -ne 0 -or -not ($inputMetadata -match $identityPattern) -or
                ($inputMetadata -match "uses-permission: name='android\.permission\.REQUEST_INSTALL_PACKAGES'")) {
                throw 'Linux FOSS input package, version or installer permission verification failed.'
            }
            $report += "Linux FOSS input SHA-256 $FossReplaySha256"
        }
        $filename = switch ($edition) {
            github { "WearCast-v$version.apk" }
            samsung { "WearCast-Samsung-v$version.apk" }
            foss { "WearCast-FOSS-v$version.apk" }
        }
        $signed = Join-Path $staging $filename
        & $aligner -c -P 16 4 $unsigned
        if ($LASTEXITCODE -ne 0) { throw "$edition unsigned alignment failed." }
        # Build Tools may default to v3 only for this APK's minimum SDK. Keep v2 explicit.
        & $signer sign --alignment-preserved --v1-signing-enabled false --v2-signing-enabled true `
            --v3-signing-enabled false --v4-signing-enabled false --ks $keystorePath --ks-key-alias wearcast --out $signed $unsigned
        if ($LASTEXITCODE -ne 0) { throw "$edition signing failed." }
        $verification = & $signer verify --verbose --print-certs $signed
        if ($LASTEXITCODE -ne 0) { throw "$edition APK signature verification failed." }
        $signature = @($verification | ForEach-Object { $_.Trim() })
        if ($signature -cnotcontains "Signer #1 certificate SHA-256 digest: $fingerprint" -or
            $signature -cnotcontains 'Number of signers: 1') {
            throw "$edition production signing identity verification failed."
        }
        if ($signature -cnotcontains 'Verified using v2 scheme (APK Signature Scheme v2): true') {
            throw "$edition APK Signature Scheme v2 verification failed."
        }
        & $aligner -c -P 16 4 $signed
        if ($LASTEXITCODE -ne 0) { throw "$edition signed alignment failed." }
        $metadata = & $badging dump badging $signed
        if ($LASTEXITCODE -ne 0 -or -not ($metadata -match $identityPattern)) {
            throw "$edition package metadata verification failed."
        }
        $hasInstaller = [bool]($metadata -match "uses-permission: name='android\.permission\.REQUEST_INSTALL_PACKAGES'")
        if ($hasInstaller -ne ($edition -eq 'github')) { throw "$edition installer permission verification failed." }
        $report += @('', $edition) + $signature
    }
    if (-not $singleEdition) {
        Copy-Item -LiteralPath 'app/build/outputs/bundle/playRelease/app-play-release.aab' -Destination (Join-Path $staging "WearCast-play-v$version-unsigned.aab")
    }
    Get-ChildItem -LiteralPath $staging -File | Where-Object Extension -In '.apk', '.aab' | Sort-Object Name |
        ForEach-Object {
            $hash = (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
            "$hash  $($_.Name)"
        } |
        Set-Content -LiteralPath (Join-Path $staging 'SHA256SUMS.txt') -Encoding utf8
    $report | Set-Content -LiteralPath (Join-Path $staging 'SIGNING-VERIFICATION.txt') -Encoding utf8
    Move-Item -LiteralPath $staging -Destination $destination
    Write-Output "Verified artifacts are in $destination"
} finally {
    Pop-Location
}
