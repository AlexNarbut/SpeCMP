#!/usr/bin/env python3
"""icons.json → index.html с вариантами иконок на мини-макетах приложения (+ sheet.png для самопроверки).

    python3 -I preview.py <папка прогона или icons.json> [--png] [--title …]

Папка прогона — .ai/output/icon-design/<ГГГГ-ММ-ДД>-<slug>/ с icons.json; результат пишется рядом: index.html,
с --png ещё sheet.svg и sheet.png (rsvg-convert). Ошибки формата — в stderr, код выхода 1.
"""

import argparse
import datetime
import html
import importlib.util
import json
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
WRAP = ('viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" '
        'stroke-linecap="round" stroke-linejoin="round"')
WRAP_DUO = 'viewBox="0 0 24 24" fill="currentColor" stroke="none"'
STYLES = ("outline", "duotone")
DRAWABLE = re.compile(r"^[a-z][a-z0-9_]*$")
BACK = '<path d="M15 5.5L8.5 12L15 18.5"/>'
CHEVRON = '<path d="M9.5 6L15.5 12L9.5 18"/>'
DOTS = '<path d="M12 5.5h.01M12 12h.01M12 18.5h.01" stroke-width="2.4"/>'
HOME = '<path d="M4 11L12 4.5L20 11"/><path d="M6 9.5V19.5H18V9.5"/>'
PERSON = '<circle cx="12" cy="8.5" r="3.5"/><path d="M5 19.5C5.8 16.3 8.6 14.5 12 14.5S18.2 16.3 19 19.5"/>'
NAV_SLOT = {"ArrowBack", "ChevronLeft", "KeyboardArrowLeft", "Close", "Menu"}
RSVG = ["rsvg-convert", "/opt/homebrew/bin/rsvg-convert", "/usr/local/bin/rsvg-convert", "/usr/bin/rsvg-convert"]
FALLBACK_TOKENS = """:root{--background-page-primary:#F3F6FB;--background-surface-card:#FFFFFF;
--foreground-on-dark-primary-default:#0A1A3A;--foreground-on-dark-secondary-default:#0A1A3AA6;
--foreground-on-dark-tertiary:#0A1A3A4D;--brand-primary-default:#2F6BFF;--brand-primary-highlight:#2F6BFF1A;
--on-brand:#FFFFFF;--background-surface-highlight:#0A1A3A14;--background-surface-ultra-highlight:#0A1A3A0A;
--border-light:#0A1A3A33;--border-highlight:#0A1A3A1A;--border-ultra-highlight:#0A1A3A0D;--warning-default:#C2621F;
--warning-highlight:#D8773F1F;--error-default:#D92D20;--error-highlight:#D92D201A;--success-default:#2E9E4F;
--inverse-surface:#0A1A3A;--inverse-on-surface:#F5F8FF;--inverse-primary:#6E9BFF}
[data-theme="dark"]{--background-page-primary:#0B1220;--background-surface-card:#F5F8FF0D;
--foreground-on-dark-primary-default:#F5F8FF;--foreground-on-dark-secondary-default:#F5F8FF99;
--foreground-on-dark-tertiary:#F5F8FF4D;--brand-primary-highlight:#2F6BFF29;--background-surface-highlight:#F5F8FF1A;
--background-surface-ultra-highlight:#F5F8FF0D;--border-light:#F5F8FF33;--border-highlight:#F5F8FF1A;
--border-ultra-highlight:#F5F8FF0D;--warning-default:#F19253;--warning-highlight:#F1925326;--error-default:#FF6B5E;
--success-default:#4CC873;--inverse-surface:#F5F8FF;--inverse-on-surface:#0B1220;--inverse-primary:#2F6BFF}"""


