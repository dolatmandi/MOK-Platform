#!/usr/bin/env bash
# ==============================================================================
# MOK Backend — Safe Non-Destructive Deployment Script
# Target: http://5.160.203.192:8080 (admin-auth-backend)
#
# SAFETY GUARANTEES:
#   - NEVER deletes previous releases, backups, APKs, or user data.
#   - NEVER uploads or overwrites production data/ or secret .env files.
#   - NEVER boots against an empty/missing production store.
#   - Verifies mergeCustomUpdateVideo import blocker before allowing deploy.
#   - Takes immutable timestamped backup of code + full data dir + SHA-256.
#   - Runs ephemeral smoke tests against a TEMPORARY copy of the store.
#   - Switches atomically via symlink and auto-rolls back code on failure.
# ==============================================================================
set -euo pipefail

# --- CONFIGURE THESE VARIABLES AFTER HOST DISCOVERY ---
APP_BASE="${APP_BASE:-/opt/mok}"
LIVE_DATA_DIR="${LIVE_DATA_DIR:-/var/lib/mok-data}"
STAGING_SRC="${STAGING_SRC:-/tmp/mok-backend-candidate}"
SERVICE_NAME="${SERVICE_NAME:-mok-backend}"
RESTART_CMD="${RESTART_CMD:-systemctl restart ${SERVICE_NAME}}"
PORT="${PORT:-8080}"
BASE_URL="${BASE_URL:-http://127.0.0.1:${PORT}}"
SMOKE_PORT="${SMOKE_PORT:-18089}"
ENV_FILE="${ENV_FILE:-}"                   # Optional path to server env file (metadata only logged, NEVER values)
SKIP_RESTART="${SKIP_RESTART:-0}"          # Set to 1 ONLY for isolated local sandbox rehearsals
DRY_RUN="${DRY_RUN:-0}"                    # Set to 1 to run preflight + backup plan only without switching

# --- SCRIPT DIRECTORY (to locate verify-mok-backend.sh) ---
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VERIFY_SCRIPT="${VERIFY_SCRIPT:-${SCRIPT_DIR}/verify-mok-backend.sh}"

# --- DERIVED TIMESTAMPER & IMMUTABLE PATHS ---
TS="$(date -u +%Y%m%dT%H%M%SZ)"
BACKUP_ROOT="${APP_BASE}/backups/deploy-${TS}"
RELEASE_DIR="${APP_BASE}/releases/${TS}"
CURRENT_LINK="${APP_BASE}/current"
LATEST_BACKUP_PTR="${APP_BASE}/backups/LATEST_BACKUP_PATH"

log() { printf '[%s] %s\n' "$(date -u +%H:%M:%S)" "$*"; }
die() { printf '[%s] ERROR: %s\n' "$(date -u +%H:%M:%S)" "$*" >&2; exit 1; }

# Determine current release target for rollback
PREV_TARGET=""
if [ -L "${CURRENT_LINK}" ]; then
  PREV_TARGET="$(readlink -f "${CURRENT_LINK}")"
elif [ -d "${CURRENT_LINK}" ]; then
  PREV_TARGET="${CURRENT_LINK}"
fi

log "=== [1/7] Preflight safety validation ==="
command -v node >/dev/null 2>&1 || die "node is required"
command -v npm >/dev/null 2>&1 || die "npm is required"
command -v curl >/dev/null 2>&1 || die "curl is required"
command -v sha256sum >/dev/null 2>&1 || die "sha256sum is required"

test -d "${STAGING_SRC}/src" || die "Missing ${STAGING_SRC}/src"
test -f "${STAGING_SRC}/package.json" || die "Missing ${STAGING_SRC}/package.json"
test -f "${STAGING_SRC}/package-lock.json" || die "Missing ${STAGING_SRC}/package-lock.json"
test -e "${STAGING_SRC}/data" && die "Staging source MUST NOT contain a data/ directory!"
test -e "${STAGING_SRC}/.env" && die "Staging source MUST NOT contain a .env file!"

test -d "${LIVE_DATA_DIR}" || die "Production data dir ${LIVE_DATA_DIR} does not exist. Refusing to deploy."
test -f "${LIVE_DATA_DIR}/admin-auth-store.json" || die "Existing store ${LIVE_DATA_DIR}/admin-auth-store.json not found! Refusing to boot on an empty database."
test -n "${PREV_TARGET}" || die "Cannot determine current release path (${CURRENT_LINK}). If it is a real directory, move it to ${APP_BASE}/releases/pre-${TS} and symlink ${CURRENT_LINK} first."

# Check required store JSON parses cleanly (read-only)
node -e 'const fs=require("fs"); JSON.parse(fs.readFileSync(process.argv[1],"utf8"));' "${LIVE_DATA_DIR}/admin-auth-store.json" \
  || die "Existing admin-auth-store.json is not valid JSON!"

