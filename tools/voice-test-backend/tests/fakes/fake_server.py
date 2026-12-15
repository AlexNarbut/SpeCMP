"""Stand-in for llama-server and `python -m voicelocal` in run.sh/stop.sh tests.

  fake_server.py --role service ...   serves /api/Voice/Info on $VOICE_PORT
  fake_server.py --role llama ... --port N   serves /health on N
Env: FAKE_EVENTS (file, one line per event), FAKE_DELAY_S (seconds before "ok"), FAKE_EXIT (exit at once).
"""

import http.server
import json
import os
import signal
import sys
import threading
import time

args = sys.argv[1:]
role = args[args.index("--role") + 1]
events = os.environ.get("FAKE_EVENTS")


def event(text: str):
    if events:
        with open(events, "a") as out:
            out.write(f"{role} {text}\n")


if os.environ.get("FAKE_EXIT") == role:
    event("exit")
    sys.exit(3)

port = int(args[args.index("--port") + 1]) if role == "llama" else int(os.environ["VOICE_PORT"])
started = time.monotonic()
delay = float(os.environ.get("FAKE_DELAY_S", "0"))


class Handler(http.server.BaseHTTPRequestHandler):
    def log_message(self, *a):
        pass

    def do_GET(self):
        if role == "llama" and self.path == "/health":
            body = {"status": "ok"}
        elif role == "service" and self.path == "/api/Voice/Info":
            ready = time.monotonic() - started >= delay
            want = "ok" if os.environ.get("VOICE_LLM_ENABLED", "1") == "1" else "degraded"
            body = {"protocol": 1, "status": want if ready else "unavailable"}
        else:
            self.send_response(404)
            self.end_headers()
            return
        data = json.dumps(body, separators=(",", ":")).encode()
        self.send_response(200)
        self.send_header("content-type", "application/json")
        self.send_header("content-length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)


server = http.server.ThreadingHTTPServer(("127.0.0.1", port), Handler)


def on_signal(signum, _):
    event(signal.Signals(signum).name)
    threading.Thread(target=server.shutdown).start()


signal.signal(signal.SIGINT, on_signal)
signal.signal(signal.SIGTERM, on_signal)
event(f"start journal={os.environ.get('VOICE_JOURNAL_DIR', '')}")
server.serve_forever()
event("exit")
