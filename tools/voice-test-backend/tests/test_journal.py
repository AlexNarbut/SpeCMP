import io
import json
import sys
from pathlib import Path

import numpy as np
import pytest
import soundfile as sf
from fastapi.testclient import TestClient

from voicelocal.journal import Journal, client_info, safe_name
from voicelocal.server import create_app

from .conftest import frames, silence, tone
from .test_cleanup import MockCleaner
from .test_ws import WS, receive_until, send_audio, start_msg

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "tools"))
import journal as journal_tool  # noqa: E402


def read_journal(folder: Path) -> list[dict]:
    files = list(folder.glob("phrases-*.jsonl"))
    assert len(files) == 1
    return [json.loads(line) for line in files[0].read_text().splitlines()]


@pytest.fixture
def journaled(service_factory, tmp_path):
    def build(cleaner=None):
        service = service_factory(cleaner=cleaner, journal_dir=tmp_path)
        return TestClient(create_app(service, load_asr=False))

    return build


def test_ws_phrase_is_journaled_with_audio(journaled, tmp_path):
    with journaled() as client:
        with client.websocket_connect(WS, headers={"authorization": "Bearer secret"}) as ws:
            ws.send_json(start_msg(session_id="j-1", conversation_id="conv-1"))
            send_audio(ws, np.concatenate([tone(700), silence(100)]))
            ws.send_json({"type": "stop"})
            final = receive_until(ws)[-1]
    (entry,) = read_journal(tmp_path)
    assert entry["kind"] == "stream" and entry["status"] == "final"
    assert entry["session_id"] == "j-1" and entry["conversation_id"] == "conv-1"
    assert entry["end_reason"] == "client_stop" and entry["raw_text"] == final["text"]
    assert entry["partials"] >= 1 and entry["audio_ms"] == final["audio_ms"] == 800
    assert entry["client"]["auth"] == "authorization" and entry["client"]["ip"]
    assert entry["client"]["user"] and "secret" not in json.dumps(entry)
    assert entry["cleaned_text"] is None and entry["processed_by"] is None and "fallback_reason" in entry
    assert {"asr", "asr_finalize", "first_partial", "total"} <= set(entry["timings_ms"])
    audio, rate = sf.read(str(tmp_path / entry["audio_file"]), dtype="int16")
    assert rate == 16000 and audio.ndim == 1 and audio.size == 800 * 16
    assert entry["audio_file"].startswith("audio/") and entry["audio_file"].endswith("/j-1.wav")


def test_ws_cancel_and_silence_end_are_journaled(journaled, tmp_path):
    with journaled() as client:
        with client.websocket_connect(WS) as ws:
            ws.send_json(start_msg(session_id="c-1"))
            assert ws.receive_json()["type"] == "ready"
            send_audio(ws, tone(400))
            ws.send_json({"type": "cancel"})
            ws.send_json({"type": "ping"})
            receive_until(ws, kinds=("pong",))
            ws.send_json(start_msg(session_id="s-2"))
            send_audio(ws, np.concatenate([tone(500), silence(1500)]))
            receive_until(ws)
    cancelled, ended = read_journal(tmp_path)
    assert cancelled["status"] == "cancelled" and cancelled["end_reason"] == "client_cancel"
    assert cancelled["client"]["auth"] == "none"
    assert ended["status"] == "final" and ended["end_reason"] == "silence"


def test_transcribe_file_is_journaled_as_16k_mono(journaled, tmp_path):
    samples = (np.sin(np.arange(44100) / 44100 * 2 * np.pi * 220) * 0.3).astype(np.float32)
    buffer = io.BytesIO()
    sf.write(buffer, np.stack([samples, samples], axis=1), 44100, format="WAV", subtype="PCM_16")
    with journaled() as client:
        files = {"file": ("a.wav", buffer.getvalue(), "audio/wav")}
        body = client.post("/api/Voice/Transcribe", files=files,
                           data={"lang": "ru", "session_id": "f-1", "conversation_id": "c"},
                           headers={"Spec-api-key": "k"}).json()
    (entry,) = read_journal(tmp_path)
    assert entry["kind"] == "file" and entry["session_id"] == "f-1" and entry["conversation_id"] == "c"
    assert entry["raw_text"] == body["text"] and entry["audio_ms"] == 1000 and entry["partials"] >= 1
    assert entry["client"]["auth"] == "spec-api-key"
    info = sf.info(str(tmp_path / entry["audio_file"]))
    assert info.samplerate == 16000 and info.channels == 1 and info.frames == 16000


def test_interpret_is_journaled_and_pin_is_redacted(journaled, tmp_path):
    with journaled(MockCleaner(answer="Покажи время прогрева.")) as client:
        for expect in ("command", "pin"):
            client.post("/api/Voice/Interpret", json={
                "session_id": f"i-{expect}", "lang": "ru", "expect": expect, "text": "ну покажи время прогрева"})
    command, pin = read_journal(tmp_path)
    assert command["kind"] == "interpret" and command["processed_by"] == "model"
    assert command["raw_text"] == "ну покажи время прогрева"
    assert command["cleaned_text"] == "Покажи время прогрева." and command["fallback_reason"] is None
    assert "llm" in command["timings_ms"] and command["action"] is None
    assert pin["raw_text"] is None and pin["cleaned_text"] is None and pin["redacted"] == "expect=pin"


