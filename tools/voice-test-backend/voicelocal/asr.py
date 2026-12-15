"""Speech recognition engines. All model calls go through one worker thread."""

import asyncio
import logging
import time
from concurrent.futures import ThreadPoolExecutor
from typing import Protocol

import numpy as np

log = logging.getLogger("voice.asr")


class AsrStream(Protocol):
    def feed(self, samples: np.ndarray) -> str: ...

    def finish(self) -> str: ...


class AsrEngine(Protocol):
    name: str
    ready: bool

    def new_stream(self, lang: str) -> AsrStream: ...

    def transcribe(self, samples: np.ndarray, lang: str) -> str: ...


class AsrWorker:
    """Serialises model calls: one thread owns the model."""

    def __init__(self):
        self._executor = ThreadPoolExecutor(max_workers=1, thread_name_prefix="asr")

    async def run(self, fn, *args):
        return await asyncio.get_running_loop().run_in_executor(self._executor, fn, *args)

    def run_sync(self, fn, *args):
        return self._executor.submit(fn, *args).result()


class GigaAmStream:
    def __init__(self, engine: "GigaAmEngine"):
        from gigaam.streaming import GigaAMStreaming

        self._engine = engine
        self._stream = GigaAMStreaming(engine.model, engine.future_context_ms)
        self._text = {}
        self._samples: list[np.ndarray] = []

    def _append(self, pieces) -> str:
        for head, result in pieces.items():
            self._text[head] = self._text.get(head, "") + result.text
        return self._text.get(self._engine.head, "")

    def feed(self, samples: np.ndarray) -> str:
        import torch

        if self._engine.final_mode == "offline":
            self._samples.append(samples)
        return self._append(self._stream.transcribe_partial(torch.from_numpy(samples)))

    def finish(self) -> str:
        streamed = self._append(self._stream.flush()).strip()
        if self._engine.final_mode == "offline" and self._samples:
            return self._engine.transcribe(np.concatenate(self._samples), "")
        return streamed


class GigaAmEngine:
    def __init__(
        self,
        model_name: str,
        download_root: str,
        device: str = "auto",
        future_context_ms: int = 160,
        head: str = "e2e",
        final_mode: str = "stream",
    ):
        self.model_name = model_name
        self.download_root = download_root
        self.device = device
        self.future_context_ms = future_context_ms
        self.head = head
        self.final_mode = final_mode
        self.model = None
        self.ready = False
        self.name = "gigaam-" + model_name.replace("_", "-")
        self.load_ms = 0

    def load(self):
        import warnings

        import torch

        import gigaam

        warnings.filterwarnings("ignore")
        device = self.device
        if device == "auto":
            device = "mps" if torch.backends.mps.is_available() else "cpu"
        self.device = device
        started = time.monotonic()
        self.model = gigaam.load_model(
            self.model_name, fp16_encoder=False, device=device, download_root=self.download_root
        )
        self._warm_up()
        self.load_ms = int((time.monotonic() - started) * 1000)
        self.ready = True
        log.info("ASR %s loaded on %s in %d ms", self.model_name, device, self.load_ms)

    def _warm_up(self):
        rng = np.random.default_rng(0)
        noise = (rng.standard_normal(16_000 * 2) * 0.01).astype(np.float32)
        for _ in range(2):
            stream = GigaAmStream(self)
            for i in range(0, noise.size, 2560):
                stream.feed(noise[i : i + 2560])
            stream.finish()
            self.transcribe(noise, "")

    def new_stream(self, lang: str) -> AsrStream:
        return GigaAmStream(self)

    def transcribe(self, samples: np.ndarray, lang: str) -> str:
        import torch

        if samples.size < 1600:
            return ""
        model = self.model
        wav = torch.from_numpy(samples.astype(np.float32, copy=False))
        wav = wav.to(device=model._device).unsqueeze(0)
        length = torch.full([1], wav.shape[-1], device=model._device)
        with torch.inference_mode():
            encoded, encoded_len = model.forward(wav, length)
            decoded = model._decode(encoded, encoded_len, length, False)
        items = decoded.get(self.head) or next(iter(decoded.values()))
        return items[0][0].strip()

