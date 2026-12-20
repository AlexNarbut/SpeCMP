"""SVG иллюстраций bypass-clone → два слоя Android VectorDrawable (ink / accent).

Usage: illus2vd.py <src_dir> <out_dir> <font.ttf>
- ink: всё, что не #2672d1 (currentColor, #000000, цвет по умолчанию); accent: #2672d1.
- viewBox обрезается до "40 24 720 495" (как в макете), трансформации g → вложенные <group>.
- <text> переводится в контуры шрифта (fontTools).
"""
import math
import os
import re
import sys
import xml.etree.ElementTree as ET

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

SVG = "{http://www.w3.org/2000/svg}"
ACCENT = "#2672d1"
CROP = (40, 24, 720, 495)
INHERITED = ("fill", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin", "fill-rule", "font-size",
             "font-weight", "letter-spacing")


def tag(el):
    return el.tag.replace(SVG, "")


def layer_of(color):
    if color is None or color == "none":
        return None
    return "accent" if color.lower() == ACCENT else "ink"


def num(v, default=0.0):
    return float(v) if v not in (None, "") else default


def shape_d(el, t, font):
    if t == "path":
        return el.get("d")
    if t == "circle":
        cx, cy, r = num(el.get("cx")), num(el.get("cy")), num(el.get("r"))
        return f"M{cx - r},{cy}a{r},{r} 0 1,0 {2 * r},0a{r},{r} 0 1,0 {-2 * r},0z"
    if t == "rect":
        x, y, w, h = num(el.get("x")), num(el.get("y")), num(el.get("width")), num(el.get("height"))
        rx = num(el.get("rx"), num(el.get("ry")))
        if rx:
            rx = min(rx, w / 2, h / 2)
            return (f"M{x + rx},{y}h{w - 2 * rx}a{rx},{rx} 0 0,1 {rx},{rx}v{h - 2 * rx}a{rx},{rx} 0 0,1 {-rx},{rx}"
                    f"h{-(w - 2 * rx)}a{rx},{rx} 0 0,1 {-rx},{-rx}v{-(h - 2 * rx)}a{rx},{rx} 0 0,1 {rx},{-rx}z")
        return f"M{x},{y}h{w}v{h}h{-w}z"
    if t in ("polygon", "polyline"):
        pts = re.split(r"[\s,]+", el.get("points").strip())
        pairs = [f"{pts[i]},{pts[i + 1]}" for i in range(0, len(pts) - 1, 2)]
        return "M" + "L".join(pairs) + ("z" if t == "polygon" else "")
    if t == "line":
        return f"M{el.get('x1')},{el.get('y1')}L{el.get('x2')},{el.get('y2')}"
    return None


def text_d(el, style, font):
    """Текст → контуры глифов (Arial Bold), с letter-spacing; базовая линия — y."""
    s = "".join(el.itertext())
    size = num(style.get("font-size"), 16)
    spacing = num(style.get("letter-spacing"))
    x, y = num(el.get("x")), num(el.get("y"))
    glyphs = font.getGlyphSet()
    cmap = font.getBestCmap()
    upm = font["head"].unitsPerEm
    k = size / upm
    pen = SVGPathPen(glyphs)
    for ch in s:
        name = cmap.get(ord(ch))
        if name is None:
            continue
        glyphs[name].draw(TransformPen(pen, (k, 0, 0, -k, x, y)))
        x += glyphs[name].width * k + spacing
    return pen.getCommands()


def parse_transform(value):
    ops = []
    for name, args in re.findall(r"(\w+)\s*\(([^)]*)\)", value or ""):
        a = [float(v) for v in re.split(r"[\s,]+", args.strip()) if v]
        if name == "translate":
            ops.append(("translate", a[0], a[1] if len(a) > 1 else 0.0))
        elif name == "scale":
            ops.append(("scale", a[0], a[1] if len(a) > 1 else a[0]))
        else:
            raise ValueError(f"transform {name} не поддержан")
    return ops


