#!/usr/bin/env python3
"""Проверка ссылок на файлы в .md постановки (папка `spec/` задачи или вся папка задачи).

Использование: python3 check_refs.py <папка> [--root <корень репо>]
  <папка> — `.ai/output/tasks/<дата>-<имя>/spec` или сама папка задачи.

Ищет в `код`-спанах и markdown-ссылках [x](path) ссылки вида path, path:N, path:A-B,
а также продолжения `:N` / `:A-B` (относятся к последнему файлу в той же строке).
Путь ищется от корня репо, от папки .md и от папки задачи (`spec/PRODUCT.md`, `README.md`).
Проверяет: файл существует; строка/диапазон не за концом файла; путь однозначен.
Алиасы: строка вида `…/settings/` = `feature/device/settings/src/...` (или `old/` = `/абсолютный/путь/`
для исходников вне репо) действует в пределах своего .md. Код возврата 1, если есть проблемы.
"""

import argparse
import os
import re
import sys

EXTS = (
    "kt kts java md json jsx js cjs mjs ts tsx xml swift sq sqm py sh yml yaml toml html css png jpg "
    "jpeg webp svg gradle properties txt plist strings pdf csv gif mp4 mov xcconfig pro ttf"
).split()
SKIP_DIRS = {".git", ".gradle", ".kotlin", ".idea", "build", "node_modules", "Pods",
             "DerivedData", "worktrees", "__pycache__", "xcuserdata"}
# Выводы скиллов и другие задачи не индексируются: в них много одноимённых файлов (PRODUCT.md, README.md).
SKIP_REL = {".ai/output"}

CODE_SPAN = re.compile(r"`([^`\n]+)`")
MD_LINK = re.compile(r"\[[^\]]*\]\(([^)\s]+)\)")
ALIAS = re.compile(r"`([^`\s]+)`\s*=\s*`([^`\s]+/[^`\s]*)`")
EXT_RE = "|".join(EXTS)
REF = re.compile(
    r"(?<![\w./…-])((?:…/|\.\.\./|\.{1,2}/)?[\w.\-/…]*?[\w\-]\.(?:" + EXT_RE + r")"
    r"|(?:…/|\.\.\./)?[\w.\-]+(?:/[\w.\-]+)*/)"
    r"(?::(\d+)(?:\s*[-–]\s*(\d+))?)?(?![\w/])"
)
CONT = re.compile(r"^:(\d+)(?:\s*[-–]\s*(\d+))?$")
NAME_LINE = re.compile(r"^([A-Za-z][\w\-]*):(\d+)(?:\s*[-–]\s*(\d+))?$")


def find_root(start):
    cur = os.path.abspath(start)
    while cur != os.path.dirname(cur):
        if os.path.exists(os.path.join(cur, ".git")):
            return cur
        cur = os.path.dirname(cur)
    return None


def build_index(root):
    files, dirs = [], []
    for dirpath, dirnames, filenames in os.walk(root):
        rel = os.path.relpath(dirpath, root)
        dirnames[:] = [d for d in dirnames if d not in SKIP_DIRS
                       and os.path.normpath(os.path.join(rel, d)).replace(os.sep, "/") not in SKIP_REL]
        if rel != ".":
            dirs.append(rel.replace(os.sep, "/") + "/")
        for f in filenames:
            files.append(os.path.normpath(os.path.join(rel, f)).replace(os.sep, "/"))
    by_name = {}
    for f in files:
        by_name.setdefault(os.path.basename(f), []).append(f)
    return files, dirs, by_name


_line_cache = {}


def line_count(path):
    if path not in _line_cache:
        try:
            with open(path, "rb") as fh:
                data = fh.read()
            n = data.count(b"\n")
            if data and not data.endswith(b"\n"):
                n += 1
            _line_cache[path] = n
        except OSError:
            _line_cache[path] = 0
    return _line_cache[path]


class Checker:
    def __init__(self, root, task_dir):
        self.root = root
        self.task_dir = task_dir
        self.files, self.dirs, self.by_name = build_index(root)

    def resolve(self, token, md_dir):
        """Возвращает (абсолютный путь | None, проблема | None)."""
        is_dir = token.endswith("/")
        if token.startswith("…/") or token.startswith(".../"):
            tail = token.split("/", 1)[1]
            pool = self.dirs if is_dir else self.files
            hits = [p for p in pool if p == tail or p.endswith("/" + tail)]
            hint = f"; кандидаты: {', '.join(hits[:4])}" if hits else ""
            return None, f"сокращение «…/» без объявленного алиаса{hint}"
        if "…" in token:
            head, _, tail = token.partition("…")
            head, tail = head.rstrip("/"), tail.lstrip("/")
            pool = self.dirs if is_dir else self.files
            hits = [p for p in pool if p.startswith(head + "/") and p.endswith("/" + tail)]
            hint = f"; кандидаты: {', '.join(hits[:4])}" if hits else "; совпадений нет"
            return None, f"сокращение «…» в середине пути{hint}"
        if token.startswith("/"):
            cand = token
            return (cand, None) if os.path.exists(cand) else (None, "файл не найден")
        if "/" not in token.rstrip("/"):
            for base in (md_dir, self.task_dir):
                local = os.path.join(base, token)
                if os.path.exists(local):
                    return local, None
            if is_dir:
                hits = [d for d in self.dirs if d == token or d.endswith("/" + token)]
            else:
                hits = self.by_name.get(token, [])
            if not hits:
                if token.startswith("."):
                    return None, None
                return None, "файл не найден"
            if len(hits) > 1:
                shown = ", ".join(hits[:5]) + (" …" if len(hits) > 5 else "")
                return None, f"неоднозначно: {len(hits)} файлов с таким именем ({shown})"
            return os.path.join(self.root, hits[0]), None
        for base in (self.root, md_dir, self.task_dir):
            cand = os.path.normpath(os.path.join(base, token))
            if os.path.exists(cand):
                if is_dir != os.path.isdir(cand) and is_dir:
                    return None, "указана папка, а это файл"
                return cand, None
        tail = token.strip("./").rstrip("/")
        pool = self.dirs if is_dir else self.files
        hits = [p for p in pool if p.rstrip("/").endswith("/" + tail)]
        if len(hits) == 1:
            return None, f"путь не от корня репо и не от файла; полный: {hits[0]}"
        if hits:
            return None, f"путь не от корня и неоднозначен ({len(hits)} совпадений)"
        return None, "файл не найден"

    def check_lines(self, path, a, b):
        if a is None:
            return None
        if os.path.isdir(path):
            return "номер строки у папки"
        a = int(a)
        b = int(b) if b else a
        n = line_count(path)
        if a < 1 or b < a:
            return f"некорректный диапазон {a}-{b}"
        if b > n:
            return f"строка {b} за концом файла (в файле {n})"
        return None


