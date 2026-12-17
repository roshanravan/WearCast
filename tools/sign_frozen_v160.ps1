[CmdletBinding(DefaultParameterSetName = 'Sign')]
param(
    [Parameter(Mandatory, ParameterSetName = 'Sign')][string] $Keystore,
    [Parameter(Mandatory, ParameterSetName = 'Sign')][string] $OutputDirectory,
    [Parameter(Mandatory, ParameterSetName = 'Verify')][string] $SignedApk,
    [Parameter(Mandatory, ParameterSetName = 'Preflight')][switch] $Preflight
)

$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$revision = '8791e62a45be7b0c5f0d156fbdc31805eb11dae9'
$expectedHash = 'ee171b3cf243c2c9b484c0aae8c83f218663902e25d14d08df05a2aea9375cb9'
$fingerprint = '478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb'
$unsigned = Join-Path $repo 'build/v1.6.0-rc-8791e62/WearCast-v1.6.0-github-unsigned.apk'
$tools = Join-Path $repo '.gradle/android-sdk/build-tools/35.0.0'
$env:JAVA_HOME = 'C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot'
$signer = Join-Path $tools 'apksigner.bat'
$aligner = Join-Path $tools 'zipalign.exe'
$badging = Join-Path $tools 'aapt.exe'

function Test-Package([string] $Path) {
    & $aligner -c -P 16 4 $Path
    if ($LASTEXITCODE) { throw 'APK ZIP alignment failed.' }
    $metadata = & $badging dump badging $Path
    if ($LASTEXITCODE -or -not ($metadata -match "^package: name='com\.wearcast\.app' versionCode='12' versionName='1\.6\.0'") -or
        -not ($metadata -match "uses-permission: name='android\.permission\.REQUEST_INSTALL_PACKAGES'")) {
        throw 'GitHub edition package verification failed.'
    }
    & python (Join-Path $repo 'tools/verify_native_alignment.py') $Path | Out-Host
    if ($LASTEXITCODE) { throw 'Native ELF alignment failed.' }
}

function Test-SignedPackage([string] $Path) {
    Test-Package $Path
    $verification = & $signer verify --verbose --print-certs $Path
    if ($LASTEXITCODE) { throw 'APK signature verification failed.' }
    $lines = @($verification | ForEach-Object { $_.Trim() })
    foreach ($line in @("Signer #1 certificate SHA-256 digest: $fingerprint", 'Number of signers: 1',
        'Verified using v2 scheme (APK Signature Scheme v2): true')) {
        if ($lines -cnotcontains $line) { throw "Missing required signing evidence: $line" }
    }
    # APK Signature Scheme v2 adds a signing block, not ZIP entries. Compare each file's uncompressed payload.
    $compare = @'
import hashlib, sys, zipfile
def payload(path):
    with zipfile.ZipFile(path) as apk:
        entries = apk.namelist()
        if len(entries) != len(set(entries)):
            raise ValueError("Duplicate APK entries")
        return {name: hashlib.sha256(apk.read(name)).digest() for name in entries}
if payload(sys.argv[1]) != payload(sys.argv[2]):
    sys.exit("Signed payload differs from the frozen unsigned APK.")
'@
    $compare | & python - $unsigned $Path
    if ($LASTEXITCODE) { throw 'Frozen payload verification failed.' }
    return $lines
}

if ((Get-FileHash -LiteralPath $unsigned -Algorithm SHA256).Hash -ine $expectedHash) {
    throw 'Unsigned APK does not match the frozen candidate hash.'
}
Test-Package $unsigned
if ($Preflight) {
    Write-Output "Verified unsigned input for $revision."
    return
}
if ($SignedApk) {
    Test-SignedPackage (Resolve-Path -LiteralPath $SignedApk).Path
    Get-FileHash -LiteralPath $SignedApk -Algorithm SHA256
    return
}

$key = (Resolve-Path -LiteralPath $Keystore).Path
$destination = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutputDirectory)
if (Test-Path -LiteralPath $destination) { throw 'Choose a new private output directory.' }
$staging = "$destination.pending-$([guid]::NewGuid().ToString('N'))"
New-Item -ItemType Directory -Path $staging | Out-Null
try {
    $signed = Join-Path $staging 'WearCast-v1.6.0.apk'
    & $signer sign --alignment-preserved --v1-signing-enabled false --v2-signing-enabled true `
        --v3-signing-enabled false --v4-signing-enabled false --ks $key --ks-key-alias wearcast --out $signed $unsigned
    if ($LASTEXITCODE) { throw 'Private signing failed.' }
    $signature = Test-SignedPackage $signed
    $hash = (Get-FileHash -LiteralPath $signed -Algorithm SHA256).Hash.ToLowerInvariant()
    "$hash  WearCast-v1.6.0.apk" | Set-Content -Encoding ascii (Join-Path $staging 'SHA256SUMS.txt')
    @('WearCast 1.6.0 (12)', "Source revision $revision", "Frozen unsigned SHA-256 $expectedHash",
        "Signed SHA-256 $hash", 'ZIP alignment, ELF alignment, package and frozen payload verified.') + $signature |
        Set-Content -Encoding utf8 (Join-Path $staging 'SIGNING-VERIFICATION.txt')
    Move-Item -LiteralPath $staging -Destination $destination
    Write-Output "Verified artifacts are in $destination"
} finally {
    if (Test-Path -LiteralPath $staging) {
        foreach ($file in @('WearCast-v1.6.0.apk', 'SHA256SUMS.txt', 'SIGNING-VERIFICATION.txt')) {
            $path = Join-Path $staging $file
            if (Test-Path -LiteralPath $path) { Remove-Item -LiteralPath $path }
        }
        Remove-Item -LiteralPath $staging
    }
}