def test_interpret_fallback_reason_is_journaled(journaled, tmp_path):
    with journaled(MockCleaner(error=TimeoutError())) as client:
        client.post("/api/Voice/Interpret", json={"session_id": "x", "lang": "ru", "text": "привет"})
    (entry,) = read_journal(tmp_path)
    assert entry["processed_by"] == "fallback" and entry["fallback_reason"] == "llm_error: TimeoutError"


def test_journal_disabled_writes_nothing(service_factory, tmp_path):
    with TestClient(create_app(service_factory(), load_asr=False)) as client:
        with client.websocket_connect(WS) as ws:
            ws.send_json(start_msg())
            for frame in frames(tone(300)):
                ws.send_bytes(frame)
            ws.send_json({"type": "stop"})
            receive_until(ws)
    assert not list(tmp_path.iterdir())


@pytest.mark.parametrize("sid", ["../../etc/passwd", "a/b", "", "x" * 200, ".."])
def test_unsafe_session_id_never_escapes_audio_folder(tmp_path, sid):
    line = Journal(tmp_path).record({"session_id": sid}, tone(100))
    path = (tmp_path / line["audio_file"]).resolve()
    assert path.is_file() and path.parent.parent == (tmp_path / "audio").resolve()
    assert safe_name("3f1c2a9e-0000-0000-0000-000000000001") == "3f1c2a9e-0000-0000-0000-000000000001"


def test_same_session_id_does_not_overwrite_audio(tmp_path):
    journal = Journal(tmp_path)
    first = journal.record({"session_id": "dup"}, tone(100))
    second = journal.record({"session_id": "dup"}, tone(100))
    assert first["audio_file"] != second["audio_file"]


def test_client_info_hashes_the_key():
    info = client_info("spec-api-key", "my-key", "1.2.3.4")
    assert info["auth"] == "spec-api-key" and info["ip"] == "1.2.3.4" and len(info["user"]) == 8
    assert client_info("none", "", None) == {"auth": "none", "user": None, "ip": None}


def test_tool_merges_interpret_into_phrase_and_renders(tmp_path, capsys):
    journal = Journal(tmp_path)
    journal.record({"kind": "stream", "status": "final", "session_id": "p1", "lang": "ru", "audio_ms": 2300,
                    "end_reason": "client_stop", "partials": 4, "raw_text": "Ну покажи время <прогрева>.",
                    "timings_ms": {"asr": 120, "first_partial": 400}}, tone(100))
    journal.record({"kind": "interpret", "session_id": "p1", "lang": "ru", "raw_text": "Ну покажи время прогрева.",
                    "cleaned_text": "Покажи время прогрева.", "processed_by": "model", "timings_ms": {"llm": 300}})
    journal.record({"kind": "interpret", "session_id": "typed", "lang": "ru", "raw_text": "набрано",
                    "cleaned_text": "Набрано.", "processed_by": "fallback", "fallback_reason": "llm_disabled",
                    "timings_ms": {}})
    journal.record({"kind": "stream", "status": "cancelled", "session_id": "p2", "lang": "en", "audio_ms": 500,
                    "end_reason": "client_cancel", "partials": 1, "raw_text": "show", "timings_ms": {}})
    rows = journal_tool.merge(journal_tool.load_entries(tmp_path))
    assert [(r["phrase"] or {}).get("session_id") for r in rows] == ["p1", None, "p2"]
    assert rows[0]["interpret"]["cleaned_text"] == "Покажи время прогрева."

    assert journal_tool.main(["--dir", str(tmp_path), "-n", "2", "--html"]) == 0
    out = capsys.readouterr().out
    assert "fallback: llm_disabled" in out and "status: cancelled" in out and "p1" not in out
    report = (tmp_path / "report.html").read_text()
    assert "Набрано." in report and "show" in report

    journal_tool.main(["--dir", str(tmp_path), "--html"])
    report = (tmp_path / "report.html").read_text()
    assert "Покажи время прогрева." in report and "&lt;прогрева&gt;" in report
    assert 'src="audio/' in report and report.index("p2") < report.index("p1")


def test_tool_reports_empty_journal(tmp_path, capsys):
    assert journal_tool.main(["--dir", str(tmp_path)]) == 0
    assert "No phrases" in capsys.readouterr().err


def _assert_not_stored(entry: dict, session_id: str):
    assert entry["session_id"] == session_id and entry["stored"] is False
    assert set(entry) == {"time", "kind", "status", "session_id", "stored", "audio_ms", "end_reason"}


