#!/usr/bin/env python3
"""Иллюстрации состояний (пусто / ошибка / не найдено) из одного источника → JS для макетов, SVG по темам и Kotlin.

Источник истины — словарь SCENES ниже: сцены из примитивов на поле 112×84, цвета — только роли (ROLES), роли — формулы
над семантическими токенами design/design-system/tokens/colors.css. Макет получает CSS-переменные --art-* (color-mix над
var()), SVG — посчитанные hex светлой и тёмной темы, Kotlin (core/ui, CmpStateArt) — пути, роли и формулы ролей над
CmpTheme.colors: цвет считается во время выполнения, поэтому сцена следует пользовательской теме.
  scripts/state-art/state_art.py build           — правила стиля + перегенерировать design/res/illustrations/state/
                                                   и core/ui …/view/state/CmpStateArtScenes.kt
  scripts/state-art/state_art.py build --check   — упасть, если правила нарушены или вывод разошёлся с источником
                                                   (pre-commit хук state-art)
  scripts/state-art/state_art.py check           — правила стиля + отчёт контраста главного предмета по темам
Правила стиля и роли — docs/ui-kit.md, «Иллюстрации состояний».
"""
from __future__ import annotations

import json
import math
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TOKENS = Path("design/design-system/tokens/colors.css")
OUT = Path("design/res/illustrations/state")
KOTLIN_OUT = Path("core/ui/src/commonMain/kotlin/ru/alarmtrade/specmp/core/ui/view/state/CmpStateArtScenes.kt")
KOTLIN_PACKAGE = "ru.alarmtrade.specmp.core.ui.view.state"
KOTLIN_LINE = 120
KOTLIN_CHUNK = 90
GENERATOR = "scripts/state-art/state_art.py"

VIEW_W, VIEW_H = 112, 84
SAFE = (2, 2, 110, 83)
STROKES = {1.5, 2}
MAX_ELEMENTS = 20
MIN_RADIUS = 1
THEMES = ("light", "dark")
THEME_SUFFIX = {"light": "", "dark": "-dark"}
KINDS = {"empty", "error", "notFound"}
SEMANTIC_PREFIXES = ("brand-", "on-brand", "foreground-", "background-", "border-")
PAGE = "background-page-primary"
CARD = "background-surface-card"
INK = "foreground-on-dark-primary-default"
BRAND = "brand-primary-default"

# ('v', токен) — значение токена; ('mix', a, p, b) — color-mix(in oklab, a p%, b).
# Нейтраль — чернила над страницей (обе темы непрозрачны, пользовательская тема перекрашивает их сама);
# акцент — от бренда, чтобы сцена следовала перекрашенному бренду.
ROLES = {
    "floor": {"light": ("mix", INK, 10, PAGE), "dark": ("mix", INK, 12, PAGE)},
    "body": {"light": ("mix", INK, 32, PAGE), "dark": ("mix", INK, 32, PAGE)},
    "bodyShade": {"light": ("mix", INK, 52, PAGE), "dark": ("mix", INK, 52, PAGE)},
    "paper": {"light": ("v", CARD), "dark": ("mix", INK, 6, PAGE)},
    "accent": {"light": ("mix", BRAND, 40, PAGE), "dark": ("mix", BRAND, 85, INK)},
    "accentLine": {"light": ("v", BRAND), "dark": ("mix", BRAND, 60, INK)},
}
ACCENT_ROLES = {"accent", "accentLine"}

# Одноразовое движение элемента при появлении (кадр покоя — сам рисунок): поворот вокруг точки bbox элемента
# (origin — проценты ширины и высоты) или подъём на токен отступа с проявлением.
ANIMS = {
    "sway": {"rotate": -10, "origin": (0, 50)},
    "settle": {"rotate": 9, "origin": (50, 100)},
    "rise": {"dy": "space-4", "fade": True},
}


class ArtError(Exception):
    pass


def fmt(v: float) -> str:
    v = round(v, 2)
    return str(int(v)) if v == int(v) else ("%.2f" % v).rstrip("0").rstrip(".")


def rect(x, y, w, h, r, fill, **kw):
    return dict(t="rect", x=x, y=y, w=w, h=h, r=r, fill=fill, **kw)


def circle(cx, cy, r, fill, **kw):
    return dict(t="circle", cx=cx, cy=cy, r=r, fill=fill, **kw)


def ellipse(cx, cy, rx, ry, fill, **kw):
    return dict(t="ellipse", cx=cx, cy=cy, rx=rx, ry=ry, fill=fill, **kw)


def shape(d, fill, **kw):
    return dict(t="path", d=d, fill=fill, **kw)


