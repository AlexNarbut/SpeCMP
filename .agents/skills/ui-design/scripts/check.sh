#!/usr/bin/env bash
# Проверка макета в headless Chrome (file://). Подробности — шапка check-mockup.cjs.
#   check.sh <макет> [--click] [--max-clicks N] [--width W] [--out DIR]          обзор: ошибки, картинки, клики
#   check.sh <макет> [--state <имя|query>]… [--themes light,dark] [--window compact,landscape,medium,expanded]
#                    [--no-force-theme] [--full] [--gray] [--scale N] [--out DIR] снимки состояний + размерный гейт
# Вывод — .ai/output/ui-design/check/<макет>/. Playwright ставится один раз в .ai/output/ui-design/tools/ (не в git);
# браузер — установленный Chrome.
set -euo pipefail
ROOT="$(git rev-parse --show-toplevel)"
TOOLS="$ROOT/.ai/output/ui-design/tools"
if [ ! -d "$TOOLS/node_modules/playwright" ]; then
  mkdir -p "$TOOLS"
  (cd "$TOOLS" && npm init -y >/dev/null && PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1 npm i playwright >/dev/null)
fi
cd "$ROOT"
NODE_PATH="$TOOLS/node_modules" node "$(dirname "$0")/check-mockup.cjs" "$@"
