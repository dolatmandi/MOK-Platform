# BTMO / MOK Auth & Portal Backend

Server-side authentication, RBAC, media storage, live audio room SFU signaling, and portal sync gateway for **MOK | تشکل‌های جامعه موسیقی کرمانشاه** (without Google Sign-In / Gmail or SMS OTP).

## Security Boundary (CRITICAL)
- `ADMIN_TOKEN_SECRET`, `MEDIA_SIGNING_SECRET`, `BOOTSTRAP_ADMIN_USERNAME`, and `BOOTSTRAP_ADMIN_INITIAL_PASSWORD` **must ONLY exist in this server environment** — never place them inside the Android APK or client `BuildConfig`.

## Setup
1. Configure server environment variables:
   - `PORT=8080`
   - `ADMIN_STORE_PATH=./data/admin-auth-store.json`
   - `PORTAL_MEDIA_DIR=./data/media`
   - `ADMIN_TOKEN_SECRET=<min-32-char-random-secret>`
   - `BOOTSTRAP_ADMIN_USERNAME=admin`
   - `BOOTSTRAP_ADMIN_INITIAL_PASSWORD=admin`
2. Run tests and start the backend:
   ```bash
   cd admin-auth-backend
   npm test
   npm start
   ```
3. Check `GET /health` -> `storageMode: "local-json"`.
4. After deploying this backend to a secure HTTPS URL, set `ADMIN_AUTH_URL=https://...` in AI Studio Secrets for the Android app.
