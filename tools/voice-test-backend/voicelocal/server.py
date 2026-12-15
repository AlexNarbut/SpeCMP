"""HTTP/WS entry points of the local voice service."""

import asyncio
import io
import logging
import time
import uuid
from contextlib import asynccontextmanager
from typing import Optional

import numpy as np
from fastapi import FastAPI, Request, WebSocket, WebSocketDisconnect
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from starlette.datastructures import UploadFile

from . import protocol as p
from .asr import AsrEngine, AsrWorker
from .cleanup import PROMPT_VERSION, Interpreter, LlamaServerCleaner
from .config import Settings
from .journal import Journal, client_info
from .manager import SessionManager
from .session import SessionDeps, transcribe_offline
from .vad import EndpointConfig, EnergyProbability, SileroProbability

log = logging.getLogger("voice.server")


def auth_of(headers) -> tuple[str, str]:
    """Never rejects: reports which header arrived and a key to group sessions by user."""
    for name in ("spec-api-key", "authorization"):
        value = headers.get(name)
        if value:
            return name, value
    return "none", ""


class Service:
    def __init__(self, settings: Settings, asr: AsrEngine, interpreter: Interpreter, vad_factory=None):
        self.settings = settings
        self.asr = asr
        self.interpreter = interpreter
        self.worker = AsrWorker()
        self.journal = (
            Journal(settings.journal_dir, settings.journal_audio, settings.journal_retention_days)
            if settings.journal_dir is not None
            else None
        )
        limits = settings.limits
        if vad_factory is None:
            vad_factory = SileroProbability if settings.vad_kind == "silero" else EnergyProbability
        self.deps = SessionDeps(
            asr=asr,
            worker=self.worker,
            vad_factory=vad_factory,
            endpoint=EndpointConfig(
                threshold=settings.vad_threshold,
                min_speech_ms=settings.vad_min_speech_ms,
                pause_ms=settings.vad_pause_ms,
                silence_end_ms=limits.silence_end_ms,
                no_speech_ms=limits.no_speech_ms,
                max_utterance_ms=limits.max_utterance_ms,
            ),
            step_ms=settings.asr_step_ms,
            journal=self.journal,
        )
        self.manager = SessionManager(
            self.deps, limits, settings.max_sessions, settings.overloaded_retry_ms
        )
        self.llm_ok = False

    async def refresh_llm(self) -> bool:
        cleaner = self.interpreter.cleaner
        healthy = getattr(cleaner, "healthy", None)
        if cleaner is None:
            self.llm_ok = False
        elif healthy is None:
            self.llm_ok = True
        else:
            self.llm_ok = await healthy()
        return self.llm_ok


