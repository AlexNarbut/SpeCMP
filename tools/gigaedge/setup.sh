#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
case "${GIGA_EDGE_MODELS:-all}" in
    all) parts=(tts asr eou) ;;
    tts) parts=(tts) ;;
    asr) parts=(asr eou) ;;
    *) echo "GIGA_EDGE_MODELS must be all, tts or asr" >&2; exit 1 ;;
esac
include=(LICENSE.txt)
for part in "${parts[@]}"; do include+=("$part/*"); done
base=$PWD
cache="$base/.cache"
sdk=2b6ffad3c4f07be7a1447f267c1e12009698c6eb
models=d73a095e41605a0c943b3058d37b63e62c77fb5f
ort=7a6cef6fe3672c5d59f1925e5f7c0a03dcfbc90e
source ort.sh
bin=bin
python=${PYTHON:-python3}
case "$(uname -s)" in
    Darwin) python=${PYTHON:-python3.12} ;;
    Linux) ;;
    MINGW*|MSYS*) bin=Scripts; python=${PYTHON:-python} ;;
    *) echo "Use macOS, Linux or Git Bash on Windows" >&2; exit 1 ;;
esac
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
    # The shared ORT wheel has no transitive link dependencies on protobuf or Boost.
    sed -i.bak -e '/find_package(boost_mp11 CONFIG REQUIRED)/d' -e '/find_package(Protobuf CONFIG REQUIRED)/d' \
        sdk/giga_edge/modules/model/CMakeLists.txt
    touch sdk/.prepared
fi

venv="$base/../voice-test-backend/.venv"
hf="$venv/$bin/hf"
if [[ ! -x "$hf" ]]; then
    venv="$cache/env"
    "$python" -m venv "$venv"
    "$venv/$bin/python" -m pip install 'huggingface_hub[cli]==0.36.0'
    hf="$venv/$bin/hf"
fi
if [[ $(uname -s) == Darwin && "${1:-}" != --prepare-only ]]; then
    lib=libonnxruntime.1.23.2.dylib
    if ! ls "$venv"/lib/python*/site-packages/onnxruntime/capi/"$lib" >/dev/null 2>&1; then
        runtime="$cache/env"
        "$python" -m venv "$runtime"
        "$runtime/bin/python" -m pip install 'onnxruntime==1.23.2'
    else
        runtime="$venv"
    fi
    cp "$runtime"/lib/python*/site-packages/onnxruntime/capi/"$lib" prefix/lib/
    for h in onnxruntime_c_api.h onnxruntime_ep_c_api.h onnxruntime_cxx_api.h onnxruntime_cxx_inline.h onnxruntime_float16.h; do
        dest=prefix/include/onnxruntime/$h
        if [[ ! -s "$dest" ]]; then
            curl -fsSL --retry 3 "https://raw.githubusercontent.com/intel/onnxruntime/$ort/include/onnxruntime/core/session/$h" -o "$dest.tmp"
            mv "$dest.tmp" "$dest"
        fi
    done
fi

HF_HUB_DISABLE_XET=1 HF_HUB_DISABLE_TELEMETRY=1 "$hf" download ai-sage/GigaEdge-Models \
    --revision "$models" --include "${include[@]}" --local-dir models --max-workers 4
# Each submodel runs as a standalone graph on the caller's thread.
for part in "${parts[@]}"; do
    dir="models/$part/model"
    { echo 'num_threads: 0'; cat "$dir/config.yaml"; } > "$dir/standalone.yaml"
done
downloads="$cache/sources"
if [[ "$bin" == Scripts ]]; then downloads=$(cygpath -m "$downloads"); fi
DOWNLOAD_DIRECTORY="$downloads" bash sdk/tools/scripts/download_dependencies.sh --no-common \
    --sdk-deps "audiofile jsoncpp yaml-cpp kissfft eigen"
if [[ "${1:-}" != --prepare-only ]]; then "$base/build-desktop.sh"; fi