# Critical blocker gate: mergeCustomUpdateVideo & sanitizeCustomUpdateVideos MUST be imported in src/authCore.mjs
for sym in mergeCustomUpdateVideo sanitizeCustomUpdateVideos; do
  if grep -q "${sym}(" "${STAGING_SRC}/src/authCore.mjs"; then
    if ! sed -n '1,260p' "${STAGING_SRC}/src/authCore.mjs" | grep -qE "\\b${sym}\\b"; then
      die "BLOCKER: ${sym} is called in src/authCore.mjs but NOT imported from ./appUpdateCenterModule.mjs! GET /api/app/update-status will return HTTP 400. Fix before deploying."
    fi
  fi
done

# Ensure removed SMS OTP claim endpoints/methods are NOT present in candidate
if grep -qE "claim/request-otp|claim/verify|requestGuestClaimOtp|verifyGuestClaimOtp" "${STAGING_SRC}/src/server.mjs" "${STAGING_SRC}/src/authCore.mjs"; then
  die "BLOCKER: Obsolete SMS OTP code detected in staging candidate! Remove SMS OTP before deploying."
fi

# Ensure Personal PIN endpoints exist in candidate
if ! grep -q "/api/users/me/pin" "${STAGING_SRC}/src/server.mjs" || ! grep -q "/pin" "${STAGING_SRC}/src/server.mjs"; then
  die "BLOCKER: Personal PIN routes missing from src/server.mjs!"
fi