def line(d, stroke, sw=2, **kw):
    return dict(t="path", d=d, stroke=stroke, sw=sw, **kw)


def rot(px, py, cx, cy, deg):
    a = math.radians(deg)
    dx, dy = px - cx, py - cy
    return cx + dx * math.cos(a) - dy * math.sin(a), cy + dx * math.sin(a) + dy * math.cos(a)


def rrect_rot(cx, cy, w, h, r, deg, fill, **kw):
    """Скруглённый прямоугольник, повёрнутый вокруг центра, — путь без transform (переносится в ImageVector как есть)."""
    x0, y0, x1, y1 = cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2
    pts = [(x0 + r, y0), (x1 - r, y0), (x1, y0 + r), (x1, y1 - r), (x1 - r, y1), (x0 + r, y1), (x0, y1 - r), (x0, y0 + r)]
    p = [rot(px, py, cx, cy, deg) for px, py in pts]

    def arc(q):
        return f"A{fmt(r)} {fmt(r)} 0 0 1 {fmt(q[0])} {fmt(q[1])}"

    d = (f"M{fmt(p[0][0])} {fmt(p[0][1])}L{fmt(p[1][0])} {fmt(p[1][1])}{arc(p[2])}L{fmt(p[3][0])} {fmt(p[3][1])}"
         f"{arc(p[4])}L{fmt(p[5][0])} {fmt(p[5][1])}{arc(p[6])}L{fmt(p[7][0])} {fmt(p[7][1])}{arc(p[0])}Z")
    return shape(d, fill, **kw)


def poly_rot(points, cx, cy, deg, fill, **kw):
    p = [rot(x, y, cx, cy, deg) for x, y in points]
    return shape("M" + "L".join(f"{fmt(x)} {fmt(y)}" for x, y in p) + "Z", fill, **kw)


def stitch(x1, y1, x2, y2, dash=3, gap=2.5):
    """Пунктир явными отрезками: dasharray нет в ImageVector."""
    length = math.hypot(x2 - x1, y2 - y1)
    ux, uy = (x2 - x1) / length, (y2 - y1) / length
    out, s = [], 0.0
    while s < length - 0.01:
        e = min(s + dash, length)
        out.append(f"M{fmt(x1 + ux * s)} {fmt(y1 + uy * s)}L{fmt(x1 + ux * e)} {fmt(y1 + uy * e)}")
        s = e + gap
    return "".join(out)


def rr_d(x, y, w, h, r) -> str:
    return (f"M{fmt(x + r)} {fmt(y)}H{fmt(x + w - r)}A{fmt(r)} {fmt(r)} 0 0 1 {fmt(x + w)} {fmt(y + r)}"
            f"V{fmt(y + h - r)}A{fmt(r)} {fmt(r)} 0 0 1 {fmt(x + w - r)} {fmt(y + h)}H{fmt(x + r)}"
            f"A{fmt(r)} {fmt(r)} 0 0 1 {fmt(x)} {fmt(y + h - r)}V{fmt(y + r)}A{fmt(r)} {fmt(r)} 0 0 1 "
            f"{fmt(x + r)} {fmt(y)}Z")


def circle_d(cx, cy, r) -> str:
    return f"M{fmt(cx - r)} {fmt(cy)}A{fmt(r)} {fmt(r)} 0 1 1 {fmt(cx + r)} {fmt(cy)}A{fmt(r)} {fmt(r)} 0 1 1 {fmt(cx - r)} {fmt(cy)}Z"


def segs_rot(segments, cx, cy, deg) -> str:
    out = []
    for (x1, y1), (x2, y2) in segments:
        a, b = rot(x1, y1, cx, cy, deg), rot(x2, y2, cx, cy, deg)
        out.append(f"M{fmt(a[0])} {fmt(a[1])}L{fmt(b[0])} {fmt(b[1])}")
    return "".join(out)


FLOOR = rect(8, 76, 96, 5, 2.5, "floor")

