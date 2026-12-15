import io
import json

import numpy as np
import pytest
import soundfile as sf
from fastapi.testclient import TestClient
from starlette.testclient import WebSocketDenialResponse

from voicelocal.server import create_app

from .conftest import frames, silence, start_msg, tone

WS = "/api/voice/ws/transcribe"


def receive_until(ws, kinds=("final", "error")):
    messages = []
    while True:
        msg = ws.receive_json()
        messages.append(msg)
        if msg["type"] in kinds:
            return messages


def send_audio(ws, samples, first_seq=1):
    for frame in frames(samples, first_seq=first_seq):
        ws.send_bytes(frame)


def test_silence_after_speech_ends_phrase(client):
    with client.websocket_connect(WS, headers={"authorization": "Bearer t"}) as ws:
        ws.send_json(start_msg())
        send_audio(ws, np.concatenate([tone(1000), silence(1500)]))
        assert ws.receive_json() == {"type": "ready", "session_id": "s-1", "protocol": 1, "last_seq": 0}
        messages = receive_until(ws)
    kinds = [m["type"] for m in messages]
    assert kinds[0] == "speech" and messages[0]["state"] == "started"
    assert "partial" in kinds and {"type": "speech", "state": "stopped"} in messages
    partials = [m for m in messages if m["type"] == "partial"]
    assert [m["rev"] for m in partials] == list(range(1, len(partials) + 1))
    assert all(0 <= m["stable_chars"] <= len(m["text"]) for m in partials)
    final = messages[-1]
    assert final["end_reason"] == "silence" and final["text"].startswith("Слово")
    assert final["lang"] == "ru" and "asr_finalize" in final["timings_ms"]
    assert 2000 <= final["audio_ms"] <= 2500


def test_no_speech(client):
    with client.websocket_connect(WS) as ws:
        ws.send_json(start_msg())
        send_audio(ws, silence(1500))
        final = receive_until(ws)[-1]
    assert final["type"] == "final" and final["end_reason"] == "no_speech" and final["text"] == ""


def test_client_stop(client):
    with client.websocket_connect(WS, headers={"Spec-api-key": "k"}) as ws:
        ws.send_json(start_msg())
        send_audio(ws, tone(700))
        ws.send_json({"type": "stop"})
        final = receive_until(ws)[-1]
        assert final["end_reason"] == "client_stop" and final["text"]
        send_audio(ws, tone(200), first_seq=100)  # after final: dropped silently
        ws.send_json({"type": "ping"})
        assert ws.receive_json() == {"type": "pong"}


def test_max_duration(client):
    with client.websocket_connect(WS) as ws:
        ws.send_json(start_msg())
        send_audio(ws, tone(4500))
        final = receive_until(ws)[-1]
    assert final["end_reason"] == "max_duration"


def test_cancel_sends_nothing_more(client):
    with client.websocket_connect(WS) as ws:
        ws.send_json(start_msg())
        assert ws.receive_json()["type"] == "ready"
        send_audio(ws, tone(300))
        ws.send_json({"type": "cancel"})
        ws.send_json({"type": "ping"})
        rest = receive_until(ws, kinds=("pong",))
    assert all(m["type"] in ("speech", "partial", "pong") for m in rest)
    assert rest[-1]["type"] == "pong"


def test_duplicate_frames_are_dropped_and_gaps_allowed(client):
    audio = np.concatenate([tone(600), silence(1200)])
    all_frames = list(frames(audio))
    with client.websocket_connect(WS) as ws:
        ws.send_json(start_msg())
        for frame in all_frames[:10] + all_frames[:10] + all_frames[12:]:
            ws.send_bytes(frame)
        final = receive_until(ws)[-1]
    assert final["end_reason"] == "silence"
    assert final["audio_ms"] <= (len(all_frames) - 2) * 20 + 20


def test_several_phrases_in_one_connection(client):
    with client.websocket_connect(WS) as ws:
        for n in range(2):
            ws.send_json(start_msg(session_id=f"p{n}"))
            send_audio(ws, tone(400))
            ws.send_json({"type": "stop"})
            assert receive_until(ws)[-1]["end_reason"] == "client_stop"


