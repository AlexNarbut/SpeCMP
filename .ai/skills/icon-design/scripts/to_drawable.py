#!/usr/bin/env python3
"""Двухтон-вариант иконки из icons.json → Android vector XML для composeResources/drawable (плитки меню/разделов).

    python3 -I to_drawable.py --icons <icons.json> --name <Имя или id> --variant <N, с 1> [--out <файл.xml>] [--verify]

Без --out XML печатается в stdout. --verify рендерит исходный SVG и SVG, собранный обратно из XML (rsvg-convert),
и сравнивает попиксельно. Ошибки (маска, stroke, transform, цвет вместо currentColor) — в stderr, код выхода 2.
"""

import argparse
import importlib.util
import json
import re
import shutil
import struct
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
import zlib
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
ANDROID = "http://schemas.android.com/apk/res/android"
SHAPES = {"path", "polyline", "polygon", "circle", "ellipse", "rect"}
IGNORED = {"title", "desc"}
CURRENT = {None, "currentColor", "currentcolor"}
RSVG = ["rsvg-convert", "/opt/homebrew/bin/rsvg-convert", "/usr/local/bin/rsvg-convert", "/usr/bin/rsvg-convert"]

HINT_MASK = ("маски в vector drawable не переносятся: вырез — fill-rule=\"evenodd\" (вложенный контур) или отдельной "
             "фигурой")
HINT_STROKE = ("двухтон — только заливки: обводку переведи в фигуру (кольцо — два контура с fill-rule=\"evenodd\", "
               "линия — скруглённая полоска)")
HINT_TRANSFORM = "transform не переносится: пересчитай координаты (или to_kotlin.to_paths) и перерисуй без него"
HINT_COLOR = "цвет даёт tint: fill — currentColor или без fill, тон подложки — opacity=\".3\""