def create_app(service: Service, load_asr: bool = True) -> FastAPI:
    settings = service.settings

    @asynccontextmanager
    async def lifespan(app: FastAPI):
        if load_asr and not service.asr.ready:
            loader = getattr(service.asr, "load", None)
            if loader:
                asyncio.get_running_loop().run_in_executor(None, _load, service)
        purger = None
        if service.journal is not None:
            await _purge(service.journal)
            purger = asyncio.create_task(_purge_daily(service.journal))
        yield
        if purger is not None:
            purger.cancel()
        await service.manager.shutdown()

    app = FastAPI(title="specmp-voice-local", lifespan=lifespan)
    app.state.service = service

    @app.middleware("http")
    async def log_auth(request: Request, call_next):
        header, _ = auth_of(request.headers)
        started = time.monotonic()
        response = await call_next(request)
        log.info(
            "%s %s -> %d (%d ms, auth: %s)",
            request.method,
            request.url.path,
            response.status_code,
            int((time.monotonic() - started) * 1000),
            header,
        )
        return response

    @app.exception_handler(p.VoiceError)
    async def voice_error(_: Request, exc: p.VoiceError):
        return JSONResponse(exc.body(), status_code=exc.http_status)

    @app.exception_handler(RequestValidationError)
    async def validation_error(_: Request, exc: RequestValidationError):
        err = p.VoiceError("bad_request", str(exc.errors()[:1]))
        return JSONResponse(err.body(), status_code=400)

    @app.exception_handler(Exception)
    async def internal_error(_: Request, exc: Exception):
        log.exception("internal error")
        err = p.VoiceError("internal", f"{type(exc).__name__}: {exc}")
        return JSONResponse(err.body(), status_code=500)

    @app.get("/api/Voice/Info")
    async def info():
        llm_ok = await service.refresh_llm()
        asr_ok = service.asr.ready and not service.manager.shutting_down
        status = "ok" if asr_ok and llm_ok else "degraded" if asr_ok else "unavailable"
        limits = settings.limits
        return {
            "protocol": p.PROTOCOL,
            "status": status,
            "languages": list(p.LANGUAGES),
            "audio": {
                "codecs": list(p.CODECS),
                "sample_rates": [p.SAMPLE_RATE],
                "frame_ms": list(p.FRAME_MS),
            },
            "features": {
                "transcribe_file": asr_ok,
                "transcribe_stream": asr_ok,
                "semantic_end": False,
                "interpret": llm_ok,
                "feedback": False,
            },
            "limits": {
                "max_utterance_ms": limits.max_utterance_ms,
                "silence_end_ms": limits.silence_end_ms,
                "no_speech_ms": limits.no_speech_ms,
                "max_file_bytes": limits.max_file_bytes,
                "sessions_per_user": limits.sessions_per_user,
            },
            "versions": {
                "asr": service.asr.name,
                "llm": service.interpreter.llm_name if llm_ok else None,
                "prompt": PROMPT_VERSION if llm_ok else None,
                "actions": None,
            },
        }

    @app.post("/api/Voice/Transcribe")
    async def transcribe(request: Request):
        started = time.monotonic()
        if not service.asr.ready:
            raise p.VoiceError("unavailable", "ASR model is not loaded", 5_000)
        length = request.headers.get("content-length")
        if length and int(length) > settings.limits.max_file_bytes + 64_000:
            raise p.VoiceError("too_large", "File is larger than max_file_bytes")
        form = await request.form()
        upload = form.get("file")
        lang = form.get("lang")
        if not isinstance(upload, UploadFile):
            raise p.VoiceError("bad_request", "Field 'file' is missing")
        if lang not in p.LANGUAGES:
            raise p.VoiceError("bad_request", "Field 'lang' must be 'ru' or 'en'")
        data = await upload.read()
        if len(data) > settings.limits.max_file_bytes:
            raise p.VoiceError("too_large", "File is larger than max_file_bytes")
        samples = read_wav(data)
        audio_ms = samples.size * 1000 // p.SAMPLE_RATE
        if audio_ms > settings.limits.max_utterance_ms:
            raise p.VoiceError("too_large", "Recording is longer than max_utterance_ms")
        with_partials = str(form.get("with_partials", "")).lower() in ("true", "1", "yes")
        session_id = str(form.get("session_id") or uuid.uuid4())
        asr_started = time.monotonic()
        try:
            result = await service.worker.run(
                transcribe_offline, service.deps, samples, lang, with_partials
            )
        except Exception as exc:
            log.exception("transcribe failed")
            raise p.VoiceError("asr_failed", f"Recognition failed: {exc}")
        asr_ms = int((time.monotonic() - asr_started) * 1000)
        body = {
            "session_id": session_id,
            "text": result["text"],
            "lang": lang,
            "audio_ms": audio_ms,
            "speech_ms": result["speech_ms"],
        }
        if with_partials:
            body["partials"] = result["partials"]
        body["timings_ms"] = {"asr": asr_ms, "total": int((time.monotonic() - started) * 1000)}
        body["versions"] = {"asr": service.asr.name}
        if service.journal is not None:
            conversation_id = form.get("conversation_id")
            service.journal.record(
                {
                    "kind": "file",
                    "status": "final",
                    "session_id": session_id,
                    "conversation_id": str(conversation_id) if conversation_id else None,
                    "trigger": None,
                    "client": _client(request),
                    "lang": lang,
                    "audio_ms": audio_ms,
                    "speech_ms": result["speech_ms"],
                    "end_reason": None,
                    "partials": result["partial_count"],
                    "raw_text": result["text"],
                    "cleaned_text": None,
                    "processed_by": None,
                    "fallback_reason": None,
                    "timings_ms": body["timings_ms"],
                    "versions": body["versions"],
                },
                samples,
            )
        return body

    @app.post("/api/Voice/Interpret")
    async def interpret(request: Request):
        try:
            data = await request.json()
        except Exception:
            raise p.VoiceError("bad_request", "Body is not JSON")
        if not isinstance(data, dict):
            raise p.VoiceError("bad_request", "Body is not an object")
        text = data.get("text")
        session_id = data.get("session_id")
        lang = data.get("lang")
        if not isinstance(text, str):
            raise p.VoiceError("bad_request", "Field 'text' is missing")
        if not isinstance(session_id, str) or not session_id:
            raise p.VoiceError("bad_request", "Field 'session_id' is missing")
        if lang not in p.LANGUAGES:
            raise p.VoiceError("bad_request", "Field 'lang' must be 'ru' or 'en'")
        expect = data.get("expect", "command")
        if expect not in (None, "command", "confirm", "pin"):
            raise p.VoiceError("bad_request", "Field 'expect' is invalid")
        actions = data.get("actions")
        if actions is not None and (not isinstance(actions, list) or len(actions) > settings.limits.max_actions):
            raise p.VoiceError("bad_request", "Field 'actions' is invalid or too long")
        if len(text) > settings.limits.max_interpret_chars:
            raise p.VoiceError("too_large", "Text is longer than the limit")
        result = await service.interpreter.interpret(session_id, text, lang)
        if service.journal is not None:
            conversation_id = data.get("conversation_id")
            secret = expect == "pin"
            service.journal.record(
                {
                    "kind": "interpret",
                    "status": "done",
                    "session_id": session_id,
                    "conversation_id": conversation_id if isinstance(conversation_id, str) else None,
                    "expect": expect,
                    "client": _client(request),
                    "lang": lang,
                    "raw_text": None if secret else result["raw_text"],
                    "cleaned_text": None if secret else result["cleaned_text"],
                    "redacted": "expect=pin" if secret else None,
                    "action": result["action"],
                    "processed_by": result["processed_by"],
                    "fallback_reason": result.get("fallback_reason"),
                    "timings_ms": result["timings_ms"],
                    "versions": {"llm": service.interpreter.llm_name, "prompt": PROMPT_VERSION},
                }
            )
        return result

    @app.websocket("/api/voice/ws/transcribe")
    async def ws_transcribe(ws: WebSocket):
        header, user = auth_of(ws.headers)
        user_key = user or (ws.client.host if ws.client else "")
        log.info("ws connect from %s (auth: %s)", ws.client.host if ws.client else "?", header)
        if not service.asr.ready or service.manager.shutting_down:
            err = p.VoiceError("unavailable", "ASR model is not loaded", 5_000)
            try:
                await ws.send_denial_response(JSONResponse(err.body(), status_code=503))
                return
            except RuntimeError:
                pass
        await ws.accept()
        client = client_info(header, user, ws.client.host if ws.client else None)
        await Connection(service, ws, user_key, client).serve()

    return app


