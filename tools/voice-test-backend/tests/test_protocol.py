import json
import struct

import pytest

from voicelocal import protocol as p
from voicelocal.session import stable_prefix

from .conftest import start_msg


def test_start_decodes_sdk_message():
    # Exactly what the SDK's VoiceProtocol.encode(Start) produces.
    raw = (
        '{"type":"start","protocol":1,"session_id":"3f1c","conversation_id":"c41d","lang":"ru",'
        '"audio":{"codec":"pcm_s16le","sample_rate":16000,"channels":1,"frame_ms":20},"trigger":"button"}'
    )
    start = p.decode_text(raw)
    assert isinstance(start, p.Start)
    assert (start.session_id, start.lang, start.audio.frame_ms) == ("3f1c", "ru", 20)
    assert start.conversation_id == "c41d" and start.resume_from_seq is None and start.store is True


@pytest.mark.parametrize("value, expected", [(False, False), (True, True), (None, True)])
def test_start_store_flag(value, expected):
    assert p.decode_text(json.dumps(start_msg(store=value))).store is expected


def test_controls_and_unknown_messages():
    assert p.decode_text('{"type":"stop"}').type == "stop"
    assert p.decode_text('{"type":"cancel"}').type == "cancel"
    assert p.decode_text('{"type":"ping"}').type == "ping"
    assert p.decode_text('{"type":"something_new","x":1}') is None


@pytest.mark.parametrize(
    "change",
    [
        {"protocol": 2},
        {"protocol": "1"},
        {"session_id": ""},
        {"lang": "de"},
        {"audio": {"codec": "opus", "sample_rate": 16000, "channels": 1, "frame_ms": 20}},
        {"audio": {"codec": "pcm_s16le", "sample_rate": 8000, "channels": 1, "frame_ms": 20}},
        {"audio": {"codec": "pcm_s16le", "sample_rate": 16000, "channels": 2, "frame_ms": 20}},
        {"audio": {"codec": "pcm_s16le", "sample_rate": 16000, "channels": 1, "frame_ms": 30}},
        {"resume_from_seq": -1},
        {"store": "false"},
        {"store": 0},
    ],
)
def test_invalid_start_is_bad_request(change):
    with pytest.raises(p.VoiceError) as err:
        p.decode_text(json.dumps(start_msg(**change)))
    assert err.value.code == "bad_request" and err.value.http_status == 400


@pytest.mark.parametrize("raw", ["not json", "[1,2]", '{"no_type":1}'])
def test_garbage_is_bad_request(raw):
    with pytest.raises(p.VoiceError):
        p.decode_text(raw)


def test_frame_header_is_big_endian_uint32():
    pcm = b"\x01\x02\x03\x04"
    frame = p.encode_frame(258, pcm)
    assert frame[:4] == b"\x00\x00\x01\x02"
    assert p.decode_frame(frame) == (258, pcm)
    assert p.decode_frame(struct.pack(">I", 2**32 - 1))[0] == 2**32 - 1


@pytest.mark.parametrize("data", [b"\x00\x01", b"\x00\x00\x00\x01\x05"])
def test_malformed_frames(data):
    with pytest.raises(p.VoiceError):
        p.decode_frame(data)


def test_server_messages_shape():
    assert p.ready("s", 0) == {"type": "ready", "session_id": "s", "protocol": 1, "last_seq": 0}
    final = p.final("Текст.", "ru", "silence", 2840, {"asr_finalize": 12})
    assert set(final) == {"type", "text", "lang", "end_reason", "audio_ms", "timings_ms"}
    err = p.VoiceError("overloaded", "busy", 3000)
    assert err.http_status == 429
    assert err.message_json()["retry_after_ms"] == 3000 and err.message_json()["type"] == "error"
    assert {p.VoiceError(c, "").http_status for c in ("asr_failed", "internal")} == {500}
    assert p.VoiceError("unavailable", "").http_status == 503
    assert p.VoiceError("too_large", "").http_status == 413
    assert p.VoiceError("busy", "").http_status == 409


@pytest.mark.parametrize(
    "previous,current,expected",
    [
        ("", "покажи", 0),
        ("покажи", "покажи время работы", 7),
        ("покажи время работы", "покажи время работы турботаймера", 20),
        ("покажи врем", "покажи время", 7),
        ("покажи время", "покажи время", 12),
    ],
)
def test_stable_chars(previous, current, expected):
    assert stable_prefix(previous, current) == expected
