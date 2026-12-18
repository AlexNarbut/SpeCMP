$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath "$PSScriptRoot/../.."

$javac = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/javac' } else { 'javac' }
$version = & $javac -version
if ($LASTEXITCODE -ne 0 -or $version -notmatch '^javac (\d+)' -or [int]$Matches[1] -lt 17) {
    throw 'Install JDK 17+ and set JAVA_HOME'
}
if (-not (Test-Path local.properties)) { throw 'Missing local.properties in the project root' }
$properties = Get-Content -Raw local.properties
if (-not $env:ANDROID_HOME -and $properties -notmatch '(?m)^sdk\.dir=\S') {
    throw 'Set sdk.dir in local.properties or ANDROID_HOME'
}
if (-not $env:GITEA_USERNAME -and $properties -notmatch '(?m)^signing\.GITEA_USERNAME=\S') {
    Write-Warning 'No Gitea credentials. The alarmtrade SDK must be in mavenLocal.'
}
if ($env:BUILD_ANDROID -and $properties -notmatch '(?m)^release\.storePassword=\S') {
    Write-Warning 'No release.storePassword. The Android release will not be signed.'
}
& "$PSScriptRoot/../speech/publish_sherpa.ps1"
