#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
source ort.sh
base=$PWD
cd .cache
target=''
case "$(uname -s):$(uname -m)" in
    Darwin:*) ;;
    Linux:x86_64) target=linux_x86_64 ;;
    Linux:aarch64|Linux:arm64) target=linux_aarch64 ;;
    MINGW*:x86_64|MSYS*:x86_64) target=windows_x64 ;;
    *) echo "Unsupported desktop architecture" >&2; exit 1 ;;
esac
if [[ -n "$target" ]]; then ort_desktop "$target"; fi
cache=$PWD
if [[ "$target" == windows_x64 ]]; then
    cache=$(cygpath -m "$cache")
    base=$(cygpath -m "$base")
    export MSYS2_ARG_CONV_EXCL='-D'
    command -v cl.exe >/dev/null || { echo "Run Git Bash in x64 Native Tools for VS" >&2; exit 1; }
fi
cmake -G Ninja -S sdk/tools/dependencies -B deps -DBUILD_COMMON_DEPS=OFF \
    '-DSDK_DEPS=audiofile;jsoncpp;yaml-cpp;kissfft;eigen' -DDEPS_SOURCE_DIR="$cache/sources" \
    -DCMAKE_INSTALL_PREFIX="$cache/prefix" -DTARGET_OS="$target"
CMAKE_BUILD_PARALLEL_LEVEL=4 cmake --build deps --parallel 3
cmake -G Ninja -S "$base" -B native -DCMAKE_BUILD_TYPE=Release
cmake --build native --parallel "${VOICE_BUILD_JOBS:-5}" --target voice-worker
