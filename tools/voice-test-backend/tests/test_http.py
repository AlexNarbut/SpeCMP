import io

import numpy as np
import soundfile as sf

from .conftest import silence, tone


def wav_bytes(samples, rate=16000, channels=1):
    data = samples if channels == 1 else np.stack([samples] * channels, axis=1)
    buffer = io.BytesIO()
    sf.write(buffer, data, rate, format="WAV", subtype="PCM_16")
    return buffer.getvalue()


def post(client, data: bytes, **form):
    form.setdefault("lang", "ru")
    return client.post("/api/Voice/Transcribe", files={"file": ("a.wav", data, "audio/wav")}, data=form)


def test_info_matches_contract(client):
    info = client.get("/api/Voice/Info", headers={"Spec-api-key": "x"}).json()
    assert info["protocol"] == 1 and info["languages"] == ["ru", "en"]
    assert info["status"] == "degraded"  # fake service has no LLM
    assert info["features"] == {
        "transcribe_file": True,
        "transcribe_stream": True,
        "semantic_end": False,
        "interpret": False,
        "feedback": False,
    }
    assert info["audio"] == {"codecs": ["pcm_s16le"], "sample_rates": [16000], "frame_ms": [20, 40]}
    assert set(info["limits"]) == {
        "max_utterance_ms",
        "silence_end_ms",
        "no_speech_ms",
        "max_file_bytes",
        "sessions_per_user",
    }
    assert info["versions"]["asr"] == "fake-asr" and info["versions"]["llm"] is None


def test_transcribe_file(client):
    response = post(client, wav_bytes(np.concatenate([silence(200), tone(1000), silence(300)])),
                    session_id="abc", with_partials="true")
    body = response.json()
    assert response.status_code == 200
    assert body["session_id"] == "abc" and body["text"].startswith("Слово") and body["lang"] == "ru"
    assert body["audio_ms"] == 1500 and 900 <= body["speech_ms"] <= 1100
    assert body["partials"] and all({"at_ms", "text"} == set(p) for p in body["partials"])
    assert set(body["timings_ms"]) == {"asr", "total"} and body["versions"] == {"asr": "fake-asr"}


def test_transcribe_resamples_stereo_44k(client):
    samples = (np.sin(np.arange(44100) / 44100 * 2 * np.pi * 220) * 0.3).astype(np.float32)
    body = post(client, wav_bytes(samples, rate=44100, channels=2)).json()
    assert body["audio_ms"] == 1000 and body["text"] and "partials" not in body
    assert len(body["session_id"]) == 36


def test_transcribe_silence_is_empty_text(client):
    body = post(client, wav_bytes(silence(1000))).json()
    assert body["text"] == "" and body["speech_ms"] == 0


def test_transcribe_errors(service_factory):
    from fastapi.testclient import TestClient

    from voicelocal.server import create_app

    with TestClient(create_app(service_factory(max_file_bytes=50_000), load_asr=False)) as client:
        assert post(client, b"ID3 not a wav at all").json()["code"] == "bad_request"
        assert post(client, wav_bytes(tone(100)), lang="de").status_code == 400
        missing = client.post("/api/Voice/Transcribe", data={"lang": "ru"})
        assert missing.status_code == 400
        big = post(client, wav_bytes(tone(3000)))
        assert big.status_code == 413 and big.json()["code"] == "too_large"
        low_rate = post(client, wav_bytes(tone(500)[:4000], rate=8000))
        assert low_rate.status_code == 400
    with TestClient(create_app(service_factory(max_utterance_ms=1000), load_asr=False)) as client:
        assert post(client, wav_bytes(tone(1500))).status_code == 413