def _client(request: Request) -> dict:
    header, value = auth_of(request.headers)
    return client_info(header, value, request.client.host if request.client else None)


PURGE_INTERVAL_S = 24 * 3600


async def _purge(journal: Journal):
    try:
        await asyncio.to_thread(journal.purge_expired)
    except Exception:
        log.exception("journal cleanup failed")


async def _purge_daily(journal: Journal):
    while True:
        await asyncio.sleep(PURGE_INTERVAL_S)
        await _purge(journal)


def _load(service: Service):
    try:
        service.asr.load()
    except Exception:
        log.exception("ASR model failed to load")


def read_wav(data: bytes) -> np.ndarray:
    import soundfile as sf

    if data[:4] != b"RIFF" or data[8:12] != b"WAVE":
        raise p.VoiceError("bad_request", "Only audio/wav is supported")
    try:
        samples, rate = sf.read(io.BytesIO(data), dtype="float32", always_2d=True)
    except Exception as exc:
        raise p.VoiceError("bad_request", f"Unreadable WAV: {exc}")
    mono = samples.mean(axis=1)
    if rate < p.SAMPLE_RATE:
        raise p.VoiceError("bad_request", "Sample rate below 16 kHz")
    if rate != p.SAMPLE_RATE:
        import torch
        import torchaudio.functional as F

        mono = F.resample(torch.from_numpy(mono), rate, p.SAMPLE_RATE).numpy()
    return np.ascontiguousarray(mono, dtype=np.float32)


