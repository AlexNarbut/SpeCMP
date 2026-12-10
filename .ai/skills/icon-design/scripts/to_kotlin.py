#!/usr/bin/env python3
"""Вариант иконки из icons.json → фрагмент для CmpCustomIcons.kt (outlineIcon) и строки CmpIcons/резолвера.

    python3 -I to_kotlin.py --icons <icons.json> --name <Имя> --variant <N, с 1>

Пишет только в stdout; файлы приложения не правит. Ошибки (заливка, маска, opacity, неподдержанный transform) —
в stderr, код выхода 2.
"""

import argparse
import json
import math
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

LINE = 1.5
MAX_LINE = 120
CMD_ARGS = {"M": 2, "L": 2, "H": 1, "V": 1, "C": 6, "S": 4, "Q": 4, "T": 2, "A": 7, "Z": 0}
NUMBER = re.compile(r"[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")
IDENT = re.compile(r"^[A-Z][A-Za-z0-9]*$")
SHAPES = {"path", "line", "polyline", "polygon", "circle", "ellipse", "rect"}
IGNORED = {"title", "desc"}
EPS = 1e-6

HINT_FILL = ("outlineIcon — только контур линией 1.5: заливку замени контуром (залитые точки r ≤ 1.5 и полоски "
             "толщиной ~1.5 переводятся сами)")
HINT_MASK = "перерисуй без маски: разрыв контура — отдельными path, обрывающимися у пересечения"
HINT_OPACITY = "двухтон (opacity) в outlineIcon не переносится: экспортируй контурный вариант"


class ConvertError(Exception):
    def __init__(self, problems):
        super().__init__("\n".join(problems))
        self.problems = problems


def fmt(v):
    v = round(v, 2)
    if v == 0:
        v = 0.0
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return s or "0"


def parse_path(d):
    i, n, out, cmd = 0, len(d), [], None
    while True:
        while i < n and (d[i].isspace() or d[i] == ","):
            i += 1
        if i >= n:
            break
        ch = d[i]
        if ch.upper() in CMD_ARGS and ch.isalpha():
            cmd = ch
            i += 1
            if cmd.upper() == "Z":
                out.append((cmd, []))
            continue
        if cmd is None or cmd.upper() == "Z":
            raise ValueError(f"path: ожидалась команда в позиции {i}: «{d[i:i + 12]}»")
        args = []
        for k in range(CMD_ARGS[cmd.upper()]):
            while i < n and (d[i].isspace() or d[i] == ","):
                i += 1
            if cmd.upper() == "A" and k in (3, 4):
                if i >= n or d[i] not in "01":
                    raise ValueError(f"path: флаг дуги в позиции {i}")
                args.append(float(d[i]))
                i += 1
                continue
            m = NUMBER.match(d, i)
            if not m:
                raise ValueError(f"path: ожидалось число в позиции {i}: «{d[i:i + 12]}»")
            args.append(float(m.group()))
            i = m.end()
        out.append((cmd, args))
        if cmd == "M":
            cmd = "L"
        elif cmd == "m":
            cmd = "l"
    return out


def absolutize(raw):
    segs, cx, cy, sx, sy = [], 0.0, 0.0, 0.0, 0.0
    for cmd, a in raw:
        up, rel = cmd.upper(), cmd.islower()
        ox, oy = (cx, cy) if rel else (0.0, 0.0)
        if up == "Z":
            segs.append(("Z", []))
            cx, cy = sx, sy
            continue
        if up == "H":
            a = [a[0] + (cx if rel else 0)]
            cx = a[0]
        elif up == "V":
            a = [a[0] + (cy if rel else 0)]
            cy = a[0]
        elif up == "A":
            a = a[:5] + [a[5] + ox, a[6] + oy]
            cx, cy = a[5], a[6]
        else:
            a = [v + (ox if k % 2 == 0 else oy) for k, v in enumerate(a)]
            cx, cy = a[-2], a[-1]
        if up == "M":
            sx, sy = cx, cy
        segs.append((up, a))
    return segs


