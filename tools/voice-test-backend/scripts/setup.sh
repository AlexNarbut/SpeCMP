#!/usr/bin/env bash
# Creates .venv (Python 3.12), installs dependencies, llama.cpp and downloads the models (~5.5 GB).
#
#   scripts/setup.sh                         # download the models into models/
#   scripts/setup.sh --link-models <dir>     # reuse models downloaded elsewhere: symlink models -> <dir>
#   VOICE_MODELS_DIR=<dir> scripts/setup.sh  # keep the models in <dir> (export it for ./run.sh too)
#   scripts/setup.sh --no-models             # only .venv, dependencies and tools
set -euo pipefail
cd "$(dirname "$0")/.."

LINK=
MODELS=1
while [ $# -gt 0 ]; do
  case "$1" in
    --link-models)
      [ $# -ge 2 ] || { echo "--link-models needs a directory" >&2; exit 2; }
      LINK=$2
      shift
      ;;
    --no-models) MODELS=0 ;;
    -h | --help) sed -n '2,7p' "$0" | cut -c3-; exit 0 ;;
    *) echo "unknown option: $1 (see scripts/setup.sh --help)" >&2; exit 2 ;;
  esac
  shift
done

PY=${PYTHON:-$(command -v python3.12 || echo /opt/homebrew/bin/python3.12)}
if [ ! -x "$PY" ]; then
  echo "Python 3.12 not found at $PY: brew install python@3.12 (or PYTHON=/path/to/python3.12)" >&2
  exit 1
fi
if command -v brew >/dev/null; then
  command -v llama-server >/dev/null || brew install llama.cpp
  command -v ffmpeg >/dev/null || brew install ffmpeg
else
  command -v llama-server >/dev/null || echo "warning: no llama-server and no Homebrew: install llama.cpp yourself" >&2
fi

[ -d .venv ] || "$PY" -m venv .venv
.venv/bin/pip install -q --upgrade pip
.venv/bin/pip install -q -r requirements.txt

if [ -n "$LINK" ]; then
  target=$(cd "$LINK" && pwd)
  if [ -L models ]; then
    [ "$(readlink models)" = "$target" ] || { echo "models already links to $(readlink models)" >&2; exit 1; }
  elif [ -e models ]; then
    echo "models/ already exists: move it away or drop --link-models" >&2
    exit 1
  else
    ln -s "$target" models
    echo "models -> $target"
  fi
fi

if [ "$MODELS" = 1 ]; then
  scripts/download_models.sh
fi
