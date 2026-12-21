#!/usr/bin/env python3
"""Контраст пар «текст / фон» по токенам дизайн-системы в светлой и тёмной теме: WCAG 2 и APCA (|Lc|).

Цвета берутся из design/design-system/tokens/colors.css (`:root` — светлая, `[data-theme="dark"]` — тёмная),
var() раскрываются, #RRGGBBAA смешивается с фоном (фон с альфой — с --background-page-primary).
Значение пары — имя токена без `--` или hex.

    contrast.py                                   ключевые пары кита
    contrast.py foreground-on-dark-secondary-default:background-surface-card  '#FFFFFF:brand-primary-default'
    contrast.py --role secondary <пары>           порог роли: body (по умолчанию) | secondary | large | ui

Пороги (principles.md → «Контраст»): body — WCAG 4.5, цель Lc 75; secondary — 4.5, цель Lc 60; large (≥ 24 px или
≥ 19 px bold, числа Accent/Title) — 3.0, цель Lc 45; ui (иконки, обводки полей, фокус) — 3.0, цель Lc 30.
WCAG — гейт (выход 1, если хоть одна пара ниже), APCA — цель: «Lc ниже цели» — находка P2 или вопрос к foundation.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve()
while ROOT != ROOT.parent and not (ROOT / "design" / "design-system").is_dir():
    ROOT = ROOT.parent
CSS = ROOT / "design" / "design-system" / "tokens" / "colors.css"
PAGE = "background-page-primary"
LIMITS = {"body": (4.5, 75), "secondary": (4.5, 60), "large": (3.0, 45), "ui": (3.0, 30)}
DEFAULT_PAIRS = [
    ("foreground-on-dark-primary-default", "background-page-primary", "body"),
    ("foreground-on-dark-primary-default", "background-surface-card", "body"),
    ("foreground-on-dark-secondary-default", "background-page-primary", "secondary"),
    ("foreground-on-dark-secondary-default", "background-surface-card", "secondary"),
    ("foreground-on-light-primary-default", "background-surface-primary", "body"),
    ("on-brand", "brand-primary-default", "body"),
    ("brand-primary-default", "background-page-primary", "ui"),
    ("error-default", "background-surface-card", "secondary"),
    ("success-default", "background-surface-card", "ui"),
    ("warning-default", "background-surface-card", "ui"),
]


def blocks(text):
    out = {}
    for sel, body in re.findall(r"(:root|\[data-theme=\"dark\"\])\s*\{(.*?)\n\}", text, re.S):
        decl = dict(re.findall(r"--([\w-]+)\s*:\s*([^;]+);", re.sub(r"/\*.*?\*/", "", body, flags=re.S)))
        out["light" if sel == ":root" else "dark"] = decl
    out["dark"] = {**out["light"], **out.get("dark", {})}
    return out


def resolve(theme, name, depth=0):
    v = theme.get(name, name).strip()
    m = re.fullmatch(r"var\(--([\w-]+)\)", v)
    if m and depth < 10:
        return resolve(theme, m.group(1), depth + 1)
    if not re.fullmatch(r"#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?", v):
        raise ValueError(f"{name}: не hex ({v}) — укажи hex или другой токен")
    return v


def rgb(h, under=None):
    h = h.lstrip("#")
    c = [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    a = int(h[6:8], 16) / 255 if len(h) == 8 else 1
    return [x * a + y * (1 - a) for x, y in zip(c, under)] if a < 1 and under else c


def wcag(t, b):
    def lum(c):
        c = [x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c]
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]
    hi, lo = sorted([lum(t), lum(b)], reverse=True)
    return (hi + 0.05) / (lo + 0.05)


def apca(t, b):  # APCA-W3 0.0.98G
    y = lambda c: 0.2126729 * c[0] ** 2.4 + 0.7151522 * c[1] ** 2.4 + 0.0721750 * c[2] ** 2.4
    f = lambda v: v if v >= 0.022 else v + (0.022 - v) ** 1.414
    yt, yb = f(y(t)), f(y(b))
    if abs(yb - yt) < 0.0005:
        return 0.0
    s = (yb ** 0.56 - yt ** 0.57) * 1.14 if yb > yt else (yb ** 0.65 - yt ** 0.62) * 1.14
    return 0.0 if abs(s) < 0.1 else abs(s) * 100 - 2.7


def main(argv):
    role = "body"
    if "--role" in argv:
        i = argv.index("--role")
        role = argv[i + 1]
        del argv[i:i + 2]
    pairs = [(*a.split(":", 1), role) for a in argv] if argv else DEFAULT_PAIRS
    themes = blocks(CSS.read_text(encoding="utf-8"))
    bad = 0
    print(f"{'текст':40} {'фон':32} {'тема':5} {'WCAG':>6} {'Lc':>4}  порог")
    for fg, bg, r in pairs:
        need_w, need_l = LIMITS[r]
        for name, th in themes.items():
            page = rgb(resolve(th, PAGE))
            b = rgb(resolve(th, bg.lstrip("-")), page)
            t = rgb(resolve(th, fg.lstrip("-")), b)
            w, lc = wcag(t, b), apca(t, b)
            ok = w >= need_w
            bad += not ok
            verdict = "НЕТ" if not ok else "ок" if lc >= need_l else "ок, Lc ниже цели"
            print(f"{fg:40} {bg:32} {name:5} {w:6.2f} {lc:4.0f}  {r} {need_w}/{need_l} {verdict}")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
