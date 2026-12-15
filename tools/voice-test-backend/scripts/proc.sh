# shellcheck shell=bash
# Process helpers shared by run.sh and stop.sh.

alive() {
  local stat
  [ -n "${1:-}" ] || return 1
  stat=$(ps -p "$1" -o stat= 2>/dev/null) || return 1
  [[ $stat != Z* ]]
}

# alive and its command line contains the pattern (guards against a reused pid)
alive_as() {
  alive "$1" && ps -p "$1" -o command= 2>/dev/null | grep -q -- "$2"
}

# stop_pid PID SIGNAL SECONDS: signal, wait, then SIGKILL
stop_pid() {
  local pid=${1:-} sig=$2 secs=$3 i
  alive "$pid" || return 0
  kill -"$sig" "$pid" 2>/dev/null || return 0
  for ((i = 0; i < secs * 10; i++)); do
    alive "$pid" || return 0
    sleep 0.1
  done
  echo "pid $pid did not stop in ${secs}s, killing" >&2
  kill -KILL "$pid" 2>/dev/null || true
}

listener_pid() {
  lsof -nP -iTCP:"$1" -sTCP:LISTEN -t 2>/dev/null | head -1
}
