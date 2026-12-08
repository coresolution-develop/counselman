#!/usr/bin/env bash
#
# Service down alert (server-side). TODO P0-7.
#
# Runs every minute via systemd timer (service-monitor.timer). For each target
# it does one HTTP GET. A target is DOWN after FAIL_THRESHOLD consecutive
# failures; then one alert mail goes out, a reminder every REMIND_MINUTES while
# it stays down, and one recovery mail when it answers again.
#
# Why: 2026-08-13 mediplat crash-looped for 12.5h and we learned it from a
# user. `Restart=always` shows the unit as "activating", not "failed", so only
# an HTTP check catches it (docs/prod-deploy-phase1b.md "장애 기록").
#
# Env vars (defaults shown). The unit reads the csm env file for SMTP values
# and /etc/default/service-monitor for overrides.
#   MONITOR_TARGETS="csm=http://127.0.0.1:18081/csm/login mediplat=http://127.0.0.1:18082/"
#                       space-separated name=url pairs
#   FAIL_THRESHOLD=5    consecutive failed runs before alerting (1 run = 1 min).
#                       5 covers the nightly 02:30 restart.
#   REMIND_MINUTES=60   repeat the alert while still down (0 = never)
#   CHECK_TIMEOUT=10    seconds per request
#   STATE_DIR=/var/lib/service-monitor
#   ALERT_MAIL_TO       comma-separated recipients (default: SPRING_MAIL_USERNAME)
#   ALERT_MAIL_FROM     default: SPRING_MAIL_USERNAME
#   SPRING_MAIL_HOST / SPRING_MAIL_PORT / SPRING_MAIL_USERNAME / SPRING_MAIL_PASSWORD
#                       same SMTP account csm already uses (SMTPS, port 465)
#   ALERT_HOST_LABEL    server name shown in the mail (default: hostname)
#   ALERT_DRY_RUN=1     print the mail to stdout instead of sending (tests)
#
# `service-monitor.sh --test-mail` sends one test mail and exits (install check).
#
# A target counts as UP when it answers with HTTP 2xx/3xx (the login page may
# redirect). 4xx/5xx, timeouts and refused connections are failures.

set -u

MONITOR_TARGETS="${MONITOR_TARGETS:-csm=http://127.0.0.1:18081/csm/login mediplat=http://127.0.0.1:18082/}"
FAIL_THRESHOLD="${FAIL_THRESHOLD:-5}"
REMIND_MINUTES="${REMIND_MINUTES:-60}"
CHECK_TIMEOUT="${CHECK_TIMEOUT:-10}"
STATE_DIR="${STATE_DIR:-/var/lib/service-monitor}"
SMTP_HOST="${SPRING_MAIL_HOST:-smtp.gmail.com}"
SMTP_PORT="${SPRING_MAIL_PORT:-465}"
SMTP_USER="${SPRING_MAIL_USERNAME:-}"
SMTP_PASS="${SPRING_MAIL_PASSWORD:-}"
MAIL_TO="${ALERT_MAIL_TO:-$SMTP_USER}"
MAIL_FROM="${ALERT_MAIL_FROM:-$SMTP_USER}"
HOST_LABEL="${ALERT_HOST_LABEL:-$(hostname 2>/dev/null || echo server)}"

log() { printf '[service-monitor] %s\n' "$*" >&2; }

mkdir -p "$STATE_DIR" || { log "cannot create $STATE_DIR"; exit 1; }

now_epoch() { date +%s; }
now_text() { TZ=Asia/Seoul date '+%Y-%m-%d %H:%M:%S KST'; }

# Prints the HTTP code, or 000 when there was no answer.
probe() {
  curl -s -o /dev/null -w '%{http_code}' --max-time "$CHECK_TIMEOUT" "$1" 2>/dev/null || true
}

is_up() {
  case "$1" in
    2??|3??) return 0 ;;
    *) return 1 ;;
  esac
}

