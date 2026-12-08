"""run.sh / stop.sh against fake llama-server, service and adb (no models, a few seconds per test)."""

import os
import signal
import socket
import subprocess
import sys
import threading
import time
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parent.parent
FAKE = ROOT / "tests" / "fakes" / "fake_server.py"

pytestmark = pytest.mark.skipif(sys.platform != "darwin", reason="run.sh targets macOS")


def free_port() -> int:
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def port_open(port: int) -> bool:
    with socket.socket() as s:
        s.settimeout(0.2)
        return s.connect_ex(("127.0.0.1", port)) == 0


def script(path: Path, body: str) -> Path:
    path.write_text("#!/bin/sh\n" + body + "\n")
    path.chmod(0o755)
    return path


class Env:
    def __init__(self, tmp: Path):
        self.tmp = tmp
        self.events = tmp / "events.log"
        self.adb_log = tmp / "adb.log"
        self.voice_port, self.llm_port = free_port(), free_port()
        bin_dir = tmp / "bin"
        bin_dir.mkdir()
        python = script(bin_dir / "python", f'exec "{sys.executable}" "{FAKE}" --role service "$@"')
        llama = script(bin_dir / "llama-server", f'exec "{sys.executable}" "{FAKE}" --role llama "$@"')
        adb = script(
            bin_dir / "adb",
            f'echo "$*" >> "{self.adb_log}"\n'
            'if [ "$1" = devices ]; then printf "List of devices attached\\nemulator-5554\\tdevice\\n'
            'R5CT\\toffline\\n\\n"; fi',
        )
        gguf = tmp / "model.gguf"
        gguf.write_text("x")
        self.vars = {
            **os.environ,
            "VOICE_PORT": str(self.voice_port),
            "LLM_PORT": str(self.llm_port),
            "VOICE_LOG_DIR": str(tmp / "logs"),
            "VOICE_PYTHON": str(python),
            "LLAMA_SERVER": str(llama),
            "ADB": str(adb),
            "VOICE_LLM_GGUF": str(gguf),
            "VOICE_START_TIMEOUT": "20",
            "FAKE_EVENTS": str(self.events),
        }
        self.vars.pop("VOICE_LLM_URL", None)
        self.vars.pop("VOICE_JOURNAL_DIR", None)
        self.output: list[str] = []
        self.proc = None

    @property
    def pidfile(self) -> Path:
        return self.tmp / "logs" / "run.pids"

    def start(self, *args, wait_ready=True, **extra):
        self.vars.update(extra)
        self.proc = subprocess.Popen(
            [str(ROOT / "run.sh"), *args], env=self.vars, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
            text=True, start_new_session=True,
        )
        ready = threading.Event()

        def reader():
            for line in self.proc.stdout:
                self.output.append(line)
                if "./stop.sh stops everything" in line:
                    ready.set()

        threading.Thread(target=reader, daemon=True).start()
        if wait_ready:
            assert ready.wait(15), "".join(self.output)
        return self.proc

    def text(self) -> str:
        return "".join(self.output)

    def event_lines(self) -> list[str]:
        return self.events.read_text().splitlines() if self.events.exists() else []

    def adb_calls(self) -> list[str]:
        return self.adb_log.read_text().splitlines() if self.adb_log.exists() else []

    def stop(self) -> subprocess.CompletedProcess:
        return subprocess.run([str(ROOT / "stop.sh")], env=self.vars, capture_output=True, text=True, timeout=40)


@pytest.fixture
def env(tmp_path):
    e = Env(tmp_path)
    yield e
    if e.proc and e.proc.poll() is None:
        os.killpg(e.proc.pid, signal.SIGKILL)
    e.stop()


def assert_all_stopped(env: Env):
    assert not port_open(env.voice_port) and not port_open(env.llm_port)
    assert not env.pidfile.exists()
    events = env.event_lines()
    assert events.count("service SIGINT") == 1, events  # one graceful signal, not a forced second one
    assert events.count("llama SIGTERM") == 1, events
    assert events.index("service SIGINT") < events.index("llama SIGTERM")


