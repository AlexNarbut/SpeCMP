"""Phrase journal for quality review: one JSON line per phrase or Interpret call, plus the phrase audio.

logs/phrases-YYYY-MM-DD.jsonl and logs/audio/YYYY-MM-DD/<session_id>.wav (16 kHz mono PCM16).
Writing never fails a request: errors are only logged. Days older than the retention period are deleted.
"""

import hashlib
import json
import logging
import re
import shutil
import threading
from datetime import date, datetime, timedelta
from pathlib import Path
from typing import Optional

import numpy as np

log = logging.getLogger("voice.journal")

RATE = 16_000
_SAFE_ID = re.compile(r"^[A-Za-z0-9._-]{1,80}$")
_JOURNAL_FILE = re.compile(r"^phrases-(\d{4}-\d{2}-\d{2})\.jsonl$")
_DAY_DIR = re.compile(r"^(\d{4}-\d{2}-\d{2})$")


def client_info(auth_header: str, auth_value: str, ip: Optional[str]) -> dict:
    """Which auth header came, a short hash of its value to tell users apart, and the peer IP."""
    user = hashlib.sha256(auth_value.encode()).hexdigest()[:8] if auth_value else None
    return {"auth": auth_header, "user": user, "ip": ip}


def safe_name(session_id: str) -> str:
    if _SAFE_ID.match(session_id) and session_id not in (".", ".."):
        return session_id
    return "sid-" + hashlib.sha256(session_id.encode()).hexdigest()[:16]


class Journal:
    def __init__(self, root: Path, save_audio: bool = True, retention_days: int = 90):
        self.root = Path(root)
        self.save_audio = save_audio
        self.retention_days = retention_days
        self._lock = threading.Lock()

    def purge_expired(self, today: Optional[date] = None) -> list[str]:
        """Deletes journal files and audio day folders older than retention_days; 0 keeps everything."""
        if self.retention_days <= 0 or not self.root.is_dir():
            return []
        oldest = (today or datetime.now().astimezone().date()) - timedelta(days=self.retention_days)
        removed = []
        candidates = [(p, _JOURNAL_FILE.match(p.name)) for p in self.root.iterdir() if p.is_file()]
        audio_root = self.root / "audio"
        if audio_root.is_dir():
            candidates += [(p, _DAY_DIR.match(p.name)) for p in audio_root.iterdir() if p.is_dir()]
        for path, match in candidates:
            if not match:
                continue
            try:
                day = date.fromisoformat(match.group(1))
            except ValueError:
                continue
            if day >= oldest:
                continue
            try:
                with self._lock:
                    if path.is_dir():
                        shutil.rmtree(path)
                    else:
                        path.unlink()
                removed.append(str(path.relative_to(self.root)))
            except OSError:
                log.exception("journal cleanup failed for %s", path)
        if removed:
            log.info("journal retention %d days: removed %s", self.retention_days, ", ".join(sorted(removed)))
        return removed

    def path_for(self, day: str) -> Path:
        return self.root / f"phrases-{day}.jsonl"

    def record(self, entry: dict, audio: Optional[np.ndarray] = None) -> Optional[dict]:
        try:
            now = datetime.now().astimezone()
            day = now.strftime("%Y-%m-%d")
            line = {"time": now.isoformat(timespec="milliseconds"), **entry}
            if audio is not None and self.save_audio and audio.size:
                line["audio_file"] = self._write_audio(day, str(entry.get("session_id") or "unknown"), audio)
            with self._lock:
                self.root.mkdir(parents=True, exist_ok=True)
                with self.path_for(day).open("a", encoding="utf-8") as out:
                    out.write(json.dumps(line, ensure_ascii=False) + "\n")
            return line
        except Exception:
            log.exception("journal write failed")
            return None

    def _write_audio(self, day: str, session_id: str, audio: np.ndarray) -> str:
        import soundfile as sf

        folder = self.root / "audio" / day
        folder.mkdir(parents=True, exist_ok=True)
        name = safe_name(session_id)
        target = folder / f"{name}.wav"
        n = 2
        while target.exists():
            target = folder / f"{name}-{n}.wav"
            n += 1
        if audio.dtype == np.int16:
            data = audio
        else:
            data = (np.clip(audio, -1.0, 1.0) * 32767).astype(np.int16)
        sf.write(str(target), data, RATE, subtype="PCM_16")
        return str(target.relative_to(self.root))