send_mail() {   # <subject> <body>
  local subject="$1" body="$2" rcpt_args=() r msg
  msg="$(printf 'From: %s\nTo: %s\nSubject: =?UTF-8?B?%s?=\nMIME-Version: 1.0\nContent-Type: text/plain; charset=UTF-8\nContent-Transfer-Encoding: 8bit\n\n%s\n' \
    "$MAIL_FROM" "$MAIL_TO" "$(printf '%s' "$subject" | base64 | tr -d '\n')" "$body")"

  if [ "${ALERT_DRY_RUN:-0}" = "1" ]; then
    printf '=== MAIL ===\nSubject: %s\n%s\n=== END ===\n' "$subject" "$body"
    return 0
  fi
  if [ -z "$MAIL_TO" ] || [ -z "$SMTP_USER" ] || [ -z "$SMTP_PASS" ]; then
    log "mail not configured (SPRING_MAIL_USERNAME/PASSWORD or ALERT_MAIL_TO empty) — alert only in journal: $subject"
    return 1
  fi
  IFS=',' read -ra rcpts <<< "$MAIL_TO"
  for r in "${rcpts[@]}"; do
    r="$(printf '%s' "$r" | tr -d ' ')"
    [ -n "$r" ] && rcpt_args+=(--mail-rcpt "$r")
  done
  # Password goes through a netrc file, not argv, so `ps` never shows it.
  local netrc
  netrc="$(mktemp)" || return 1
  chmod 600 "$netrc"
  printf 'machine %s login %s password %s\n' "$SMTP_HOST" "$SMTP_USER" "$SMTP_PASS" > "$netrc"
  if printf '%s' "$msg" | curl -s --max-time 30 --ssl-reqd --crlf \
      --url "smtps://${SMTP_HOST}:${SMTP_PORT}" --netrc-file "$netrc" \
      --mail-from "$MAIL_FROM" "${rcpt_args[@]}" --upload-file - ; then
    rm -f "$netrc"
    log "mail sent: $subject"
    return 0
  fi
  rm -f "$netrc"
  log "mail FAILED: $subject"
  return 1
}

if [ "${1:-}" = "--test-mail" ]; then
  send_mail "[점검] 장애 알림 메일 시험 (${HOST_LABEL})" \
"장애 알림 메일이 이 주소로 옵니다.

서버: ${HOST_LABEL}
보는 곳: ${MONITOR_TARGETS}
보낸 시각: $(now_text)"
  exit $?
fi

# State per target: "<fail_count> <alerted 0|1> <last_alert_epoch> <down_since_epoch>"
read_state() {
  local f="$STATE_DIR/$1.state"
  if [ -f "$f" ]; then cat "$f"; else echo "0 0 0 0"; fi
}
write_state() { echo "$2 $3 $4 $5" > "$STATE_DIR/$1.state"; }

for pair in $MONITOR_TARGETS; do
  name="${pair%%=*}"
  url="${pair#*=}"
  code="$(probe "$url")"
  read -r fails alerted last_alert down_since <<< "$(read_state "$name")"
  now="$(now_epoch)"

  if is_up "$code"; then
    if [ "$alerted" = "1" ]; then
      mins=$(( (now - down_since) / 60 ))
      send_mail "[복구] ${name} 정상 응답 (${HOST_LABEL})" \
"${name} 이(가) 다시 응답합니다.

서버: ${HOST_LABEL}
주소: ${url}
응답: HTTP ${code}
복구 시각: $(now_text)
멈춰 있던 시간: 약 ${mins}분"
    fi
    [ "$fails" != "0" ] && log "$name up again (HTTP $code) after $fails failed checks"
    write_state "$name" 0 0 0 0
    continue
  fi

  fails=$((fails + 1))
  [ "$fails" = "1" ] && down_since="$now"
  log "$name check failed ($fails/$FAIL_THRESHOLD): HTTP $code $url"

  if [ "$fails" -ge "$FAIL_THRESHOLD" ]; then
    due=0
    if [ "$alerted" != "1" ]; then
      due=1
    elif [ "$REMIND_MINUTES" -gt 0 ] && [ $((now - last_alert)) -ge $((REMIND_MINUTES * 60)) ]; then
      due=1
    fi
    if [ "$due" = "1" ]; then
      mins=$(( (now - down_since) / 60 ))
      title="[장애] ${name} 응답 없음 (${HOST_LABEL})"
      [ "$alerted" = "1" ] && title="[장애 계속] ${name} ${mins}분째 응답 없음 (${HOST_LABEL})"
      send_mail "$title" \
"${name} 이(가) ${fails}번 연속(약 ${mins}분) 응답하지 않습니다.

서버: ${HOST_LABEL}
주소: ${url}
마지막 응답: HTTP ${code} (000 = 연결 안 됨/시간 초과)
확인 시각: $(now_text)

확인 순서:
  systemctl status ${name}-next ${name}
  journalctl -u ${name}-next -n 100 --no-pager
  (mediplat 로그는 파일에 있습니다 — docs/prod-deploy-phase1b.md 2-E)

Restart=always 라서 상태가 failed 가 아니라 activating 으로 보일 수 있습니다." \
        && last_alert="$now"
      alerted=1
    fi
  fi
  write_state "$name" "$fails" "$alerted" "$last_alert" "$down_since"
done

exit 0
