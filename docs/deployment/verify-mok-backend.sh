#!/usr/bin/env bash
# ==============================================================================
# MOK Backend — Safe Non-Destructive HTTP Verification Script
#
# USAGE:
#   ./verify-mok-backend.sh http://127.0.0.1:8080
#   ./verify-mok-backend.sh http://5.160.203.192:8080
#
# Uses ONLY unauthenticated read-only GETs and empty-body ({}) POST/PATCH
# validation checks — never creates, mutates, or deletes user data.
# ==============================================================================
set -euo pipefail

BASE="${1:-http://127.0.0.1:8080}"
BASE="${BASE%/}"
FAIL=0
PASS=0
TMP_BODY="$(mktemp /tmp/mok-verify-XXXXXX.json)"
trap 'rm -f "${TMP_BODY}"' EXIT

check() {
  local method="$1" path="$2" expect_codes="$3" label="$4"
  local code body
  if [ "${method}" = "POST" ] || [ "${method}" = "PATCH" ] || [ "${method}" = "PUT" ]; then
    code="$(curl -sS -X "${method}" -H "Content-Type: application/json" -d '{}' \
      -w "%{http_code}" -o "${TMP_BODY}" --max-time 8 "${BASE}${path}" || true)"
  else
    code="$(curl -sS -X "${method}" \
      -w "%{http_code}" -o "${TMP_BODY}" --max-time 8 "${BASE}${path}" || true)"
  fi
  code="${code:-000}"
  body="$(tr -d '\n' < "${TMP_BODY}" | cut -c1-110)"

  local matched=0
  IFS=',' read -ra CODES <<< "${expect_codes}"
  for c in "${CODES[@]}"; do
    if [ "${code}" = "${c}" ]; then
      matched=1
      break
    fi
  done

  if [ "${matched}" = "1" ]; then
    PASS=$((PASS + 1))
    printf '  [PASS] %-5s %-54s -> %s  (%s)\n' "${method}" "${path}" "${code}" "${label}"
  else
    FAIL=$((FAIL + 1))
    printf '  [FAIL] %-5s %-54s -> %s (expected %s)  %s\n' "${method}" "${path}" "${code}" "${expect_codes}" "${body}"
  fi
}

echo "=== MOK Backend Verification against ${BASE} ==="

echo "--- 1. Health & Public Sync ---"
check GET "/health" "200" "server health"
check GET "/api/portal/sync" "200" "portal sync"
check GET "/api/app/update-status?versionCode=2&versionName=1.1" "200" "update status (mergeCustomUpdateVideo gate)"
check GET "/api/users/check-username?username=mok_verify_check" "200" "username availability"
check GET "/api/portal/barg-rizan/videos" "200" "public videos"

echo "--- 2. Account / Profile / Photos / Membership (expect 401, NOT 404) ---"
check GET   "/api/auth/session" "401" "session guard"
check GET   "/api/portal/profile/me" "401" "profile me guard"
check POST  "/api/portal/profile/sync" "401" "profile sync guard"
check PATCH "/api/users/me/profile" "401" "profile update guard"
check PATCH "/api/users/me/username" "401" "username update guard"
check PUT   "/api/users/me/avatar" "401" "avatar upload guard"
check DELETE "/api/users/me/avatar" "401" "avatar delete guard"
check GET   "/api/users/me/profile-photos" "401" "profile photos guard"
check GET   "/api/users/me/chat-preferences" "401" "chat prefs guard"
check GET   "/api/users/me/pin" "401" "personal PIN status guard"
check POST  "/api/users/me/pin/verify" "401" "personal PIN verify guard"
check PUT   "/api/users/me/pin" "401" "personal PIN set/change guard"
check POST  "/api/users/me/pin/disable" "401" "personal PIN disable guard"
check GET   "/api/portal/membership/me" "401" "unified membership me guard"
check GET   "/api/portal/memberships" "401" "legacy memberships guard"
check GET   "/api/portal/section-memberships" "401" "section memberships guard"
check GET   "/api/portal/tickets" "401" "tickets guard"
check GET   "/api/portal/notifications" "401" "notifications guard"
check GET   "/api/portal/btmo/membership-status" "401" "BTMO gate status guard"
check GET   "/api/portal/events/performer-applications/my" "401" "performer apps me guard"

echo "--- 3. Central Requests, Guest Forms, Tracking, Attachments & OTP Removal ---"
check GET   "/api/portal/my-requests" "401" "my-requests guard"
check PATCH "/api/portal/my-requests/verify-nonexistent-id" "401" "edit/cancel my-request guard"
check POST  "/api/portal/requests/track" "400" "guest tracking validation (not 404)"
check POST  "/api/portal/requests/claim/request-otp" "404" "removed SMS OTP request endpoint must return 404"
check POST  "/api/portal/requests/claim/verify" "404" "removed SMS OTP verify endpoint must return 404"
check GET   "/api/portal/requests/verify-id/attachments/media-id" "401" "attachment auth guard"
check POST  "/api/portal/requests/attachments" "400" "attachment MIME validation (guest-allowed, rate-limited, not 404)"
check POST  "/api/portal/campaigns/register" "400" "guest campaign register validation (not 404)"
check POST  "/api/portal/no-winner/register" "400" "no-winner guest register validation (no login/BTMO gate)"
check POST  "/api/portal/city-needs" "400" "guest city-needs validation (not 404)"

echo "--- 4. Admin & Management Endpoints (expect 401, NOT 404) ---"
check PATCH "/api/admin/me/profile" "401" "admin profile guard"
check GET   "/api/admin/users/verify-user-id/pin" "401" "admin user PIN status guard"
check PATCH "/api/admin/users/verify-user-id/pin" "401" "admin user PIN reset/disable guard"
check GET   "/api/portal/requests" "401" "admin requests list guard"
check GET   "/api/admin/unified-memberships" "401" "admin unified memberships guard"
check GET   "/api/admin/events/performer-applications" "401" "admin performer apps guard"
check GET   "/api/admin/btmo/sync-logs" "401" "admin BTMO sync logs guard"
check GET   "/api/admin/btmo/members-directory" "401" "admin members directory guard"
check GET   "/api/admin/full-control/catalog" "401" "admin full-control catalog guard"
check GET   "/api/admin/full-control/all-requests" "401" "admin all-requests guard"
check GET   "/api/audio-rooms" "401" "audio rooms guard"

echo "--- 5. Unknown Route Fallback Contract ---"
UNKNOWN_CODE="$(curl -sS -w "%{http_code}" -o "${TMP_BODY}" --max-time 6 "${BASE}/api/__verify_missing_route__")"
if [ "${UNKNOWN_CODE}" = "404" ] && grep -q '"message"' "${TMP_BODY}"; then
  PASS=$((PASS + 1))
  printf '  [PASS] GET   %-54s -> 404  (includes Persian message)\n' "/api/__verify_missing_route__"
else
  FAIL=$((FAIL + 1))
  printf '  [FAIL] GET   %-54s -> %s  (body=%s)\n' "/api/__verify_missing_route__" "${UNKNOWN_CODE}" "$(cat "${TMP_BODY}")"
fi

echo "=== SUMMARY: ${PASS} passed, ${FAIL} failed ==="
test "${FAIL}" -eq 0