SCENES = {
    "errorRemote": dict(
        title="Разъём не дотянулся", kind="error",
        meaning="Блок сигнализации на месте, а разъём жгута висит в воздухе — провод не дотянулся: «нет связи», "
                "без значков сети.",
        els=[
            FLOOR,
            rect(8, 70, 58, 6, 3, "bodyShade"),
            rect(10, 28, 52, 44, 6, "body"),
            rect(16, 35, 22, 13, 2.5, "paper"),
            line(stitch(20, 41.5, 34, 41.5, 2.5, 2), "bodyShade", 1.5),
            line("M16 58H38M16 63H38", "bodyShade", 1.5),
            rect(44, 36, 12, 22, 3, "bodyShade"),
            line("M47.5 41V53M50 41V53M52.5 41V53", "body", 1.5),
            dict(rect(76, 36, 14, 16, 3.5, "bodyShade"), anim="rise"),
            dict(line("M70 40.5H76M70 44H76M70 47.5H76", "bodyShade", 1.5), anim="rise"),
            dict(line("M81 36C81 24 90 16 96 4M85 36C85 26 96 18 104 4", "bodyShade", 2), anim="rise"),
        ]),
    "errorLocal": dict(
        title="Предохранители рядом", kind="error",
        meaning="Блок сигнализации стоит, а предохранители и клемма рассыпались рядом — всё на месте, соберём заново.",
        els=[
            FLOOR,
            rect(6, 70, 50, 6, 3, "bodyShade"),
            rect(8, 26, 44, 46, 6, "body"),
            rect(14, 32, 32, 10, 2.5, "paper"),
            shape(rr_d(14, 48, 8, 14, 2) + rr_d(26, 48, 8, 14, 2) + rr_d(38, 48, 8, 14, 2), "bodyShade"),
            rect(60, 56, 11, 11, 3, "bodyShade"),
            line("M63 67V76M68 67V76", "bodyShade", 2),
            dict(rrect_rot(80, 63, 11, 10, 3, 28, "bodyShade"), anim="settle"),
            line(segs_rot([((77.5, 68), (77.5, 75)), ((82.5, 68), (82.5, 75))], 80, 63, 28), "bodyShade", 2),
            rect(100, 70.5, 8, 3, 1.5, "body"),
            circle(97, 72, 4, "body"),
            circle(97, 72, 1.5, "paper"),
        ]),
    "notFound": dict(
        title="Пустой кейс", kind="notFound",
        meaning="Открытый кейс для инструмента: в ложементе пустое гнездо — такого здесь нет.",
        els=[
            FLOOR,
            rect(20, 14, 72, 40, 5, "body"),
            rect(25, 19, 62, 30, 3, "paper"),
            shape(rrect_rot(54, 34, 28, 4.5, 2.25, -18, "x")["d"] + circle_d(40.7, 38.3, 4.5) + circle_d(67.3, 29.7, 4.5),
                  "accent"),
            shape(rr_d(30, 24, 14, 4, 2) + rr_d(70, 41, 12, 4, 2), "floor"),
            rect(16, 52, 80, 6, 3, "bodyShade"),
            rect(18, 56, 76, 20, 5, "body"),
            rect(46, 63, 20, 5, 2.5, "bodyShade"),
            shape(rr_d(26, 58, 6, 6, 1.5) + rr_d(80, 58, 6, 6, 1.5), "bodyShade"),
        ]),
    "empty": dict(
        title="Чистая схема", kind="empty",
        meaning="Планшет с чистым листом монтажной схемы — рамка и штамп есть, подключений ещё нет; маркер рядом.",
        els=[
            FLOOR,
            rect(28, 14, 48, 62, 5, "body"),
            rect(43, 9, 18, 9, 3, "bodyShade"),
            rect(33, 21, 38, 50, 2, "paper"),
            line("M37 25H67V67H37Z", "bodyShade", 1.5),
            line("M53 60H67M53 60V67M53 63.5H67", "bodyShade", 1.5),
            dict(rect(80, 70, 20, 6, 3, "accent"), anim="rise"),
            dict(shape("M99 70.75L105 73L99 75.25Z", "accentLine"), anim="rise"),
        ]),
}


def strip_comments(css: str) -> str:
    return re.sub(r"/\*.*?\*/", "", css, flags=re.S)


def parse_tokens(css: str) -> dict[str, dict[str, str]]:
    css = strip_comments(css)
    scopes: dict[str, dict[str, str]] = {}
    for selector, body in re.findall(r"([^{}]+)\{([^{}]*)\}", css):
        decl = {m.group(1): m.group(2).strip() for m in re.finditer(r"--([a-z0-9-]+)\s*:\s*([^;]+);", body)}
        scopes.setdefault(selector.strip(), {}).update(decl)
    light = scopes.get(":root", {})
    return {"light": dict(light), "dark": {**light, **scopes.get('[data-theme="dark"]', {})}}


def parse_hex(value: str) -> tuple[int, int, int, int]:
    h = value.strip().lstrip("#")
    if len(h) in (3, 4):
        h = "".join(c * 2 for c in h)
    if len(h) == 6:
        h += "ff"
    if len(h) != 8 or not re.fullmatch(r"[0-9a-fA-F]{8}", h):
        raise ArtError(f"не hex-цвет: {value}")
    return tuple(int(h[k:k + 2], 16) for k in range(0, 8, 2))  # type: ignore[return-value]