def apply_alias(token, aliases):
    for short, full in aliases:
        if token == short:
            return full
        if short.endswith("/") and token.startswith(short):
            return full.rstrip("/") + "/" + token[len(short):]
        if token.startswith(short + ":"):
            return full + token[len(short):]
    return token


def iter_md(folder):
    for dirpath, _, filenames in os.walk(folder):
        for f in sorted(filenames):
            if f.endswith(".md"):
                yield os.path.join(dirpath, f)


def check_file(md, checker, problems):
    with open(md, encoding="utf-8") as fh:
        lines = fh.read().splitlines()
    text = "\n".join(lines)
    aliases = [(s.replace("...", "…"), f) for s, f in ALIAS.findall(text)]
    md_dir = os.path.dirname(md)
    base = checker.root if md.startswith(checker.root + os.sep) else os.path.dirname(checker.task_dir)
    rel_md = os.path.relpath(md, base)
    in_fence = False
    for ln, line in enumerate(lines, 1):
        if line.lstrip().startswith("```"):
            in_fence = not in_fence
            continue
        if in_fence:
            continue
        alias_defs = {m.group(1) for m in ALIAS.finditer(line)} | {
            m.group(2) for m in ALIAS.finditer(line)}
        last_file = None
        spans = [(m.start(), m.group(1), "code") for m in CODE_SPAN.finditer(line)]
        spans += [(m.start(), m.group(1), "link") for m in MD_LINK.finditer(line)]
        for _, span, kind in sorted(spans):
            if span in alias_defs or any(c in span for c in "<>{}*$"):
                continue
            if kind == "link":
                if re.match(r"^[a-z]+:", span) or span.startswith("#"):
                    continue
                span = span.split("#", 1)[0]
                if not span:
                    continue
            span = span.replace("...", "…").strip()
            cm = CONT.match(span)
            if cm:
                if last_file:
                    err = checker.check_lines(last_file, cm.group(1), cm.group(2))
                    if err:
                        rel = os.path.relpath(last_file, checker.root)
                        problems.append((rel_md, ln, span, f"{err} (продолжение к {rel})"))
                continue
            orig = span
            span = apply_alias(span, aliases)
            nm = NAME_LINE.match(span)
            if nm and not REF.search(span):
                problems.append((rel_md, ln, span,
                                 "не путь к файлу (нет расширения и алиаса)"))
                continue
            for m in REF.finditer(span):
                token, a, b = m.group(1), m.group(2), m.group(3)
                if kind == "code" and token.endswith("/") and "/" not in token[:-1] \
                        and a is None:
                    continue
                path, err = checker.resolve(token, md_dir)
                if path is None and err is None:
                    continue
                if err:
                    problems.append((rel_md, ln, orig if orig != span else m.group(0), err))
                    continue
                err = checker.check_lines(path, a, b)
                if err:
                    problems.append((rel_md, ln, orig if orig != span else m.group(0), err))
                if not os.path.isdir(path):
                    last_file = path


def main():
    ap = argparse.ArgumentParser(description="Проверка ссылок на файлы в постановке")
    ap.add_argument("folder")
    ap.add_argument("--root", help="корень репо (по умолчанию ищется .git вверх от папки)")
    args = ap.parse_args()
    folder = os.path.abspath(args.folder)
    if not os.path.isdir(folder):
        print(f"нет папки: {folder}", file=sys.stderr)
        return 2
    root = os.path.abspath(args.root) if args.root else find_root(folder)
    if not root:
        print("не найден корень репо (.git); укажи --root", file=sys.stderr)
        return 2
    task_dir = os.path.dirname(folder) if os.path.basename(folder) == "spec" else folder
    checker = Checker(root, task_dir)
    problems = []
    for md in iter_md(folder):
        check_file(md, checker, problems)
    for md, ln, ref, err in problems:
        print(f"{md}:{ln}: `{ref}` — {err}")
    print(f"\nпроблем: {len(problems)}" if problems else "ссылки в порядке")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
