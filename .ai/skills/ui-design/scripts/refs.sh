#!/usr/bin/env bash
# DESIGN.md брендов из github.com/VoltAgent/awesome-design-md (MIT) → .ai/output/ui-design/refs/ (не в git).
#   refs.sh list [фильтр]     — бренды из коллекции
#   refs.sh get <бренд>...    — файлы бренда (DESIGN.md и превью, если есть) в .ai/output/ui-design/refs/<бренд>/
#   refs.sh update            — обновить кэш коллекции
set -euo pipefail

REPO_URL="https://github.com/VoltAgent/awesome-design-md.git"
ROOT="$(git rev-parse --show-toplevel)"
OUT="$ROOT/.ai/output/ui-design/refs"
CACHE="$OUT/.repo"

ensure_cache() {
    if [ ! -d "$CACHE/.git" ]; then
        mkdir -p "$OUT"
        git clone --quiet --depth 1 --filter=blob:none --sparse "$REPO_URL" "$CACHE"
        git -C "$CACHE" sparse-checkout set --no-cone /README.md /LICENSE
    fi
}

brands() {
    git -C "$CACHE" ls-tree --name-only HEAD design-md/ | sed 's|^design-md/||'
}

cmd="${1:-}"
[ $# -gt 0 ] && shift
case "$cmd" in
list)
    ensure_cache
    if [ $# -gt 0 ]; then brands | grep -i -- "$1" || true; else brands; fi
    ;;
get)
    [ $# -gt 0 ] || { echo "usage: refs.sh get <бренд>..." >&2; exit 2; }
    ensure_cache
    known="$(brands)"
    for b in "$@"; do
        if ! grep -qxF -- "$b" <<<"$known"; then
            echo "нет бренда '$b'; похожие:" >&2
            grep -i -- "${b%%.*}" <<<"$known" >&2 || true
            exit 1
        fi
    done
    git -C "$CACHE" sparse-checkout add $(printf '/design-md/%s/ ' "$@")
    for b in "$@"; do
        mkdir -p "$OUT/$b"
        cp "$CACHE/design-md/$b/"* "$OUT/$b/"
        echo "$OUT/$b/"
        ls "$OUT/$b"
    done
    ;;
update)
    ensure_cache
    git -C "$CACHE" pull --quiet --depth 1 --rebase
    echo "кэш обновлён: $(git -C "$CACHE" log -1 --format='%h %cs')"
    ;;
*)
    sed -n '2,5p' "$0" >&2
    exit 2
    ;;
esac
