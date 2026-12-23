#!/usr/bin/env pwsh
<#
.SYNOPSIS
  Build a signed Terraria Editor APK using only the Android SDK command-line tools and a JDK.

.DESCRIPTION
  No Gradle or network access is needed by this script. It compiles resources,
  Java sources, DEX, packages assets, zipaligns and signs the APK.

  Optional environment variables:
    ANDROID_SDK_ROOT          Android SDK path (otherwise auto-detected)
    JAVA_HOME                 JDK 17+ path (otherwise javac/keytool from PATH)
    TERRARIA_EDITOR_KEYSTORE  Existing JKS/P12 signing key
    TERRARIA_EDITOR_KS_PASS   Keystore password
    TERRARIA_EDITOR_KEY_PASS  Key password (defaults to the keystore password)
    TERRARIA_EDITOR_KEY_ALIAS Key alias (default: terrariaeditor)

  Without a supplied keystore this script creates a local development key at
  .signing/terrariaeditor-local.jks (ignored by Git). Do not publish that key for
  a production/Play Store release; supply your own key through the variables above.
#>
[CmdletBinding()]
param(
    [string]$SdkRoot = $env:ANDROID_SDK_ROOT,
    [string]$VersionName = '0.1',
    [int]$VersionCode = 3,
    [string]$Configuration = 'Release'
)

# Native compiler/build tools write progress notes to stderr. Keep those from
# being promoted to terminating PowerShell errors; every tool exit code is
# checked explicitly below instead.
$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location -LiteralPath $root

function Resolve-Tool([string]$baseDir, [string]$name) {
    foreach ($candidate in @((Join-Path $baseDir $name), (Join-Path $baseDir "$name.bat"), (Join-Path $baseDir "$name.exe"))) {
        if (Test-Path -LiteralPath $candidate) { return $candidate }
    }
    throw "找不到构建工具：$name（目录：$baseDir）"
}

if (-not $SdkRoot) {
    $sdkCandidates = @(
        (Join-Path (Split-Path -Parent $root) '.tools\android-sdk'),
        (Join-Path $env:LOCALAPPDATA 'Android\Sdk')
    )
    $SdkRoot = $sdkCandidates | Where-Object { Test-Path -LiteralPath (Join-Path $_ 'platforms') } | Select-Object -First 1
}
if (-not $SdkRoot -or -not (Test-Path -LiteralPath (Join-Path $SdkRoot 'platforms'))) {
    throw '找不到 Android SDK。请安装 command-line tools、platforms;android-35、build-tools;35.0.0，或设置 ANDROID_SDK_ROOT。'
}
$SdkRoot = (Resolve-Path -LiteralPath $SdkRoot).Path

$platformDir = Get-ChildItem -LiteralPath (Join-Path $SdkRoot 'platforms') -Directory |
    Where-Object Name -Match '^android-\d+$' |
    Sort-Object { [int]($_.Name -replace '^android-', '') } -Descending |
    Select-Object -First 1
if (-not $platformDir) { throw 'Android SDK 中没有已安装的 platform。' }
$androidJar = Join-Path $platformDir.FullName 'android.jar'

$buildTools = Get-ChildItem -LiteralPath (Join-Path $SdkRoot 'build-tools') -Directory |
    Where-Object Name -Match '^\d+\.\d+\.\d+$' |
    Sort-Object { [version]$_.Name } -Descending |
    Select-Object -First 1
if (-not $buildTools) { throw 'Android SDK 中没有已安装的 build-tools。' }
$bt = $buildTools.FullName
$aapt2 = Resolve-Tool $bt 'aapt2'
$zipalign = Resolve-Tool $bt 'zipalign'
$d8 = Resolve-Tool $bt 'd8'
$apksigner = Resolve-Tool $bt 'apksigner'