def parse_transform(text):
    m = [1.0, 0.0, 0.0, 1.0, 0.0, 0.0]
    if not text:
        return m
    for name, body in re.findall(r"(\w+)\s*\(([^)]*)\)", text):
        v = [float(x) for x in NUMBER.findall(body)]
        if name == "translate":
            t = [1, 0, 0, 1, v[0], v[1] if len(v) > 1 else 0.0]
        elif name == "scale":
            t = [v[0], 0, 0, v[1] if len(v) > 1 else v[0], 0, 0]
        elif name == "rotate":
            r = math.radians(v[0])
            c, s = math.cos(r), math.sin(r)
            px, py = (v[1], v[2]) if len(v) == 3 else (0.0, 0.0)
            t = [c, s, -s, c, px - c * px + s * py, py - s * px - c * py]
        elif name == "matrix" and len(v) == 6:
            t = v
        else:
            raise ConvertError([f"transform «{name}(…)» не поддержан (только translate/rotate/scale/matrix): "
                                "перерисуй без него"])
        m = mul(m, t)
    if text.strip() and not re.fullmatch(r"\s*(\w+\s*\([^)]*\)[\s,]*)+", text):
        raise ConvertError([f"transform «{text}» не разобран"])
    return m


def mul(a, b):
    return [a[0] * b[0] + a[2] * b[1], a[1] * b[0] + a[3] * b[1],
            a[0] * b[2] + a[2] * b[3], a[1] * b[2] + a[3] * b[3],
            a[0] * b[4] + a[2] * b[5] + a[4], a[1] * b[4] + a[3] * b[5] + a[5]]


def is_identity(m):
    return all(abs(x - y) < EPS for x, y in zip(m, [1, 0, 0, 1, 0, 0]))


def apply(m, x, y):
    return m[0] * x + m[2] * y + m[4], m[1] * x + m[3] * y + m[5]


def transform_arc(m, a):
    rx, ry, phi, large, sweep, x, y = a
    det = m[0] * m[3] - m[1] * m[2]
    sim = abs(m[0] ** 2 + m[1] ** 2 - m[2] ** 2 - m[3] ** 2) < EPS and abs(m[0] * m[2] + m[1] * m[3]) < EPS
    if sim:
        s = math.hypot(m[0], m[1])
        ang = math.degrees(math.atan2(m[1], m[0]))
        phi2 = ang + phi if det > 0 else ang - phi
        rx2, ry2 = rx * s, ry * s
    elif abs(m[1]) < EPS and abs(m[2]) < EPS and (abs(rx - ry) < EPS or round(phi) % 90 == 0):
        swap = round(phi) % 180 == 90 and abs(rx - ry) >= EPS
        rx2 = rx * abs(m[3] if swap else m[0])
        ry2 = ry * abs(m[0] if swap else m[3])
        phi2 = phi
    else:
        raise ConvertError(["дуга под непропорциональным scale/наклоном — перерисуй без transform"])
    nx, ny = apply(m, x, y)
    return [rx2, ry2, phi2 % 360, large, sweep if det > 0 else 1 - sweep, nx, ny]


def transform_segs(segs, m):
    if is_identity(m):
        return segs
    out, cx, cy = [], 0.0, 0.0
    for up, a in segs:
        if up == "H":
            up, a = "L", [a[0], cy]
        elif up == "V":
            up, a = "L", [cx, a[0]]
        if up == "Z":
            out.append((up, a))
            continue
        cx, cy = a[-2], a[-1]
        if up == "A":
            out.append((up, transform_arc(m, a)))
        else:
            pts = []
            for k in range(0, len(a), 2):
                pts.extend(apply(m, a[k], a[k + 1]))
            out.append((up, pts))
    return out


def circle_segs(cx, cy, rx, ry):
    return [("M", [cx - rx, cy]), ("A", [rx, ry, 0, 1, 0, cx + rx, cy]),
            ("A", [rx, ry, 0, 1, 0, cx - rx, cy]), ("Z", [])]


def rect_segs(x, y, w, h, rx, ry):
    if rx <= 0 or ry <= 0:
        return [("M", [x, y]), ("H", [x + w]), ("V", [y + h]), ("H", [x]), ("Z", [])]
    rx, ry = min(rx, w / 2), min(ry, h / 2)
    arc = lambda ex, ey: ("A", [rx, ry, 0, 0, 1, ex, ey])
    segs = [("M", [x + rx, y]), ("H", [x + w - rx]), arc(x + w, y + ry), ("V", [y + h - ry]),
            arc(x + w - rx, y + h), ("H", [x + rx]), arc(x, y + h - ry), ("V", [y + ry]), arc(x + rx, y),
            ("Z", [])]
    keep_h, keep_v = w - 2 * rx > EPS, h - 2 * ry > EPS
    return [s for s in segs if (s[0] != "H" or keep_h) and (s[0] != "V" or keep_v)]


