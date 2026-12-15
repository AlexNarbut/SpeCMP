"""Registry of utterances: limits, busy/overloaded, resume and replay of finals."""

import asyncio
import logging
import time
from typing import Optional

from . import protocol as p
from .config import Limits
from .session import Emit, SessionDeps, Utterance

log = logging.getLogger("voice.manager")


class SessionManager:
    def __init__(self, deps: SessionDeps, limits: Limits, max_sessions: int, retry_ms: int):
        self.deps = deps
        self.limits = limits
        self.max_sessions = max_sessions
        self.retry_ms = retry_ms
        self.active: dict[str, Utterance] = {}
        self.finished: dict[str, tuple[Optional[dict], float]] = {}
        self.shutting_down = False
        self.available = True

    def _gc(self):
        now = time.monotonic()
        keep_final = self.limits.final_keep_ms / 1000
        for sid, (_, at) in list(self.finished.items()):
            if now - at > keep_final:
                del self.finished[sid]
        keep = self.limits.resume_keep_ms / 1000
        for sid, utt in list(self.active.items()):
            if utt.detached_at is not None and now - utt.detached_at > keep:
                log.info("session %s: dropped %ds after disconnect", sid, int(keep))
                utt.cancel("resume_timeout")
            if utt.done.is_set():
                self._retire(utt)

    def _retire(self, utt: Utterance):
        if self.active.get(utt.session_id) is utt:
            del self.active[utt.session_id]
            if utt.state != "cancelled":
                self.finished[utt.session_id] = (utt.final_message, time.monotonic())
            else:
                self.finished[utt.session_id] = (None, time.monotonic())

    def open(
        self, start: p.Start, user_key: str, emit: Emit, client: Optional[dict] = None
    ) -> tuple[str, Utterance | dict | None]:
        """Returns ("new"|"resume", utterance) or ("replay", final or None)."""
        self._gc()
        if start.session_id in self.finished:
            return "replay", self.finished[start.session_id][0]
        existing = self.active.get(start.session_id)
        if existing is not None:
            existing.attach(emit)
            existing.resumes += 1
            if not start.store:
                existing.forbid_store()
            return "resume", existing
        if self.shutting_down or not self.available:
            raise p.VoiceError("unavailable", "Voice service is not available", 5_000)
        attached = [u for u in self.active.values() if u.detached_at is None]
        if len(attached) >= self.max_sessions:
            raise p.VoiceError("overloaded", "No free recognition slots", self.retry_ms)
        mine = [u for u in attached if u.user_key == user_key]
        if len(mine) >= self.limits.sessions_per_user:
            raise p.VoiceError("busy", "Another utterance of this user is in progress")
        utt = Utterance(start, self.deps, emit)
        utt.user_key = user_key
        utt.client = client
        self.active[start.session_id] = utt
        utt.launch()
        utt.done_waiter = asyncio.create_task(self._retire_when_done(utt))
        return "new", utt

    async def _retire_when_done(self, utt: Utterance):
        await utt.done.wait()
        self._retire(utt)

    def detach(self, utt: Utterance):
        if utt.state in ("active", "finishing"):
            utt.attach(None)
            asyncio.get_running_loop().call_later(
                self.limits.resume_keep_ms / 1000 + 0.1, self._gc
            )

    async def shutdown(self, timeout: float = 5.0):
        self.shutting_down = True
        utts = [u for u in self.active.values() if u.active]
        for utt in utts:
            utt.shutdown()
        if utts:
            await asyncio.wait([asyncio.create_task(u.done.wait()) for u in utts], timeout=timeout)
