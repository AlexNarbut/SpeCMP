#!/usr/bin/env bash
# Starts llama-server (cleanup LLM) and the voice service, waits until both are ready and prints how to
# connect the app. Ctrl+C or ./stop.sh stops both.
#
#   ./run.sh            # llama-server :8086 + service 0.0.0.0:8085, adb reverse if a device is connected
#   ./run.sh --no-adb   # do not touch adb (also VOICE_ADB_REVERSE=0)
#   ./run.sh --no-llm   # without the LLM (same as VOICE_LLM_ENABLED=0): Info "degraded"
set -uo pipefail
cd "$(dirname "$0")"
. scripts/proc.sh

ADB_REVERSE=${VOICE_ADB_REVERSE:-1}
for arg in "$@"; do
  case "$arg" in
    --no-adb) ADB_REVERSE=0 ;;
    --no-llm) VOICE_LLM_ENABLED=0 ;;
    -h | --help) sed -n '2,7p' "$0" | cut -c3-; exit 0 ;;
    *) echo "unknown option: $arg (see ./run.sh --help)" >&2; exit 2 ;;
  esac
done

: "${VOICE_PORT:=8085}"
: "${LLM_PORT:=8086}"
: "${VOICE_LLM_ENABLED:=1}"
: "${VOICE_LOG_DIR:=logs}"
: "${VOICE_START_TIMEOUT:=180}"
PYTHON=${VOICE_PYTHON:-.venv/bin/python}
LLAMA=${LLAMA_SERVER:-llama-server}
ADB=${ADB:-adb}
GGUF=${VOICE_LLM_GGUF:-${VOICE_MODELS_DIR:-models}/llm/T-lite-it-2.1-Q4_K_M.gguf}
export VOICE_PORT VOICE_LLM_ENABLED
export VOICE_LLM_URL=${VOICE_LLM_URL:-http://127.0.0.1:$LLM_PORT}
export VOICE_JOURNAL_DIR=${VOICE_JOURNAL_DIR:-$VOICE_LOG_DIR}
mkdir -p "$VOICE_LOG_DIR"
PIDFILE=$VOICE_LOG_DIR/run.pids
INFO_URL=http://127.0.0.1:$VOICE_PORT/api/Voice/Info
# children get their own process group: Ctrl+C reaches only this script, and it stops them in order
DETACH=(perl -e '$SIG{INT} = $SIG{TERM} = "DEFAULT"; setpgrp(0, 0); exec @ARGV or die "cannot run $ARGV[0]: $!\n"')

LLM_PID=
SERVICE_PID=
TAIL_PID=
ADB_SERIALS=()

cleanup() {
  trap '' INT TERM
  trap - EXIT
  [ -n "$TAIL_PID" ] && kill "$TAIL_PID" 2>/dev/null
  if alive "$SERVICE_PID"; then
    echo "stopping voice service (pid $SERVICE_PID)..."
    stop_pid "$SERVICE_PID" INT 10
  fi
  if alive "$LLM_PID"; then
    echo "stopping llama-server (pid $LLM_PID)..."
    stop_pid "$LLM_PID" TERM 5
  fi
  if [ ${#ADB_SERIALS[@]} -gt 0 ]; then
    for serial in "${ADB_SERIALS[@]}"; do
      "$ADB" -s "$serial" reverse --remove "tcp:$VOICE_PORT" >/dev/null 2>&1 || true
    done
  fi
  rm -f "$PIDFILE"
  echo "stopped"
}

fail() {
  echo "run.sh: $*" >&2
  exit 1
}

info_status() {
  curl -s --max-time 2 "$INFO_URL" 2>/dev/null | sed -n 's/.*"status":"\([a-z]*\)".*/\1/p'
}

lan_ip() {
  local iface i ip
  iface=$(route -n get default 2>/dev/null | awk '/interface:/ {print $2}')
  for i in $iface en0 en1; do
    ip=$(ipconfig getifaddr "$i" 2>/dev/null) && [ -n "$ip" ] && { echo "$ip"; return; }
  done
  hostname -I 2>/dev/null | awk '{print $1}'
}

if [ -n "$(listener_pid "$VOICE_PORT")" ]; then
  fail "port $VOICE_PORT is already in use (another ./run.sh? stop it with ./stop.sh)"
fi
[ -x "$PYTHON" ] || command -v "$PYTHON" >/dev/null || fail "no $PYTHON: run scripts/setup.sh"

trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

if [ "$VOICE_LLM_ENABLED" = "1" ]; then
  if curl -sf --max-time 2 "$VOICE_LLM_URL/health" >/dev/null 2>&1; then
    echo "llama-server already answers at $VOICE_LLM_URL: using it, it will not be stopped"
  else
    [ -f "$GGUF" ] || fail "no $GGUF: run scripts/download_models.sh, or ./run.sh --no-llm"
    command -v "$LLAMA" >/dev/null || fail "no llama-server: brew install llama.cpp, or ./run.sh --no-llm"
    "${DETACH[@]}" "$LLAMA" -m "$GGUF" --host 127.0.0.1 --port "$LLM_PORT" -ngl 99 -c 4096 -np 1 -fa on \
      --reasoning off --no-webui </dev/null >"$VOICE_LOG_DIR/llama.log" 2>&1 &
    LLM_PID=$!
    echo "llama-server pid $LLM_PID, log $VOICE_LOG_DIR/llama.log"
  fi
fi

"${DETACH[@]}" "$PYTHON" -m voicelocal </dev/null >"$VOICE_LOG_DIR/voice.log" 2>&1 &
SERVICE_PID=$!
echo "voice service pid $SERVICE_PID, log $VOICE_LOG_DIR/voice.log"
{
  echo "runner $$"
  echo "service $SERVICE_PID"
  if [ -n "$LLM_PID" ]; then echo "llama $LLM_PID"; fi
} >"$PIDFILE"

want=ok
[ "$VOICE_LLM_ENABLED" = "1" ] || want=degraded
printf "waiting for the models"
deadline=$((SECONDS + VOICE_START_TIMEOUT))
status=
while :; do
  if ! alive "$SERVICE_PID"; then
    echo
    tail -n 20 "$VOICE_LOG_DIR/voice.log" >&2
    fail "voice service exited"
  fi
  if [ -n "$LLM_PID" ] && ! alive "$LLM_PID"; then
    echo
    tail -n 20 "$VOICE_LOG_DIR/llama.log" >&2
    fail "llama-server exited"
  fi
  status=$(info_status)
  [ "$status" = "$want" ] && break
  if [ "$SECONDS" -ge "$deadline" ]; then
    echo
    if [ -z "$status" ] || [ "$status" = "unavailable" ]; then
      fail "not ready in ${VOICE_START_TIMEOUT}s (Info status: ${status:-no answer})"
    fi
    echo "warning: Info status is \"$status\", expected \"$want\"; see $VOICE_LOG_DIR/llama.log" >&2
    break
  fi
  printf "."
  sleep 1
done
echo
echo "ready: Info status \"$status\""

if [ "$ADB_REVERSE" = "1" ] && command -v "$ADB" >/dev/null 2>&1; then
  while read -r serial; do
    [ -n "$serial" ] || continue
    if "$ADB" -s "$serial" reverse "tcp:$VOICE_PORT" "tcp:$VOICE_PORT" >/dev/null 2>&1; then
      ADB_SERIALS+=("$serial")
      echo "adb $serial" >>"$PIDFILE"
      echo "adb reverse tcp:$VOICE_PORT tcp:$VOICE_PORT on $serial"
    else
      echo "adb reverse failed on $serial" >&2
    fi
  done < <("$ADB" devices 2>/dev/null | awk 'NR > 1 && $2 == "device" {print $1}')
fi

ip=$(lan_ip)
usb_note=
[ ${#ADB_SERIALS[@]} -gt 0 ] && usb_note="   (done: ${ADB_SERIALS[*]})"
cat <<EOF

  desktop (this Mac):      http://localhost:$VOICE_PORT
  phone over USB:          adb reverse tcp:$VOICE_PORT tcp:$VOICE_PORT, then http://localhost:$VOICE_PORT$usb_note
  emulator:                http://10.0.2.2:$VOICE_PORT
  phone over Wi-Fi (LAN):  http://${ip:-<no LAN IP>}:$VOICE_PORT
  journal:                 $VOICE_JOURNAL_DIR/phrases-$(date +%F).jsonl  (.venv/bin/python tools/journal.py)

  Ctrl+C or ./stop.sh stops everything.

EOF

tail -n +1 -F "$VOICE_LOG_DIR/voice.log" 2>/dev/null &
TAIL_PID=$!
wait "$SERVICE_PID"
code=$?
if [ "$code" -lt 128 ]; then
  echo "voice service exited (code $code)"
fi
exit "$code"
