#!/usr/bin/env bash
set -euo pipefail

# MOK Android - Idempotent One-Time Release Keystore Initializer
# NEVER overwrites, deletes, or replaces an existing release keystore.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
KEYSTORE_FILE="${KEYSTORE_PATH:-${PROJECT_ROOT}/my-upload-key.jks}"
SIGNING_DIR="${PROJECT_ROOT}/.signing"
ENV_FILE="${SIGNING_DIR}/release-signing.env"
BACKUP_DIR="${SIGNING_DIR}/backup"
BACKUP_FILE="${BACKUP_DIR}/my-upload-key.jks"
KEY_ALIAS="upload"

if [ -f "${KEYSTORE_FILE}" ]; then
  echo "Existing release keystore found at: ${KEYSTORE_FILE}"
  echo "Refusing to overwrite or regenerate existing signing identity (alias=${KEY_ALIAS})."
  exit 0
fi

mkdir -p "$(dirname "${KEYSTORE_FILE}")" "${SIGNING_DIR}" "${BACKUP_DIR}"
chmod 700 "${SIGNING_DIR}" "${BACKUP_DIR}"

# Generate strong non-trivial credentials if not pre-supplied via environment.
if [ -z "${STORE_PASSWORD:-}" ]; then
  STORE_PASSWORD="$(openssl rand -hex 24)"
fi
if [ -z "${KEY_PASSWORD:-}" ]; then
  KEY_PASSWORD="$(openssl rand -hex 24)"
fi

keytool -genkeypair \
  -v \
  -storetype JKS \
  -keystore "${KEYSTORE_FILE}" \
  -alias "${KEY_ALIAS}" \
  -keyalg RSA \
  -keysize 4096 \
  -sigalg SHA256withRSA \
  -validity 10000 \
  -storepass "${STORE_PASSWORD}" \
  -keypass "${KEY_PASSWORD}" \
  -dname "CN=MOK Platform, OU=Mobile Engineering, O=MOK, L=Kermanshah, S=Kermanshah, C=IR" >/dev/null 2>&1

chmod 600 "${KEYSTORE_FILE}"
cp -p "${KEYSTORE_FILE}" "${BACKUP_FILE}"
chmod 600 "${BACKUP_FILE}"

if [ ! -f "${ENV_FILE}" ]; then
  umask 077
  cat > "${ENV_FILE}" <<EOF
KEYSTORE_PATH=${KEYSTORE_FILE}
STORE_PASSWORD=${STORE_PASSWORD}
KEY_PASSWORD=${KEY_PASSWORD}
EOF
  chmod 600 "${ENV_FILE}"
fi

echo "Generated permanent release keystore at: ${KEYSTORE_FILE}"
echo "Backup copy created at: ${BACKUP_FILE}"
echo "Credential file stored at: ${ENV_FILE} (git-ignored, mode 600)"