def walk(el, style, out, font):
    """out: дерево [('group', ops, children) | ('path', layer, attrs)]."""
    style = dict(style)
    for k in INHERITED:
        if el.get(k) is not None:
            style[k] = el.get(k)
    t = tag(el)
    if t in ("g", "svg"):
        children = []
        for c in el:
            walk(c, style, children, font)
        ops = parse_transform(el.get("transform"))
        if ops:
            out.append(("group", ops, children))
        else:
            out.extend(children)
        return
    if t == "text":
        d = text_d(el, style, font)
        fill = style.get("fill", "#000000")
        fill = "#000000" if fill == "currentColor" else fill
        out.append(("path", layer_of(fill), {"d": d, "fill": True, "evenodd": False}))
        return
    d = shape_d(el, t, font)
    if d is None:
        return
    fill = style.get("fill", "#000000")
    fill = "#000000" if fill == "currentColor" else fill
    stroke = style.get("stroke")
    stroke = "#000000" if stroke == "currentColor" else stroke
    base = {"d": d, "evenodd": style.get("fill-rule") == "evenodd"}
    if layer_of(fill):
        out.append(("path", layer_of(fill), dict(base, fill=True)))
    if layer_of(stroke):
        out.append(("path", layer_of(stroke), dict(
            base, fill=False, width=style.get("stroke-width", "1"), cap=style.get("stroke-linecap"),
            join=style.get("stroke-linejoin"))))
    for c in el:
        walk(c, style, out, font)


def render(nodes, layer, indent):
    lines = []
    pad = "    " * indent
    for node in nodes:
        if node[0] == "group":
            inner = render(node[2], layer, indent + len(node[1]))
            if not inner:
                continue
            opens, closes = [], []
            for i, (op, a, b) in enumerate(node[1]):
                p = "    " * (indent + i)
                if op == "translate":
                    opens.append(f'{p}<group android:translateX="{a:g}" android:translateY="{b:g}">')
                else:
                    opens.append(f'{p}<group android:scaleX="{a:g}" android:scaleY="{b:g}">')
                closes.insert(0, f"{p}</group>")
            lines += opens + inner + closes
        elif node[1] == layer:
            a = node[2]
            attrs = [f'android:pathData="{a["d"]}"']
            if a["fill"]:
                attrs.append('android:fillColor="#FF000000"')
                if a["evenodd"]:
                    attrs.append('android:fillType="evenOdd"')
            else:
                attrs.append('android:strokeColor="#FF000000"')
                attrs.append(f'android:strokeWidth="{a["width"]}"')
                if a.get("cap"):
                    attrs.append(f'android:strokeLineCap="{a["cap"]}"')
                if a.get("join"):
                    attrs.append(f'android:strokeLineJoin="{a["join"]}"')
            lines.append(pad + "<path " + ("\n" + pad + "    ").join(attrs) + " />")
    return lines


def convert(src, out_dir, name, font):
    root = ET.parse(src).getroot()
    tree = []
    walk(root, {}, tree, font)
    x, y, w, h = CROP
    written = []
    for layer in ("ink", "accent"):
        body = render(tree, layer, 2)
        if not body:
            continue
        xml = [
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
            f'    android:width="{w}dp"', f'    android:height="{h}dp"',
            f'    android:viewportWidth="{w}"', f'    android:viewportHeight="{h}">',
            f'    <group android:translateX="{-x}" android:translateY="{-y}">',
            *body, "    </group>", "</vector>", ""]
        path = os.path.join(out_dir, f"autostart_{name}_{layer}.xml")
        with open(path, "w", encoding="utf-8") as f:
            f.write("\n".join(xml))
        written.append(os.path.basename(path))
    return written


if __name__ == "__main__":
    src_dir, out_dir, font_path = sys.argv[1:4]
    font = TTFont(font_path)
    os.makedirs(out_dir, exist_ok=True)
    for fn in sorted(os.listdir(src_dir)):
        if fn.endswith(".svg"):
            name = fn[:-4].replace("bypass_learning_", "bypass_")
            print(fn, "->", ", ".join(convert(os.path.join(src_dir, fn), out_dir, name, font)))
