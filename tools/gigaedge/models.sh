#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export PYTHONUTF8=1
for python in ${PYTHON:+"$PYTHON"} python3.12 python3.13 python3 python; do
    if "$python" -c 'import sys, venv; sys.exit(sys.version_info < (3, 12))' >/dev/null 2>&1; then
        exec "$python" models.py "$@"
    fi
done
echo "Install Python 3.12+ with venv or set PYTHON to its path" >&2
exit 1
