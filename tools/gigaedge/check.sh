#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"

python=${PYTHON:-python3}
case "$(uname -s)" in MINGW*|MSYS*) python=${PYTHON:-python} ;; esac
exec "$python" check.py "${GIGA_EDGE_MODELS:-all}"