def to_hex(rgb) -> str:
    return "#" + "".join("%02x" % max(0, min(255, round(c))) for c in rgb)


def raw(tokens: dict[str, str], name: str, seen: tuple[str, ...] = ()) -> str:
    if name in seen:
        raise ArtError("цикл ссылок: " + " → ".join(seen + (name,)))
    if name not in tokens:
        raise ArtError(f"нет токена --{name}")
    value = tokens[name]
    m = re.fullmatch(r"var\(--([a-z0-9-]+)\)", value)
    return raw(tokens, m.group(1), seen + (name,)) if m else value


def composite(rgba, under: str) -> str:
    r, g, b, a = rgba
    base = parse_hex(under)
    t = a / 255
    return to_hex(c * t + u * (1 - t) for c, u in zip((r, g, b), base[:3]))


def token_hex(tokens: dict[str, str], name: str) -> str:
    """Непрозрачный hex токена: значение с альфой композится над страницей темы, как его видит пользователь."""
    rgba = parse_hex(raw(tokens, name))
    if rgba[3] == 255:
        return to_hex(rgba[:3])
    page = parse_hex(raw(tokens, PAGE))
    if page[3] != 255:
        raise ArtError(f"--{PAGE} должен быть непрозрачным")
    return composite(rgba, to_hex(page[:3]))


def _lin(c: float) -> float:
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4


def _gam(c: float) -> float:
    c = max(0.0, min(1.0, c))
    return 12.92 * c if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055


def hex_to_oklab(h: str):
    r, g, b = (_lin(v / 255) for v in parse_hex(h)[:3])
    lc = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b
    mc = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b
    sc = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b
    lc, mc, sc = (math.copysign(abs(x) ** (1 / 3), x) for x in (lc, mc, sc))
    return (0.2104542553 * lc + 0.7936177850 * mc - 0.0040720468 * sc,
            1.9779984951 * lc - 2.4285922050 * mc + 0.4505937099 * sc,
            0.0259040371 * lc + 0.7827717662 * mc - 0.8086757660 * sc)


def oklab_to_hex(L: float, a: float, b: float) -> str:
    lc = (L + 0.3963377774 * a + 0.2158037573 * b) ** 3
    mc = (L - 0.1055613458 * a - 0.0638541728 * b) ** 3
    sc = (L - 0.0894841775 * a - 1.2914855480 * b) ** 3
    rgb = (4.0767416621 * lc - 3.3077115913 * mc + 0.2309699292 * sc,
           -1.2684380046 * lc + 2.6097574011 * mc - 0.3413193965 * sc,
           -0.0041960863 * lc - 0.7034186147 * mc + 1.7076147010 * sc)
    return to_hex(_gam(c) * 255 for c in rgb)


def mix(h1: str, p: float, h2: str) -> str:
    a, b = hex_to_oklab(h1), hex_to_oklab(h2)
    t = p / 100
    return oklab_to_hex(*(x * t + y * (1 - t) for x, y in zip(a, b)))


def luminance(h: str) -> float:
    r, g, b = (_lin(v / 255) for v in parse_hex(h)[:3])
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def contrast(h1: str, h2: str) -> float:
    a, b = sorted((luminance(h1), luminance(h2)), reverse=True)
    return (a + 0.05) / (b + 0.05)


def formula_tokens(f) -> list[str]:
    return [f[1]] if f[0] == "v" else [f[1], f[3]]


def role_hex(tokens: dict[str, str], role: str, theme: str, roles=None) -> str:
    f = (roles or ROLES)[role][theme]
    if f[0] == "v":
        return token_hex(tokens, f[1])
    return mix(token_hex(tokens, f[1]), f[2], token_hex(tokens, f[3]))


def css_expr(f) -> str:
    if f[0] == "v":
        return f"var(--{f[1]})"
    return f"color-mix(in oklab, var(--{f[1]}) {fmt(f[2])}%, var(--{f[3]}))"


def path_d(e) -> str:
    t = e["t"]
    if t == "path":
        return e["d"]
    if t == "rect":
        return rr_d(e["x"], e["y"], e["w"], e["h"], e["r"])
    if t in ("circle", "ellipse"):
        rx, ry = e.get("rx", e.get("r")), e.get("ry", e.get("r"))
        cx, cy = e["cx"], e["cy"]
        return (f"M{fmt(cx - rx)} {fmt(cy)}A{fmt(rx)} {fmt(ry)} 0 1 1 {fmt(cx + rx)} {fmt(cy)}"
                f"A{fmt(rx)} {fmt(ry)} 0 1 1 {fmt(cx - rx)} {fmt(cy)}Z")
    raise ArtError(f"неизвестный примитив {t}")