# Verify syntax of every .mjs file in candidate
MJS_COUNT=0
for f in "${STAGING_SRC}"/src/*.mjs; do
  node --check "${f}" || die "Syntax check failed: ${f}"
  MJS_COUNT=$((MJS_COUNT + 1))
done
test "${MJS_COUNT}" -ge 30 || die "Expected at least 30 .mjs modules in src/, found ${MJS_COUNT}"
log "Preflight OK: ${MJS_COUNT} runtime modules validated; existing store is valid JSON."

if [ "${DRY_RUN}" = "1" ]; then
  log "DRY_RUN=1 — stopping after preflight. No backup, staging, or switch performed."
  exit 0
fi

log "=== [2/7] Creating timestamped immutable backup at ${BACKUP_ROOT} ==="
mkdir -p "${BACKUP_ROOT}/code" "${BACKUP_ROOT}/data"
cp -a "${PREV_TARGET}/." "${BACKUP_ROOT}/code/"
cp -a "${LIVE_DATA_DIR}/." "${BACKUP_ROOT}/data/"

# Record redacted manifest only (NO secret values, NO env values!)
{
  echo "timestamp=${TS}"
  echo "previous_release=${PREV_TARGET}"
  echo "new_release=${RELEASE_DIR}"
  echo "live_data_dir=${LIVE_DATA_DIR}"
  echo "service_name=${SERVICE_NAME}"
  echo "port=${PORT}"
  echo "node_version=$(node -v)"
  echo "store_size_bytes=$(stat -c%s "${LIVE_DATA_DIR}/admin-auth-store.json")"
  echo "store_sha256=$(sha256sum "${LIVE_DATA_DIR}/admin-auth-store.json" | awk '{print $1}')"
  if [ -n "${ENV_FILE}" ] && [ -f "${ENV_FILE}" ]; then
    echo "env_file_present=true"
    echo "env_var_names=$(grep -oE '^[A-Za-z_][A-Za-z0-9_]*' "${ENV_FILE}" | sort -u | tr '\n' ',' | sed 's/,$//')"
  else
    echo "env_file_present=false"
  fi
} > "${BACKUP_ROOT}/backup-manifest.txt"

sha256sum "${BACKUP_ROOT}/data/admin-auth-store.json" > "${BACKUP_ROOT}/store.sha256"
echo "${BACKUP_ROOT}" > "${LATEST_BACKUP_PTR}"
log "Backup created and checksummed: ${BACKUP_ROOT}"

# Verify backup store checksum matches live store checksum
LIVE_SHA="$(sha256sum "${LIVE_DATA_DIR}/admin-auth-store.json" | awk '{print $1}')"
BAK_SHA="$(sha256sum "${BACKUP_ROOT}/data/admin-auth-store.json" | awk '{print $1}')"
test "${LIVE_SHA}" = "${BAK_SHA}" || die "Backup store SHA-256 mismatch! Aborting before any switch."
log "Backup SHA-256 verified OK."

log "=== [3/7] Staging immutable release at ${RELEASE_DIR} ==="
test ! -e "${RELEASE_DIR}" || die "Release dir ${RELEASE_DIR} already exists!"
mkdir -p "${RELEASE_DIR}"
cp -a "${STAGING_SRC}/." "${RELEASE_DIR}/"
# Share the EXISTING persistent production data directory via symlink (never inside release)
ln -sfn "${LIVE_DATA_DIR}" "${RELEASE_DIR}/data"

log "=== [4/7] Installing locked production dependencies ==="
npm --prefix "${RELEASE_DIR}" ci --omit=dev --no-audit --no-fund
for f in "${RELEASE_DIR}"/src/*.mjs; do
  node --check "${f}" || die "Post-stage syntax check failed: ${f}"
done

log "=== [5/7] Smoke-testing candidate on ephemeral port with TEMPORARY store copy ==="
SMOKE_DIR="$(mktemp -d /tmp/mok-smoke-XXXXXX)"
cp -a "${LIVE_DATA_DIR}/admin-auth-store.json" "${SMOKE_DIR}/admin-auth-store.json"
chmod 600 "${SMOKE_DIR}/admin-auth-store.json"

ADMIN_STORE_PATH="${SMOKE_DIR}/admin-auth-store.json" \
PORTAL_MEDIA_DIR="${SMOKE_DIR}/media" \
MOK_RELEASES_DIR="${SMOKE_DIR}/release-repo" \
PORT="${SMOKE_PORT}" \
  node "${RELEASE_DIR}/src/server.mjs" > "${SMOKE_DIR}/smoke.log" 2>&1 &
SMOKE_PID=$!

cleanup_smoke() {
  if kill -0 "${SMOKE_PID}" 2>/dev/null; then
    kill "${SMOKE_PID}" 2>/dev/null || true
    wait "${SMOKE_PID}" 2>/dev/null || true
  fi
}
trap cleanup_smoke EXIT

# Wait up to 10s for /health
READY=0
for _ in $(seq 1 20); do
  if curl -fsS --max-time 2 "http://127.0.0.1:${SMOKE_PORT}/health" >/dev/null 2>&1; then
    READY=1
    break
  fi
  sleep 0.5
done
test "${READY}" = "1" || { tail -n 30 "${SMOKE_DIR}/smoke.log" >&2 || true; die "Candidate failed to start on smoke port ${SMOKE_PORT}"; }

if [ -x "${VERIFY_SCRIPT}" ]; then
  bash "${VERIFY_SCRIPT}" "http://127.0.0.1:${SMOKE_PORT}" || {
    tail -n 30 "${SMOKE_DIR}/smoke.log" >&2 || true
    die "Smoke verification failed against candidate!"
  }
else
  log "WARNING: ${VERIFY_SCRIPT} not executable; running minimal health smoke check."
  curl -fsS --max-time 5 "http://127.0.0.1:${SMOKE_PORT}/health" >/dev/null
fi

cleanup_smoke
trap - EXIT
log "Smoke test passed. Temp smoke dir preserved at ${SMOKE_DIR} for optional inspection."

# Verify live production store was NOT altered by smoke test
AFTER_SMOKE_SHA="$(sha256sum "${LIVE_DATA_DIR}/admin-auth-store.json" | awk '{print $1}')"
test "${LIVE_SHA}" = "${AFTER_SMOKE_SHA}" || die "Unexpected change to live store SHA-256 during smoke test!"

log "=== [6/7] Switching release symlink atomically ==="
# Atomic symlink replacement without removing previous release directory
TMP_LINK="${APP_BASE}/.current.tmp.${TS}"
ln -sfn "${RELEASE_DIR}" "${TMP_LINK}"
mv -Tf "${TMP_LINK}" "${CURRENT_LINK}"

if [ "${SKIP_RESTART}" = "1" ]; then
  log "SKIP_RESTART=1 — skipping service restart and live HTTP check (sandbox mode)."
  log "SUCCESS (sandbox switch only): ${CURRENT_LINK} -> ${RELEASE_DIR}; backup at ${BACKUP_ROOT}"
  exit 0
fi

eval "${RESTART_CMD}"
sleep 3

log "=== [7/7] Post-deployment live verification (auto-rollback on failure) ==="
ROLLBACK_NEEDED=0
if [ -x "${VERIFY_SCRIPT}" ]; then
  bash "${VERIFY_SCRIPT}" "${BASE_URL}" || ROLLBACK_NEEDED=1
else
  curl -fsS --max-time 6 "${BASE_URL}/health" >/dev/null || ROLLBACK_NEEDED=1
fi

if [ "${ROLLBACK_NEEDED}" = "1" ]; then
  log "CRITICAL: Post-deployment check FAILED. Executing automatic rollback to ${PREV_TARGET}..."
  TMP_RB="${APP_BASE}/.current.rb.${TS}"
  ln -sfn "${PREV_TARGET}" "${TMP_RB}"
  mv -Tf "${TMP_RB}" "${CURRENT_LINK}"
  eval "${RESTART_CMD}"
  sleep 2
  log "Automatic code rollback executed. Previous backup preserved at: ${BACKUP_ROOT}"
  log "NOTE: If you also need to restore admin-auth-store.json, run rollback-mok-backend-safe.sh --backup ${BACKUP_ROOT} --restore-data"
  exit 1
fi

log "SUCCESS! Deployed ${RELEASE_DIR}"
log "Previous release preserved at: ${PREV_TARGET}"
log "Backup preserved at: ${BACKUP_ROOT}"