def load_script(name):
    spec = importlib.util.spec_from_file_location(f"icon_design_{name}", HERE / f"{name}.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


TK = load_script("to_kotlin")
TD = load_script("to_drawable")


def is_duo(icon, variant=None):
    return ((variant or {}).get("style") or icon.get("style")) == "duotone"


def check_drawable(svg_inner):
    try:
        _, warnings = TD.to_layers(svg_inner)
    except TD.ConvertError as e:
        return False, e.problems
    return True, warnings


def find_repo():
    for start in (Path.cwd(), HERE):
        found = TK.find_repo(start.resolve())
        if found:
            return found
    return None


def tokens_css(repo):
    if repo is None:
        return FALLBACK_TOKENS, "токены — встроенные (репозиторий не найден)"
    parts = []
    for name in ("colors.css", "spacing.css"):
        p = repo / "design/design-system/tokens" / name
        if p.exists():
            parts.append(p.read_text(encoding="utf-8"))
    if not parts:
        return FALLBACK_TOKENS, "токены — встроенные (нет design/design-system/tokens)"
    return "\n".join(parts), "цвета — design/design-system/tokens/colors.css"


def validate(data):
    errors = []
    if not isinstance(data, list) or not data:
        return ["icons.json — непустой массив иконок"]
    names = set()
    for i, icon in enumerate(data):
        where = f"[{i}] ({icon.get('name', '?') if isinstance(icon, dict) else '?'})"
        if not isinstance(icon, dict):
            errors.append(f"{where}: ожидался объект")
            continue
        name = icon.get("name")
        if icon.get("style") not in (None, *STYLES):
            errors.append(f"{where}: style — outline или duotone")
        if not name or not (TK.IDENT.match(name) or (is_duo(icon) and DRAWABLE.match(name))):
            errors.append(f"{where}: name — PascalCase, как элемент CmpIcons (у duotone можно имя drawable)")
        if name in names:
            errors.append(f"{where}: повтор name")
        names.add(name)
        if not icon.get("meaning"):
            errors.append(f"{where}: нет meaning")
        variants = icon.get("variants")
        if not isinstance(variants, list) or not variants:
            errors.append(f"{where}: нет variants")
            continue
        for k, v in enumerate(variants):
            vw = f"{where}.variants[{k}]"
            if not isinstance(v, dict) or not v.get("title") or not v.get("svg"):
                errors.append(f"{vw}: нужны title и svg")
                continue
            if "<svg" in v["svg"]:
                errors.append(f"{vw}: svg — только внутренние элементы, без <svg>")
            try:
                ET.fromstring(f"<svg>{v['svg']}</svg>")
            except ET.ParseError as e:
                errors.append(f"{vw}: SVG не разбирается: {e}")
        cur = icon.get("current")
        if cur is not None and not isinstance(cur, (str, list)):
            errors.append(f"{where}: current — строка SVG или список {{d, opacity}}")
    return errors


class Scope:
    """Каждая вставка SVG получает свой префикс id: иначе mask/defs повторных копий ссылаются на первую."""

    def __init__(self):
        self.n = 0

    def __call__(self, svg):
        ids = re.findall(r'\bid="([^"]+)"', svg)
        if not ids:
            return svg
        self.n += 1
        p = f"i{self.n}-"
        for i in sorted(set(ids), key=len, reverse=True):
            esc = re.escape(i)
            svg = re.sub(rf'\bid="{esc}"', f'id="{p}{i}"', svg)
            svg = re.sub(rf'url\(#{esc}\)', f"url(#{p}{i})", svg)
            svg = re.sub(rf'href="#{esc}"', f'href="#{p}{i}"', svg)
        return svg


SCOPE = Scope()


def current_inner(cur):
    if isinstance(cur, str):
        return f'<g fill="currentColor" stroke="none">{cur}</g>'
    parts = []
    for p in cur:
        d = p.get("d") if isinstance(p, dict) else p
        op = p.get("opacity", 1) if isinstance(p, dict) else 1
        extra = f' opacity="{op}"' if op not in (1, 1.0, None) else ""
        parts.append(f'<path d="{html.escape(d)}"{extra}/>')
    return f'<g fill="currentColor" stroke="none">{"".join(parts)}</g>'


def svg(inner, size, extra="", duo=False):
    wrap = WRAP_DUO if duo else WRAP
    return f'<svg class="ic" width="{size}" height="{size}" {wrap}{extra} aria-hidden="true">{SCOPE(inner)}</svg>'


def esc(s):
    return html.escape(str(s or ""))


def columns(icon):
    cols = []
    if icon.get("current"):
        cols.append({"kind": "current", "title": "Сейчас", "note": icon.get("material") or "Material",
                     "inner": current_inner(icon["current"]), "duo": False})
    for k, v in enumerate(icon["variants"], 1):
        duo = is_duo(icon, v)
        ok, notes = check_drawable(v["svg"]) if duo else TK.check_variant(v["svg"])
        cols.append({"kind": "variant", "n": k, "title": v["title"], "note": v.get("note", ""),
                     "inner": v["svg"], "ok": ok, "notes": notes, "duo": duo})
    return cols


def head_cell(icon, c, icons_arg):
    if c["kind"] == "current":
        return f'<div class="colhead current"><b>{esc(c["title"])}</b><div class="note">{esc(c["note"])}</div></div>'
    target = "drawable" if c["duo"] else "outlineIcon"
    badge = (f'<span class="badge ok">экспорт в {target} ✓</span>' if c["ok"]
             else '<span class="badge bad">не экспортируется</span>')
    issues = "".join(f"<li>{esc(n)}</li>" for n in c["notes"])
    issues = f'<ul class="issues">{issues}</ul>' if issues else ""
    script = "to_drawable.py" if c["duo"] else "to_kotlin.py"
    cmd = (f"python3 -I .agents/skills/icon-design/scripts/{script} --icons {icons_arg} "
           f"--name {icon['name']} --variant {c['n']}" + (" --verify --out <drawable>.xml" if c["duo"] else ""))
    return (f'<div class="colhead"><b>{c["n"]} · {esc(c["title"])}</b><div class="note">{esc(c["note"])}</div>'
            f'{badge}{issues}<div class="cmd"><code>{esc(cmd)}</code><button type="button">копировать</button></div>'
            f"</div>")


def mock_rows(icon, c):
    i = c["inner"]

    def ic(size):
        return svg(i, size, duo=c["duo"])

    label = icon.get("label") or icon["name"]
    nav_slot = icon["name"] in NAV_SLOT
    back = ic(24) if nav_slot else svg(BACK, 24)
    actions = svg(DOTS, 24) if nav_slot else ic(24)
    title = "Заголовок" if nav_slot else label
    return [
        ("Размеры 16 · 24 · 48",
         f'<div class="sizes">{ic(16)}{ic(24)}{ic(48)}'
         f'<span class="fill">{ic(24)}</span><span class="ink">{ic(24)}</span></div>'),
        ("Тулбар",
         f'<div class="phone"><div class="toolbar"><span class="btn">{back}</span>'
         f'<span class="title">{esc(title)}</span><span class="btn">{actions}</span>'
         f'<span class="btn">{svg(DOTS, 24) if not nav_slot else svg(PERSON, 24)}</span></div></div>'),
        ("Строка списка",
         f'<div class="phone"><div class="listitem"><span class="circle48">{ic(24)}</span>'
         f'<span class="txt"><div class="t">{esc(label)}</div><div class="s">Подзаголовок строки</div></span>'
         f'<span class="chev">{svg(CHEVRON, 20)}</span></div></div>'),
        ("Командная кнопка",
         f'<div class="phone"><div class="cmdrow"><div class="cmdtile"><span class="ring">{ic(28)}</span>'
         f'<span class="cap">{esc(label)}</span></div>'
         f'<div class="cmdline">{ic(24)}<span class="cap">{esc(label)}</span></div></div></div>'),
        ("Чип",
         f'<div class="phone"><div class="chips"><span class="chip">{ic(18)}<span>{esc(label)}</span></span>'
         f'<span class="chip sel">{ic(18)}<span>Выбран</span></span></div></div>'),
        ("Плитка раздела",
         f'<div class="phone"><div class="tiles"><div class="tile"><span class="sq">{ic(24)}</span>'
         f'<span class="cap">{esc(label)}</span></div><div class="tile"><span class="sq big">{ic(40)}</span>'
         f'<span class="cap">Главный экран</span></div></div></div>'),
        ("Плашка / статус",
         f'<div class="phone"><div class="banner"><span class="ico">{ic(20)}</span><span>'
         f'<div class="t">{esc(label)}</div><div class="s">Текст предупреждения в одну-две строки</div></span></div>'
         f'<div class="toast">{ic(20)}<span>{esc(label)}</span><b>Ок</b></div>'
         f'<div class="bottombar"><span class="it">{svg(HOME, 22)}Главная</span>'
         f'<span class="it on">{ic(22)}{esc(label[:12])}</span><span class="it">{svg(PERSON, 22)}Профиль</span>'
         f"</div></div>"),
    ]


def section(icon, icons_arg):
    cols = columns(icon)
    grid = f'grid-template-columns: 110px repeat({len(cols)}, minmax(240px, 1fr));'
    cells = ['<div class="colhead"></div>'] + [head_cell(icon, c, icons_arg) for c in cols]
    per_col = [mock_rows(icon, c) for c in cols]
    for r in range(len(per_col[0])):
        cells.append(f'<div class="rowlabel">{per_col[0][r][0]}</div>')
        cells.extend(f"<div>{pc[r][1]}</div>" for pc in per_col)
    search = " ".join([icon["name"], icon.get("meaning", ""), icon.get("label", "")]
                      + [v["title"] for v in icon["variants"]]).lower()
    usages = icon.get("usages") or []
    usages_html = ""
    if usages:
        items = "".join(f"<code>{esc(u)}</code>" for u in usages[:30])
        more = f"<code>… ещё {len(usages) - 30}</code>" if len(usages) > 30 else ""
        usages_html = f'<details class="usages"><summary>Где используется ({len(usages)})</summary>{items}{more}</details>'
    label = f'<small>«{esc(icon["label"])}»</small>' if icon.get("label") else ""
    return (f'<section class="icon" id="ic-{esc(icon["name"])}" data-search="{esc(search)}">'
            f'<h2>{esc(icon["name"])}{label}</h2><p class="meaning">{esc(icon.get("meaning"))}</p>{usages_html}'
            f'<div class="grid" style="{grid}">{"".join(cells)}</div></section>')


def build_html(data, title, meta, icons_arg, tokens):
    template = (HERE.parent / "templates/preview.html").read_text(encoding="utf-8")
    toc = "".join(f'<a href="#ic-{esc(i["name"])}">{esc(i["name"])}</a>' for i in data)
    body = "\n".join(section(i, icons_arg) for i in data)
    return (template.replace("/*__TOKENS__*/", tokens).replace("__TITLE__", esc(title))
            .replace("__META__", esc(meta)).replace("__TOC__", toc).replace("__BODY__", body))


def sheet_svg(data):
    """Лист для самопроверки: каждая колонка на 16/24/48 на светлом и тёмном фоне + строка списка."""
    light = {"bg": "#F3F6FB", "ink": "#0A1A3A", "card": "#FFFFFF", "hl": "#0A1A3A14", "line": "#0A1A3A1A"}
    dark = {"bg": "#0B1220", "ink": "#F5F8FF", "card": "#18202F", "hl": "#F5F8FF1A", "line": "#F5F8FF1A"}
    col_w, row_h, label_w, pad = 250, 196, 170, 16
    max_cols = max(len(columns(i)) for i in data)
    width = label_w + max_cols * col_w + pad
    out, y = [], pad

    def icon_at(c, x, yy, size, color):
        s = size / 24
        paint = ('fill="currentColor" stroke="none"' if c["duo"] else 'fill="none" stroke="currentColor" '
                 'stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"')
        return f'<g transform="translate({x} {yy}) scale({s})" color="{color}" {paint}>{SCOPE(c["inner"])}</g>'

    for icon in data:
        cols = columns(icon)
        out.append(f'<text x="{pad}" y="{y + 24}" font-size="13" font-weight="700" fill="#0A1A3A">'
                   f'{esc(icon["name"])}</text>')
        for k, c in enumerate(cols):
            x = label_w + k * col_w
            cap = "Сейчас" if c["kind"] == "current" else f'{c["n"]} · {c["title"]}'
            flag = "" if c["kind"] == "current" or c["ok"] else " ×"
            out.append(f'<text x="{x}" y="{y + 14}" font-size="11" fill="#0A1A3A">{esc(cap[:34])}{flag}</text>')
            for t, theme in enumerate((light, dark)):
                ty = y + 22 + t * 62
                out.append(f'<rect x="{x}" y="{ty}" width="{col_w - 14}" height="58" rx="8" fill="{theme["bg"]}"/>')
                out.append(icon_at(c, x + 10, ty + 21, 16, theme["ink"]))
                out.append(icon_at(c, x + 36, ty + 17, 24, theme["ink"]))
                out.append(icon_at(c, x + 70, ty + 5, 48, theme["ink"]))
                out.append(f'<circle cx="{x + 148}" cy="{ty + 29}" r="20" fill="#2F6BFF"/>')
                out.append(icon_at(c, x + 136, ty + 17, 24, "#FFFFFF"))
                out.append(f'<rect x="{x + 176}" y="{ty + 9}" width="40" height="40" rx="10" fill="{theme["hl"]}"/>')
                out.append(icon_at(c, x + 184, ty + 17, 24, "#2F6BFF"))
            ly = y + 150
            out.append(f'<rect x="{x}" y="{ly}" width="{col_w - 14}" height="40" rx="8" fill="{light["card"]}" '
                       f'stroke="{light["line"]}"/>')
            out.append(f'<circle cx="{x + 22}" cy="{ly + 20}" r="15" fill="{light["hl"]}"/>')
            out.append(icon_at(c, x + 13, ly + 11, 18, light["ink"]))
            out.append(f'<rect x="{x + 46}" y="{ly + 12}" width="110" height="7" rx="3" fill="#0A1A3A"/>')
            out.append(f'<rect x="{x + 46}" y="{ly + 24}" width="70" height="5" rx="2" fill="#0A1A3A55"/>')
        y += row_h
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{y + pad}" '
            f'font-family="Helvetica, Arial, sans-serif"><rect width="100%" height="100%" fill="#FFFFFF"/>'
            f'{"".join(out)}</svg>')