def num(el, key, default=0.0):
    v = el.get(key)
    if v is None:
        return default
    m = NUMBER.match(v.strip())
    if not m:
        raise ConvertError([f"<{el.tag}> {key}=«{v}» — нужно число"])
    return float(m.group())


def shape_segs(el):
    tag = el.tag
    if tag == "path":
        return absolutize(parse_path(el.get("d", "")))
    if tag == "line":
        return [("M", [num(el, "x1"), num(el, "y1")]), ("L", [num(el, "x2"), num(el, "y2")])]
    if tag in ("polyline", "polygon"):
        v = [float(x) for x in NUMBER.findall(el.get("points", ""))]
        segs = [("M" if k == 0 else "L", v[k:k + 2]) for k in range(0, len(v) - 1, 2)]
        return segs + ([("Z", [])] if tag == "polygon" else [])
    if tag == "circle":
        r = num(el, "r")
        return circle_segs(num(el, "cx"), num(el, "cy"), r, r)
    if tag == "ellipse":
        return circle_segs(num(el, "cx"), num(el, "cy"), num(el, "rx"), num(el, "ry"))
    rx, ry = el.get("rx"), el.get("ry")
    rxv = num(el, "rx") if rx is not None else (num(el, "ry") if ry is not None else 0.0)
    ryv = num(el, "ry") if ry is not None else rxv
    return rect_segs(num(el, "x"), num(el, "y"), num(el, "width"), num(el, "height"), rxv, ryv)


def filled(el):
    return el.get("fill") not in (None, "none")


def dot_segs(el, warnings, where):
    """Залитая точка/полоска → контур линией 1.5 того же размера; None — не точка."""
    grow = 0.0 if el.get("stroke") in ("none", "transparent") else LINE / 2
    half = LINE / 2
    if el.tag == "circle":
        r = num(el, "r") + grow
        if r > 2 * half + 0.05:
            return None
        if r < half - 0.05:
            warnings.append(f"{where}: точка r={fmt(r)} станет r={fmt(half)} (меньше линия не рисует)")
        cx, cy = num(el, "cx"), num(el, "cy")
        rr = r - half
        return [("M", [cx, cy]), ("H", [cx + 0.01])] if rr < 0.05 else circle_segs(cx, cy, rr, rr)
    if el.tag == "rect":
        x, y, w, h = num(el, "x") - grow, num(el, "y") - grow, num(el, "width") + 2 * grow, num(el, "height") + 2 * grow
        t = min(w, h)
        if t > 2 * half + 0.35:
            return None
        if abs(t - LINE) > 0.05:
            warnings.append(f"{where}: полоска толщиной {fmt(t)} станет {fmt(LINE)}")
        if w >= h:
            return [("M", [x + t / 2, y + h / 2]), ("H", [x + w - t / 2 + (0.01 if w - t < 0.05 else 0)])]
        return [("M", [x + w / 2, y + t / 2]), ("V", [y + h - t / 2 + (0.01 if h - t < 0.05 else 0)])]
    return None


def style_problems(el, where, dot=False):
    p = []
    fill = el.get("fill")
    if fill not in (None, "none") and not dot:
        p.append(f"{where}: fill=«{fill}» — {HINT_FILL}")
    if el.get("stroke") in ("none", "transparent") and not dot:
        p.append(f"{where}: stroke=«none» — {HINT_FILL}")
    for key in ("opacity", "fill-opacity", "stroke-opacity"):
        if el.get(key) is not None and float(num(el, key)) != 1.0:
            p.append(f"{where}: {key} — {HINT_OPACITY}")
    if el.get("mask") or el.get("clip-path"):
        p.append(f"{where}: mask/clip-path — {HINT_MASK}")
    sw = el.get("stroke-width")
    if sw is not None and abs(num(el, "stroke-width") - LINE) > EPS:
        p.append(f"{where}: stroke-width={sw} — в outlineIcon линия всегда {LINE}")
    for key in ("stroke-linecap", "stroke-linejoin"):
        if el.get(key) not in (None, "round"):
            p.append(f"{where}: {key}={el.get(key)} — в outlineIcon только round")
    if el.get("stroke-dasharray") not in (None, "none"):
        p.append(f"{where}: stroke-dasharray — пунктир в outlineIcon не переносится, нарисуй штрихи отдельными path")
    if el.get("style"):
        p.append(f"{where}: style=… не поддержан — задай атрибутами")
    return p


