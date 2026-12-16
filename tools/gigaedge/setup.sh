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
for part in "${parts[@]}"; do [[ "$part" == tts ]] || include+=("$part/*"); done
base=$PWD
cache="$base/.cache"
sdk=2b6ffad3c4f07be7a1447f267c1e12009698c6eb
models=d73a095e41605a0c943b3058d37b63e62c77fb5f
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
    # The prebuilt runtime does not need protobuf or Boost for linking.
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
download() {
    HF_HUB_DISABLE_XET=1 HF_HUB_DISABLE_TELEMETRY=1 "$hf" download ai-sage/GigaEdge-Models \
        --revision "$models" --local-dir "$1" --max-workers 4 --include "${@:2}"
}
download models "${include[@]}"
if [[ " ${parts[*]} " == *' tts '* ]]; then
    # The voice is downloaded to original/ and packed to half the size into models/.
    if [[ -d models/tts/model && ! -f models/tts/model/compact.version && ! -d original/tts ]]; then
        mkdir -p original
        mv models/tts original/tts
    fi
    download original 'tts/*'
    if [[ ! -x "compact-env/$bin/python" ]]; then "$python" -m venv compact-env; fi
    "compact-env/$bin/python" -m pip install --quiet --disable-pip-version-check onnx==1.23.2 numpy
    mkdir -p models/tts
    "compact-env/$bin/python" "$base/compact-tts.py" original/tts/model models/tts/model
fi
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
