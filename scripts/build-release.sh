#!/usr/bin/env bash
set -euo pipefail

# MOK Android - Signed Release APK & AAB Builder
# Securely exports STORE_PASSWORD and KEY_PASSWORD from existing env vars,
# AI Studio's gitignored .env file, or .signing/release-signing.env to Gradle
# without printing or persisting secrets.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"

load_secret_from_file() {
  local file_path="$1"
  local var_name="$2"
  [ -f "${file_path}" ] || return 0
  if [ -n "${!var_name:-}" ] && [ "${!var_name}" != "NOT_CONFIGURED" ]; then
    return 0
  fi
  local line value
  line="$(grep -E "^${var_name}=" "${file_path}" | tail -n 1 || true)"
  if [ -n "${line}" ]; then
    value="${line#*=}"
    value="${value%$'\r'}"
    if [[ "${value}" == \"*\" && "${value}" == *\" ]]; then
      value="${value:1:${#value}-2}"
    elif [[ "${value}" == \'*\' && "${value}" == *\' ]]; then
      value="${value:1:${#value}-2}"
    fi
    if [ -n "${value}" ] && [ "${value}" != "NOT_CONFIGURED" ]; then
      export "${var_name}=${value}"
    fi
  fi
}

for env_file in "${PROJECT_ROOT}/.env" "${PROJECT_ROOT}/.signing/release-signing.env"; do
  load_secret_from_file "${env_file}" "KEYSTORE_PATH"
  load_secret_from_file "${env_file}" "STORE_PASSWORD"
  load_secret_from_file "${env_file}" "KEY_PASSWORD"
done

KEYSTORE_FILE="${KEYSTORE_PATH:-${PROJECT_ROOT}/my-upload-key.jks}"
if [ ! -f "${KEYSTORE_FILE}" ]; then
  echo "ERROR: Release keystore not found at ${KEYSTORE_FILE}" >&2
  exit 1
fi
if [ -z "${STORE_PASSWORD:-}" ] || [ "${STORE_PASSWORD}" = "NOT_CONFIGURED" ]; then
  echo "ERROR: STORE_PASSWORD is not configured in environment or .env" >&2
  exit 1
fi
if [ -z "${KEY_PASSWORD:-}" ] || [ "${KEY_PASSWORD}" = "NOT_CONFIGURED" ]; then
  echo "ERROR: KEY_PASSWORD is not configured in environment or .env" >&2
  exit 1
fi

export KEYSTORE_PATH="${KEYSTORE_FILE}"
export STORE_PASSWORD
export KEY_PASSWORD

keytool -list -v \
  -keystore "${KEYSTORE_FILE}" \
  -alias upload \
  -storepass:env STORE_PASSWORD \
  | grep -E 'Alias name|Entry type|Owner|Issuer|Valid from|SHA256:'

cd "${PROJECT_ROOT}"
./gradlew :app:assembleRelease :app:bundleRelease

APKSIGNER_BIN="$(find "${ANDROID_SDK_ROOT:-/opt/android/sdk}/build-tools" -maxdepth 2 -name apksigner 2>/dev/null | sort -V | tail -n 1 || true)"
if [ -n "${APKSIGNER_BIN}" ] && [ -f "${PROJECT_ROOT}/app/build/outputs/apk/release/app-release.apk" ]; then
  "${APKSIGNER_BIN}" verify --verbose --print-certs "${PROJECT_ROOT}/app/build/outputs/apk/release/app-release.apk"
fi