def parse_svg(svg):
    try:
        return ET.fromstring(f"<svg>{svg}</svg>")
    except ET.ParseError as e:
        raise ConvertError([f"SVG не разбирается: {e}"]) from e


def to_paths(svg):
    """Внутренние элементы SVG → список path data (абсолютные команды, transform применён)."""
    problems, paths, warnings = [], [], []

    def walk(el, m, idx):
        tag = el.tag.split("}")[-1]
        el.tag = tag
        where = f"<{tag}>#{idx}"
        if tag in IGNORED:
            return
        if tag in ("mask", "defs", "clipPath"):
            problems.append(f"{where}: маска/defs — {HINT_MASK}")
            return
        if tag not in SHAPES and tag != "g":
            problems.append(f"{where}: элемент не поддержан (только path/line/polyline/polygon/circle/ellipse/rect/g)")
            return
        dot = None
        if filled(el) and tag in ("circle", "rect"):
            try:
                dot = dot_segs(el, warnings, where)
            except ConvertError as e:
                problems.extend(e.problems)
        problems.extend(style_problems(el, where, dot is not None))
        try:
            m2 = mul(m, parse_transform(el.get("transform")))
        except ConvertError as e:
            problems.extend(f"{where}: {x}" for x in e.problems)
            return
        if el.get("transform") and abs(abs(m2[0] * m2[3] - m2[1] * m2[2]) - 1) > 1e-3:
            warnings.append(f"{where}: scale в transform — в превью линия толще/тоньше, в коде останется {LINE}")
        if tag == "g":
            for k, child in enumerate(el):
                walk(child, m2, f"{idx}.{k + 1}")
            return
        try:
            segs = transform_segs(dot if dot is not None else shape_segs(el), m2)
        except (ValueError, IndexError) as e:
            problems.append(f"{where}: {e}")
            return
        except ConvertError as e:
            problems.extend(f"{where}: {x}" for x in e.problems)
            return
        if segs:
            paths.append(segs)

    for k, child in enumerate(parse_svg(svg)):
        walk(child, [1.0, 0.0, 0.0, 1.0, 0.0, 0.0], str(k + 1))
    if problems:
        raise ConvertError(problems)
    if not paths:
        raise ConvertError(["в варианте нет ни одного контура"])
    return paths, warnings


def format_segs(segs):
    out = []
    for up, a in segs:
        if up == "A":
            out.append(f"A{fmt(a[0])},{fmt(a[1])} {fmt(a[2])} {int(a[3])},{int(a[4])} {fmt(a[5])},{fmt(a[6])}")
        elif up in ("H", "V"):
            out.append(up + fmt(a[0]))
        elif up == "Z":
            out.append("Z")
        else:
            out.append(up + " ".join(f"{fmt(a[k])},{fmt(a[k + 1])}" for k in range(0, len(a), 2)))
    return "".join(out)