def bbox(e):
    if e["t"] == "rect":
        return e["x"], e["y"], e["x"] + e["w"], e["y"] + e["h"]
    if e["t"] in ("circle", "ellipse"):
        rx, ry = e.get("rx", e.get("r")), e.get("ry", e.get("r"))
        return e["cx"] - rx, e["cy"] - ry, e["cx"] + rx, e["cy"] + ry
    xs, ys, cx, cy = [], [], 0.0, 0.0
    for cmd, args in re.findall(r"([MLHVQCAZ])([^MLHVQCAZ]*)", e["d"]):
        n = [float(v) for v in re.findall(r"-?\d+(?:\.\d+)?", args)]
        if cmd == "H":
            pts = [(v, cy) for v in n]
        elif cmd == "V":
            pts = [(cx, v) for v in n]
        elif cmd == "A":
            pts = [(n[i + 5], n[i + 6]) for i in range(0, len(n), 7)]
        else:
            pts = list(zip(n[0::2], n[1::2]))
        xs += [x for x, _ in pts]
        ys += [y for _, y in pts]
        if pts:
            cx, cy = pts[-1]
    return min(xs), min(ys), max(xs), max(ys)


def area(e) -> float:
    x0, y0, x1, y1 = bbox(e)
    return (x1 - x0) * (y1 - y0)


def element_role(e) -> str:
    return e.get("stroke", e.get("fill"))


def check_roles(tokens_by_theme, roles=None) -> list[str]:
    errors = []
    for role, by_theme in (roles or ROLES).items():
        for theme in THEMES:
            f = by_theme.get(theme)
            if f is None:
                errors.append(f"роль {role}: нет формулы для темы {theme}")
                continue
            for name in formula_tokens(f):
                if not name.startswith(SEMANTIC_PREFIXES):
                    errors.append(f"роль {role} ({theme}): --{name} не семантический токен")
            try:
                role_hex(tokens_by_theme[theme], role, theme, roles)
            except ArtError as e:
                errors.append(f"роль {role} ({theme}): {e}")
    return errors


def check_scenes(scenes, roles=None) -> list[str]:
    roles = roles or ROLES
    errors = []
    for name, scene in scenes.items():
        if not re.fullmatch(r"[a-z][a-zA-Z0-9]*", name):
            errors.append(f"{name}: имя сцены — camelCase латиницей")
        for field in ("title", "meaning"):
            if not str(scene.get(field, "")).strip():
                errors.append(f"{name}: нет поля {field}")
        if scene.get("kind") not in KINDS:
            errors.append(f"{name}: kind {scene.get('kind')} ∉ {sorted(KINDS)}")
        els = scene.get("els", [])
        if len(els) > MAX_ELEMENTS:
            errors.append(f"{name}: {len(els)} элементов > {MAX_ELEMENTS}")
        for i, e in enumerate(els):
            role = element_role(e)
            if role not in roles:
                errors.append(f"{name}[{i}]: роль {role} не из ROLES")
            if "anim" in e and e["anim"] not in ANIMS:
                errors.append(f"{name}[{i}]: движение {e['anim']} ∉ {sorted(ANIMS)}")
            if "stroke" in e and e["sw"] not in STROKES:
                errors.append(f"{name}[{i}]: толщина {e['sw']} ∉ {sorted(STROKES)}")
            radius = e.get("r") if e["t"] in ("rect", "circle") else None
            if e["t"] == "ellipse":
                radius = min(e["rx"], e["ry"])
            if radius is not None and radius < MIN_RADIUS:
                errors.append(f"{name}[{i}]: острый угол (r {fmt(radius)} < {MIN_RADIUS})")
            x0, y0, x1, y1 = bbox(e)
            pad = e.get("sw", 0) / 2
            if x0 - pad < SAFE[0] or y0 - pad < SAFE[1] or x1 + pad > SAFE[2] or y1 + pad > SAFE[3]:
                errors.append(f"{name}[{i}]: вне safe-area {SAFE}: {fmt(x0)},{fmt(y0)}–{fmt(x1)},{fmt(y1)}")
    return errors