class Connection:
    def __init__(self, service: Service, ws: WebSocket, user_key: str, client: Optional[dict] = None):
        self.service = service
        self.ws = ws
        self.user_key = user_key
        self.client = client
        self.utt = None
        self.last_activity = time.monotonic()
        self._send_lock = asyncio.Lock()
        self.closed = False

    async def send(self, message: dict):
        if self.closed:
            raise ConnectionError("closed")
        async with self._send_lock:
            await self.ws.send_json(message)

    async def serve(self):
        watchdog = asyncio.create_task(self._watchdog())
        try:
            while True:
                message = await self.ws.receive()
                if message["type"] == "websocket.disconnect":
                    break
                self.last_activity = time.monotonic()
                if message.get("bytes") is not None:
                    await self._on_frame(message["bytes"])
                elif message.get("text") is not None:
                    if not await self._on_text(message["text"]):
                        break
        except WebSocketDisconnect:
            pass
        finally:
            self.closed = True
            watchdog.cancel()
            if self.utt is not None:
                self.service.manager.detach(self.utt)
            log.info("ws disconnected")

    async def _fail(self, error: p.VoiceError) -> bool:
        log.info("ws error %s: %s", error.code, error.message)
        try:
            await self.send(error.message_json())
            await self.ws.close()
        except Exception:
            pass
        return False

    async def _on_text(self, text: str) -> bool:
        try:
            message = p.decode_text(text)
        except p.VoiceError as error:
            return await self._fail(error)
        if message is None:
            return True
        if isinstance(message, p.Start):
            return await self._on_start(message)
        if message.type == "ping":
            await self.send(p.PONG)
        elif message.type == "stop" and self.utt is not None:
            self.utt.stop()
        elif message.type == "cancel" and self.utt is not None:
            log.info("session %s cancelled", self.utt.session_id)
            self.utt.cancel()
            self.utt = None
        return True

    async def _on_start(self, start: p.Start) -> bool:
        if self.utt is not None and self.utt.state in ("active", "finishing"):
            if self.utt.session_id != start.session_id:
                return await self._fail(p.VoiceError("busy", "An utterance is already in progress"))
        try:
            kind, value = self.service.manager.open(start, self.user_key, self.send, self.client)
        except p.VoiceError as error:
            return await self._fail(error)
        log.info(
            "session %s %s (lang %s, frame %d ms, trigger %s, conversation %s)",
            start.session_id,
            kind,
            start.lang,
            start.audio.frame_ms,
            start.trigger,
            start.conversation_id,
        )
        if kind == "replay":
            if value is None:
                return await self._fail(p.VoiceError("bad_request", "Session was cancelled"))
            await self.send(p.ready(start.session_id, 0))
            await self.send(value)
            self.utt = None
            return True
        self.utt = value
        await self.send(p.ready(start.session_id, value.last_seq if kind == "resume" else 0))
        return True

    async def _on_frame(self, data: bytes):
        try:
            seq, pcm = p.decode_frame(data)
        except p.VoiceError as error:
            log.info("dropped malformed frame: %s", error.message)
            return
        if self.utt is not None:
            self.utt.push_frame(seq, pcm)

    async def _watchdog(self):
        idle = self.service.settings.limits.idle_timeout_ms / 1000
        while True:
            await asyncio.sleep(0.5)
            if time.monotonic() - self.last_activity < idle:
                continue
            log.info("ws idle for %.0f s, closing", idle)
            utt = self.utt
            if utt is not None and utt.active:
                utt.stop(p.END_IDLE_TIMEOUT)
                try:
                    await asyncio.wait_for(utt.done.wait(), timeout=5)
                except asyncio.TimeoutError:
                    pass
            await self.ws.close()
            return
