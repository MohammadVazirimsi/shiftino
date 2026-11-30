param(
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$GradleArgs
)
$ErrorActionPreference = 'Stop'
$GradleVersion = '9.5.0'
$CacheRoot = Join-Path $env:USERPROFILE '.gradle\noobatyar-distributions'
$GradleHome = Join-Path $CacheRoot "gradle-$GradleVersion"
$GradleExe = Join-Path $GradleHome 'bin\gradle.bat'

if (-not (Test-Path $GradleExe)) {
    New-Item -ItemType Directory -Force -Path $CacheRoot | Out-Null
    $Zip = Join-Path $CacheRoot "gradle-$GradleVersion-bin.zip"
    $Url = "https://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip"
    Write-Host "Downloading Gradle $GradleVersion from the official Gradle distribution service..."
    Invoke-WebRequest -Uri $Url -OutFile $Zip
    Expand-Archive -Path $Zip -DestinationPath $CacheRoot -Force
}

if (-not (Test-Path $GradleExe)) { throw "Gradle executable was not found at $GradleExe" }
& $GradleExe @GradleArgs
exit $LASTEXITCODE