def contrast_report(scenes, tokens_by_theme, roles=None) -> list[str]:
    out = []
    for name, scene in scenes.items():
        fills = [e for e in scene["els"] if "fill" in e and e["fill"] != "floor"]
        if not fills:
            out.append(f"  {name:14} нет предмета, кроме пола")
            continue
        main = max(fills, key=area)
        cells = []
        for theme in THEMES:
            t = tokens_by_theme[theme]
            c = role_hex(t, main["fill"], theme, roles)
            cells.append(f"{theme} {contrast(c, token_hex(t, PAGE)):.2f}/{contrast(c, token_hex(t, CARD)):.2f}")
        accents = sum(1 for e in scene["els"] if element_role(e) in ACCENT_ROLES)
        out.append(f"  {name:14} эл. {len(scene['els']):2}  акцент-элементов {accents}  "
                   f"главный «{main['fill']}» к странице/карточке: " + ", ".join(cells))
    return out


def js_el(e) -> dict:
    keys = ("d",) if e["t"] == "path" else ("x", "y", "w", "h", "r", "cx", "cy", "rx", "ry")
    out = {k: e[k] for k in keys if k in e}
    out["t"] = e["t"]
    for k in ("fill", "stroke", "sw", "o", "anim"):
        if k in e:
            out[k] = e[k]
    return out


def css_anim_rules() -> str:
    rules, frames = [], []
    for name, a in ANIMS.items():
        origin = f"transform-origin: {a['origin'][0]}% {a['origin'][1]}%; " if "origin" in a else ""
        rules.append(f'.state-art [data-anim="{name}"] {{ {origin}'
                     f"animation: state-art-{name} var(--motion-standard) 1 both; }}\n")
        move = f"rotate({a['rotate']}deg)" if "rotate" in a else f"translateY(var(--{a['dy']}))"
        fade_from, fade_to = (" opacity: 0;", " opacity: 1;") if a.get("fade") else ("", "")
        frames.append(f"@keyframes state-art-{name} {{ from {{ transform: {move};{fade_from} }} "
                      f"to {{ transform: none;{fade_to} }} }}\n")
    return "".join(rules) + "".join(frames)


def css_block(roles) -> str:
    light = "\n".join(f"  --art-{r}: {css_expr(f['light'])};" for r, f in roles.items())
    dark = "\n".join(f"  --art-{r}: {css_expr(f['dark'])};" for r, f in roles.items() if f["dark"] != f["light"])
    return (f".state-art {{\n{light}\n}}\n"
            f'[data-theme="dark"] .state-art, .state-art[data-theme="dark"] {{\n{dark}\n}}\n'
            ".state-art [data-anim] { transform-box: fill-box; }\n"
            + css_anim_rules() +
            '[data-motion="reduce"] .state-art [data-anim], .state-art.is-still [data-anim] { animation: none; }\n'
            "@media (prefers-reduced-motion: reduce) { .state-art [data-anim] { animation: none; } }\n")


def build_js(scenes, roles) -> str:
    data = {n: {k: v for k, v in s.items() if k != "els"} | {"els": [js_el(e) for e in s["els"]]}
            for n, s in scenes.items()}
    return f"""// Иллюстрации состояний — сгенерировано {GENERATOR}, не править вручную.
// Поле {VIEW_W} × {VIEW_H}, цвета — роли --art-* (color-mix над токенами colors.css), тёмная тема — [data-theme="dark"].
// Кадр покоя = сам рисунок: одноразовое движение (sway / settle / rise) снимается в reduced motion.
// Использование: <SpecStateArt name="errorRemote" width={{112}} height={{84}} still />
(function (global) {{
  var React = global.React;
  var D = {json.dumps(data, ensure_ascii=False, separators=(",", ":"))};
  var CSS = {json.dumps(css_block(roles), ensure_ascii=False)};
  if (typeof document !== 'undefined' && !document.getElementById('state-art-css')) {{
    var st = document.createElement('style'); st.id = 'state-art-css'; st.textContent = CSS; document.head.appendChild(st);
  }}
  function paint(e) {{
    var s = {{}};
    if (e.stroke) {{ s.fill = 'none'; s.stroke = 'var(--art-' + e.stroke + ')'; s.strokeWidth = e.sw; s.strokeLinecap = 'round'; s.strokeLinejoin = 'round'; }}
    else s.fill = 'var(--art-' + e.fill + ')';
    if (e.o != null) s.opacity = e.o;
    return s;
  }}
  function el(h, e, i) {{
    var p = {{ key: i, style: paint(e), 'data-anim': e.anim }};
    if (e.t === 'rect') return h('rect', Object.assign(p, {{ x: e.x, y: e.y, width: e.w, height: e.h, rx: e.r }}));
    if (e.t === 'circle') return h('circle', Object.assign(p, {{ cx: e.cx, cy: e.cy, r: e.r }}));
    if (e.t === 'ellipse') return h('ellipse', Object.assign(p, {{ cx: e.cx, cy: e.cy, rx: e.rx, ry: e.ry }}));
    return h('path', Object.assign(p, {{ d: e.d }}));
  }}
  function SpecStateArt(props) {{
    var d = D[props.name];
    if (!d || !React) return null;
    var h = React.createElement;
    return h('svg', {{ className: 'state-art' + (props.still ? ' is-still' : ''), viewBox: '0 0 {VIEW_W} {VIEW_H}',
      width: props.width, height: props.height, style: props.style, 'aria-hidden': true, 'data-art': props.name }},
      d.els.map(function (e, i) {{ return el(h, e, i); }}));
  }}
  global.SpecStateArt = SpecStateArt;
  global.SPEC_STATE_ART = D;
  global.SPEC_STATE_ART_NAMES = Object.keys(D);
}})(window);
"""


