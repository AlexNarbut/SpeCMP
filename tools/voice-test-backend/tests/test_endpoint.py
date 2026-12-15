import numpy as np

from voicelocal.vad import EndpointConfig, Endpointer, EnergyProbability, WindowedVad

from .conftest import silence, tone


def run(samples: np.ndarray, **cfg):
    endpointer = Endpointer(EndpointConfig(**cfg))
    vad = WindowedVad(EnergyProbability())
    events = []
    for offset in range(0, samples.size, 320):
        for prob in vad.feed(samples[offset : offset + 320]):
            for event in endpointer.on_window(prob):
                events.append((endpointer.audio_ms, event))
    return endpointer, events


def kinds(events):
    return [e for _, e in events]


def test_speech_then_silence_ends_with_silence():
    ep, events = run(np.concatenate([silence(300), tone(1000), silence(3000)]), silence_end_ms=1500)
    assert kinds(events) == [("speech", "started"), ("speech", "stopped"), ("end", "silence")]
    end_at = events[-1][0]
    assert 1300 + 1500 <= end_at <= 1300 + 1500 + 64
    assert 900 <= ep.speech_ms <= 1100


def test_no_speech():
    ep, events = run(silence(3000), no_speech_ms=1000)
    assert kinds(events) == [("end", "no_speech")]
    assert 1000 <= events[0][0] < 1100
    assert not ep.heard_speech


def test_short_click_is_not_speech():
    _, events = run(np.concatenate([tone(40), silence(3000)]), no_speech_ms=1000, min_speech_ms=96)
    assert kinds(events) == [("end", "no_speech")]


def test_pause_shorter_than_silence_end_keeps_listening():
    audio = np.concatenate([tone(500), silence(1000), tone(500), silence(500)])
    _, events = run(audio, silence_end_ms=1500, pause_ms=600)
    assert ("end", "silence") not in kinds(events)
    assert kinds(events).count(("speech", "started")) == 2


def test_max_duration():
    _, events = run(tone(5000), max_utterance_ms=2000)
    assert kinds(events)[-1] == ("end", "max_duration")
    assert 2000 <= events[-1][0] < 2064


def test_events_stop_after_end():
    ep, events = run(np.concatenate([silence(1200), tone(1000)]), no_speech_ms=1000)
    assert kinds(events) == [("end", "no_speech")]
    assert ep.on_window(1.0) == []
