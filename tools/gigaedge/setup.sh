#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
base=$PWD
cache="$base/.cache"
sdk=2b6ffad3c4f07be7a1447f267c1e12009698c6eb
source ort.sh
windows=0
case "$(uname -s)" in
    Darwin|Linux) ;;
    MINGW*|MSYS*) windows=1 ;;
    *) echo "Use macOS, Linux or Git Bash on Windows" >&2; exit 1 ;;
esac
./models.sh
mkdir -p "$cache"/{sources,prefix/include/onnxruntime,prefix/lib}
cd "$cache"
if [[ ! -f sdk.tar.gz ]]; then
    curl -fsSL --retry 3 "https://codeload.github.com/salute-developers/giga-edge-sdk/tar.gz/$sdk" -o sdk.tmp
    mv sdk.tmp sdk.tar.gz
fi
echo '4ad033e32a38a1a6250e5273239330315a2cf9f044559a0d3b80641e59b82990  sdk.tar.gz' | verify_sha256
if [[ ! -f sdk/.prepared ]]; then
    mkdir -p sdk
    tar -xzf sdk.tar.gz --strip-components=1 -C sdk
    # The prebuilt runtime does not need protobuf or Boost for linking.
    sed -i.bak -e '/find_package(boost_mp11 CONFIG REQUIRED)/d' -e '/find_package(Protobuf CONFIG REQUIRED)/d' \
        sdk/giga_edge/modules/model/CMakeLists.txt
    touch sdk/.prepared
fi

downloads="$cache/sources"
if [[ "$windows" == 1 ]]; then downloads=$(cygpath -m "$downloads"); fi
DOWNLOAD_DIRECTORY="$downloads" bash sdk/tools/scripts/download_dependencies.sh --no-common \
    --sdk-deps "audiofile jsoncpp yaml-cpp kissfft eigen"
if [[ "${1:-}" != --prepare-only ]]; then "$base/build-desktop.sh"; fi