def kebab(name: str) -> str:
    return re.sub(r"(?<!^)([A-Z])", r"-\1", name).lower()


def svg_el(e, color: str) -> str:
    attrs = f'd="{path_d(e)}"'
    if "stroke" in e:
        attrs += f' fill="none" stroke="{color}" stroke-width="{fmt(e["sw"])}" stroke-linecap="round" stroke-linejoin="round"'
    else:
        attrs += f' fill="{color}"'
    if "o" in e:
        attrs += f' opacity="{fmt(e["o"])}"'
    return f"  <path {attrs}/>"


def build_svg(scene, tokens: dict[str, str], theme: str, roles) -> str:
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{VIEW_W}" height="{VIEW_H}" viewBox="0 0 {VIEW_W} {VIEW_H}">']
    out += [svg_el(e, role_hex(tokens, element_role(e), theme, roles)) for e in scene["els"]]
    return "\n".join(out) + "\n</svg>\n"


def pascal(name: str) -> str:
    return name[:1].upper() + name[1:]


def kt_camel(token: str) -> str:
    parts = [p for p in token.split("-") if p]
    return parts[0] + "".join(p[:1].upper() + p[1:] for p in parts[1:])


def kt_float(v: float) -> str:
    return f"{fmt(v)}f"


def kt_formula(f) -> str:
    if f[0] == "v":
        return f"artToken({kt_camel(f[1])})"
    return f"artMix({kt_camel(f[1])}, {kt_camel(f[3])}, percent = {fmt(f[2])})"


def kt_string(text: str, indent: int) -> list[str]:
    """Строка Kotlin; длинная — склейкой кусков, чтобы уложиться в ширину строки ktlint."""
    pad = " " * indent
    if indent + len(text) + 3 <= KOTLIN_LINE:
        return [f'{pad}"{text}",']
    chunks, rest = [], text
    while len(rest) > KOTLIN_CHUNK:
        cut = max((k for k in range(1, KOTLIN_CHUNK + 1) if rest[k].isalpha()), default=KOTLIN_CHUNK)
        chunks.append(rest[:cut])
        rest = rest[cut:]
    chunks.append(rest)
    out = [f'{pad}"{chunks[0]}" +']
    out += [f'{pad}    "{c}" +' for c in chunks[1:-1]]
    return out + [f'{pad}    "{chunks[-1]}",']


def kt_element(e) -> list[str]:
    out = ["        StateArtElement("]
    out += kt_string(path_d(e), 12)
    out.append(f"            StateArtRole.{pascal(element_role(e))},")
    if "stroke" in e:
        out.append(f"            stroke = {kt_float(e['sw'])},")
    if "o" in e:
        out.append(f"            alpha = {kt_float(e['o'])},")
    if "anim" in e:
        out.append(f"            anim = StateArtAnim.{pascal(e['anim'])},")
    return out + ["        ),"]


def kt_motion(name: str, a) -> str:
    args = []
    if "rotate" in a:
        args += [f"degrees = {kt_float(a['rotate'])}", f"pivotX = {kt_float(a['origin'][0] / 100)}",
                 f"pivotY = {kt_float(a['origin'][1] / 100)}"]
    if "dy" in a:
        args.append(f"offsetY = CmpSpacing.{kt_camel(a['dy'])}.value")
    if a.get("fade"):
        args.append("fade = true")
    return f"    StateArtAnim.{pascal(name)} -> StateArtMotion({', '.join(args)})"


