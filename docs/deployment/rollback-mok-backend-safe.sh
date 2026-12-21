#!/usr/bin/env bash
# ==============================================================================
# MOK Backend — Safe Non-Destructive Rollback Script
#
# USAGE:
#   Code-only rollback (default, preserves current database/user writes):
#     ./rollback-mok-backend-safe.sh --backup /opt/mok/backups/deploy-<TS>
#
#   Code + Data rollback (ONLY if new backend caused incompatible store state;
#   saves a timestamped copy of the post-deploy store first — NEVER deletes it):
#     ./rollback-mok-backend-safe.sh --backup /opt/mok/backups/deploy-<TS> --restore-data
# ==============================================================================
set -euo pipefail

APP_BASE="${APP_BASE:-/opt/mok}"
LIVE_DATA_DIR="${LIVE_DATA_DIR:-/var/lib/mok-data}"
SERVICE_NAME="${SERVICE_NAME:-mok-backend}"
RESTART_CMD="${RESTART_CMD:-systemctl restart ${SERVICE_NAME}}"
STOP_CMD="${STOP_CMD:-systemctl stop ${SERVICE_NAME}}"
PORT="${PORT:-8080}"
BASE_URL="${BASE_URL:-http://127.0.0.1:${PORT}}"
SKIP_RESTART="${SKIP_RESTART:-0}"
BACKUP_ROOT=""
RESTORE_DATA=0

log() { printf '[%s] %s\n' "$(date -u +%H:%M:%S)" "$*"; }
die() { printf '[%s] ERROR: %s\n' "$(date -u +%H:%M:%S)" "$*" >&2; exit 1; }

while [ $# -gt 0 ]; do
  case "$1" in
    --backup)
      BACKUP_ROOT="${2:-}"
      shift 2
      ;;
    --restore-data)
      RESTORE_DATA=1
      shift
      ;;
    -h|--help)
      sed -n '2,12p' "$0"
      exit 0
      ;;
    *)
      die "Unknown argument: $1"
      ;;
  esac
done

if [ -z "${BACKUP_ROOT}" ] && [ -f "${APP_BASE}/backups/LATEST_BACKUP_PATH" ]; then
  BACKUP_ROOT="$(cat "${APP_BASE}/backups/LATEST_BACKUP_PATH")"
fi

test -n "${BACKUP_ROOT}" || die "Specify --backup /path/to/deploy-<TS>"
test -d "${BACKUP_ROOT}/code" || die "Backup code directory missing: ${BACKUP_ROOT}/code"
test -f "${BACKUP_ROOT}/backup-manifest.txt" || die "Missing backup-manifest.txt in ${BACKUP_ROOT}"

PREV_RELEASE="$(grep '^previous_release=' "${BACKUP_ROOT}/backup-manifest.txt" | cut -d= -f2-)"
CURRENT_LINK="${APP_BASE}/current"
TS="$(date -u +%Y%m%dT%H%M%SZ)"

log "=== Rollback plan ==="
log "  Backup source:   ${BACKUP_ROOT}"
log "  Target release:  ${PREV_RELEASE}"
log "  Current symlink: ${CURRENT_LINK}"
log "  Restore data:    $([ "${RESTORE_DATA}" = "1" ] && echo "YES (post-deploy store will be preserved)" || echo "NO (code-only rollback)")"

# Prefer preserved immutable release directory; fall back to a new restored dir from backup/code
RESTORE_TARGET=""
if [ -n "${PREV_RELEASE}" ] && [ -d "${PREV_RELEASE}" ]; then
  RESTORE_TARGET="${PREV_RELEASE}"
  log "Using preserved previous release directory: ${RESTORE_TARGET}"
else
  RESTORE_TARGET="${APP_BASE}/releases/rollback-${TS}"
  log "Previous release dir missing; recreating non-destructively at ${RESTORE_TARGET} from ${BACKUP_ROOT}/code"
  mkdir -p "${RESTORE_TARGET}"
  cp -a "${BACKUP_ROOT}/code/." "${RESTORE_TARGET}/"
  if [ -e "${RESTORE_TARGET}/data" ]; then
    mv "${RESTORE_TARGET}/data" "${RESTORE_TARGET}/data.pre-rb-${TS}"
  fi
  ln -sfn "${LIVE_DATA_DIR}" "${RESTORE_TARGET}/data"
fi

if [ "${RESTORE_DATA}" = "1" ]; then
  test -f "${BACKUP_ROOT}/data/admin-auth-store.json" || die "Backup store file missing!"
  test -f "${BACKUP_ROOT}/store.sha256" || die "Missing store.sha256 checksum file!"
  log "Verifying backup store SHA-256 before touching live data..."
  EXPECTED_SHA="$(awk '{print $1}' "${BACKUP_ROOT}/store.sha256")"
  ACTUAL_SHA="$(sha256sum "${BACKUP_ROOT}/data/admin-auth-store.json" | awk '{print $1}')"
  test "${EXPECTED_SHA}" = "${ACTUAL_SHA}" || die "Backup store SHA-256 verification FAILED!"

  if [ "${SKIP_RESTART}" != "1" ]; then
    log "Stopping service before store restore..."
    eval "${STOP_CMD}"
  fi

  POST_DEPLOY_SAVE="${BACKUP_ROOT}/post-deploy-store-${TS}.json"
  if [ -f "${LIVE_DATA_DIR}/admin-auth-store.json" ]; then
    log "Preserving post-deploy store copy at: ${POST_DEPLOY_SAVE}"
    cp -a "${LIVE_DATA_DIR}/admin-auth-store.json" "${POST_DEPLOY_SAVE}"
  fi

  log "Restoring pre-deploy store atomically from verified backup..."
  TMP_STORE="${LIVE_DATA_DIR}/.admin-auth-store.restore.${TS}"
  cp -a "${BACKUP_ROOT}/data/admin-auth-store.json" "${TMP_STORE}"
  mv -f "${TMP_STORE}" "${LIVE_DATA_DIR}/admin-auth-store.json"

  RESTORED_SHA="$(sha256sum "${LIVE_DATA_DIR}/admin-auth-store.json" | awk '{print $1}')"
  test "${EXPECTED_SHA}" = "${RESTORED_SHA}" || die "Restored store SHA-256 mismatch!"
  log "Store restored and checksum-verified (post-deploy copy preserved)."
fi

log "Switching symlink ${CURRENT_LINK} -> ${RESTORE_TARGET}"
TMP_LINK="${APP_BASE}/.current.rb.${TS}"
ln -sfn "${RESTORE_TARGET}" "${TMP_LINK}"
mv -Tf "${TMP_LINK}" "${CURRENT_LINK}"

if [ "${SKIP_RESTART}" = "1" ]; then
  log "SKIP_RESTART=1 — rollback switch verified (sandbox mode)."
  exit 0
fi

log "Restarting service: ${RESTART_CMD}"
eval "${RESTART_CMD}"
sleep 3

log "Checking ${BASE_URL}/health ..."
HEALTH_BODY="$(curl -fsS --max-time 6 "${BASE_URL}/health")" || die "Health check failed after rollback!"
log "Rollback health OK: ${HEALTH_BODY}"
log "All previous releases and backups remain intact."
