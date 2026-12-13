# MOK Android Permanent Release Signing & Backup Guide

## 1. Permanent Signing Identity
- **Application ID:** `com.aistudio.betmo.mqrxpk`
- **Primary Keystore Path:** `my-upload-key.jks` (project root; overrideable via `KEYSTORE_PATH`)
- **Backup Keystore Copy:** `.signing/backup/my-upload-key.jks` (local git-ignored directory, `chmod 600`)
- **Keystore Type:** `JKS`
- **Key Alias:** `upload`
- **Key Algorithm / Size:** `RSA` 4096-bit (`SHA256withRSA`)
- **Validity:** 10,000 days (`2026-12-13` to `2054-04-30`)
- **Certificate SHA-256 Fingerprint:**
  `2B:50:D4:CC:23:F6:61:97:DB:F5:61:8B:AF:5C:6A:32:52:29:E4:AA:31:DD:D6:0A:1B:01:F7:7D:F1:F6:7B:3B`

> **Critical Rule:** Never regenerate, overwrite, or replace `my-upload-key.jks`. Future APK/AAB updates will fail to install over existing user devices if the signing certificate changes.

## 2. Environment Variables & Local Credential Storage
Release builds read signing credentials from environment variables in `app/build.gradle`:
- `KEYSTORE_PATH` — path to `my-upload-key.jks` (defaults to `${rootDir}/my-upload-key.jks`)
- `STORE_PASSWORD` — keystore password
- `KEY_PASSWORD` — `upload` key password

For local automated release builds on this machine, those variables are stored outside tracked Git sources in `.signing/release-signing.env` (`chmod 600`, ignored via `.gitignore`). Do not store keystore passwords in `.env`, `.env.example`, `local.properties`, or source files.

For CI/CD pipelines (GitHub Actions, GitLab CI, etc.):
1. Base64-encode `my-upload-key.jks` and store it in your CI secret manager alongside `STORE_PASSWORD` and `KEY_PASSWORD`.
2. Restore the keystore in a temporary runner path, export `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD`, and verify the SHA-256 fingerprint before publishing.

## 3. Building & Verifying Releases
### Debug Builds (No release secrets required)
```bash
./gradlew :app:assembleDebug :app:bundleDebug
```

### Signed Production Release APK & AAB
```bash
set -a && . ./.signing/release-signing.env && set +a
./gradlew :app:assembleRelease :app:bundleRelease
```
If `my-upload-key.jks`, `STORE_PASSWORD`, or `KEY_PASSWORD` is missing, `:app:verifyReleaseSigningCredentials` immediately aborts the release build before producing any unsigned or mis-signed artifact.

### Signature Verification Commands
```bash
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
jarsigner -verify app/build/outputs/bundle/release/app-release.aab
keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab
```

## 4. Versioning Rules
- Keep `applicationId = "com.aistudio.betmo.mqrxpk"` unchanged.
- Increment `versionCode` monotonically by `+1` for every new published release (`2` -> `3` -> `4`, ...).
- Update `versionName` semantically (e.g., `"1.1"` -> `"1.2"`).

## 5. Offline Backup Procedure
1. Copy `my-upload-key.jks` and the credentials in `.signing/release-signing.env` to at least **two** encrypted offline locations (e.g., an encrypted password manager attachment and an offline encrypted USB/cloud vault outside the repository).
2. Store the recorded SHA-256 fingerprint alongside the backup so future restores can be verified with `keytool -list -v`.
