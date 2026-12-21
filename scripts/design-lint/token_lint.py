#!/usr/bin/env python3
"""Линт токенов дизайн-системы в макетах design/features/** и design/components/**.

Ищет в *.html (в т.ч. *.dc.html), *.jsx, *.js, *.css обходы токенов design/design-system/tokens/*.css:
  color      — hex / rgb() / rgba() / hsl() / hsla() цвета мимо var(--…);
  font_size  — число в font-size / fontSize и px-размер в шорткате font: (шкала --t-*-size);
  radius     — border-radius / borderRadius числом (токены --radius-*, --r-*-radius); 0, %, inherit/none — можно.
Сгенерированное не проверяется: support.js (dc-runtime), offline.js (offline_bundle), файлы с пометкой
GENERATED в первых строках, .shots/, res/.

Baseline — число находок каждого правила по файлу (scripts/design-lint/baseline.json). Проверка падает (exit 1),
только если в файле находок правила стало больше, и печатает их строки с подсказкой ближайшего токена.

  scripts/design-lint/token_lint.py                 сравнить с baseline (pre-commit хук token-lint)
  scripts/design-lint/token_lint.py <файлы>         только эти файлы против их строк baseline
  scripts/design-lint/token_lint.py --all [файлы]   все находки без сравнения
  scripts/design-lint/token_lint.py --baseline      перезаписать baseline текущим состоянием (только осознанно)
Правила и исправление — docs/code-quality.md → «Токены в макетах».
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BASELINE = Path("scripts/design-lint/baseline.json")
TOKENS = Path("design/design-system/tokens")
SCOPES = (Path("design/features"), Path("design/components"))
EXTENSIONS = {".html", ".jsx", ".js", ".css"}
EXCLUDED_DIRS = {".shots", "res", "node_modules"}
EXCLUDED_FILES = {"support.js", "offline.js", "_ds_bundle.js"}
GENERATED_MARK = re.compile(r"GENERATED|do not edit", re.I)

RE_HEX = re.compile(r"(?<![&\w])#([0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3,4})\b")
RE_FUNC_COLOR = re.compile(r"\b(?:rgba?|hsla?)\(\s*[^)]*\)")
RE_VAR_FALLBACK = re.compile(r"var\(\s*--[\w-]+\s*,[^)]*\)")
RE_FONT_SIZE = re.compile(r"(?:font-size\s*:\s*|fontSize\s*:\s*['\"]?)(\d+(?:\.\d+)?)(?:px)?(?![\w.%])")
RE_FONT_SHORTHAND = re.compile(r"(?<![\w-])font\s*:\s*['\"`]?[^;'\"`}\n]*?(?<![\w.-])(\d+(?:\.\d+)?)px")
RE_RADIUS = re.compile(r"(?:border(?:-[a-z]+)*-radius\s*:|border\w*Radius\s*:)\s*([^;,}\n]+)")
RE_RADIUS_OK = re.compile(r"0(?:px)?|\d+(?:\.\d+)?%|inherit|initial|none|unset")
RE_CSS_TOKEN = re.compile(r"(--[\w-]+)\s*:\s*([^;]+);")
PILL_PX = 100
HINT_SKIP = re.compile(r"^--(?:p-|seed$)")


def tokens(root: Path | None = None) -> dict[str, str]:
    """Токены светлой темы: первое объявление каждой переменной в tokens/*.css (:root идёт раньше dark)."""
    result: dict[str, str] = {}
    for css in sorted(((root or ROOT) / TOKENS).glob("*.css")):
        text = re.sub(r"/\*.*?\*/", "", css.read_text(encoding="utf-8"), flags=re.S)
        for name, value in RE_CSS_TOKEN.findall(text):
            result.setdefault(name, value.strip())
    return result


def _px(value: str) -> float | None:
    m = re.fullmatch(r"(\d+(?:\.\d+)?)(?:px)?", value.strip())
    return float(m.group(1)) if m else None


def _rgba(hex_value: str) -> tuple[int, int, int, int] | None:
    h = hex_value.lstrip("#")
    if len(h) in (3, 4):
        h = "".join(c * 2 for c in h)
    if len(h) == 6:
        h += "FF"
    if len(h) != 8:
        return None
    return tuple(int(h[i:i + 2], 16) for i in range(0, 8, 2))


def _nearest_px(value: float, table: dict[str, float]) -> str | None:
    if not table:
        return None
    name = min(table, key=lambda n: (abs(table[n] - value), n))
    return f"{'' if table[name] == value else '≈ '}var({name}) ({table[name]:g}px)"


def _nearest_color(hex_value: str, table: dict[str, tuple[int, ...]]) -> str | None:
    rgba = _rgba(hex_value)
    if rgba is None or not table:
        return None
    name = min(table, key=lambda n: (sum((a - b) ** 2 for a, b in zip(table[n], rgba)), n))
    return f"{'' if table[name] == rgba else '≈ '}var({name})"