def test_ctrl_c_stops_both_and_removes_adb_reverse(env):
    proc = env.start()
    out = env.text()
    assert f"http://localhost:{env.voice_port}" in out and "phone over Wi-Fi (LAN):  http://" in out
    assert f"adb reverse tcp:{env.voice_port} tcp:{env.voice_port} on emulator-5554" in out
    pids = dict(line.split() for line in env.pidfile.read_text().splitlines())
    assert pids["runner"] == str(proc.pid) and pids["adb"] == "emulator-5554" and {"service", "llama"} <= set(pids)
    assert f"service start journal={env.tmp / 'logs'}" in env.event_lines()

    os.killpg(proc.pid, signal.SIGINT)  # what the terminal does on Ctrl+C
    assert proc.wait(20) == 130
    assert_all_stopped(env)
    calls = env.adb_calls()
    assert f"-s emulator-5554 reverse tcp:{env.voice_port} tcp:{env.voice_port}" in calls
    assert f"-s emulator-5554 reverse --remove tcp:{env.voice_port}" in calls
    assert not any("R5CT" in c for c in calls)


def test_stop_sh_stops_a_running_run_sh(env):
    proc = env.start("--no-adb")
    result = env.stop()
    assert result.returncode == 0 and "stopped" in result.stdout, result.stdout + result.stderr
    assert proc.wait(5) == 143
    assert_all_stopped(env)
    assert env.adb_calls() == []


def test_stop_sh_cleans_up_after_a_killed_run_sh(env):
    proc = env.start("--no-adb")
    os.kill(proc.pid, signal.SIGKILL)
    proc.wait(5)
    time.sleep(0.2)
    assert port_open(env.voice_port) and port_open(env.llm_port)
    result = env.stop()
    assert result.returncode == 0, result.stdout + result.stderr
    assert_all_stopped(env)


def test_no_llm_waits_for_degraded_and_starts_no_llama(env):
    proc = env.start("--no-adb", "--no-llm", FAKE_DELAY_S="1.5")
    assert 'ready: Info status "degraded"' in env.text() and "waiting for the models." in env.text()
    assert not port_open(env.llm_port)
    os.killpg(proc.pid, signal.SIGINT)
    assert proc.wait(20) == 130
    assert [e for e in env.event_lines() if "SIG" in e] == ["service SIGINT"]


def test_existing_llama_server_is_reused_and_left_running(env):
    llama = subprocess.Popen([sys.executable, str(FAKE), "--role", "llama", "--port", str(env.llm_port)],
                             env=env.vars)
    try:
        for _ in range(50):
            if port_open(env.llm_port):
                break
            time.sleep(0.1)
        proc = env.start("--no-adb")
        assert "already answers" in env.text()
        assert env.stop().returncode == 0
        proc.wait(5)
        assert llama.poll() is None and port_open(env.llm_port)
    finally:
        llama.terminate()
        llama.wait(5)


def test_busy_port_is_refused(env):
    with socket.socket() as busy:
        busy.bind(("127.0.0.1", env.voice_port))
        busy.listen()
        proc = env.start(wait_ready=False)
        assert proc.wait(10) == 1
    assert "already in use" in env.text() and env.event_lines() == []


def test_service_crash_at_start_stops_llama(env):
    proc = env.start("--no-adb", wait_ready=False, FAKE_EXIT="service")
    assert proc.wait(15) == 1
    assert "voice service exited" in env.text()
    assert "llama SIGTERM" in env.event_lines() and not port_open(env.llm_port)
    assert not env.pidfile.exists()


def test_unknown_option(env):
    proc = env.start("--bogus", wait_ready=False)
    assert proc.wait(5) == 2 and "unknown option" in env.text()