def load_to_kotlin():
    spec = importlib.util.spec_from_file_location("icon_design_to_kotlin", HERE / "to_kotlin.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


TK = load_to_kotlin()
ConvertError = TK.ConvertError


def alpha_of(el, where, problems):
    a = 1.0
    for key in ("opacity", "fill-opacity"):
        if el.get(key) is not None:
            try:
                a *= TK.num(el, key)
            except ConvertError as e:
                problems.extend(f"{where}: {p}" for p in e.problems)
    return a


def style_problems(el, where):
    p = []
    fill = el.get("fill")
    if fill == "none":
        p.append(f"{where}: fill=«none» — {HINT_STROKE}")
    elif fill not in CURRENT:
        p.append(f"{where}: fill=«{fill}» — {HINT_COLOR}")
    if el.get("stroke") not in (None, "none", "transparent"):
        p.append(f"{where}: stroke=«{el.get('stroke')}» — {HINT_STROKE}")
    if el.get("mask") or el.get("clip-path"):
        p.append(f"{where}: mask/clip-path — {HINT_MASK}")
    if el.get("transform"):
        p.append(f"{where}: transform — {HINT_TRANSFORM}")
    if el.get("style"):
        p.append(f"{where}: style=… не поддержан — задай атрибутами")
    if el.get("fill-rule") not in (None, "nonzero", "evenodd"):
        p.append(f"{where}: fill-rule=«{el.get('fill-rule')}» — только nonzero/evenodd")
    return p


def to_layers(svg):
    """Внутренние элементы SVG → [{d, alpha, even_odd}] в порядке рисования; (слои, предупреждения)."""
    problems, layers, warnings = [], [], []

    def walk(el, alpha, rule, idx):
        tag = el.tag.split("}")[-1]
        el.tag = tag
        where = f"<{tag}>#{idx}"
        if tag in IGNORED:
            return
        if tag in ("mask", "defs", "clipPath"):
            problems.append(f"{where}: маска/defs — {HINT_MASK}")
            return
        if tag == "line":
            problems.append(f"{where}: линия без площади — {HINT_STROKE}")
            return
        if tag not in SHAPES and tag != "g":
            problems.append(f"{where}: элемент не поддержан (только path/polygon/polyline/circle/ellipse/rect/g)")
            return
        problems.extend(style_problems(el, where))
        a = alpha * alpha_of(el, where, problems)
        r = el.get("fill-rule") or rule
        if tag == "g":
            if a != alpha and len(el) > 1:
                warnings.append(f"{where}: opacity у группы применена к каждому элементу — перекрытия станут темнее")
            for k, child in enumerate(el):
                walk(child, a, r, f"{idx}.{k + 1}")
            return
        try:
            segs = TK.shape_segs(el)
        except (ValueError, IndexError) as e:
            problems.append(f"{where}: {e}")
            return
        except ConvertError as e:
            problems.extend(f"{where}: {x}" for x in e.problems)
            return
        if not segs:
            return
        if abs(a - 1) > 1e-6 and abs(a - 0.3) > 1e-6:
            warnings.append(f"{where}: opacity {TK.fmt(a)} — в двухтоне подложка .3, деталь 1")
        layers.append({"d": TK.format_segs(segs), "alpha": a, "even_odd": r == "evenodd"})

    for k, child in enumerate(TK.parse_svg(svg)):
        walk(child, 1.0, None, str(k + 1))
    if problems:
        raise ConvertError(problems)
    if not layers:
        raise ConvertError(["в варианте нет ни одной фигуры"])
    return layers, warnings


def vector_xml(layers):
    out = [f'<vector xmlns:android="{ANDROID}"', '    android:width="24dp"', '    android:height="24dp"',
           '    android:viewportWidth="24"', '    android:viewportHeight="24">']
    for layer in layers:
        out += ["    <path", '        android:fillColor="#FF000000"']
        if abs(layer["alpha"] - 1) > 1e-6:
            out.append(f'        android:fillAlpha="{TK.fmt(layer["alpha"])}"')
        if layer["even_odd"]:
            out.append('        android:fillType="evenOdd"')
        out.append(f'        android:pathData="{layer["d"]}" />')
    out.append("</vector>")
    return "\n".join(out) + "\n"


def vector_to_svg(xml_text):
    """Vector drawable → SVG-документ (для сверки рендера)."""
    root = ET.fromstring(xml_text)
    a = lambda el, k: el.get(f"{{{ANDROID}}}{k}")
    parts = []
    for p in root.iter("path"):
        attrs = f' d="{a(p, "pathData")}"'
        if a(p, "fillAlpha"):
            attrs += f' opacity="{a(p, "fillAlpha")}"'
        if a(p, "fillType") == "evenOdd":
            attrs += ' fill-rule="evenodd"'
        parts.append(f"<path{attrs}/>")
    return wrap_svg("".join(parts))


def wrap_svg(inner, size=24):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 24 24" '
            f'fill="currentColor" color="#000">{inner}</svg>')


