"""Wire format of the voice API (contract v0.1, protocol 1)."""

import json
import struct
import uuid
from dataclasses import dataclass
from typing import Any, Optional

PROTOCOL = 1
SUPPORTED_PROTOCOLS = (1,)
LANGUAGES = ("ru", "en")
SAMPLE_RATE = 16_000
CODECS = ("pcm_s16le",)
FRAME_MS = (20, 40)
HEADER_BYTES = 4

END_CLIENT_STOP = "client_stop"
END_SILENCE = "silence"
END_NO_SPEECH = "no_speech"
END_MAX_DURATION = "max_duration"
END_SERVER_SHUTDOWN = "server_shutdown"
END_IDLE_TIMEOUT = "idle_timeout"

HTTP_STATUS = {
    "unauthorized": 401,
    "bad_request": 400,
    "too_large": 413,
    "busy": 409,
    "overloaded": 429,
    "asr_failed": 500,
    "unavailable": 503,
    "internal": 500,
}


class VoiceError(Exception):
    def __init__(self, code: str, message: str, retry_after_ms: Optional[int] = None):
        super().__init__(message)
        self.code = code
        self.message = message
        self.retry_after_ms = retry_after_ms
        self.request_id = str(uuid.uuid4())

    @property
    def http_status(self) -> int:
        return HTTP_STATUS.get(self.code, 500)

    def body(self) -> dict:
        body = {"code": self.code, "message": self.message, "request_id": self.request_id}
        if self.retry_after_ms is not None:
            body["retry_after_ms"] = self.retry_after_ms
        return body

    def message_json(self) -> dict:
        return {"type": "error", **self.body()}


@dataclass
class AudioFormat:
    codec: str
    sample_rate: int
    channels: int
    frame_ms: int


@dataclass
class Start:
    protocol: int
    session_id: str
    lang: str
    audio: AudioFormat
    trigger: Optional[str] = None
    conversation_id: Optional[str] = None
    resume_from_seq: Optional[int] = None
    store: bool = True


@dataclass
class Control:
    type: str  # stop | cancel | ping


def decode_text(text: str) -> Any:
    try:
        data = json.loads(text)
    except (ValueError, TypeError):
        raise VoiceError("bad_request", "Message is not JSON")
    if not isinstance(data, dict) or not isinstance(data.get("type"), str):
        raise VoiceError("bad_request", "Message has no type")
    kind = data["type"]
    if kind == "start":
        return _decode_start(data)
    if kind in ("stop", "cancel", "ping"):
        return Control(kind)
    return None


def _require(data: dict, key: str, kind: type) -> Any:
    value = data.get(key)
    if value is None or not isinstance(value, kind) or isinstance(value, bool) and kind is not bool:
        raise VoiceError("bad_request", f"Field '{key}' is missing or invalid")
    return value


def _decode_start(data: dict) -> Start:
    protocol = _require(data, "protocol", int)
    if protocol not in SUPPORTED_PROTOCOLS:
        raise VoiceError("bad_request", f"Unsupported protocol {protocol}")
    session_id = _require(data, "session_id", str).strip()
    if not session_id:
        raise VoiceError("bad_request", "Field 'session_id' is empty")
    lang = _require(data, "lang", str)
    if lang not in LANGUAGES:
        raise VoiceError("bad_request", f"Unsupported lang '{lang}'")
    audio = _require(data, "audio", dict)
    fmt = AudioFormat(
        codec=_require(audio, "codec", str),
        sample_rate=_require(audio, "sample_rate", int),
        channels=_require(audio, "channels", int),
        frame_ms=_require(audio, "frame_ms", int),
    )
    if fmt.codec not in CODECS:
        raise VoiceError("bad_request", f"Unsupported codec '{fmt.codec}'")
    if fmt.sample_rate != SAMPLE_RATE or fmt.channels != 1:
        raise VoiceError("bad_request", "Only 16000 Hz mono is supported")
    if fmt.frame_ms not in FRAME_MS:
        raise VoiceError("bad_request", f"Unsupported frame_ms {fmt.frame_ms}")
    resume = data.get("resume_from_seq")
    if resume is not None and (not isinstance(resume, int) or isinstance(resume, bool) or resume < 0):
        raise VoiceError("bad_request", "Field 'resume_from_seq' is invalid")
    store = data.get("store", True)
    if store is None:
        store = True
    if not isinstance(store, bool):
        raise VoiceError("bad_request", "Field 'store' is invalid")
    conversation_id = data.get("conversation_id")
    trigger = data.get("trigger")
    return Start(
        protocol=protocol,
        session_id=session_id,
        lang=lang,
        audio=fmt,
        trigger=trigger if isinstance(trigger, str) else None,
        conversation_id=conversation_id if isinstance(conversation_id, str) else None,
        resume_from_seq=resume,
        store=store,
    )


def decode_frame(data: bytes) -> tuple[int, bytes]:
    if len(data) < HEADER_BYTES:
        raise VoiceError("bad_request", "Audio frame shorter than its header")
    (seq,) = struct.unpack(">I", data[:HEADER_BYTES])
    pcm = data[HEADER_BYTES:]
    if len(pcm) % 2:
        raise VoiceError("bad_request", "Audio frame has odd byte count")
    return seq, pcm


def encode_frame(seq: int, pcm: bytes) -> bytes:
    return struct.pack(">I", seq) + pcm


def ready(session_id: str, last_seq: int) -> dict:
    return {"type": "ready", "session_id": session_id, "protocol": PROTOCOL, "last_seq": last_seq}


def speech(state: str) -> dict:
    return {"type": "speech", "state": state}


def partial(rev: int, text: str, stable_chars: int) -> dict:
    return {"type": "partial", "rev": rev, "text": text, "stable_chars": stable_chars}


def final(text: str, lang: str, end_reason: str, audio_ms: int, timings_ms: dict) -> dict:
    return {
        "type": "final",
        "text": text,
        "lang": lang,
        "end_reason": end_reason,
        "audio_ms": audio_ms,
        "timings_ms": timings_ms,
    }


PONG = {"type": "pong"}
