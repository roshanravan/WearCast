[CmdletBinding()]
param(
    [Parameter(Mandatory)][string] $Archive
)

$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$dir = Join-Path $repo '.gradle/v160-private-delivery'
$openssl = 'C:/Program Files/Git/usr/bin/openssl.exe'
$env:JAVA_HOME = 'C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot'
$tools = Join-Path $repo '.gradle/android-sdk/build-tools/35.0.0'
$fingerprint = '478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb'
$destination = Join-Path $dir 'verified-v161-candidate'
if (Test-Path -LiteralPath $destination) { throw "Candidate already exists at $destination." }
$staging = Join-Path $dir ([guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $staging | Out-Null
try {
    $zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path -LiteralPath $Archive).Path)
    try {
        foreach ($name in @('password.sealed', 'WearCast-v1.6.1.apk.sealed', 'SIGNING-VERIFICATION.txt')) {
            $entry = $zip.GetEntry($name)
            if ($null -eq $entry) { throw "Archive is missing $name." }
            [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, (Join-Path $staging $name))
        }
    } finally { $zip.Dispose() }
    $secret = [Security.Cryptography.ProtectedData]::Unprotect(
        [IO.File]::ReadAllBytes((Join-Path $dir 'receiver.dpapi')),
        $null, [Security.Cryptography.DataProtectionScope]::CurrentUser)
    $rsa = [Security.Cryptography.RSA]::Create()
    try {
        $read = 0
        $rsa.ImportPkcs8PrivateKey($secret, [ref]$read)
        $password = $rsa.Decrypt([IO.File]::ReadAllBytes((Join-Path $staging 'password.sealed')),
            [Security.Cryptography.RSAEncryptionPadding]::OaepSHA256)
    } finally {
        [Array]::Clear($secret, 0, $secret.Length)
        $rsa.Dispose()
    }
    $apk = Join-Path $staging 'WearCast-v1.6.1.apk'
    try {
        # Ubuntu 24.04 OpenSSL 3.0 writes an eight-byte salt. Pass the runner's
        # newline bytes unchanged so Windows cannot append a carriage return.
        $info = [Diagnostics.ProcessStartInfo]::new($openssl)
        $info.UseShellExecute = $false
        $info.RedirectStandardInput = $true
        foreach ($argument in @('enc', '-d', '-aes-256-cbc', '-pbkdf2', '-iter', '200000', '-md', 'sha256',
            '-saltlen', '8', '-pass', 'stdin', '-in', (Join-Path $staging 'WearCast-v1.6.1.apk.sealed'), '-out', $apk)) {
            $info.ArgumentList.Add($argument)
        }
        $process = [Diagnostics.Process]::Start($info)
        try {
            $process.StandardInput.BaseStream.Write($password, 0, $password.Length)
            $process.StandardInput.Close()
            $process.WaitForExit()
            if ($process.ExitCode) { throw 'Could not decrypt the candidate.' }
        } finally { $process.Dispose() }
    } finally { [Array]::Clear($password, 0, $password.Length) }
    $report = Get-Content -LiteralPath (Join-Path $staging 'SIGNING-VERIFICATION.txt')
    $hash = (Get-FileHash -Algorithm SHA256 -LiteralPath $apk).Hash.ToLowerInvariant()
    if ($report -notcontains 'Frozen application revision 799c7abd4f4a0c5d3e6310023abac8764c8103ff' -or
        $report -notcontains "Signed APK SHA-256 $hash") { throw 'Candidate provenance or digest failed.' }
    $sig = & (Join-Path $tools 'apksigner.bat') verify --verbose --print-certs $apk
    if ($LASTEXITCODE -or $sig -notcontains "Signer #1 certificate SHA-256 digest: $fingerprint" -or
        $sig -notcontains 'Number of signers: 1' -or $sig -notcontains 'Verified using v2 scheme (APK Signature Scheme v2): true') {
        throw 'Unexpected production signature.'
    }
    $badge = & (Join-Path $tools 'aapt.exe') dump badging $apk
    if ($LASTEXITCODE -or -not ($badge -match "^package: name='com\.wearcast\.app' versionCode='13' versionName='1\.6\.1'")) {
        throw 'Unexpected APK identity.'
    }
    & (Join-Path $tools 'zipalign.exe') -c -P 16 4 $apk
    if ($LASTEXITCODE) { throw 'APK alignment failed.' }
    & python (Join-Path $repo 'tools/verify_native_alignment.py') $apk
    if ($LASTEXITCODE) { throw 'Native alignment failed.' }
    "$hash  WearCast-v1.6.1.apk" | Set-Content -Encoding ascii (Join-Path $staging 'SHA256SUMS.txt')
    New-Item -ItemType Directory -Path $destination | Out-Null
    foreach ($name in @('WearCast-v1.6.1.apk', 'SIGNING-VERIFICATION.txt', 'SHA256SUMS.txt')) {
        Move-Item -LiteralPath (Join-Path $staging $name) -Destination $destination
    }
    Write-Output "Verified private candidate: $destination"
} finally {
    foreach ($name in @('password.sealed', 'WearCast-v1.6.1.apk.sealed', 'SIGNING-VERIFICATION.txt', 'WearCast-v1.6.1.apk', 'SHA256SUMS.txt')) {
        $file = Join-Path $staging $name
        if (Test-Path -LiteralPath $file) { Remove-Item -LiteralPath $file }
    }
    Remove-Item -LiteralPath $staging
}
