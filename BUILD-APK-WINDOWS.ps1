$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $Root

# Detect the Android SDK robustly. Prefer the known user installation and
# reject short invalid values such as "E" that can pass Test-Path as a drive.
$sdkCandidates = @(
    'E:\AndroidSdk',
    (Join-Path $env:LOCALAPPDATA 'Android\Sdk'),
    $env:ANDROID_HOME,
    $env:ANDROID_SDK_ROOT
) | Where-Object { $_ -and $_.Trim() } |
    ForEach-Object { $_.Trim().Trim('"') } |
    Select-Object -Unique

$SdkRoot = $null
foreach ($candidate in $sdkCandidates) {
    if (Test-Path (Join-Path $candidate 'platforms')) {
        $SdkRoot = $candidate
        break
    }
}

if (-not $SdkRoot) {
    throw "Android SDK was not found. Expected E:\AndroidSdk or a valid ANDROID_HOME / ANDROID_SDK_ROOT containing a platforms folder."
}

$env:ANDROID_HOME = $SdkRoot
$env:ANDROID_SDK_ROOT = $SdkRoot
Write-Host "Android SDK: $env:ANDROID_HOME" -ForegroundColor Cyan

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw 'Java was not found. Configure JAVA_HOME / PATH to a JDK 17 or newer.'
}
java -version

Write-Host 'Running clean, unit tests, and assembleDebug...'
& "$Root\gradlew.bat" --no-daemon clean test assembleDebug
if ($LASTEXITCODE -ne 0) { throw "Gradle build failed with exit code $LASTEXITCODE" }

$BuiltApk = Join-Path $Root 'app\build\outputs\apk\debug\app-debug.apk'
if (-not (Test-Path $BuiltApk)) { throw "Build completed but APK was not found: $BuiltApk" }
if ((Get-Item $BuiltApk).Length -le 0) { throw 'The generated APK is empty.' }

$Deliverables = Join-Path $Root 'deliverables'
New-Item -ItemType Directory -Force -Path $Deliverables | Out-Null
$FinalApk = Join-Path $Deliverables 'NoobatYar-debug.apk'
Copy-Item $BuiltApk $FinalApk -Force
$Hash = (Get-FileHash $FinalApk -Algorithm SHA256).Hash
Set-Content -Path (Join-Path $Deliverables 'NoobatYar-debug.sha256') -Value "$Hash  NoobatYar-debug.apk" -Encoding ASCII
Write-Host ''
Write-Host "APK READY: $FinalApk" -ForegroundColor Green
Write-Host "SHA256: $Hash"