$javac = 'javac'
$keytool = 'keytool'
if ($env:JAVA_HOME) {
    $javac = Join-Path $env:JAVA_HOME 'bin\javac.exe'
    $keytool = Join-Path $env:JAVA_HOME 'bin\keytool.exe'
    $env:Path = (Join-Path $env:JAVA_HOME 'bin') + [IO.Path]::PathSeparator + $env:Path
}
if (-not (Get-Command javac -ErrorAction SilentlyContinue) -and -not (Test-Path -LiteralPath $javac)) {
    throw '找不到 javac。请安装 JDK 17 或更高版本，并设置 JAVA_HOME 或 PATH。'
}

$appDir = Join-Path $root 'app'
$work = Join-Path $root 'build\android'
if (Test-Path -LiteralPath $work) {
    $resolvedWork = (Resolve-Path -LiteralPath $work).Path
    if (-not $resolvedWork.StartsWith($root + [IO.Path]::DirectorySeparatorChar)) {
        throw "拒绝清理工作区之外的构建目录：$resolvedWork"
    }
    Remove-Item -LiteralPath $resolvedWork -Recurse -Force
}
New-Item -ItemType Directory -Force -Path $work, (Join-Path $work 'gen'), (Join-Path $work 'classes'), (Join-Path $work 'dex') | Out-Null
$dist = Join-Path $root 'dist'
New-Item -ItemType Directory -Force -Path $dist | Out-Null
$outApk = Join-Path $dist "TerrariaEditor-$VersionName.apk"

Write-Host '==> 1/6 Compiling Android resources'
$resZip = Join-Path $work 'resources.zip'
& $aapt2 compile --dir (Join-Path $appDir 'res') -o $resZip
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile 失败（$LASTEXITCODE）" }

$baseApk = Join-Path $work 'base.apk'
$manifest = Join-Path $appDir 'AndroidManifest.xml'
$assets = Join-Path $appDir 'assets'
& $aapt2 link -o $baseApk -I $androidJar --manifest $manifest -A $assets --java (Join-Path $work 'gen') `
    --min-sdk-version 26 --target-sdk-version 34 --version-code $VersionCode --version-name $VersionName `
    --auto-add-overlay $resZip
if ($LASTEXITCODE -ne 0) { throw "aapt2 link 失败（$LASTEXITCODE）" }

Write-Host '==> 2/6 Compiling Java sources'
$javaSources = @()
$javaSources += Get-ChildItem -LiteralPath (Join-Path $appDir 'src') -Recurse -File -Filter '*.java' | ForEach-Object FullName
$javaSources += Get-ChildItem -LiteralPath (Join-Path $work 'gen') -Recurse -File -Filter '*.java' | ForEach-Object FullName
$libJars = @(Get-ChildItem -LiteralPath (Join-Path $appDir 'libs') -File -Filter '*.jar' -ErrorAction SilentlyContinue | ForEach-Object FullName)
$compileClasspath = $androidJar
if ($libJars.Count -gt 0) {
    $compileClasspath = $compileClasspath + [IO.Path]::PathSeparator + ($libJars -join [IO.Path]::PathSeparator)
}
$debugFlag = if ($Configuration -eq 'Debug') { @('-g') } else { @() }
& $javac -encoding UTF-8 -source 11 -target 11 -nowarn -Xlint:-options @debugFlag -classpath $compileClasspath -d (Join-Path $work 'classes') @javaSources 2>$null
if ($LASTEXITCODE -ne 0) { throw "javac 失败（$LASTEXITCODE）" }

Write-Host '==> 3/6 Dexing classes'
$classFiles = @(Get-ChildItem -LiteralPath (Join-Path $work 'classes') -Recurse -File -Filter '*.class' | ForEach-Object FullName)
& $d8 --release --lib $androidJar --min-api 26 --output (Join-Path $work 'dex') @classFiles @libJars
if ($LASTEXITCODE -ne 0) { throw "d8 失败（$LASTEXITCODE）" }
$dexFiles = @(Get-ChildItem -LiteralPath (Join-Path $work 'dex') -File -Filter '*.dex' | ForEach-Object FullName)
if ($dexFiles.Count -eq 0) { throw 'd8 没有生成 classes.dex。' }

