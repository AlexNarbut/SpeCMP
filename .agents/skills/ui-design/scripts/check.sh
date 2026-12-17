#!/usr/bin/env bash
# Проверка макета в headless Chrome (file://): скриншоты, битые картинки, ошибки JS, прокликивание.
#   check.sh design/features/<фича>/<Экран>.dc.html [--click] [--max-clicks N] [--width W] [--out DIR]
# Playwright ставится один раз в .ai-design/tools/ (не в git); браузер — установленный Chrome.
set -euo pipefail
ROOT="$(git rev-parse --show-toplevel)"
TOOLS="$ROOT/.ai-design/tools"
if [ ! -d "$TOOLS/node_modules/playwright" ]; then
  mkdir -p "$TOOLS"
  (cd "$TOOLS" && npm init -y >/dev/null && PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1 npm i playwright >/dev/null)
fi
cd "$ROOT"
NODE_PATH="$TOOLS/node_modules" node "$(dirname "$0")/check-mockup.cjs" "$@"
