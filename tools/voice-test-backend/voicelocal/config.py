import os
from dataclasses import dataclass, field
from pathlib import Path
from typing import Optional

ROOT = Path(__file__).resolve().parent.parent


def _int(name: str, default: int) -> int:
    return int(os.environ.get(name, default))


def _str(name: str, default: str) -> str:
    return os.environ.get(name, default)


def _bool(name: str, default: bool) -> bool:
    value = os.environ.get(name)
    if value is None:
        return default
    return value.strip().lower() in ("1", "true", "yes", "on")


@dataclass
class Limits:
    max_utterance_ms: int = 60_000
    silence_end_ms: int = 5_000
    no_speech_ms: int = 5_000
    max_file_bytes: int = 4_000_000
    sessions_per_user: int = 1
    max_interpret_chars: int = 2_000
    max_actions: int = 64
    idle_timeout_ms: int = 10_000
    resume_keep_ms: int = 15_000
    final_keep_ms: int = 60_000


@dataclass
class Settings:
    host: str = "0.0.0.0"
    port: int = 8085
    models_dir: Path = ROOT / "models"
    asr_model: str = "v4_rnnt"
    asr_device: str = "auto"
    asr_future_context_ms: int = 160
    asr_step_ms: int = 160
    asr_final: str = "stream"
    vad_kind: str = "silero"
    vad_threshold: float = 0.5
    vad_min_speech_ms: int = 96
    vad_pause_ms: int = 600
    llm_url: str = "http://127.0.0.1:8086"
    llm_enabled: bool = True
    llm_timeout_ms: int = 5_000
    llm_name: str = "t-lite-it-2.1-q4_k_m"
    max_sessions: int = 4
    overloaded_retry_ms: int = 3_000
    journal_dir: Optional[Path] = None
    journal_audio: bool = True
    journal_retention_days: int = 90
    limits: Limits = field(default_factory=Limits)

    @staticmethod
    def from_env() -> "Settings":
        limits = Limits(
            max_utterance_ms=_int("VOICE_MAX_UTTERANCE_MS", 60_000),
            silence_end_ms=_int("VOICE_SILENCE_END_MS", 5_000),
            no_speech_ms=_int("VOICE_NO_SPEECH_MS", 5_000),
            max_file_bytes=_int("VOICE_MAX_FILE_BYTES", 4_000_000),
            sessions_per_user=_int("VOICE_SESSIONS_PER_USER", 1),
            idle_timeout_ms=_int("VOICE_IDLE_TIMEOUT_MS", 10_000),
        )
        return Settings(
            host=_str("VOICE_HOST", "0.0.0.0"),
            port=_int("VOICE_PORT", 8085),
            models_dir=Path(_str("VOICE_MODELS_DIR", str(ROOT / "models"))),
            asr_model=_str("VOICE_ASR_MODEL", "v4_rnnt"),
            asr_device=_str("VOICE_ASR_DEVICE", "auto"),
            asr_future_context_ms=_int("VOICE_ASR_CONTEXT_MS", 160),
            asr_step_ms=_int("VOICE_ASR_STEP_MS", 160),
            asr_final=_str("VOICE_ASR_FINAL", "stream"),
            vad_kind=_str("VOICE_VAD", "silero"),
            vad_threshold=float(_str("VOICE_VAD_THRESHOLD", "0.5")),
            vad_pause_ms=_int("VOICE_VAD_PAUSE_MS", 600),
            llm_url=_str("VOICE_LLM_URL", "http://127.0.0.1:8086"),
            llm_enabled=_bool("VOICE_LLM_ENABLED", True),
            llm_timeout_ms=_int("VOICE_LLM_TIMEOUT_MS", 5_000),
            llm_name=_str("VOICE_LLM_NAME", "t-lite-it-2.1-q4_k_m"),
            max_sessions=_int("VOICE_MAX_SESSIONS", 4),
            journal_dir=Path(_str("VOICE_JOURNAL_DIR", str(ROOT / "logs")))
            if _bool("VOICE_JOURNAL", True)
            else None,
            journal_audio=_bool("VOICE_JOURNAL_AUDIO", True),
            journal_retention_days=_int("VOICE_JOURNAL_RETENTION_DAYS", 90),
            limits=limits,
        )
