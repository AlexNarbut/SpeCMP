param([switch] $KeepExisting)

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath "$PSScriptRoot/../.."

function Toml([string]$key) {
    $line = Select-String -Path 'gradle/libs.versions.toml' -Pattern "^$key = " | Select-Object -First 1
    return ($line.Line -replace '.*= "(.*)"', '$1')
}

function Gradle([string[]]$tasks) {
    & .\gradlew.bat @tasks
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

function Copy-Package([string] $pattern) {
    $files = Get-ChildItem -File -Path $pattern
    if (-not $files) { throw "Missing build output: $pattern" }
    $files | Copy-Item -Destination $out
}

$versionName = Toml 'app-versionName'
$versionCode = Toml 'app-versionCode'
$out = "build/release/$versionName-$versionCode"
$skip = " $env:RELEASE_SKIP "

if (-not $KeepExisting -and (Test-Path $out)) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force -Path $out | Out-Null
Write-Host "== Release $versionName ($versionCode) -> $out"

if ($skip -notlike '* android *') {
    Write-Host '== Android'
    Gradle @(':androidApp:assembleGoogleRelease', ':androidApp:assembleHuaweiRelease', ':androidApp:bundleGoogleRelease')
    Copy-Package 'androidApp/build/outputs/apk/google/release/*.apk'
    Copy-Package 'androidApp/build/outputs/apk/huawei/release/*.apk'
    Copy-Package 'androidApp/build/outputs/bundle/googleRelease/*.aab'
}

if ($skip -notlike '* desktop *') {
    Write-Host '== Windows'
    Gradle @(':desktopApp:packageMsi', ':desktopApp:packageExe')
    Copy-Package 'desktopApp/build/compose/binaries/main/msi/*.msi'
    Copy-Package 'desktopApp/build/compose/binaries/main/exe/*.exe'
}

Write-Host "== Done: $out"
Get-ChildItem $out
