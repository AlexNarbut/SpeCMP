"""Latency/RAM measurements against a running service (./run.sh). Prints a Markdown table.

  .venv/bin/python tools/bench.py [--url http://127.0.0.1:8085] [--runs 3]
"""

import argparse
import asyncio
import statistics
import subprocess
import sys
import time
import uuid
from pathlib import Path
from types import SimpleNamespace

import httpx
import psutil

sys.path.insert(0, str(Path(__file__).parent))
from stream_wav import run as stream  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
SAMPLES = [
    ("ru_autostart", "ru", "Ну это, покажи время автозапуска"),
    ("ru_warmup", "ru", "Короче поставь время прогрева десять, нет, двадцать минут"),
    ("ru_firmware", "ru", "Какая прошивка стоит"),
    ("en_turbo", "en", "Um, like, show me the turbo timer settings"),
]


def stream_args(url, wav, lang, **extra):
    base = dict(wav=str(wav), url=url, lang=lang, token="bench", session_id=None, tail_silence_ms=0,
                no_stop=False, no_store=False, fast=False, quiet=True)
    base.update(extra)
    return SimpleNamespace(**base)


def rss_mb(port: int) -> float:
    out = subprocess.run(["lsof", "-ti", f"tcp:{port}", "-sTCP:LISTEN"], capture_output=True, text=True).stdout
    total = 0.0
    for pid in {int(x) for x in out.split()}:
        try:
            total += psutil.Process(pid).memory_info().rss / 2**20
        except psutil.Error:
            pass
    return total


def footprint_mb(port: int) -> str:
    out = subprocess.run(["lsof", "-ti", f"tcp:{port}", "-sTCP:LISTEN"], capture_output=True, text=True).stdout
    for pid in out.split():
        info = subprocess.run(["footprint", "-p", pid], capture_output=True, text=True).stdout
        for line in info.splitlines():
            if "phys_footprint:" in line:
                return line.split(":", 1)[1].strip()
    return "?"


def med(values):
    return int(statistics.median(values)) if values else None


async def main_async(args):
    rows = []
    async with httpx.AsyncClient(timeout=30) as http:
        for name, lang, said in SAMPLES:
            wav = ROOT / "samples" / f"{name}.wav"
            first, interval, final_lat, rtf, texts = [], [], [], [], []
            for _ in range(args.runs):
                s = await stream(stream_args(args.url, wav, lang))
                first.append(s["first_partial"] - s["audio_start"])
                gaps = [b - a for a, b in zip(s["partials"], s["partials"][1:])]
                if gaps:
                    interval.append(statistics.mean(gaps))
                final_lat.append(s["final_at"] - s["stop_sent"])
                final = s["final"]
                rtf.append(final["timings_ms"]["asr"] / max(1, final["audio_ms"]))
                texts.append(final["text"])
            silence = await stream(stream_args(args.url, wav, lang, no_stop=True, tail_silence_ms=6000))
            silence_end = silence["final_at"] - silence["audio_start"] - silence["speech_end_ms"]

            files = {"file": (wav.name, wav.read_bytes(), "audio/wav")}
            t = time.monotonic()
            tr = (await http.post(f"{args.url}/api/Voice/Transcribe", files=files, data={"lang": lang})).json()
            transcribe_ms = int((time.monotonic() - t) * 1000)

            interp_ms, cleaned = [], None
            for _ in range(args.runs):
                t = time.monotonic()
                body = {"session_id": str(uuid.uuid4()), "text": texts[-1], "lang": lang}
                result = (await http.post(f"{args.url}/api/Voice/Interpret", json=body)).json()
                interp_ms.append(int((time.monotonic() - t) * 1000))
                cleaned = f'{result["cleaned_text"]} [{result["processed_by"]}]'
            rows.append(
                dict(name=name, said=said, final=texts[-1], file_text=tr.get("text"), cleaned=cleaned,
                     first=med(first), interval=med(interval), final_lat=med(final_lat),
                     rtf=round(statistics.median(rtf), 3), silence_end=silence_end,
                     silence_reason=silence["final"].get("end_reason"), transcribe=transcribe_ms,
                     interpret=med(interp_ms))
            )

    print("| Фраза | Финал ASR | Interpret (cleaned) | 1-й partial, мс | Интервал partial, мс | "
          "Final после stop, мс | RTF ASR | Конец по тишине, мс | Transcribe файла, мс | Interpret, мс |")
    print("|" + "---|" * 10)
    for r in rows:
        print(f"| {r['said']} | {r['final']} | {r['cleaned']} | {r['first']} | {r['interval']} | "
              f"{r['final_lat']} | {r['rtf']} | {r['silence_end']} ({r['silence_reason']}) | "
              f"{r['transcribe']} | {r['interpret']} |")
    print()
    for label, port in (("voice service", args.port), ("llama-server", args.llm_port)):
        print(f"{label}: RSS {rss_mb(port):.0f} MB, phys_footprint {footprint_mb(port)}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--url", default="http://127.0.0.1:8085")
    parser.add_argument("--runs", type=int, default=3)
    parser.add_argument("--port", type=int, default=8085)
    parser.add_argument("--llm-port", type=int, default=8086)
    asyncio.run(main_async(parser.parse_args()))


if __name__ == "__main__":
    main()
