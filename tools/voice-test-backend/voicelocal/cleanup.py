"""Method 4 in cleanup-only mode: filler and self-correction removal by an LLM."""

import json
import logging
import time
from typing import Optional, Protocol

import httpx

from .numbers import guard

log = logging.getLogger("voice.cleanup")

PROMPT_VERSION = "cleanup-v1"

SYSTEM_PROMPT = """Ты чистишь распознанную речь установщика автосигнализаций перед голосовым ассистентом.
You clean up speech-recognition transcripts (Russian or English) for a car-alarm installer's voice assistant.

Правила / Rules:
1. Убери слова-паразиты и междометия: «ну», «это», «вот», «короче», «как бы», «типа», «значит», «слушай», «эээ», «э-э», «ммм»; um, uh, like, you know, well, so.
2. Убери повторы и фальстарты («покажи покажи» → «покажи»).
3. Самоисправление: оставь только исправленный вариант («поставь десять, нет, двадцать минут» → «поставь двадцать минут»; "set ten, no, twenty minutes" → "set twenty minutes").
4. Сохрани смысл, порядок слов и все остальные слова. Ничего не добавляй и не выдумывай: никаких новых фактов, чисел, настроек.
5. Числа, единицы, названия настроек, функций, моделей блоков и версии прошивки оставь как есть (цифры — цифрами, слова — словами).
6. Расставь знаки препинания и заглавную букву в начале. Не переводи на другой язык.
7. Если чистить нечего — верни текст как есть, только с пунктуацией.

Ответ — только JSON: {"cleaned_text": "..."}"""

FEW_SHOT = [
    ("Ну это, покажи время автозапуска", "Покажи время автозапуска."),
    (
        "Короче поставь время прогрева 10, нет, 20 минут",
        "Поставь время прогрева 20 минут.",
    ),
    ("эээ как бы какая прошивка стоит", "Какая прошивка стоит?"),
    ("um like show me the turbo timer settings", "Show me the turbo timer settings."),
]

SCHEMA = {
    "type": "object",
    "properties": {"cleaned_text": {"type": "string"}},
    "required": ["cleaned_text"],
    "additionalProperties": False,
}


class Cleaner(Protocol):
    async def clean(self, text: str, lang: str) -> str: ...


class LlamaServerCleaner:
    def __init__(self, base_url: str, timeout_ms: int):
        self._url = base_url.rstrip("/") + "/v1/chat/completions"
        self._health = base_url.rstrip("/") + "/health"
        self._timeout = timeout_ms / 1000
        self._client = httpx.AsyncClient()

    async def healthy(self) -> bool:
        try:
            response = await self._client.get(self._health, timeout=1.0)
            return response.status_code == 200
        except httpx.HTTPError:
            return False

    async def clean(self, text: str, lang: str) -> str:
        messages = [{"role": "system", "content": SYSTEM_PROMPT}]
        for raw, cleaned in FEW_SHOT:
            messages.append({"role": "user", "content": raw})
            messages.append(
                {"role": "assistant", "content": json.dumps({"cleaned_text": cleaned}, ensure_ascii=False)}
            )
        messages.append({"role": "user", "content": text})
        body = {
            "messages": messages,
            "temperature": 0,
            "max_tokens": 256,
            "response_format": {
                "type": "json_schema",
                "json_schema": {"name": "cleanup", "schema": SCHEMA, "strict": True},
            },
        }
        response = await self._client.post(self._url, json=body, timeout=self._timeout)
        response.raise_for_status()
        content = response.json()["choices"][0]["message"]["content"]
        return str(json.loads(content)["cleaned_text"]).strip()

    async def aclose(self):
        await self._client.aclose()


class Interpreter:
    def __init__(self, cleaner: Optional[Cleaner], llm_name: Optional[str]):
        self.cleaner = cleaner
        self.llm_name = llm_name

    async def interpret(self, session_id: str, text: str, lang: str) -> dict:
        started = time.monotonic()
        timings: dict[str, int] = {}
        cleaned, processed_by, reason = text, "fallback", None
        if not text.strip():
            cleaned, processed_by = "", "rules"
        elif self.cleaner is None:
            reason = "llm_disabled"
        else:
            llm_started = time.monotonic()
            try:
                candidate = await self.cleaner.clean(text, lang)
                ok, why = check(text, candidate)
                if ok:
                    cleaned, processed_by = candidate, "model"
                else:
                    reason = f"guard: {why}"
                    log.warning("cleanup rejected (%s): %r -> %r", why, text, candidate)
            except Exception as exc:
                reason = f"llm_error: {type(exc).__name__}"
                log.warning("cleanup failed: %r", exc)
            timings["llm"] = int((time.monotonic() - llm_started) * 1000)
        timings["total"] = int((time.monotonic() - started) * 1000)
        result = {
            "session_id": session_id,
            "raw_text": text,
            "cleaned_text": cleaned,
            "lang": lang,
            "action": None,
            "confidence": None,
            "alternatives": [],
            "setting_query": None,
            "setting_query_variants": [],
            "setting_value": None,
            "pin": None,
            "processed_by": processed_by,
            "timings_ms": timings,
        }
        if reason:
            result["fallback_reason"] = reason
        return result


def check(raw: str, cleaned: str) -> tuple[bool, str]:
    if not cleaned and raw.strip():
        return False, "empty result"
    if len(cleaned) > len(raw) * 1.3 + 20:
        return False, "result is longer than the input"
    return guard(raw, cleaned)
