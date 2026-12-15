import struct

import numpy as np
import pytest
from fastapi.testclient import TestClient

from voicelocal.cleanup import Interpreter
from voicelocal.config import Limits, Settings
from voicelocal.server import Service, create_app
from voicelocal.vad import EnergyProbability

RATE = 16_000


class FakeStream:
    """One word per 320 ms of loud audio; final adds a capital letter and a period."""

    def __init__(self):
        self.loud = 0

    def feed(self, samples):
        rms_frames = samples.reshape(-1, 160) if samples.size % 160 == 0 else samples[None]
        self.loud += sum(160 for f in rms_frames if np.sqrt(np.mean(f**2)) > 0.02)
        return " ".join(["слово"] * (self.loud // (RATE * 32 // 100)))

    def finish(self):
        text = " ".join(["слово"] * max(1, self.loud // (RATE * 32 // 100))) if self.loud else ""
        return (text[:1].upper() + text[1:] + ".") if text else ""


class FakeAsr:
    name = "fake-asr"
    ready = True

    def new_stream(self, lang):
        return FakeStream()

    def transcribe(self, samples, lang):
        stream = FakeStream()
        stream.feed(samples)
        return stream.finish()


def tone(ms: int, amp: float = 0.3) -> np.ndarray:
    t = np.arange(RATE * ms // 1000) / RATE
    return (amp * np.sin(2 * np.pi * 220 * t)).astype(np.float32)


def silence(ms: int) -> np.ndarray:
    return np.zeros(RATE * ms // 1000, dtype=np.float32)


def frames(samples: np.ndarray, frame_ms: int = 20, first_seq: int = 1):
    pcm = (np.clip(samples, -1, 1) * 32767).astype("<i2").tobytes()
    size = RATE * frame_ms // 1000 * 2
    for i, offset in enumerate(range(0, len(pcm), size)):
        yield struct.pack(">I", first_seq + i) + pcm[offset : offset + size]


def start_msg(session_id="s-1", **overrides):
    msg = {
        "type": "start",
        "protocol": 1,
        "session_id": session_id,
        "lang": "ru",
        "audio": {"codec": "pcm_s16le", "sample_rate": RATE, "channels": 1, "frame_ms": 20},
        "trigger": "button",
    }
    msg.update(overrides)
    return msg


def make_settings(**limit_overrides) -> Settings:
    limits = Limits(silence_end_ms=1_000, no_speech_ms=1_000, max_utterance_ms=4_000)
    for key, value in limit_overrides.items():
        setattr(limits, key, value)
    settings = Settings(vad_kind="energy", limits=limits, max_sessions=2)
    return settings


@pytest.fixture
def service_factory():
    def build(cleaner=None, journal_dir=None, **limit_overrides):
        settings = make_settings(**limit_overrides)
        settings.journal_dir = journal_dir
        service = Service(
            settings, FakeAsr(), Interpreter(cleaner, "fake-llm" if cleaner else None), EnergyProbability
        )
        return service

    return build


@pytest.fixture
def client(service_factory):
    with TestClient(create_app(service_factory(), load_asr=False)) as c:
        yield c
