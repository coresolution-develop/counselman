#!/usr/bin/env bash
# Local check for scripts/service-monitor.sh (no server, no mail).
# Usage: scripts/test-service-monitor.sh
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
MON="$HERE/service-monitor.sh"
TMP="$(mktemp -d)"
WEB="$(mktemp -d)"
trap 'kill $SRV 2>/dev/null || true; rm -rf "$TMP" "$WEB"' EXIT

PORT_UP=18991
PORT_DOWN=18992   # nothing listens here
( cd "$WEB" && exec python3 -m http.server "$PORT_UP" --bind 127.0.0.1 >/dev/null 2>&1 ) &
SRV=$!
for _ in $(seq 1 50); do curl -s -o /dev/null "http://127.0.0.1:$PORT_UP/" && break; sleep 0.1; done

run() {
  MONITOR_TARGETS="$1" STATE_DIR="$TMP" FAIL_THRESHOLD=2 REMIND_MINUTES="${2:-60}" \
    CHECK_TIMEOUT=2 ALERT_DRY_RUN=1 ALERT_HOST_LABEL=test "$MON" 2>/dev/null
}
fail() { echo "FAIL: $*"; exit 1; }

UP="api=http://127.0.0.1:$PORT_UP/"
DOWN="api=http://127.0.0.1:$PORT_DOWN/"

out="$(run "$UP")";   [ -z "$out" ] || fail "up target should not mail: $out"
out="$(run "$DOWN")"; [ -z "$out" ] || fail "1st failure is below threshold: $out"
out="$(run "$DOWN")"; echo "$out" | grep -q '\[장애\] api 응답 없음' || fail "2nd failure should alert: $out"
out="$(run "$DOWN")"; [ -z "$out" ] || fail "no repeat before REMIND_MINUTES: $out"
# Pretend the last alert was 2h ago -> reminder is due.
read -r f a _ d < "$TMP/api.state"; echo "$f $a $(( $(date +%s) - 7200 )) $d" > "$TMP/api.state"
out="$(run "$DOWN")"; echo "$out" | grep -q '\[장애 계속\]' || fail "reminder expected: $out"
out="$(run "$UP")";   echo "$out" | grep -q '\[복구\] api' || fail "recovery mail expected: $out"
out="$(run "$UP")";   [ -z "$out" ] || fail "no second recovery mail: $out"
# A blip shorter than the threshold never mails, even on recovery.
out="$(run "$DOWN")"; out="$out$(run "$UP")"; [ -z "$out" ] || fail "short blip should stay quiet: $out"
# HTTP 5xx counts as down (python http.server answers 404 for a missing path -> also down).
out="$(run "api=http://127.0.0.1:$PORT_UP/missing")"; out="$(run "api=http://127.0.0.1:$PORT_UP/missing")"
echo "$out" | grep -q '\[장애\]' || fail "HTTP 404 should count as down: $out"

echo "service-monitor: all checks passed"
