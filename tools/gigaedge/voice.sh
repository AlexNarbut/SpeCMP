#!/usr/bin/env bash
# Prepares the offline voice for a build with one command: download, packing, native library, check.
set -euo pipefail
cd "$(dirname "$0")"
usage() {
    cat <<'TEXT'
Usage: tools/gigaedge/voice.sh [command] [--lab] [--force]
On Windows: tools\gigaedge\voice.cmd [command] [--lab] [--force]

  desktop   models and voice-worker for this OS, then a check (default)
  android   models and libraries for arm64-v8a (GIGA_EDGE_ABI=x86_64 for an x64 emulator)
  ios       models and the static library, macOS only
  all       desktop and android, on macOS also ios
  models    only download and pack the models
  check     synthesize a phrase with both voices

  --lab     also speech recognition for the voice lab in debug builds
  --force   pack the voice again from the downloaded original
TEXT
}
command=desktop
lab=0
force=()
while [[ $# -gt 0 ]]; do
    case "$1" in
        desktop|android|ios|all|models|check) command=$1 ;;
        --lab) lab=1 ;;
        --force) force=(--force) ;;
        -h|--help|help) usage; exit 0 ;;
        *) echo "Unknown argument: $1" >&2; usage >&2; exit 1 ;;
    esac
    shift
done
os=$(uname -s)
if [[ "$command" == ios && "$os" != Darwin ]]; then echo "The iPhone library is built only on macOS" >&2; exit 1; fi
if [[ "$lab" == 1 ]]; then export GIGA_EDGE_MODELS=all; else export GIGA_EDGE_MODELS=${GIGA_EDGE_MODELS:-tts}; fi

need() {
    local tool missing=()
    for tool in "$@"; do command -v "$tool" >/dev/null 2>&1 || missing+=("$tool"); done
    if [[ ${#missing[@]} -gt 0 ]]; then echo "Install first: ${missing[*]} (docs/build.md)" >&2; exit 1; fi
}
if [[ "$command" == models ]]; then need git
elif [[ "$command" != check ]]; then need git curl unzip tar cmake ninja; fi

desktop() { ./setup.sh; ./check.sh; }
if [[ "$command" != check ]]; then ./models.sh ${force[@]+"${force[@]}"}; fi
case "$command" in
    desktop) desktop ;;
    android) ./setup-android.sh ;;
    ios) ./setup-ios.sh ;;
    check) ./check.sh ;;
    all)
        desktop
        ./setup-android.sh
        if [[ "$os" == Darwin ]]; then ./setup-ios.sh; fi
        ;;
esac
echo "Done: $command"