def arc_points(x1, y1, a, steps=24):
    rx, ry, phi, large, sweep, x2, y2 = a
    if rx == 0 or ry == 0:
        return [(x2, y2)]
    p = math.radians(phi)
    cp, sp = math.cos(p), math.sin(p)
    dx, dy = (x1 - x2) / 2, (y1 - y2) / 2
    x1p, y1p = cp * dx + sp * dy, -sp * dx + cp * dy
    rx, ry = abs(rx), abs(ry)
    lam = x1p ** 2 / rx ** 2 + y1p ** 2 / ry ** 2
    if lam > 1:
        rx, ry = rx * math.sqrt(lam), ry * math.sqrt(lam)
    num_ = rx ** 2 * ry ** 2 - rx ** 2 * y1p ** 2 - ry ** 2 * x1p ** 2
    den = rx ** 2 * y1p ** 2 + ry ** 2 * x1p ** 2
    co = math.sqrt(max(0.0, num_ / den)) if den else 0.0
    if large == sweep:
        co = -co
    cxp, cyp = co * rx * y1p / ry, -co * ry * x1p / rx
    cx, cy = cp * cxp - sp * cyp + (x1 + x2) / 2, sp * cxp + cp * cyp + (y1 + y2) / 2
    ang = lambda ux, uy: math.atan2(uy, ux)
    t1 = ang((x1p - cxp) / rx, (y1p - cyp) / ry)
    t2 = ang((-x1p - cxp) / rx, (-y1p - cyp) / ry)
    dt = t2 - t1
    if sweep and dt < 0:
        dt += 2 * math.pi
    elif not sweep and dt > 0:
        dt -= 2 * math.pi
    pts = []
    for k in range(1, steps + 1):
        t = t1 + dt * k / steps
        ex, ey = rx * math.cos(t), ry * math.sin(t)
        pts.append((cp * ex - sp * ey + cx, sp * ex + cp * ey + cy))
    return pts


def bezier(p, t):
    if len(p) == 3:
        return tuple((1 - t) ** 2 * p[0][k] + 2 * (1 - t) * t * p[1][k] + t ** 2 * p[2][k] for k in (0, 1))
    return tuple((1 - t) ** 3 * p[0][k] + 3 * (1 - t) ** 2 * t * p[1][k] + 3 * (1 - t) * t ** 2 * p[2][k]
                 + t ** 3 * p[3][k] for k in (0, 1))


def sample(segs):
    pts, cx, cy, sx, sy, last_c, last_q = [], 0.0, 0.0, 0.0, 0.0, None, None
    for up, a in segs:
        c_ctrl = q_ctrl = None
        if up == "M":
            cx, cy = sx, sy = a[0], a[1]
            pts.append((cx, cy))
        elif up == "Z":
            cx, cy = sx, sy
        elif up in ("L", "H", "V"):
            cx, cy = (a[0], cy) if up == "H" else (cx, a[0]) if up == "V" else (a[0], a[1])
            pts.append((cx, cy))
        elif up in ("C", "S"):
            if up == "C":
                c1, c2, end = (a[0], a[1]), (a[2], a[3]), (a[4], a[5])
            else:
                c1 = (2 * cx - last_c[0], 2 * cy - last_c[1]) if last_c else (cx, cy)
                c2, end = (a[0], a[1]), (a[2], a[3])
            pts.extend(bezier([(cx, cy), c1, c2, end], k / 16) for k in range(1, 17))
            c_ctrl, (cx, cy) = c2, end
        elif up in ("Q", "T"):
            if up == "Q":
                c1, end = (a[0], a[1]), (a[2], a[3])
            else:
                c1 = (2 * cx - last_q[0], 2 * cy - last_q[1]) if last_q else (cx, cy)
                end = (a[0], a[1])
            pts.extend(bezier([(cx, cy), c1, end], k / 16) for k in range(1, 17))
            q_ctrl, (cx, cy) = c1, end
        elif up == "A":
            pts.extend(arc_points(cx, cy, a))
            cx, cy = a[5], a[6]
        last_c, last_q = c_ctrl, q_ctrl
    return pts


def bbox(paths):
    pts = [p for segs in paths for p in sample(segs)]
    xs, ys = [p[0] for p in pts], [p[1] for p in pts]
    return min(xs), min(ys), max(xs), max(ys)


def geometry_notes(paths):
    x0, y0, x1, y1 = bbox(paths)
    half = LINE / 2
    notes = []
    if x0 - half < -EPS or y0 - half < -EPS or x1 + half > 24 + EPS or y1 + half > 24 + EPS:
        notes.append(f"обрезается краем 24×24 (рисунок {fmt(x0)}..{fmt(x1)} × {fmt(y0)}..{fmt(y1)})")
    elif x0 < 2 - 0.3 or y0 < 2 - 0.3 or x1 > 22 + 0.3 or y1 > 22 + 0.3:
        notes.append(f"заходит в поля 2 px (рисунок {fmt(x0)}..{fmt(x1)} × {fmt(y0)}..{fmt(y1)})")
    return notes


def check_variant(svg):
    """Для превью: (готов к экспорту?, заметки)."""
    try:
        paths, warnings = to_paths(svg)
    except ConvertError as e:
        return False, e.problems
    return True, warnings + geometry_notes(paths)