def test_repeat_start_replays_final(client):
    with client.websocket_connect(WS) as ws:
        ws.send_json(start_msg(session_id="again"))
        send_audio(ws, tone(400))
        ws.send_json({"type": "stop"})
        first = receive_until(ws)[-1]
    with client.websocket_connect(WS) as ws:
        ws.send_json(start_msg(session_id="again"))
        assert ws.receive_json()["type"] == "ready"
        assert ws.receive_json() == first


def test_resume_after_disconnect(client):
    audio = tone(400)
    with client.websocket_connect(WS, headers={"authorization": "Bearer u"}) as ws:
        ws.send_json(start_msg(session_id="r"))
        assert ws.receive_json()["type"] == "ready"
        send_audio(ws, audio)
        ws.send_json({"type": "ping"})
        receive_until(ws, kinds=("pong",))
    with client.websocket_connect(WS, headers={"authorization": "Bearer u"}) as ws:
        ws.send_json(start_msg(session_id="r", resume_from_seq=20))
        ready = ws.receive_json()
        assert ready["type"] == "ready" and ready["last_seq"] == 20
        send_audio(ws, tone(200), first_seq=21)
        ws.send_json({"type": "stop"})
        final = receive_until(ws)[-1]
    assert final["end_reason"] == "client_stop" and final["audio_ms"] == 600


@pytest.mark.parametrize(
    "message", [{"type": "start", "protocol": 9}, start_msg(lang="de"), "not json"]
)
def test_bad_start_is_error_and_close(client, message):
    with client.websocket_connect(WS) as ws:
        ws.send_text(message if isinstance(message, str) else json.dumps(message))
        error = ws.receive_json()
        assert error["type"] == "error" and error["code"] == "bad_request" and error["request_id"]
        assert ws.receive()["type"] == "websocket.close"


def test_second_start_while_active_is_busy(client):
    with client.websocket_connect(WS) as ws:
        ws.send_json(start_msg(session_id="a"))
        assert ws.receive_json()["type"] == "ready"
        ws.send_json(start_msg(session_id="b"))
        assert receive_until(ws)[-1]["code"] == "busy"


def test_same_user_on_two_connections_is_busy(client):
    headers = {"authorization": "Bearer same"}
    with client.websocket_connect(WS, headers=headers) as first:
        first.send_json(start_msg(session_id="u1"))
        assert first.receive_json()["type"] == "ready"
        with client.websocket_connect(WS, headers=headers) as second:
            second.send_json(start_msg(session_id="u2"))
            assert second.receive_json()["code"] == "busy"


def test_overloaded_before_ready(client):
    with client.websocket_connect(WS, headers={"authorization": "Bearer 1"}) as a, client.websocket_connect(
        WS, headers={"authorization": "Bearer 2"}
    ) as b:
        for ws, sid in ((a, "o1"), (b, "o2")):
            ws.send_json(start_msg(session_id=sid))
            assert ws.receive_json()["type"] == "ready"
        with client.websocket_connect(WS, headers={"authorization": "Bearer 3"}) as c:
            c.send_json(start_msg(session_id="o3"))
            error = c.receive_json()
    assert error["code"] == "overloaded" and error["retry_after_ms"] == 3000


def test_unavailable_rejects_handshake_with_503(service_factory):
    service = service_factory()
    service.asr.ready = False
    with TestClient(create_app(service, load_asr=False)) as client:
        with pytest.raises(WebSocketDenialResponse) as denial:
            with client.websocket_connect(WS):
                pass
        assert denial.value.status_code == 503 and denial.value.json()["code"] == "unavailable"
        info = client.get("/api/Voice/Info").json()
        assert info["status"] == "unavailable" and info["features"]["transcribe_stream"] is False
        wav = io.BytesIO()
        sf.write(wav, tone(500), 16000, format="WAV")
        files = {"file": ("a.wav", wav.getvalue(), "audio/wav")}
        response = client.post("/api/Voice/Transcribe", files=files, data={"lang": "ru"})
        assert response.status_code == 503 and response.json()["code"] == "unavailable"
