# ASCII only: Windows PowerShell 5.1 reads a file without BOM in a legacy code page.
$ErrorActionPreference = 'Stop'

function Stop-Voice([string] $message) {
    [Console]::Error.WriteLine("voice: $message")
    exit 1
}

function Import-VisualStudio([bool] $required) {
    if (Get-Command cl.exe -ErrorAction SilentlyContinue) {
        # A 32-bit prompt builds a worker that does not match ONNX Runtime x64.
        if ($env:VSCMD_ARG_TGT_ARCH -eq 'x64') { return }
    }
    $vswhere = if (${env:ProgramFiles(x86)}) { Join-Path ${env:ProgramFiles(x86)} 'Microsoft Visual Studio/Installer/vswhere.exe' }
    $root = if ($vswhere -and (Test-Path $vswhere)) {
        & $vswhere -latest -products '*' -requires Microsoft.VisualStudio.Component.VC.Tools.x86.x64 -property installationPath |
            Select-Object -First 1
    }
    if (-not $root) {
        if (-not $required) { return }
        Stop-Voice 'Install Visual Studio or Build Tools with the "Desktop development with C++" workload'
    }
    $vars = Join-Path $root 'VC\Auxiliary\Build\vcvars64.bat'
    Write-Host "Visual Studio: $root"
    $lines = & $env:ComSpec /d /c call $vars '>nul' '&&' set
    if ($LASTEXITCODE -ne 0) { Stop-Voice "Cannot load $vars" }
    foreach ($line in $lines) {
        $name, $value = $line -split '=', 2
        if ($name) { Set-Item -LiteralPath "Env:$name" -Value $value }
    }
}

function Find-Python {
    $probe = 'import sys, venv; print(sys.executable if sys.version_info >= (3, 12) else str())'
    # Windows PowerShell turns stderr of a program into an exception under Stop.
    $ErrorActionPreference = 'Continue'
    $names = @()
    if ($env:PYTHON) { $names += , @($env:PYTHON) }
    $names += , @('py', '-3')
    $names += , @('python')
    $names += , @('python3')
    foreach ($name in $names) {
        if (-not (Get-Command $name[0] -ErrorAction SilentlyContinue)) { continue }
        $rest = @($name | Select-Object -Skip 1)
        # The "python" stub of Microsoft Store exists but fails and prints to stderr.
        $path = & $name[0] @rest -c $probe 2>$null | Select-Object -First 1
        if ($path) { return $path }
    }
    Stop-Voice 'Install Python 3.12+ from https://www.python.org/downloads/windows/ or set PYTHON to python.exe'
}

$command = @($args | Where-Object { $_ -notlike '-*' }) + 'desktop' | Select-Object -First 1
if ($command -eq 'help' -or $args -contains '--help' -or $args -contains '-h') {
    Write-Host 'Usage: voice.cmd [desktop|android|all|models|check] [--lab] [--force]'
    Write-Host 'Default: desktop TTS. --lab adds ASR and EOU. --force repacks TTS.'
    exit 0
}
if ($command -in 'desktop', 'all', 'android') { Import-VisualStudio ($command -ne 'android') }
$env:PYTHON = Find-Python
$env:PYTHONUTF8 = '1'
if (-not $env:ANDROID_HOME -and -not $env:ANDROID_SDK_ROOT -and $env:LOCALAPPDATA) {
    $sdk = Join-Path $env:LOCALAPPDATA 'Android/Sdk'
    if (Test-Path $sdk) { $env:ANDROID_HOME = $sdk }
}
& $env:PYTHON -B "$PSScriptRoot/windows.py" @args
exit $LASTEXITCODE
