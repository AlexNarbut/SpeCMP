import asyncio
import logging

import uvicorn

from .asr import GigaAmEngine
from .cleanup import Interpreter, LlamaServerCleaner
from .config import Settings
from .server import Service, create_app


class GracefulServer(uvicorn.Server):
    """First Ctrl+C ends running utterances with end_reason=server_shutdown, then stops."""

    def __init__(self, config, service: Service):
        super().__init__(config)
        self.service = service
        self._draining = False

    def handle_exit(self, sig, frame):
        if self._draining or not self.service.manager.active:
            return super().handle_exit(sig, frame)
        self._draining = True
        loop = asyncio.get_event_loop()

        async def drain():
            await self.service.manager.shutdown()
            await asyncio.sleep(0.2)
            super(GracefulServer, self).handle_exit(sig, frame)

        loop.call_soon_threadsafe(lambda: loop.create_task(drain()))


def main():
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(name)s %(message)s")
    settings = Settings.from_env()
    asr = GigaAmEngine(
        settings.asr_model,
        str(settings.models_dir / "gigaam"),
        device=settings.asr_device,
        future_context_ms=settings.asr_future_context_ms,
        final_mode=settings.asr_final,
    )
    cleaner = (
        LlamaServerCleaner(settings.llm_url, settings.llm_timeout_ms) if settings.llm_enabled else None
    )
    service = Service(settings, asr, Interpreter(cleaner, settings.llm_name if cleaner else None))
    app = create_app(service)
    config = uvicorn.Config(app, host=settings.host, port=settings.port, log_level="info", ws_ping_interval=None)
    GracefulServer(config, service).run()


if __name__ == "__main__":
    main()
