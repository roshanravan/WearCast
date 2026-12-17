[CmdletBinding(DefaultParameterSetName = 'Preflight')]
param(
    [Parameter(Mandatory, ParameterSetName = 'Preflight')][switch] $Preflight,
    [Parameter(Mandatory, ParameterSetName = 'Install')][string] $SignedApk,
    [Parameter(Mandatory, ParameterSetName = 'Install')][string] $DisposableEmulator
)

$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$env:JAVA_HOME = 'C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot'
$sdk = Join-Path $repo '.gradle/android-sdk'
$tools = Join-Path $sdk 'build-tools/35.0.0'
$package = 'com.wearcast.app'
$fingerprint = '478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb'
$baselines = [ordered]@{
    '1.0.0' = '43e4aae2a886afdffe96c5329a4d206c7a4484308a4802763b1b3beb12da3411'
    '1.0.1' = 'a63388f498ded8502a45d2e08829707cd9a932aa849eef9eafd4d9eae854b6b9'
    '1.3.0' = 'a156b53b19c07d32881efa8493e8e06890c9f4c5ce7ecf381facf2267943e952'
    '1.3.1' = 'bbe21c7814cc98fbe8e8927833e683c368ed202c0c43f68439cc6d70d353c9ab'
    '1.4.0' = '96cde403cb7496aa07c9707a253442e01d863579b12e6d35d9b33ed6bb03a4fd'
    '1.5.0' = 'e7e60a4a3b9116f781e697379ed3523a6fd18547258d752f33904293cd396135'
}
$paths = [ordered]@{}
$code = 5
foreach ($version in $baselines.Keys) {
    $apk = Join-Path $repo ".gradle/public-install-audit/$version/WearCast-v$version.apk"
    if ((Get-FileHash -LiteralPath $apk).Hash -ine $baselines[$version]) { throw "Unexpected hash for $version." }
    $sig = & (Join-Path $tools 'apksigner.bat') verify --verbose --print-certs $apk
    if ($LASTEXITCODE -or $sig -notcontains "Signer #1 certificate SHA-256 digest: $fingerprint" -or
        $sig -notcontains 'Number of signers: 1') { throw "Unexpected signer for $version." }
    $badging = & (Join-Path $tools 'aapt.exe') dump badging $apk
    if ($LASTEXITCODE -or -not ($badging -match "^package: name='com\.wearcast\.app' versionCode='$code' versionName='$([regex]::Escape($version))'")) {
        throw "Unexpected package or version for $version."
    }
    $paths[$version] = $apk
    $code++
    Write-Output "Verified baseline $version"
}
if ($Preflight) { return }

& (Join-Path $PSScriptRoot 'sign_frozen_v160.ps1') -SignedApk $SignedApk | Out-Host
$signed = (Resolve-Path -LiteralPath $SignedApk).Path
$adb = Join-Path $sdk 'platform-tools/adb.exe'
function Invoke-Adb {
    $result = & $adb -s $DisposableEmulator @args
    if ($LASTEXITCODE) { throw "ADB command failed: $($args -join ' ') $($result -join ' ')" }
    return $result
}
if ($DisposableEmulator -notmatch '^emulator-\d+$' -or (Invoke-Adb shell getprop ro.kernel.qemu) -ne '1' -or
    (Invoke-Adb shell am get-current-user) -ne '0' -or
    @(Invoke-Adb shell pm list users | Select-String 'UserInfo\{').Count -ne 1 -or
    (Invoke-Adb shell pm list packages -u $package)) {
    throw 'Select a disposable emulator with one user and no existing WearCast installation or retained package.'
}
function Get-InstalledState([string] $Version) {
    $result = Invoke-Adb shell dumpsys package $package
    if (-not ($result -match "^\s*versionName=$([regex]::Escape($Version))\s*$")) { throw "Expected installed version $Version." }
    $stamp = $result | Select-String 'firstInstallTime=' | Select-Object -First 1
    if (-not $stamp) { throw 'Could not read Android firstInstallTime.' }
    return $stamp.Line.Trim()
}
function Start-WearCast {
    $started = Invoke-Adb shell am start -W -n "$package/.MainActivity"
    if ($started -notcontains 'Status: ok') { throw "Launch failed: $($started -join ' ')" }
}

Invoke-Adb install $signed | Out-Host
Start-WearCast
$null = Get-InstalledState '1.6.0'
Write-Output 'Fresh install and launch passed.'
Invoke-Adb uninstall $package | Out-Host
foreach ($version in $paths.Keys) {
    Invoke-Adb install $paths[$version] | Out-Host
    Start-WearCast
    $before = Get-InstalledState $version
    Invoke-Adb install -r $signed | Out-Host
    Start-WearCast
    $after = Get-InstalledState '1.6.0'
    if ($before -ne $after) { throw "Install timestamp changed after upgrade from $version." }
    Write-Output "In-place upgrade and launch passed from $version. Application-specific retained data requires the separate checklist."
    Invoke-Adb uninstall $package | Out-Host
}
