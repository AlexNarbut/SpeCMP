"""Streams a WAV over /api/voice/ws/transcribe the way the SDK does and prints what comes back.

Frames: 20 ms of pcm_s16le 16 kHz mono, each prefixed with a big-endian uint32 seq starting at 1,
sent in real time. After the file: by default `stop` (client_stop, like the SDK's second tap);
with --tail-silence-ms the client keeps sending silence and waits for the server to end the phrase.
--no-store sends start.store=false: the server keeps neither the audio nor the text of the phrase.
"""

import argparse
import asyncio
import json
import struct
import sys
import time
import uuid
from pathlib import Path

import numpy as np
import soundfile as sf
import websockets

FRAME_MS = 20
RATE = 16_000


def load_pcm(path: Path) -> bytes:
    samples, rate = sf.read(str(path), dtype="int16", always_2d=True)
    if rate != RATE:
        sys.exit(f"{path}: need 16 kHz, got {rate} (convert with afconvert -d LEI16@16000 -c 1)")
    return samples[:, 0].astype("<i2").tobytes()


async def run(args) -> dict:
    pcm = load_pcm(Path(args.wav))
    pcm += b"\x00\x00" * (RATE * args.tail_silence_ms // 1000)
    frame_bytes = RATE * FRAME_MS // 1000 * 2
    frames = [pcm[i : i + frame_bytes] for i in range(0, len(pcm), frame_bytes)]
    session_id = args.session_id or str(uuid.uuid4())
    url = args.url.rstrip("/").replace("http://", "ws://").replace("https://", "wss://")
    url += "/api/voice/ws/transcribe"
    headers = {"authorization": f"Bearer {args.token}"} if args.token else {}
    stats = {"partials": [], "events": []}
    t0 = time.monotonic()

    def ms() -> int:
        return int((time.monotonic() - t0) * 1000)

    async with websockets.connect(url, additional_headers=headers, max_size=None) as ws:
        start = {
            "type": "start",
            "protocol": 1,
            "session_id": session_id,
            "conversation_id": str(uuid.uuid4()),
            "lang": args.lang,
            "audio": {"codec": "pcm_s16le", "sample_rate": RATE, "channels": 1, "frame_ms": FRAME_MS},
            "trigger": "button",
        }
        if args.no_store:
            start["store"] = False
        await ws.send(json.dumps(start))
        stats["audio_start"] = ms()
        speech_end_ms = int(len(pcm) / 2 / RATE * 1000) - args.tail_silence_ms

        async def sender():
            next_at = time.monotonic()
            for seq, frame in enumerate(frames, start=1):
                await ws.send(struct.pack(">I", seq) + frame)
                if not args.fast:
                    next_at += FRAME_MS / 1000
                    await asyncio.sleep(max(0, next_at - time.monotonic()))
            stats["audio_end"] = ms()
            if not args.no_stop:
                await ws.send(json.dumps({"type": "stop"}))
                stats["stop_sent"] = ms()
                if not args.quiet:
                    print(f"{ms():6d} ms  -> stop")
            while True:
                await asyncio.sleep(4)
                await ws.send(json.dumps({"type": "ping"}))

        send_task = asyncio.create_task(sender())
        try:
            async for raw in ws:
                msg = json.loads(raw)
                now = ms()
                kind = msg.get("type")
                stats["events"].append((now, msg))
                if kind == "partial":
                    stats["partials"].append(now)
                    stats.setdefault("first_partial", now)
                if not args.quiet:
                    print(f"{now:6d} ms  <- {json.dumps(msg, ensure_ascii=False)}")
                if kind in ("final", "error"):
                    stats["final"] = msg
                    stats["final_at"] = now
                    break
        finally:
            send_task.cancel()
    stats["speech_end_ms"] = speech_end_ms
    return stats


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("wav")
    parser.add_argument("--url", default="http://localhost:8085")
    parser.add_argument("--lang", default="ru")
    parser.add_argument("--token", default="local-test", help="sent as 'authorization: Bearer <token>'")
    parser.add_argument("--session-id")
    parser.add_argument("--tail-silence-ms", type=int, default=0)
    parser.add_argument("--no-stop", action="store_true", help="do not send stop; wait for silence end")
    parser.add_argument("--no-store", action="store_true", help="start.store=false: server keeps no audio or text")
    parser.add_argument("--fast", action="store_true", help="send frames without real-time pacing")
    parser.add_argument("--quiet", action="store_true")
    args = parser.parse_args()
    stats = asyncio.run(run(args))
    final = stats.get("final", {})
    print(json.dumps({"final": final.get("text"), "end_reason": final.get("end_reason")}, ensure_ascii=False))


if __name__ == "__main__":
    main()
