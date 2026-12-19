@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "BUILD_ANDROID="
set "BUILD_DESKTOP="
set "AIZIP="

:parse
if "%~1"=="" goto select
if "%~1"=="--help" goto help
if "%~1"=="-h" goto help
if "%~1"=="--android" (
    set "BUILD_ANDROID=1"
) else if "%~1"=="--desktop" (
    set "BUILD_DESKTOP=1"
) else if "%~1"=="--all" (
    set "BUILD_ANDROID=1"
    set "BUILD_DESKTOP=1"
) else if "%~1"=="--ios" (
    echo Skipping iOS. It requires macOS. 1>&2
) else if "%~1"=="--aizip" (
    set "AIZIP=1"
) else (
    echo Unknown option: "%~1" 1>&2
    exit /b 1
)
shift /1
goto parse

:select
if not defined BUILD_ANDROID if not defined BUILD_DESKTOP (
    echo Select --android, --desktop or --all. 1>&2
    exit /b 1
)
set "RELEASE_SKIP="
set "VOICE_TARGET=all"
if not defined BUILD_ANDROID (
    set "RELEASE_SKIP=android"
    set "VOICE_TARGET=desktop"
)
if not defined BUILD_DESKTOP (
    set "RELEASE_SKIP=desktop"
    set "VOICE_TARGET=android"
)
pushd "%~dp0" || exit /b 1
call :build
set "result=%ERRORLEVEL%"
popd
exit /b %result%

:build
if not defined AIZIP if not exist "tools\gigaedge\.cache\models\tts\model\compact.version" (
    echo No packed voice model. Run deploy.bat again with --aizip. 1>&2
    exit /b 1
)
powershell -NoProfile -ExecutionPolicy Bypass -File "scripts\release\prepare-deploy.ps1"
if errorlevel 1 exit /b %ERRORLEVEL%
if defined AIZIP call "tools\gigaedge\voice.cmd" %VOICE_TARGET%
if errorlevel 1 exit /b %ERRORLEVEL%
powershell -NoProfile -ExecutionPolicy Bypass -File "scripts\release\release-all.ps1" -KeepExisting
exit /b %ERRORLEVEL%

:help
echo Usage: deploy.bat [--android] [--desktop] [--all] [--aizip]
echo   --android   Google and Huawei APKs, Google Play AAB
echo   --desktop   Windows EXE and MSI
echo   --all       Android and Windows
echo   --aizip     Download and pack speech models and build native libraries
echo First desktop build: deploy.bat --desktop --aizip
exit /b 0
