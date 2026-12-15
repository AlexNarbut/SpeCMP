"""Reads the phrase journal (logs/phrases-YYYY-MM-DD.jsonl) for quality review.

  .venv/bin/python tools/journal.py                # last 20 phrases as a table
  .venv/bin/python tools/journal.py -n 50 --days 3 # last 50 over the last 3 journal files
  .venv/bin/python tools/journal.py --html         # also write logs/report.html (raw vs cleaned, audio players)

A phrase is a WS or file transcription; an Interpret call with the same session_id is shown in the same row
(its cleaned text next to the raw one). Interpret calls without a phrase get their own row.
"""

import argparse
import html
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_DIR = ROOT / "logs"


def load_entries(folder: Path, days: int = 1) -> list[dict]:
    files = sorted(folder.glob("phrases-*.jsonl"))[-days:] if days > 0 else sorted(folder.glob("phrases-*.jsonl"))
    entries = []
    for path in files:
        for line in path.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if not line:
                continue
            try:
                entries.append(json.loads(line))
            except ValueError:
                continue
    entries.sort(key=lambda e: e.get("time", ""))
    return entries


def merge(entries: list[dict]) -> list[dict]:
    """One row per phrase; the latest Interpret of the same session_id is attached as row['interpret']."""
    rows: list[dict] = []
    by_session: dict[str, dict] = {}
    for entry in entries:
        sid = entry.get("session_id")
        if entry.get("kind") == "interpret":
            phrase = by_session.get(sid)
            if phrase is not None:
                phrase["interpret"] = entry
                continue
            rows.append({"phrase": None, "interpret": entry})
        else:
            row = {"phrase": entry, "interpret": None}
            rows.append(row)
            if sid:
                by_session[sid] = row
    return rows


def _view(row: dict) -> dict:
    phrase, interp = row["phrase"], row["interpret"]
    first = phrase or interp
    raw = phrase.get("raw_text") if phrase else interp.get("raw_text")
    cleaned = interp.get("cleaned_text") if interp else None
    if interp and interp.get("redacted"):
        cleaned = f"<{interp['redacted']}>"
    timings = (phrase or {}).get("timings_ms") or {}
    llm = (interp or {}).get("timings_ms", {}).get("llm") if interp else None
    return {
        "time": first.get("time", "")[11:19],
        "date": first.get("time", "")[:10],
        "kind": phrase.get("kind") if phrase else "interpret",
        "status": phrase.get("status") if phrase else "",
        "session": str(first.get("session_id") or "")[:8],
        "session_id": first.get("session_id"),
        "conversation": str(first.get("conversation_id") or "")[:8],
        "client": _client(first.get("client")),
        "lang": first.get("lang") or "",
        "audio_s": f"{phrase['audio_ms'] / 1000:.1f}" if phrase and phrase.get("audio_ms") is not None else "",
        "end": (phrase or {}).get("end_reason") or "",
        "partials": (phrase or {}).get("partials", ""),
        "raw": raw if raw is not None else "",
        "cleaned": cleaned if cleaned is not None else "",
        "by": (interp or {}).get("processed_by") or "",
        "fallback": (interp or {}).get("fallback_reason") or "",
        "asr_ms": timings.get("asr", ""),
        "first_partial_ms": timings.get("first_partial", ""),
        "llm_ms": llm if llm is not None else "",
        "audio_file": (phrase or {}).get("audio_file"),
        "error": (phrase or {}).get("error") or "",
    }


def _client(client) -> str:
    if not client:
        return ""
    parts = [client.get("auth") or "none"]
    if client.get("user"):
        parts.append(client["user"])
    if client.get("ip"):
        parts.append(client["ip"])
    return "/".join(parts)


def _cut(text, width: int) -> str:
    text = str(text).replace("\n", " ")
    return text if len(text) <= width else text[: width - 1] + "…"


COLUMNS = [
    ("time", "время", 8),
    ("kind", "тип", 9),
    ("session", "session", 8),
    ("lang", "яз", 2),
    ("audio_s", "звук,с", 6),
    ("end", "конец", 12),
    ("partials", "part", 4),
    ("raw", "распознано", 40),
    ("cleaned", "очищено", 40),
    ("by", "чем", 8),
]