def decode_png(data):
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("не PNG")
    pos, idat, w = 8, b"", 0
    while pos < len(data):
        length, kind = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        if kind == b"IHDR":
            w, h, depth, color = struct.unpack(">IIBB", body[:10])
            if depth != 8 or color != 6:
                raise ValueError("ожидался RGBA 8 бит")
        elif kind == b"IDAT":
            idat += body
        pos += 12 + length
    raw, stride, rows, prev = zlib.decompress(idat), w * 4, [], bytearray(w * 4)
    for y in range(h):
        f, line = raw[y * (stride + 1)], bytearray(raw[y * (stride + 1) + 1:(y + 1) * (stride + 1)])
        for i in range(stride):
            left = line[i - 4] if i >= 4 else 0
            up, ul = prev[i], prev[i - 4] if i >= 4 else 0
            if f == 1:
                line[i] = (line[i] + left) & 255
            elif f == 2:
                line[i] = (line[i] + up) & 255
            elif f == 3:
                line[i] = (line[i] + (left + up) // 2) & 255
            elif f == 4:
                pa, pb, pc = abs(up - ul), abs(left - ul), abs(left + up - 2 * ul)
                line[i] = (line[i] + (left if pa <= pb and pa <= pc else up if pb <= pc else ul)) & 255
        rows.append(bytes(line))
        prev = line
    return b"".join(rows)


def render(svg_doc, size, tool):
    with tempfile.TemporaryDirectory() as d:
        src = Path(d) / "i.svg"
        src.write_text(svg_doc, encoding="utf-8")
        res = subprocess.run([tool, "-w", str(size), "-h", str(size), str(src)], capture_output=True)
        if res.returncode != 0:
            raise ValueError(res.stderr.decode(errors="replace").strip())
        return decode_png(res.stdout)


def verify(svg_inner, xml_text, size=96):
    """Наибольшее расхождение альфы (0..255) рендера исходника и XML; None — нет rsvg-convert."""
    tool = next((t for t in RSVG if shutil.which(t) or Path(t).exists()), None)
    if tool is None:
        return None
    a = render(wrap_svg(svg_inner), size, tool)
    b = render(vector_to_svg(xml_text).replace('width="24" height="24"', f'width="{size}" height="{size}"'),
               size, tool)
    return max(abs(a[i] - b[i]) for i in range(3, len(a), 4))


def load_variant(icons_path, name, variant):
    with open(icons_path, encoding="utf-8") as f:
        data = json.load(f)
    icon = next((x for x in data if name in (x.get("name"), x.get("id"))), None)
    if icon is None:
        names = ", ".join(str(x.get("name") or x.get("id") or "?") for x in data)
        raise ConvertError([f"нет иконки «{name}»; есть: {names}"])
    variants = icon.get("variants") or []
    if not 1 <= variant <= len(variants):
        raise ConvertError([f"у «{name}» вариантов {len(variants)}, а запрошен {variant} (нумерация с 1)"])
    return variants[variant - 1]


def main(argv=None):
    ap = argparse.ArgumentParser(description="Двухтон-вариант иконки → Android vector XML (composeResources)")
    ap.add_argument("--icons", required=True, help="icons.json прогона")
    ap.add_argument("--name", required=True, help="name (или id) иконки")
    ap.add_argument("--variant", required=True, type=int, help="номер варианта, с 1 (как в превью)")
    ap.add_argument("--out", help="куда записать XML (по умолчанию stdout)")
    ap.add_argument("--verify", action="store_true", help="сверить рендер XML с исходным SVG (rsvg-convert)")
    args = ap.parse_args(argv)
    try:
        v = load_variant(args.icons, args.name, args.variant)
        layers, warnings = to_layers(v.get("svg", ""))
    except (OSError, ValueError) as e:
        print(f"{args.icons}: {e}", file=sys.stderr)
        return 2
    except ConvertError as e:
        print(f"{args.name} / вариант {args.variant} не переводится в vector drawable:", file=sys.stderr)
        for p in e.problems:
            print(f"  - {p}", file=sys.stderr)
        return 2
    for w in warnings:
        print(f"внимание: {w}", file=sys.stderr)
    text = vector_xml(layers)
    if args.verify:
        diff = verify(v["svg"], text)
        if diff is None:
            print("rsvg-convert не найден (brew install librsvg) — сверка пропущена", file=sys.stderr)
        elif diff > 2:
            print(f"{args.name}: рендер XML расходится с исходником (Δ альфы {diff}/255)", file=sys.stderr)
            return 2
        else:
            print(f"{args.name}: рендер совпадает (Δ альфы {diff}/255)", file=sys.stderr)
    if args.out:
        Path(args.out).write_text(text, encoding="utf-8")
        print(args.out)
    else:
        sys.stdout.write(text)
    return 0


if __name__ == "__main__":
    sys.exit(main())
