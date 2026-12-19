param([string] $Mirror = 'https://github.com/k2-fsa/sherpa-onnx/releases/download')

$ErrorActionPreference = 'Stop'
$catalog = Get-Content -Raw -LiteralPath "$PSScriptRoot/../../gradle/libs.versions.toml"
if ($catalog -notmatch '(?m)^sherpa-onnx = "([^"]+)"') { throw 'Missing sherpa-onnx version' }
$version = $Matches[1]
$repo = if ($env:MAVEN_LOCAL) { $env:MAVEN_LOCAL } else { "$HOME/.m2/repository" }

foreach ($line in Get-Content -LiteralPath "$PSScriptRoot/sherpa-artifacts.txt") {
    $artifact, $name, $type, $sha = $line.Split('|')
    $directory = "$repo/com/k2fsa/sherpa/onnx/$artifact/$version"
    $target = "$directory/$artifact-$version.$type"
    $pom = "$directory/$artifact-$version.pom"
    if ((Test-Path -LiteralPath $target) -and (Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash -eq $sha) {
        if (Test-Path -LiteralPath $pom) { continue }
    } else {
        [IO.Directory]::CreateDirectory($directory) | Out-Null
        $temp = "$target.$PID.tmp"
        try {
            $curl = (Get-Command curl -CommandType Application).Source
            & $curl -fsSL --retry 3 "$Mirror/v$version/$name-$version.$type" -o $temp
            if ($LASTEXITCODE -ne 0) { throw "Cannot download $artifact" }
            if ((Get-FileHash -LiteralPath $temp -Algorithm SHA256).Hash -ne $sha) { throw "SHA-256 mismatch: $artifact" }
            Move-Item -LiteralPath $temp -Destination $target -Force
        } finally {
            if (Test-Path -LiteralPath $temp) { Remove-Item -LiteralPath $temp }
        }
    }
    @"
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.k2fsa.sherpa.onnx</groupId>
  <artifactId>$artifact</artifactId>
  <version>$version</version>
  <packaging>$type</packaging>
  <licenses><license><name>Apache-2.0</name><url>https://github.com/k2-fsa/sherpa-onnx/blob/v$version/LICENSE</url></license></licenses>
</project>
"@ | Set-Content -LiteralPath $pom -Encoding Ascii
    Write-Host "Installed $artifact $version"
}
