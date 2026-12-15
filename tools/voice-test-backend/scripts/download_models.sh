#!/usr/bin/env bash
# Models are data: they live in models/ (or $VOICE_MODELS_DIR) and are not committed.
#   gigaam/  GigaAM-v4 RNNT (~490 MB, Sber CDN, MIT)
#   llm/     T-lite-it-2.1 Q4_K_M GGUF (~5.0 GB, t-tech/T-lite-it-2.1-GGUF, Apache 2.0)
# Silero VAD ships inside the silero-vad pip package. Files already in place are reused (GGUF sha256 is checked).
set -euo pipefail
cd "$(dirname "$0")/.."

MODELS=${VOICE_MODELS_DIR:-models}
GGUF_URL=https://huggingface.co/t-tech/T-lite-it-2.1-GGUF/resolve/main/T-lite-it-2.1-Q4_K_M.gguf
GGUF_SHA256=68c75f5940c36baca18113058ad3d55f6d1d3e1123a8053bb4bba8481805c960
GGUF=$MODELS/llm/T-lite-it-2.1-Q4_K_M.gguf

mkdir -p "$MODELS/gigaam" "$MODELS/llm"
GIGAAM_DIR="$MODELS/gigaam" .venv/bin/python -c \
  "import os, gigaam; gigaam.load_model('v4_rnnt', download_root=os.environ['GIGAAM_DIR'], device='cpu')" \
  2>&1 | grep -v -i warning || true

if [ "${SKIP_LLM:-0}" != "1" ]; then
  if [ ! -f "$GGUF" ] || [ "$(shasum -a 256 "$GGUF" | cut -d' ' -f1)" != "$GGUF_SHA256" ]; then
    curl -L -C - -o "$GGUF" "$GGUF_URL"
    echo "$GGUF_SHA256  $GGUF" | shasum -a 256 -c -
  fi
fi
ls -lhL "$MODELS/gigaam" "$MODELS/llm"
