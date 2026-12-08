import asyncio

import pytest
from fastapi.testclient import TestClient

from voicelocal.cleanup import Interpreter, check
from voicelocal.numbers import extract, guard
from voicelocal.server import create_app


class MockCleaner:
    def __init__(self, answer=None, error=None):
        self.answer, self.error, self.calls = answer, error, []

    async def clean(self, text, lang):
        self.calls.append((text, lang))
        if self.error:
            raise self.error
        return self.answer


@pytest.mark.parametrize(
    "text,values",
    [
        ("поставь десять, нет, двадцать минут", [10, 20]),
        ("двести пятьдесят три секунды", [253]),
        ("две тысячи двадцать шесть", [2026]),
        ("десять двадцать", [10, 20]),
        ("прошивка 2.41 канал 3", [2.41, 3]),
        ("five hundred twenty", [520]),
        ("set ten, no, fifteen minutes", [10, 15]),
    ],
)
def test_extract(text, values):
    assert [n.value for n in extract(text)] == values


@pytest.mark.parametrize(
    "raw,cleaned",
    [
        ("Короче, поставь время прогрева: 10. Нет, 20 минут.", "Поставь время прогрева 20 минут."),
        ("поставь десять, нет, двадцать минут", "Поставь 20 минут."),
        ("ну поставь 10 минут", "Поставь десять минут."),
        ("ну это покажи время автозапуска", "Покажи время автозапуска."),
        ("um set ten, I mean, fifteen minutes", "Set fifteen minutes."),
        ("канал два, вернее три", "Канал три."),
    ],
)
def test_guard_accepts(raw, cleaned):
    assert guard(raw, cleaned) == (True, "")


@pytest.mark.parametrize(
    "raw,cleaned",
    [
        ("поставь десять минут", "Поставь 20 минут."),  # changed
        ("поставь десять минут", "Поставь время."),  # dropped
        ("поставь 10 минут", "Поставь 10 минут, 10 раз."),  # duplicated
        ("покажи время", "Покажи время 5 минут."),  # invented
        ("канал два и три", "Канал три."),  # dropped without a correction
        ("десять, нет, двадцать", "Десять."),  # kept the wrong one
    ],
)
def test_guard_rejects(raw, cleaned):
    ok, reason = guard(raw, cleaned)
    assert not ok and reason


def test_check_rejects_empty_and_bloated():
    assert not check("покажи время", "")[0]
    assert not check("покажи", "Покажи время работы турботаймера и прогрева двигателя.")[0]


def run(coro):
    return asyncio.run(coro)


def test_interpreter_uses_model_answer():
    cleaner = MockCleaner("Поставь время прогрева 20 минут.")
    result = run(
        Interpreter(cleaner, "m").interpret("s", "Короче поставь время прогрева десять, нет, двадцать минут", "ru")
    )
    assert result["processed_by"] == "model"
    assert result["cleaned_text"] == "Поставь время прогрева 20 минут."
    assert result["action"] is None and result["alternatives"] == []
    assert set(result["timings_ms"]) == {"llm", "total"}


def test_interpreter_falls_back_when_numbers_break():
    raw = "поставь время прогрева десять минут"
    result = run(Interpreter(MockCleaner("Поставь время прогрева 15 минут."), "m").interpret("s", raw, "ru"))
    assert result["processed_by"] == "fallback"
    assert result["cleaned_text"] == raw
    assert result["fallback_reason"].startswith("guard")


def test_interpreter_falls_back_on_llm_error():
    result = run(Interpreter(MockCleaner(error=TimeoutError()), "m").interpret("s", "ну покажи", "ru"))
    assert result["processed_by"] == "fallback" and result["cleaned_text"] == "ну покажи"


def test_interpreter_without_llm_and_empty_text():
    assert run(Interpreter(None, None).interpret("s", "ну", "ru"))["processed_by"] == "fallback"
    empty = run(Interpreter(MockCleaner("x"), "m").interpret("s", "  ", "ru"))
    assert empty["processed_by"] == "rules" and empty["cleaned_text"] == ""


def test_interpret_endpoint(service_factory):
    cleaner = MockCleaner("Покажи время автозапуска.")
    with TestClient(create_app(service_factory(cleaner=cleaner), load_asr=False)) as client:
        body = {"session_id": "s", "text": "ну это покажи время автозапуска", "lang": "ru", "expect": "command",
                "actions": ["SETTINGS_FIND"], "context": [{"said": "x", "action": None}]}
        response = client.post("/api/Voice/Interpret", json=body, headers={"Spec-api-key": "k"})
        assert response.status_code == 200
        assert response.json()["cleaned_text"] == "Покажи время автозапуска."
        assert response.json()["raw_text"] == body["text"]

        bad = client.post("/api/Voice/Interpret", json={"session_id": "s", "lang": "ru"})
        assert bad.status_code == 400 and bad.json()["code"] == "bad_request" and bad.json()["request_id"]
        assert client.post("/api/Voice/Interpret", content=b"{").status_code == 400
        assert client.post("/api/Voice/Interpret", json={"session_id": "s", "text": "x", "lang": "fr"}).status_code == 400
        too_many = {"session_id": "s", "text": "x", "lang": "ru", "actions": ["A"] * 65}
        assert client.post("/api/Voice/Interpret", json=too_many).status_code == 400
        long = client.post("/api/Voice/Interpret", json={"session_id": "s", "text": "а" * 2001, "lang": "ru"})
        assert long.status_code == 413 and long.json()["code"] == "too_large"
