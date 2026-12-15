#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"

python=${PYTHON:-python3}
case "$(uname -s)" in MINGW*|MSYS*) python=${PYTHON:-python} ;; esac
"$python" - "${GIGA_EDGE_MODELS:-all}" <<'PY'
import pathlib
import struct
import subprocess
import sys
import wave

selection = sys.argv[1]
if selection not in ("all", "tts", "asr"):
    sys.exit("GIGA_EDGE_MODELS must be all, tts or asr")

cache = pathlib.Path(".cache")
worker = cache / ("native/voice-worker.exe" if sys.platform == "win32" else "native/voice-worker")
models = cache / "models"
parts = {"tts": ("tts",), "asr": ("asr", "eou"), "all": ("tts", "asr", "eou")}
for path in [worker, *(models / name / "model/standalone.yaml" for name in parts[selection])]:
    if not path.is_file():
        sys.exit(f"Missing {path}. Run GIGA_EDGE_MODELS={selection} tools/gigaedge/setup.sh")


expected = pathlib.Path("ort.version").read_text().strip()
version = subprocess.check_output([worker, "--ort-version"], text=True, timeout=15).strip()
if version != expected:
    sys.exit(f"Expected ONNX Runtime {expected}, found {version}. Run tools/gigaedge/build-desktop.sh")
print(f"ONNX Runtime {version} OK")


def request(kind, frames):
    payload = b"".join(struct.pack("!I", len(frame)) + frame for frame in frames)
    try:
        process = subprocess.run(
            [worker, kind, models / kind / "model"], input=payload, stdout=subprocess.PIPE,
            timeout=90, check=True,
        )
    except (OSError, subprocess.SubprocessError) as error:
        sys.exit(f"{kind}: {error}")
    data = memoryview(process.stdout)
    packets = []
    while data:
        if len(data) < 4:
            sys.exit(f"{kind}: truncated packet header")
        size, = struct.unpack_from("!I", data)
        if len(data) < 4 + size:
            sys.exit(f"{kind}: truncated packet")
        packets.append(bytes(data[4:4 + size]))
        data = data[4 + size:]
    if not packets or packets[0]:
        sys.exit(f"{kind}: missing readiness signal")
    return packets[1:]


if selection != "asr":
    for voice in (b"1", b"2"):
        packets = request("tts", [voice + "Время прогрева двадцать минут.".encode()])
        if not packets or packets[-1]:
            sys.exit("tts: missing end of synthesis")
        pcm = b"".join(packets[:-1])
        if not pcm or len(pcm) % 2 or not any(pcm):
            sys.exit("tts: no PCM signal")
        print(f"TTS voice {voice.decode()} OK ({len(pcm) / 48000:.2f} s)")


if selection != "tts":
    with wave.open("../voice-test-backend/samples/ru_warmup.wav") as sample:
        if (sample.getnchannels(), sample.getsampwidth(), sample.getframerate()) != (1, 2, 16000):
            sys.exit("asr: expected mono PCM16 16 kHz")
        pcm = sample.readframes(sample.getnframes())
    transcript = request("asr", [pcm])
    if len(transcript) != 1 or "20" not in transcript[0].decode():
        sys.exit("asr: unexpected transcript for ru_warmup.wav")
    print("ASR OK (ru_warmup.wav)")
    audio = pcm + bytes(32000)
    ticks = [
        bytes([int(i == 0)]) + audio[i:i + 3200].ljust(3200, bytes(1))
        for i in range(0, len(audio), 3200)
    ]
    events = request("asr", ticks)
    if len(events) != len(ticks) or bytes([2]) not in events:
        sys.exit("eou: missing end of utterance")
    print("EOU OK")
PY