def test_ws_store_false_keeps_no_audio_and_no_text(journaled, tmp_path, caplog):
    caplog.set_level("INFO")
    with journaled() as client:
        with client.websocket_connect(WS) as ws:
            ws.send_json(start_msg(session_id="pin-1", conversation_id="conv-1", store=False))
            send_audio(ws, np.concatenate([tone(700), silence(100)]))
            ws.send_json({"type": "stop"})
            final = receive_until(ws)[-1]
    assert final["type"] == "final" and final["text"]
    (entry,) = read_journal(tmp_path)
    _assert_not_stored(entry, "pin-1")
    assert entry["status"] == "final" and entry["end_reason"] == "client_stop" and entry["audio_ms"] == 800
    assert not (tmp_path / "audio").exists()
    assert final["text"] not in next(tmp_path.glob("phrases-*.jsonl")).read_text()
    assert final["text"] not in caplog.text


def test_ws_store_false_on_resume_drops_audio_already_received(journaled, tmp_path):
    with journaled() as client:
        with client.websocket_connect(WS) as ws:
            ws.send_json(start_msg(session_id="r-pin"))
            assert ws.receive_json()["type"] == "ready"
            send_audio(ws, tone(400))
            ws.send_json({"type": "ping"})
            receive_until(ws, kinds=("pong",))
        with client.websocket_connect(WS) as ws:
            ws.send_json(start_msg(session_id="r-pin", resume_from_seq=20, store=False))
            assert ws.receive_json()["type"] == "ready"
            send_audio(ws, tone(200), first_seq=21)
            ws.send_json({"type": "stop"})
            receive_until(ws)
    (entry,) = read_journal(tmp_path)
    _assert_not_stored(entry, "r-pin")
    assert entry["audio_ms"] == 600 and not (tmp_path / "audio").exists()


def test_ws_store_false_cancel_is_minimal(journaled, tmp_path):
    with journaled() as client:
        with client.websocket_connect(WS) as ws:
            ws.send_json(start_msg(session_id="c-pin", store=False))
            assert ws.receive_json()["type"] == "ready"
            send_audio(ws, tone(400))
            ws.send_json({"type": "cancel"})
            ws.send_json({"type": "ping"})
            receive_until(ws, kinds=("pong",))
    (entry,) = read_journal(tmp_path)
    _assert_not_stored(entry, "c-pin")
    assert entry["status"] == "cancelled" and entry["end_reason"] == "client_cancel"


def test_tool_shows_not_stored_phrase(tmp_path, capsys):
    Journal(tmp_path).record({"kind": "stream", "status": "final", "session_id": "pin", "stored": False,
                              "audio_ms": 900, "end_reason": "client_stop"})
    assert journal_tool.main(["--dir", str(tmp_path), "--html"]) == 0
    assert "client_stop" in capsys.readouterr().out


def _fill_days(root: Path, days: list[str]):
    for day in days:
        (root / f"phrases-{day}.jsonl").write_text('{"session_id":"x"}\n')
        folder = root / "audio" / day
        folder.mkdir(parents=True)
        (folder / "x.wav").write_bytes(b"RIFF")


def test_retention_removes_days_older_than_limit(tmp_path):
    from datetime import date

    _fill_days(tmp_path, ["2026-08-01", "2026-09-08", "2026-09-09", "2026-12-08"])
    (tmp_path / "report.html").write_text("keep")
    (tmp_path / "audio" / "not-a-day").mkdir()
    (tmp_path / "phrases-garbage.jsonl").write_text("keep")
    removed = Journal(tmp_path, retention_days=90).purge_expired(today=date(2026, 12, 8))
    assert sorted(removed) == ["audio/2026-08-01", "audio/2026-09-08",
                               "phrases-2026-08-01.jsonl", "phrases-2026-09-08.jsonl"]
    left = sorted(p.name for p in tmp_path.glob("phrases-*.jsonl"))
    assert left == ["phrases-2026-09-09.jsonl", "phrases-2026-12-08.jsonl", "phrases-garbage.jsonl"]
    assert sorted(p.name for p in (tmp_path / "audio").iterdir()) == ["2026-09-09", "2026-12-08", "not-a-day"]
    assert (tmp_path / "report.html").exists()


def test_retention_zero_keeps_everything(tmp_path):
    from datetime import date

    _fill_days(tmp_path, ["2020-01-01"])
    assert Journal(tmp_path, retention_days=0).purge_expired(today=date(2026, 12, 8)) == []
    assert (tmp_path / "phrases-2020-01-01.jsonl").exists() and (tmp_path / "audio" / "2020-01-01").exists()
    assert Journal(tmp_path / "missing").purge_expired() == []


def test_retention_runs_at_service_start(service_factory, tmp_path, monkeypatch):
    _fill_days(tmp_path, ["2001-01-01"])
    monkeypatch.setenv("VOICE_JOURNAL_RETENTION_DAYS", "30")
    from voicelocal.config import Settings

    assert Settings.from_env().journal_retention_days == 30
    service = service_factory(journal_dir=tmp_path)
    service.journal.retention_days = 30
    with TestClient(create_app(service, load_asr=False)) as client:
        client.get("/api/Voice/Info")
    assert not (tmp_path / "phrases-2001-01-01.jsonl").exists()
    assert not (tmp_path / "audio" / "2001-01-01").exists()
