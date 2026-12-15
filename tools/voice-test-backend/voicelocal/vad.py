"""Voice activity: per-window speech probability and end-of-utterance logic."""

from dataclasses import dataclass
from typing import Optional, Protocol

import numpy as np

WINDOW_SAMPLES = 512  # Silero needs exactly 512 samples at 16 kHz (32 ms).
WINDOW_MS = WINDOW_SAMPLES * 1000 // 16_000


class SpeechProbability(Protocol):
    def __call__(self, window: np.ndarray) -> float: ...


class SileroProbability:
    def __init__(self):
        import torch
        from silero_vad import load_silero_vad

        self._torch = torch
        self._model = load_silero_vad(onnx=True)

    def __call__(self, window: np.ndarray) -> float:
        return float(self._model(self._torch.from_numpy(window), 16_000))


class EnergyProbability:
    """RMS threshold; used in tests and as a fallback when Silero is off."""

    def __init__(self, threshold_rms: float = 0.02):
        self._threshold = threshold_rms

    def __call__(self, window: np.ndarray) -> float:
        rms = float(np.sqrt(np.mean(np.square(window)))) if window.size else 0.0
        return 1.0 if rms >= self._threshold else 0.0


class WindowedVad:
    def __init__(self, probability: SpeechProbability):
        self._probability = probability
        self._pending = np.zeros(0, dtype=np.float32)

    def feed(self, samples: np.ndarray) -> list[float]:
        data = np.concatenate((self._pending, samples.astype(np.float32, copy=False)))
        count = data.size // WINDOW_SAMPLES
        probs = [
            self._probability(data[i * WINDOW_SAMPLES : (i + 1) * WINDOW_SAMPLES])
            for i in range(count)
        ]
        self._pending = data[count * WINDOW_SAMPLES :]
        return probs


@dataclass
class EndpointConfig:
    threshold: float = 0.5
    min_speech_ms: int = 96
    pause_ms: int = 600
    silence_end_ms: int = 5_000
    no_speech_ms: int = 5_000
    max_utterance_ms: int = 60_000


class Endpointer:
    """Turns speech probabilities on the audio clock into speech/end events."""

    def __init__(self, config: EndpointConfig):
        self.config = config
        self.audio_ms = 0
        self.speech_ms = 0
        self.speaking = False
        self.heard_speech = False
        self.end_reason: Optional[str] = None
        self._run_speech_ms = 0
        self._run_silence_ms = 0
        self._last_speech_end_ms = 0

    def on_window(self, prob: float, window_ms: int = WINDOW_MS) -> list[tuple[str, str]]:
        if self.end_reason:
            return []
        events: list[tuple[str, str]] = []
        self.audio_ms += window_ms
        cfg = self.config
        is_speech = prob >= cfg.threshold if not self.speaking else prob >= cfg.threshold - 0.15
        if is_speech:
            self.speech_ms += window_ms
            self._run_speech_ms += window_ms
            self._run_silence_ms = 0
            self._last_speech_end_ms = self.audio_ms
            if not self.speaking and self._run_speech_ms >= cfg.min_speech_ms:
                self.speaking = True
                self.heard_speech = True
                events.append(("speech", "started"))
        else:
            self._run_silence_ms += window_ms
            self._run_speech_ms = 0
            if self.speaking and self._run_silence_ms >= cfg.pause_ms:
                self.speaking = False
                events.append(("speech", "stopped"))
        events.extend(self._check_end())
        return events

    def _check_end(self) -> list[tuple[str, str]]:
        cfg = self.config
        reason = None
        if self.audio_ms >= cfg.max_utterance_ms:
            reason = "max_duration"
        elif self.heard_speech and not self.speaking:
            if self.audio_ms - self._last_speech_end_ms >= cfg.silence_end_ms:
                reason = "silence"
        elif not self.heard_speech and self.audio_ms >= cfg.no_speech_ms and self._run_speech_ms == 0:
            reason = "no_speech"
        if reason:
            self.end_reason = reason
            return [("end", reason)]
        return []