def split_literal(d, width):
    parts, cur = [], ""
    for tok in re.findall(r"[A-Za-z][^A-Za-z]*", d):
        if cur and len(cur) + len(tok) > width:
            parts.append(cur)
            cur = ""
        cur += tok
    return parts + [cur] if cur else parts


def kotlin_snippet(name, paths):
    lines = [f"internal val {name}Icon: ImageVector by lazy {{", "    outlineIcon(", f'        "{name}",']
    for segs in paths:
        d = format_segs(segs)
        if len(d) + 11 <= MAX_LINE:
            lines.append(f'        "{d}",')
            continue
        chunks = split_literal(d, MAX_LINE - 18)
        lines.append(f'        "{chunks[0]}" +')
        for k, c in enumerate(chunks[1:], 1):
            lines.append(f'            "{c}"' + ("," if k == len(chunks) - 1 else " +"))
    lines += ["    )", "}"]
    return "\n".join(lines)


def find_repo(start):
    for d in [start, *start.parents]:
        if (d / "core/ui").is_dir() and (d / "settings.gradle.kts").exists():
            return d
    return None


ICON_DIR = "core/ui/src/commonMain/kotlin/ru/alarmtrade/specmp/core/ui/view/icon"


def registration(name):
    repo = find_repo(Path.cwd()) or find_repo(Path(__file__).resolve().parent)
    exists = False
    if repo:
        enum = (repo / ICON_DIR / "CmpIcons.kt")
        exists = enum.exists() and re.search(rf"^\s*{name},\s*$", enum.read_text(encoding="utf-8"), re.M) is not None
    if exists:
        return (f"// CmpIcons.{name} уже есть — в CmpIconsResolver.kt замени ветку:\n"
                f"    CmpIcons.{name} -> {name}Icon\n"
                f"// и убери ставший лишним импорт material-иконки.")
    return (f"// CmpIcons.kt — элемент enum (рядом со своими иконками):\n    {name},\n"
            f"// CmpIconsResolver.kt — ветка в imageVector():\n    CmpIcons.{name} -> {name}Icon")


def load_variant(icons_path, name, variant):
    with open(icons_path, encoding="utf-8") as f:
        data = json.load(f)
    icon = next((x for x in data if x.get("name") == name), None)
    if icon is None:
        raise ConvertError([f"нет иконки «{name}»; есть: {', '.join(x.get('name', '?') for x in data)}"])
    variants = icon.get("variants") or []
    if not 1 <= variant <= len(variants):
        raise ConvertError([f"у «{name}» вариантов {len(variants)}, а запрошен {variant} (нумерация с 1)"])
    return variants[variant - 1]


def main(argv=None):
    ap = argparse.ArgumentParser(description="Вариант иконки → фрагмент CmpCustomIcons.kt")
    ap.add_argument("--icons", required=True, help="icons.json прогона")
    ap.add_argument("--name", required=True, help="имя иконки (CmpIcons), PascalCase")
    ap.add_argument("--variant", required=True, type=int, help="номер варианта, с 1 (как в превью)")
    ap.add_argument("--as", dest="kotlin_name", help="другое имя в коде (по умолчанию --name)")
    args = ap.parse_args(argv)
    kname = args.kotlin_name or args.name
    if not IDENT.match(kname):
        print(f"имя «{kname}» — нужно PascalCase (как элемент CmpIcons)", file=sys.stderr)
        return 2
    try:
        v = load_variant(args.icons, args.name, args.variant)
        paths, warnings = to_paths(v.get("svg", ""))
    except (OSError, ValueError) as e:
        print(f"{args.icons}: {e}", file=sys.stderr)
        return 2
    except ConvertError as e:
        print(f"{args.name} / вариант {args.variant} не переводится в outlineIcon:", file=sys.stderr)
        for p in e.problems:
            print(f"  - {p}", file=sys.stderr)
        return 2
    for w in warnings + geometry_notes(paths):
        print(f"внимание: {w}", file=sys.stderr)
    print(f"// CmpCustomIcons.kt — {args.name}, вариант {args.variant}: {v.get('title', '')}")
    print(kotlin_snippet(kname, paths))
    print()
    print(registration(kname))
    return 0


if __name__ == "__main__":
    sys.exit(main())
