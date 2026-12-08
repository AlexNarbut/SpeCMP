"""One utterance of ws/transcribe, independent of the socket that carries it."""

import asyncio
import logging
import time
from dataclasses import dataclass
from typing import Awaitable, Callable, Optional

import numpy as np

from . import protocol as p
from .asr import AsrEngine, AsrWorker
from .journal import Journal
from .vad import EndpointConfig, Endpointer, SpeechProbability, WindowedVad

log = logging.getLogger("voice.session")

Emit = Callable[[dict], Awaitable[None]]



@dataclass
class _End:
    reason: str


def pcm_to_float(pcm: bytes) -> np.ndarray:
    return np.frombuffer(pcm, dtype="<i2").astype(np.float32) / 32768.0


def stable_prefix(previous: str, current: str) -> int:
    common = 0
    for a, b in zip(previous, current):
        if a != b:
            break
        common += 1
    if common == len(previous) and common < len(current) and current[common] == " ":
        return common + 1
    if common == len(previous) == len(current):
        return common
    cut = current.rfind(" ", 0, common)
    return cut + 1 if cut >= 0 else 0


@dataclass
class SessionDeps:
    asr: AsrEngine
    worker: AsrWorker
    vad_factory: Callable[[], SpeechProbability]
    endpoint: EndpointConfig
    step_ms: int = 160
    journal: Optional[Journal] = None


class Utterance:
    def __init__(self, start: p.Start, deps: SessionDeps, emit: Optional[Emit]):
        self.start = start
        self.session_id = start.session_id
        self.lang = start.lang
        self._deps = deps
        self._emit = emit
        self._queue: asyncio.Queue = asyncio.Queue()
        self._vad = WindowedVad(deps.vad_factory())
        self.endpointer = Endpointer(deps.endpoint)
        self._stream = None
        self._pending: list[np.ndarray] = []
        self._pending_samples = 0
        self._step_samples = deps.step_ms * 16
        self.last_seq = 0
        self.received_samples = 0
        self.rev = 0
        self.text = ""
        self.state = "active"
        self.final_message: Optional[dict] = None
        self.done = asyncio.Event()
        self.started_at = time.monotonic()
        self.first_partial_ms: Optional[int] = None
        self.asr_ms = 0
        self.task: Optional[asyncio.Task] = None
        self.user_key = ""
        self.client: Optional[dict] = None
        self.resumes = 0
        self.detached_at: Optional[float] = None
        self.store = start.store
        self._audio: Optional[list[bytes]] = [] if deps.journal is not None and self.store else None

    @property
    def active(self) -> bool:
        return self.state == "active"

    def forbid_store(self):
        self.store = False
        self._audio = None

    def attach(self, emit: Optional[Emit]):
        self._emit = emit
        self.detached_at = None if emit else time.monotonic()

    def launch(self) -> asyncio.Task:
        self.task = asyncio.create_task(self._run(), name=f"utterance-{self.session_id}")
        return self.task

    def push_frame(self, seq: int, pcm: bytes) -> bool:
        if not self.active or seq <= self.last_seq:
            return False
        self.last_seq = seq
        self._queue.put_nowait(pcm)
        return True

    def stop(self, reason: str = p.END_CLIENT_STOP):
        if self.active:
            self._queue.put_nowait(_End(reason))

    def shutdown(self):
        self.stop(p.END_SERVER_SHUTDOWN)

    def cancel(self, reason: str = "client_cancel"):
        if self.state in ("active", "finishing"):
            self.state = "cancelled"
            self._emit = None
            if self.task:
                self.task.cancel()
            self._journal("cancelled", end_reason=reason, text=self.text)
            self.done.set()

    async def _send(self, message: dict):
        emit = self._emit
        if emit is None:
            return
        try:
            await emit(message)
        except Exception as exc:  # socket gone: keep the session for resume
            log.info("session %s: send failed (%s)", self.session_id, exc)
            self.attach(None)

    async def _run(self):
        try:
            self._stream = await self._deps.worker.run(self._deps.asr.new_stream, self.lang)
            while self.active:
                item = await self._queue.get()
                batch = [item]
                while not self._queue.empty():
                    batch.append(self._queue.get_nowait())
                reason = await self._consume(batch)
                if reason:
                    await self._finish(reason)
        except asyncio.CancelledError:
            raise
        except Exception as exc:
            log.exception("session %s failed", self.session_id)
            self.state = "done"
            error = p.VoiceError("asr_failed", f"Recognition failed: {exc}")
            await self._send(error.message_json())
            self._journal("error", text=self.text, error=f"{type(exc).__name__}: {exc}")
            self.done.set()

    async def _consume(self, batch: list) -> Optional[str]:
        for item in batch:
            if isinstance(item, _End):
                await self._feed_asr(force=True)
                return item.reason
            samples = pcm_to_float(item)
            self.received_samples += samples.size
            if self._audio is not None:
                self._audio.append(item)
            self._pending.append(samples)
            self._pending_samples += samples.size
            for prob in self._vad.feed(samples):
                for kind, value in self.endpointer.on_window(prob):
                    if kind == "speech":
                        await self._send(p.speech(value))
                    elif kind == "end":
                        await self._feed_asr(force=True)
                        return value
        await self._feed_asr(force=False)
        return None

    async def _feed_asr(self, force: bool):
        if not self._pending or (not force and self._pending_samples < self._step_samples):
            return
        chunk = np.concatenate(self._pending)
        self._pending, self._pending_samples = [], 0
        started = time.monotonic()
        text = await self._deps.worker.run(self._stream.feed, chunk)
        self.asr_ms += int((time.monotonic() - started) * 1000)
        await self._publish(text.strip())

    async def _publish(self, text: str):
        if text == self.text or not text or not self.active:
            return
        stable = stable_prefix(self.text, text)
        self.text = text
        self.rev += 1
        if self.first_partial_ms is None:
            self.first_partial_ms = int((time.monotonic() - self.started_at) * 1000)
        await self._send(p.partial(self.rev, text, stable))

    async def _finish(self, reason: str):
        self.state = "finishing"
        started = time.monotonic()
        text = await self._deps.worker.run(self._stream.finish)
        finalize_ms = int((time.monotonic() - started) * 1000)
        if reason == p.END_NO_SPEECH:
            text = ""
        audio_ms = self.received_samples * 1000 // 16_000
        self.final_message = p.final(
            text,
            self.lang,
            reason,
            audio_ms,
            {"asr_finalize": finalize_ms, "asr": self.asr_ms + finalize_ms},
        )
        self.state = "done"
        log.info(
            "session %s final (%s, %d ms audio, speech %d ms): %r",
            self.session_id,
            reason,
            audio_ms,
            self.endpointer.speech_ms,
            text if self.store else "<store=false>",
        )
        await self._send(self.final_message)
        self._journal("final", end_reason=reason, text=text)
        self.done.set()

    def _journal(self, status: str, end_reason: Optional[str] = None, text: str = "", error: Optional[str] = None):
        journal = self._deps.journal
        if journal is None:
            return
        if not self.store:
            journal.record({
                "kind": "stream",
                "status": status,
                "session_id": self.session_id,
                "stored": False,
                "audio_ms": self.received_samples * 1000 // 16_000,
                "end_reason": end_reason,
            })
            return
        audio = np.frombuffer(b"".join(self._audio), dtype="<i2") if self._audio else None
        timings = dict((self.final_message or {}).get("timings_ms") or {"asr": self.asr_ms})
        timings["first_partial"] = self.first_partial_ms
        timings["total"] = int((time.monotonic() - self.started_at) * 1000)
        entry = {
            "kind": "stream",
            "status": status,
            "session_id": self.session_id,
            "conversation_id": self.start.conversation_id,
            "trigger": self.start.trigger,
            "client": self.client,
            "lang": self.lang,
            "audio_ms": self.received_samples * 1000 // 16_000,
            "speech_ms": self.endpointer.speech_ms,
            "end_reason": end_reason,
            "partials": self.rev,
            "resumes": self.resumes,
            "raw_text": text,
            "cleaned_text": None,
            "processed_by": None,
            "fallback_reason": None,
            "timings_ms": timings,
            "versions": {"asr": self._deps.asr.name},
        }
        if error:
            entry["error"] = error
        journal.record(entry, audio)


