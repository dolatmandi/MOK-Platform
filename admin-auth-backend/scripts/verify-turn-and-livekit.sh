#!/usr/bin/env bash
# MOK LiveKit & coturn VPS Verification Script (read-only; NEVER prints secrets)
# Run on the VPS (5.160.203.192):
#   sudo bash admin-auth-backend/scripts/verify-turn-and-livekit.sh
set -euo pipefail

TURN_HOST="${TURN_HOST:-5.160.203.192}"
TURN_PORT="${TURN_PORT:-3478}"

echo "== 1. Service Status =="
systemctl is-active --quiet coturn && echo "coturn: ACTIVE" || echo "coturn: NOT ACTIVE"
systemctl is-active --quiet livekit-server && echo "livekit-server: ACTIVE" || echo "livekit-server: NOT ACTIVE (check unit name)"
systemctl is-active --quiet nginx && echo "nginx: ACTIVE" || echo "nginx: NOT ACTIVE"

echo ""
echo "== 2. Enabled on Boot =="
systemctl is-enabled coturn 2>/dev/null || echo "coturn: not enabled"
systemctl is-enabled livekit-server 2>/dev/null || echo "livekit-server: not enabled (check unit name)"

echo ""
echo "== 3. Listening Sockets (80, 443, 3478, 7880, 7881) =="
ss -tulnp | grep -E ':(80|443|3478|5349|7880|7881)\b' || echo "No matching sockets found"

echo ""
echo "== 4. UFW Firewall Rules =="
ufw status numbered 2>/dev/null || echo "ufw not available or requires root"

echo ""
echo "== 5. Validate livekit.yaml has NO invalid external_ips key =="
if [ -f /etc/livekit/livekit.yaml ]; then
  if grep -qE '^\s*external_ips\s*:' /etc/livekit/livekit.yaml; then
    echo "ERROR: invalid key 'external_ips' found in /etc/livekit/livekit.yaml! Use rtc.node_ip instead."
    exit 1
  else
    echo "OK: no invalid external_ips key found."
  fi
else
  echo "INFO: /etc/livekit/livekit.yaml not found at default path."
fi

echo ""
echo "== 6. TURN Config Sanity (without printing secrets) =="
if [ -f /etc/turnserver.conf ]; then
  grep -E '^(listening-port|realm|external-ip|relay-ip|min-port|max-port|use-auth-secret|lt-cred-mech|fingerprint|no-tls|no-dtls)' /etc/turnserver.conf || true
  if grep -qE '^use-auth-secret' /etc/turnserver.conf && grep -qE '^lt-cred-mech' /etc/turnserver.conf; then
    echo "WARN: Both use-auth-secret and lt-cred-mech are enabled. Keep only use-auth-secret."
  fi
  if grep -qE '^static-auth-secret=.+' /etc/turnserver.conf; then
    echo "OK: static-auth-secret is set (value hidden)."
  else
    echo "ERROR: static-auth-secret is missing or empty!"
  fi
fi

echo ""
echo "== 7. Check TURN REST Auth (requires TURN_SHARED_SECRET in env & turnutils_uclient) =="
if command -v turnutils_uclient >/dev/null 2>&1 && [ -n "${TURN_SHARED_SECRET:-}" ]; then
  EXP=$(( $(date +%s) + 600 ))
  USER="${EXP}:mok_diag"
  CRED=$(printf '%s' "${USER}" | openssl dgst -sha1 -hmac "${TURN_SHARED_SECRET}" -binary | base64)
  echo "Testing UDP TURN allocation against ${TURN_HOST}:${TURN_PORT}..."
  turnutils_uclient -p "${TURN_PORT}" -u "${USER}" -w "${CRED}" -y -c -n 1 "${TURN_HOST}" || echo "UDP TURN test failed"
  echo "Testing TCP TURN allocation against ${TURN_HOST}:${TURN_PORT}..."
  turnutils_uclient -t -p "${TURN_PORT}" -u "${USER}" -w "${CRED}" -y -c -n 1 "${TURN_HOST}" || echo "TCP TURN test failed"
else
  echo "Skipped live allocation test (set TURN_SHARED_SECRET in env and install coturn utils: apt install coturn)."
fi

echo ""
echo "== 8. Recent coturn Errors (redacted) =="
if [ -f /var/log/turnserver/turnserver.log ]; then
  tail -n 30 /var/log/turnserver/turnserver.log | grep -iE 'error|fail|unauthorized|401|403|allocation' | sed -E 's/(password|secret|credential)=[^ ]*/\1=[REDACTED]/gi' || echo "No recent auth/relay errors in last 30 lines."
else
  echo "Log file /var/log/turnserver/turnserver.log not found."
fi