def render_table(rows: list[dict]) -> str:
    views = [_view(r) for r in rows]
    lines = ["  ".join(title.ljust(width) for _, title, width in COLUMNS).rstrip()]
    lines.append("  ".join("-" * width for _, _, width in COLUMNS))
    for v in views:
        cells = [_cut(v[key], width).ljust(width) for key, _, width in COLUMNS]
        lines.append("  ".join(cells).rstrip())
        extra = [f"{k}: {v[k]}" for k in ("fallback", "error") if v[k]]
        if v["status"] and v["status"] != "final":
            extra.insert(0, f"status: {v['status']}")
        if extra:
            lines.append(" " * 10 + "; ".join(extra))
    return "\n".join(lines)


def render_html(rows: list[dict], audio_base: str = "") -> str:
    e = html.escape
    body = []
    for v in (_view(r) for r in reversed(rows)):
        if v["audio_file"]:
            src = e(audio_base + v["audio_file"])
            audio = f'<audio controls preload="none" src="{src}"></audio><br><a href="{src}">wav</a>'
        else:
            audio = ""
        changed = v["cleaned"] and v["cleaned"] != v["raw"]
        notes = " ".join(
            f'<div class="note">{e(label)}: {e(str(v[key]))}</div>'
            for key, label in (("status", "status"), ("fallback", "fallback"), ("error", "error"))
            if v[key] and not (key == "status" and v[key] == "final")
        )
        timings = " · ".join(
            f"{label} {v[key]}" for key, label in (("first_partial_ms", "1-й partial"), ("asr_ms", "asr"),
                                                    ("llm_ms", "llm")) if v[key] != ""
        )
        body.append(
            "<tr>"
            f'<td class="meta">{e(v["date"])}<br>{e(v["time"])}<br><code title="{e(str(v["session_id"]))}">'
            f'{e(v["session"])}</code><br><span class="dim">{e(v["client"])}</span></td>'
            f'<td class="meta">{e(v["kind"])}<br>{e(v["lang"])} · {e(v["audio_s"])} с<br>{e(v["end"])}'
            f'<br>partials: {e(str(v["partials"]))}<br><span class="dim">{e(timings)}</span></td>'
            f'<td>{e(v["raw"])}{notes}</td>'
            f'<td class="{"changed" if changed else ""}">{e(v["cleaned"])}'
            f'<div class="dim">{e(v["by"])}</div></td>'
            f"<td>{audio}</td>"
            "</tr>"
        )
    return f"""<!DOCTYPE html>
<html lang="ru"><head><meta charset="utf-8"><title>Журнал фраз — specmp-voice-local</title>
<style>
body {{ font: 14px/1.4 -apple-system, system-ui, sans-serif; margin: 24px; color: #1d1d1f; }}
table {{ border-collapse: collapse; width: 100%; }}
th, td {{ border-bottom: 1px solid #ddd; padding: 8px; vertical-align: top; text-align: left; }}
th {{ background: #f5f5f7; position: sticky; top: 0; }}
td.meta {{ white-space: nowrap; font-size: 12px; }}
td.changed {{ background: #eef7ee; }}
.dim {{ color: #888; font-size: 12px; }}
.note {{ color: #b00; font-size: 12px; margin-top: 4px; }}
audio {{ width: 220px; }}
</style></head><body>
<h1>Журнал фраз</h1>
<p class="dim">Новые сверху. Строк: {len(rows)}. Зелёным — очистка изменила текст.</p>
<table><thead><tr><th>Когда / кто</th><th>Фраза</th><th>Распознано (raw)</th><th>Очищено (Interpret)</th>
<th>Звук</th></tr></thead><tbody>
{chr(10).join(body)}
</tbody></table></body></html>
"""


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("-n", "--last", type=int, default=20, help="how many rows (0 = all)")
    parser.add_argument("--days", type=int, default=1, help="how many latest journal files to read (0 = all)")
    parser.add_argument("--dir", type=Path, default=DEFAULT_DIR, help="journal folder (default logs/)")
    parser.add_argument("--html", nargs="?", const="", metavar="PATH",
                        help="also write an HTML report (default <dir>/report.html)")
    args = parser.parse_args(argv)
    rows = merge(load_entries(args.dir, args.days))
    if args.last > 0:
        rows = rows[-args.last:]
    if not rows:
        print(f"No phrases in {args.dir}/phrases-*.jsonl", file=sys.stderr)
    else:
        print(render_table(rows))
    if args.html is not None:
        out = Path(args.html) if args.html else args.dir / "report.html"
        base = Path(args.dir).resolve()
        try:
            prefix = str(base.relative_to(out.resolve().parent))
            prefix = "" if prefix == "." else prefix + "/"
        except ValueError:
            prefix = base.as_uri() + "/"
        out.write_text(render_html(rows, prefix), encoding="utf-8")
        print(f"\nHTML: {out}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