Write-Host '==> 4/6 Packaging APK'
$unaligned = Join-Path $work 'unaligned.apk'
Copy-Item -LiteralPath $baseApk -Destination $unaligned -Force
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($unaligned, [System.IO.Compression.ZipArchiveMode]::Update)
try {
    foreach ($dex in $dexFiles) {
        $entryName = Split-Path -Leaf $dex
        if ($zip.GetEntry($entryName)) { $zip.GetEntry($entryName).Delete() }
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
            $zip, $dex, $entryName, [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
    }
} finally { $zip.Dispose() }
$aligned = Join-Path $work 'aligned.apk'
& $zipalign -f -p 4 $unaligned $aligned
if ($LASTEXITCODE -ne 0) { throw "zipalign 失败（$LASTEXITCODE）" }

Write-Host '==> 5/6 Signing APK'
$ksPass = $env:TERRARIA_EDITOR_KS_PASS
$keyPass = $env:TERRARIA_EDITOR_KEY_PASS
$alias = if ($env:TERRARIA_EDITOR_KEY_ALIAS) { $env:TERRARIA_EDITOR_KEY_ALIAS } else { 'terrariaeditor' }
$keystore = $env:TERRARIA_EDITOR_KEYSTORE
if (-not $keystore) {
    $signingDir = Join-Path $root '.signing'
    New-Item -ItemType Directory -Force -Path $signingDir | Out-Null
    $keystore = Join-Path $signingDir 'terrariaeditor-local.jks'
    if (-not $ksPass) { $ksPass = 'terraria-editor-local' }
    if (-not $keyPass) { $keyPass = $ksPass }
    if (-not (Test-Path -LiteralPath $keystore)) {
        Write-Host '    Creating local development keystore (not for Play Store distribution)'
        $keytoolLog = Join-Path $work 'keytool.log'
        & $keytool -genkeypair -v -keystore $keystore -storepass $ksPass -keypass $keyPass -alias $alias `
            -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Terraria Editor, OU=Local Build, O=Awake1mg, L=Local, ST=Local, C=CN' 2>$keytoolLog | Out-Null
        if ($LASTEXITCODE -ne 0) { throw 'keytool 生成签名密钥失败。' }
    }
}
if (-not $ksPass -or -not $keyPass) { throw '请设置 TERRARIA_EDITOR_KS_PASS 与 TERRARIA_EDITOR_KEY_PASS（使用已有 keystore 时）。' }
if (Test-Path -LiteralPath $outApk) { Remove-Item -LiteralPath $outApk -Force }
& $apksigner sign --ks $keystore --ks-key-alias $alias --ks-pass "pass:$ksPass" --key-pass "pass:$keyPass" --out $outApk $aligned
if ($LASTEXITCODE -ne 0) { throw "apksigner 签名失败（$LASTEXITCODE）" }

Write-Host '==> 6/6 Verifying signature and package'
& $apksigner verify --verbose --print-certs $outApk
if ($LASTEXITCODE -ne 0) { throw "APK 签名校验失败（$LASTEXITCODE）" }
& $zipalign -c -v 4 $outApk | Select-Object -Last 2
if ($LASTEXITCODE -ne 0) { throw "APK zipalign 校验失败（$LASTEXITCODE）" }
$apkInfo = Get-Item -LiteralPath $outApk
$sha = (Get-FileHash -Algorithm SHA256 -LiteralPath $outApk).Hash.ToLowerInvariant()
Write-Host ""
Write-Host "APK:      $($apkInfo.FullName)"
Write-Host "Size:     $($apkInfo.Length) bytes"
Write-Host "SHA-256:  $sha"
Write-Host "Android:  minSdk 26, targetSdk 34, compileSdk $($platformDir.Name)"
