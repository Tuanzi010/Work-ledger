param(
    [string]$ApkPath = "",
    [string]$SdkRoot = $env:ANDROID_HOME
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($ApkPath)) {
    $ApkPath = Join-Path $root "app\build\outputs\apk\release\app-release.apk"
}
$ApkPath = [System.IO.Path]::GetFullPath($ApkPath)
if (-not (Test-Path -LiteralPath $ApkPath -PathType Leaf)) {
    throw "APK not found: $ApkPath"
}

if ([string]::IsNullOrWhiteSpace($SdkRoot)) {
    $localProperties = Join-Path $root "local.properties"
    if (Test-Path -LiteralPath $localProperties) {
        $sdkLine = Get-Content -LiteralPath $localProperties |
            Where-Object { $_ -match '^\s*sdk\.dir\s*=' } |
            Select-Object -First 1
        if ($sdkLine) {
            $SdkRoot = ($sdkLine -replace '^\s*sdk\.dir\s*=\s*', '').Trim()
            $SdkRoot = $SdkRoot -replace '\\', '\'
        }
    }
}
if ([string]::IsNullOrWhiteSpace($SdkRoot) -or -not (Test-Path -LiteralPath $SdkRoot)) {
    throw "Android SDK not found. Pass -SdkRoot or set ANDROID_HOME."
}

$verifyApkPath = $ApkPath
$temporaryApkPath = $null
if ($ApkPath -match '[^\x00-\x7F]') {
    # Android build-tools on Windows open APK paths with the ANSI code page.
    # Verify an identical temporary copy so Chinese release filenames remain supported.
    $temporaryApkPath = Join-Path ([IO.Path]::GetTempPath()) (
        "work-ledger-verify-" + [guid]::NewGuid().ToString("N") + ".apk"
    )
    Copy-Item -LiteralPath $ApkPath -Destination $temporaryApkPath
    $verifyApkPath = $temporaryApkPath
}

try {
$buildToolsRoot = Join-Path $SdkRoot "build-tools"
$buildTools = Get-ChildItem -LiteralPath $buildToolsRoot -Directory |
    Sort-Object {
        try { [version]$_.Name } catch { [version]"0.0" }
    } -Descending |
    Select-Object -First 1
if (-not $buildTools) {
    throw "No Android build-tools installation found under $buildToolsRoot"
}
$aapt = Join-Path $buildTools.FullName "aapt.exe"
$apksigner = Join-Path $buildTools.FullName "apksigner.bat"
if (-not (Test-Path -LiteralPath $aapt)) {
    throw "aapt.exe not found under $($buildTools.FullName)"
}
if (-not (Test-Path -LiteralPath $apksigner)) {
    throw "apksigner.bat not found under $($buildTools.FullName)"
}

$gradleFile = Join-Path $root "app\build.gradle.kts"
$gradleText = Get-Content -LiteralPath $gradleFile -Raw
$expectedCode = [regex]::Match($gradleText, "versionCode\s*=\s*(\d+)").Groups[1].Value
$expectedName = [regex]::Match($gradleText, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
if (-not $expectedCode -or -not $expectedName) {
    throw "Unable to read versionCode/versionName from $gradleFile"
}

$badgingOutput = & $aapt dump badging $verifyApkPath 2>&1
if ($LASTEXITCODE -ne 0) {
    throw "aapt dump badging failed"
}
$packageLine = $badgingOutput | Where-Object { $_ -match '^package:' } | Select-Object -First 1
$packageMatch = [regex]::Match(
    $packageLine,
    "name='([^']+)' versionCode='([^']+)' versionName='([^']+)'"
)
if (-not $packageMatch.Success) {
    throw "Unable to parse APK package metadata"
}
$packageName = $packageMatch.Groups[1].Value
$apkCode = $packageMatch.Groups[2].Value
$apkName = $packageMatch.Groups[3].Value
if ($packageName -ne "com.workledger.app") {
    throw "Unexpected package name: $packageName"
}
if ($apkCode -ne $expectedCode -or $apkName -ne $expectedName) {
    throw "APK version $apkName/$apkCode does not match source $expectedName/$expectedCode"
}

$internetPermission = $badgingOutput | Where-Object {
    $_ -match "uses-permission: name='android.permission.INTERNET'"
}
if ($internetPermission) {
    throw "APK unexpectedly requests android.permission.INTERNET"
}

$buildConfigPath = Join-Path $root `
    "app\build\generated\source\buildConfig\release\com\workledger\app\BuildConfig.java"
if (-not (Test-Path -LiteralPath $buildConfigPath)) {
    throw "Release BuildConfig not found: $buildConfigPath"
}
$buildConfigText = Get-Content -LiteralPath $buildConfigPath -Raw
foreach ($field in @("BUILD_TIMESTAMP_UTC", "BUILD_COMMIT_SHORT")) {
    if ($buildConfigText -notmatch [regex]::Escape($field)) {
        throw "Release BuildConfig missing $field"
    }
}

$signatureOutput = & $apksigner verify --verbose --print-certs $verifyApkPath 2>&1
if ($LASTEXITCODE -ne 0) {
    throw "APK signature verification failed"
}
$signatureText = $signatureOutput -join "`n"
$sha256 = (Get-FileHash -LiteralPath $ApkPath -Algorithm SHA256).Hash.ToLowerInvariant()

[pscustomobject]@{
    packageName = $packageName
    versionName = $apkName
    versionCode = [int]$apkCode
    buildTimestampUtc = [regex]::Match(
        $buildConfigText,
        'BUILD_TIMESTAMP_UTC\s*=\s*"([^"]+)"'
    ).Groups[1].Value
    buildCommitShort = [regex]::Match(
        $buildConfigText,
        'BUILD_COMMIT_SHORT\s*=\s*"([^"]+)"'
    ).Groups[1].Value
    internetPermission = $false
    signatureVerified = $signatureText -match "Verifies"
    sha256 = $sha256
    apk = $ApkPath
} | ConvertTo-Json
} finally {
    if ($temporaryApkPath -and (Test-Path -LiteralPath $temporaryApkPath)) {
        Remove-Item -LiteralPath $temporaryApkPath -Force
    }
}