def transcribe_offline(
    deps: SessionDeps, samples: np.ndarray, lang: str, with_partials: bool
) -> dict:
    """Method 2: same model and stream settings as the socket, run on the worker thread."""
    vad = WindowedVad(deps.vad_factory())
    endpointer = Endpointer(
        EndpointConfig(
            threshold=deps.endpoint.threshold,
            min_speech_ms=deps.endpoint.min_speech_ms,
            pause_ms=deps.endpoint.pause_ms,
            silence_end_ms=10**9,
            no_speech_ms=10**9,
            max_utterance_ms=10**9,
        )
    )
    for prob in vad.feed(samples):
        endpointer.on_window(prob)
    stream = deps.asr.new_stream(lang)
    step = deps.step_ms * 16
    partials, previous = [], ""
    for offset in range(0, samples.size, step):
        text = stream.feed(samples[offset : offset + step]).strip()
        if text and text != previous:
            previous = text
            at_ms = min(offset + step, samples.size) * 1000 // 16_000
            partials.append({"at_ms": at_ms, "text": text})
    text = stream.finish()
    speech_ms = min(endpointer.speech_ms, samples.size * 1000 // 16_000)
    if not endpointer.heard_speech:
        text = ""
    result = {"text": text, "speech_ms": speech_ms, "partial_count": len(partials)}
    if with_partials:
        result["partials"] = partials
    return result
