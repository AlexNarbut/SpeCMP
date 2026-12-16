#!/usr/bin/env bash
# Downloads the speech models and packs the voice to half the size (compact-tts.py).
# Works offline and exits at once when the models of this revision are in place. --force repeats the packing.
set -euo pipefail
cd "$(dirname "$0")"
case "${GIGA_EDGE_MODELS:-all}" in
    all) parts=(tts asr eou) ;;
    tts) parts=(tts) ;;
    asr) parts=(asr eou) ;;
    *) echo "GIGA_EDGE_MODELS must be all, tts or asr" >&2; exit 1 ;;
esac
revision=d73a095e41605a0c943b3058d37b63e62c77fb5f
packages=(huggingface_hub==0.36.0 onnx==1.23.2 numpy)
# Windows consoles use a legacy code page.
export PYTHONUTF8=1
bin=bin
case "$(uname -s)" in MINGW*|MSYS*) bin=Scripts ;; esac
base=$PWD
mkdir -p .cache/models .cache/original
cd .cache

packer=$(git hash-object --no-filters "$base/compact-tts.py")
stamp() { if [[ "$1" == tts ]]; then echo "$revision $packer"; else echo "$revision"; fi; }
ready() {
    [[ "${force:-}" != 1 || "$1" != tts ]] && [[ -f "models/$1/model/standalone.yaml" && -f models/LICENSE.txt ]] \
        && [[ "$(cat "models/$1/.stamp" 2>/dev/null)" == "$(stamp "$1")" ]]
}
if [[ "${1:-}" == --force ]]; then force=1; fi
todo=()
for part in "${parts[@]}"; do ready "$part" || todo+=("$part"); done
if [[ ${#todo[@]} == 0 ]]; then echo "Speech models are ready: ${parts[*]}"; exit 0; fi

find_python() {
    local name
    for name in ${PYTHON:+"$PYTHON"} python3.12 python3.13 python3 python; do
        # On Windows "python" may be a stub of Microsoft Store: it exists but does not run.
        if "$name" -c 'import sys, venv; sys.exit(sys.version_info < (3, 12))' >/dev/null 2>&1; then
            echo "$name"
            return
        fi
    done
    echo "Install Python 3.12+ with venv or set PYTHON to its path" >&2
    return 1
}
if [[ "$(cat env/.packages 2>/dev/null)" != "${packages[*]}" ]] || ! "env/$bin/python" -c '' 2>/dev/null; then
    python=$(find_python)
    "$python" -m venv --clear env
    "env/$bin/python" -m pip install --quiet --disable-pip-version-check "${packages[@]}"
    echo "${packages[*]}" > env/.packages
fi
download() {
    HF_HUB_DISABLE_XET=1 HF_HUB_DISABLE_TELEMETRY=1 HF_HUB_DISABLE_SYMLINKS_WARNING=1 \
        "env/$bin/hf" download ai-sage/GigaEdge-Models --revision "$revision" --quiet \
        --local-dir "$1" --max-workers 4 --include "${@:2}"
}

download models LICENSE.txt
for part in "${todo[@]}"; do
    rm -f "models/$part/.stamp"
    echo "Downloading $part"
    if [[ "$part" == tts ]]; then
        download original 'tts/*'
        mkdir -p models/tts
        "env/$bin/python" "$base/compact-tts.py" original/tts/model models/tts/model
    else
        download models "$part/*"
    fi
    # Each submodel runs as a standalone graph on the caller's thread.
    { echo 'num_threads: 0'; cat "models/$part/model/config.yaml"; } > "models/$part/model/standalone.yaml"
    stamp "$part" > "models/$part/.stamp"
done
echo "Speech models are ready: ${parts[*]}"