def build_kotlin(scenes, roles) -> str:
    out = [f"// Сгенерировано {GENERATOR} — не править вручную.", "", f"package {KOTLIN_PACKAGE}", "",
           "import androidx.compose.ui.graphics.Color",
           "import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpColors",
           "import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing", "",
           f"enum class CmpStateScene {{ {', '.join(pascal(n) for n in scenes)} }}", "",
           f"internal enum class StateArtRole {{ {', '.join(pascal(r) for r in roles)} }}", "",
           f"internal enum class StateArtAnim {{ {', '.join(pascal(a) for a in ANIMS)} }}", "",
           f"internal const val STATE_ART_WIDTH: Float = {kt_float(VIEW_W)}",
           f"internal const val STATE_ART_HEIGHT: Float = {kt_float(VIEW_H)}", "",
           "internal fun StateArtAnim.motion(): StateArtMotion = when (this) {"]
    out += [kt_motion(n, a) for n, a in ANIMS.items()]
    out += ["}", "", "internal fun CmpColors.stateArtColor(role: StateArtRole, dark: Boolean): Color = when (role) {"]
    entries = []
    for role, f in roles.items():
        head = f"    StateArtRole.{pascal(role)} -> "
        if f["light"] == f["dark"]:
            entries.append([head + kt_formula(f["light"])])
        else:
            entries.append([head + "if (dark) {", f"        {kt_formula(f['dark'])}", "    } else {",
                            f"        {kt_formula(f['light'])}", "    }"])
    # ktlint (blank-line-between-when-conditions): есть многострочная ветка — ветки через пустую строку.
    spaced = any(len(e) > 1 for e in entries)
    for k, e in enumerate(entries):
        out += ([""] if spaced and k else []) + e
    out += ["}", "", "internal fun CmpStateScene.artElements(): List<StateArtElement> = when (this) {"]
    out += [f"    CmpStateScene.{pascal(n)} -> {pascal(n)}Art" for n in scenes]
    out.append("}")
    for name, scene in scenes.items():
        out += ["", f"private val {pascal(name)}Art: List<StateArtElement> by lazy {{", "    listOf("]
        for e in scene["els"]:
            out += kt_element(e)
        out += ["    )", "}"]
    too_long = [line for line in out if len(line) > KOTLIN_LINE]
    if too_long:
        raise ArtError(f"строка Kotlin длиннее {KOTLIN_LINE}: {too_long[0]}")
    return "\n".join(out) + "\n"


def load_tokens(root: Path) -> dict[str, dict[str, str]]:
    return parse_tokens((root / TOKENS).read_text(encoding="utf-8"))


def validate(root: Path, scenes=None, roles=None) -> list[str]:
    return check_roles(load_tokens(root), roles) + check_scenes(scenes or SCENES, roles)


def render(root: Path, scenes=None, roles=None) -> dict[Path, str]:
    scenes, roles = scenes or SCENES, roles or ROLES
    tokens = load_tokens(root)
    files = {root / OUT / "state-art.js": build_js(scenes, roles), root / KOTLIN_OUT: build_kotlin(scenes, roles)}
    for name, scene in scenes.items():
        for theme in THEMES:
            path = root / OUT / "svg" / f"{kebab(name)}{THEME_SUFFIX[theme]}.svg"
            files[path] = build_svg(scene, tokens[theme], theme, roles)
    return files


def main(argv: list[str], root: Path = ROOT, scenes=None, roles=None) -> int:
    cmd = argv[0] if argv else ""
    if cmd not in ("build", "check"):
        print(__doc__, file=sys.stderr)
        return 2
    try:
        errors = validate(root, scenes, roles)
        report = contrast_report(scenes or SCENES, load_tokens(root), roles) if cmd == "check" and not errors else []
    except (ArtError, OSError) as e:
        print(f"state-art: {e}", file=sys.stderr)
        return 1
    for r in report:
        print(r)
    for e in errors:
        print(f"state-art: FAIL {e}", file=sys.stderr)
    if errors:
        return 1
    if cmd == "check":
        print(f"state-art: {len(scenes or SCENES)} сцен(ы), правила соблюдены")
        return 0
    files = render(root, scenes, roles)
    extra = [p for p in (root / OUT / "svg").glob("*.svg") if p not in files]
    stale = [p for p, text in files.items() if not p.exists() or p.read_text(encoding="utf-8") != text]
    if "--check" in argv[1:]:
        for p in stale + extra:
            print(f"state-art: {p.relative_to(root)} расходится с источником — запустите {GENERATOR} build",
                  file=sys.stderr)
        return 1 if stale or extra else 0
    for p in extra:
        p.unlink()
        print(f"state-art: удалён {p.relative_to(root)}")
    for p in stale:
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(files[p], encoding="utf-8")
        print(f"state-art: обновлён {p.relative_to(root)}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