def render_png(svg_path, png_path):
    tool = next((t for t in RSVG if shutil.which(t) or Path(t).exists()), None)
    if tool is None:
        print("rsvg-convert не найден (brew install librsvg) — PNG не построен, HTML готов", file=sys.stderr)
        return False
    res = subprocess.run([tool, "-o", str(png_path), str(svg_path)], capture_output=True, text=True)
    if res.returncode != 0:
        print(f"rsvg-convert: {res.stderr.strip()}", file=sys.stderr)
        return False
    return True


def main(argv=None):
    ap = argparse.ArgumentParser(description="Превью вариантов иконок на мини-макетах")
    ap.add_argument("run", help="папка прогона с icons.json или путь к icons.json")
    ap.add_argument("--png", action="store_true", help="ещё sheet.svg + sheet.png для самопроверки")
    ap.add_argument("--title", help="заголовок страницы")
    args = ap.parse_args(argv)
    src = Path(args.run)
    if src.is_dir():
        src = src / "icons.json"
    out_dir = src.parent
    try:
        data = json.loads(src.read_text(encoding="utf-8"))
    except (OSError, ValueError) as e:
        print(f"{src}: {e}", file=sys.stderr)
        return 1
    errors = validate(data)
    if errors:
        print(f"{src}:\n  " + "\n  ".join(errors), file=sys.stderr)
        return 1
    repo = find_repo()
    tokens, tokens_note = tokens_css(repo)
    try:
        icons_arg = src.resolve().relative_to(repo) if repo else src
    except ValueError:
        icons_arg = src.resolve()
    title = args.title or f"Иконки — {out_dir.name}"
    total = sum(len(i["variants"]) for i in data)
    meta = f"{len(data)} икон., {total} вариантов · {datetime.date.today():%d.%m.%Y} · {tokens_note}"
    (out_dir / "index.html").write_text(build_html(data, title, meta, icons_arg, tokens), encoding="utf-8")
    print(out_dir / "index.html")
    if args.png:
        sheet = out_dir / "sheet.svg"
        sheet.write_text(sheet_svg(data), encoding="utf-8")
        if render_png(sheet, out_dir / "sheet.png"):
            print(out_dir / "sheet.png")
    bad = [f'{i["name"]} #{k}' for i in data for k, v in enumerate(i["variants"], 1)
           if not (check_drawable(v["svg"]) if is_duo(i, v) else TK.check_variant(v["svg"]))[0]]
    if bad:
        print("не экспортируются (outlineIcon / drawable): " + ", ".join(bad), file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
