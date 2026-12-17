[CmdletBinding()]
param([Parameter(Mandatory)][string] $Serial)

$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$dir = Join-Path $repo '.gradle/v160-private-delivery/verified-v161-candidate'
$apk = Join-Path $dir 'WearCast-v1.6.1.apk'
$hash = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLowerInvariant()
if ((Get-Content -LiteralPath (Join-Path $dir 'SHA256SUMS.txt')) -cne "$hash  WearCast-v1.6.1.apk") {
    throw 'The verified private candidate checksum changed.'
}
$env:JAVA_HOME = 'C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot'
$signer = Join-Path $repo '.gradle/android-sdk/build-tools/35.0.0/apksigner.bat'
$signature = & $signer verify --print-certs $apk
if ($LASTEXITCODE -or $signature -notcontains 'Signer #1 certificate SHA-256 digest: 478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb') {
    throw 'The private candidate does not carry the permanent production certificate.'
}
$adb = Join-Path $repo '.gradle/android-sdk/platform-tools/adb.exe'
function Invoke-Device {
    $result = & $adb -s $Serial @args
    if ($LASTEXITCODE) { throw "ADB failed: $($args -join ' ') $($result -join ' ')" }
    return $result
}
if ($Serial -match '^emulator-' -or (Invoke-Device shell getprop ro.kernel.qemu) -eq '1' -or
    (Invoke-Device shell getprop ro.product.cpu.abilist) -notmatch '(^|,)arm64-v8a(,|$)') {
    throw 'Select the authorized physical ARM64 Android device.'
}
$app = 'com.wearcast.app'
$before = Invoke-Device shell dumpsys package $app
$originalVersion = ($before | Select-String '^\s*versionName=(.*)' | Select-Object -First 1).Matches.Groups[1].Value
$originalCode = ($before | Select-String '^\s*versionCode=(\d+)\s' | Select-Object -First 1).Matches.Groups[1].Value
$firstInstall = ($before | Select-String 'firstInstallTime=' | Select-Object -First 1).Line
if (-not $originalVersion -or -not $originalCode -or [int]$originalCode -ge 13 -or -not $firstInstall) {
    throw 'Keep a WearCast installation older than 1.6.1 (13) for the physical in-place upgrade check.'
}
$device = Invoke-Device shell getprop ro.product.model
$android = Invoke-Device shell getprop ro.build.version.release
$pageSize = Invoke-Device shell getconf PAGE_SIZE
Invoke-Device install -r $apk | Out-Host
$launch = Invoke-Device shell am start -W -n "$app/.MainActivity"
if ($launch -notcontains 'Status: ok') { throw 'Android did not report a successful WearCast launch.' }
$after = Invoke-Device shell dumpsys package $app
if (-not ($after -match '^\s*versionName=1\.6\.1\s*$') -or -not ($after -match '^\s*versionCode=13\s') -or
    ($after | Select-String 'firstInstallTime=' | Select-Object -First 1).Line.Trim() -ne $firstInstall.Trim()) {
    throw 'Installed version or install timestamp did not match the upgrade criteria.'
}
[pscustomobject]@{
    Device = $device
    Android = $android
    PageSize = $pageSize
    OriginalVersion = $originalVersion
    InstalledVersion = '1.6.1 (13)'
    SignedSha256 = $hash
    InPlaceInstallAndLaunch = 'PASS'
    Remaining = 'Verify the user-facing retention and feature checklist on this device.'
}
