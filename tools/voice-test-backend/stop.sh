#!/usr/bin/env bash
# Stops what ./run.sh started: the voice service (gracefully, idle phrases end with server_shutdown),
# then llama-server, and removes the adb reverse it made. Works also when run.sh itself is gone.
set -uo pipefail
cd "$(dirname "$0")"
. scripts/proc.sh

: "${VOICE_PORT:=8085}"
: "${LLM_PORT:=8086}"
: "${VOICE_LOG_DIR:=logs}"
ADB=${ADB:-adb}
PIDFILE=$VOICE_LOG_DIR/run.pids

runner= service= llama= serials=() have_pidfile=0
if [ -f "$PIDFILE" ]; then
  have_pidfile=1
  while read -r kind value; do
    case "$kind" in
      runner) runner=$value ;;
      service) service=$value ;;
      llama) llama=$value ;;
      adb) serials+=("$value") ;;
    esac
  done <"$PIDFILE"
fi

if alive_as "$runner" run.sh; then
  echo "stopping run.sh (pid $runner)..."
  stop_pid "$runner" TERM 20
fi

# run.sh is gone or did not finish: stop its children ourselves. Without a pid file, whatever
# voicelocal / llama-server listens on our ports (a llama-server that run.sh only reused is left alone).
alive_as "$service" voicelocal || service=$(listener_pid "$VOICE_PORT")
if alive_as "$service" voicelocal; then
  echo "stopping voice service (pid $service)..."
  stop_pid "$service" INT 10
fi
if ! alive_as "$llama" llama && [ "$have_pidfile" = 0 ]; then llama=$(listener_pid "$LLM_PORT"); fi
if alive_as "$llama" llama; then
  echo "stopping llama-server (pid $llama)..."
  stop_pid "$llama" TERM 5
fi
if [ ${#serials[@]} -gt 0 ] && command -v "$ADB" >/dev/null 2>&1; then
  for serial in "${serials[@]}"; do
    "$ADB" -s "$serial" reverse --remove "tcp:$VOICE_PORT" >/dev/null 2>&1 || true
  done
fi
rm -f "$PIDFILE"

left=
alive_as "$(listener_pid "$VOICE_PORT")" voicelocal && left="$left $VOICE_PORT"
[ "$have_pidfile" = 0 ] && alive_as "$(listener_pid "$LLM_PORT")" llama && left="$left $LLM_PORT"
if [ -n "$left" ]; then
  echo "still listening on:$left" >&2
  exit 1
fi
echo "stopped"