class Linter:
    def __init__(self, root: Path | None = None):
        toks = {n: v for n, v in tokens(root).items() if not HINT_SKIP.match(n)}
        self.font_sizes = {n: v for n, raw in toks.items()
                           if n.startswith("--t-") and n.endswith("-size") and (v := _px(raw)) is not None}
        self.radii = {n: v for n, raw in toks.items()
                      if (n.startswith("--radius-") or n.endswith("-radius")) and (v := _px(raw)) is not None}
        self.colors = {n: rgba for n, raw in toks.items()
                       if raw.startswith("#") and (rgba := _rgba(raw.split()[0])) is not None}

    def lint_line(self, line: str) -> list[tuple[str, str, str]]:
        """[(правило, что, подсказка)]"""
        found: list[tuple[str, str, str]] = []
        if line.strip().startswith(("//", "/*", "*", "<!--")):
            return found
        scan = RE_VAR_FALLBACK.sub("var()", line)
        for m in RE_HEX.finditer(scan):
            hint = _nearest_color(m.group(0), self.colors) or "цветовой токен"
            found.append(("color", f"цвет {m.group(0)}", hint))
        for m in RE_FUNC_COLOR.finditer(scan):
            found.append(("color", f"цвет {m.group(0)}", "цветовой токен (прозрачность — семантический токен)"))
        for m in [*RE_FONT_SIZE.finditer(line), *RE_FONT_SHORTHAND.finditer(line)]:
            hint = _nearest_px(float(m.group(1)), self.font_sizes) or "стиль шкалы --t-*-size"
            found.append(("font_size", f"font-size {m.group(1)}px", hint))
        for m in RE_RADIUS.finditer(line):
            value = m.group(1).strip().strip("'\"` ")
            if "var(--" in value or RE_RADIUS_OK.fullmatch(value):
                continue
            px = _px(value)
            if px is not None and px >= PILL_PX:
                hint = "var(--radius-full) / var(--r-round-radius)"
            else:
                hint = _nearest_px(px, self.radii) if px is not None else None
            found.append(("radius", f"радиус {value}", hint or "var(--r-*-radius) / var(--radius-*)"))
        return found

    def lint_file(self, path: Path) -> list[dict]:
        findings = []
        for no, line in enumerate(path.read_text(encoding="utf-8", errors="replace").splitlines(), 1):
            for rule, what, hint in self.lint_line(line):
                findings.append({"line": no, "rule": rule, "what": what, "hint": hint})
        return findings


def in_scope(rel: Path) -> bool:
    return (any(rel.parts[:len(s.parts)] == s.parts for s in SCOPES)
            and rel.suffix in EXTENSIONS
            and rel.name not in EXCLUDED_FILES
            and not any(part in EXCLUDED_DIRS for part in rel.parts[:-1]))


def is_generated(path: Path) -> bool:
    with path.open(encoding="utf-8", errors="replace") as f:
        head = "".join(f.readline() for _ in range(3))
    return bool(GENERATED_MARK.search(head))


def iter_files(paths: list[str] | None = None):
    if paths:
        candidates = [(ROOT / p).resolve() for p in paths]
    else:
        candidates = [p for s in SCOPES if (ROOT / s).is_dir() for p in sorted((ROOT / s).rglob("*"))]
    for path in candidates:
        if not path.is_file():
            continue
        try:
            rel = path.relative_to(ROOT)
        except ValueError:
            continue
        if in_scope(rel) and not is_generated(path):
            yield path, rel


def collect(paths: list[str] | None = None) -> dict[str, list[dict]]:
    linter = Linter()
    result = {}
    for path, rel in iter_files(paths):
        findings = linter.lint_file(path)
        if findings:
            result[rel.as_posix()] = findings
    return result


def counts(findings: dict[str, list[dict]]) -> dict[str, dict[str, int]]:
    return {f: dict(sorted(Counter(x["rule"] for x in items).items())) for f, items in sorted(findings.items())}


def regressions(findings: dict[str, list[dict]], baseline: dict) -> list[tuple[str, str, int, int]]:
    """[(файл, правило, было, стало)] там, где находок стало больше, чем в baseline."""
    out = []
    for f, per_rule in counts(findings).items():
        for rule, n in per_rule.items():
            allowed = baseline.get(f, {}).get(rule, 0)
            if n > allowed:
                out.append((f, rule, allowed, n))
    return out


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description="Линт токенов дизайн-системы в макетах design/features и design/components")
    ap.add_argument("paths", nargs="*", help="проверить только эти файлы (по умолчанию — все макеты)")
    ap.add_argument("--baseline", action="store_true", help="перезаписать baseline текущими находками")
    ap.add_argument("--all", action="store_true", help="напечатать все находки без сравнения")
    args = ap.parse_args(argv)

    if args.baseline and args.paths:
        ap.error("--baseline пишется только по всему дереву, без файлов")
    findings = collect(args.paths)
    total = sum(len(v) for v in findings.values())
    if args.baseline:
        (ROOT / BASELINE).write_text(json.dumps(counts(findings), ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
        print(f"token-lint: baseline — {total} находок в {len(findings)} файлах → {BASELINE.as_posix()}")
        return 0
    if args.all:
        for f, items in findings.items():
            for x in items:
                print(f"{f}:{x['line']} — {x['what']} — {x['hint']}")
        print(f"token-lint: всего {total}")
        return 0

    path = ROOT / BASELINE
    baseline = json.loads(path.read_text(encoding="utf-8")) if path.is_file() else {}
    regs = regressions(findings, baseline)
    for f, rule, was, now in regs:
        print(f"{f}: {rule} {was} → {now} (+{now - was} сверх baseline)")
        for x in findings[f]:
            if x["rule"] == rule:
                print(f"  {f}:{x['line']} — {x['what']} — {x['hint']}")
    if regs:
        print("token-lint: замени значения токенами дизайн-системы (var(--…)); нужного токена нет — заведи его в "
              "design/design-system/tokens/*.css, а не литерал. См. docs/code-quality.md → «Токены в макетах».")
        return 1
    print(f"token-lint: новых нарушений нет (всего {total}, в пределах baseline)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
