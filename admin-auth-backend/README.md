# MOK Auth & Portal Backend

Server-side authentication, RBAC, audio SFU signaling, media storage, and portal API for **MOK | تشکل‌های جامعه موسیقی کرمانشاه**.

## Security Boundary (CRITICAL)
- `ADMIN_TOKEN_SECRET`, `BOOTSTRAP_ADMIN_INITIAL_PASSWORD`, and `MEDIA_SIGNING_SECRET` **must ONLY exist in this server environment** — never place them inside the Android APK or root `.env` used by client `BuildConfig`.

## Setup
1. Configure server environment variables:
   - `PORT=8787`
   - `ADMIN_STORE_PATH=./data/admin-auth-store.json`
   - `PORTAL_MEDIA_DIR=./data/media`
   - `ADMIN_TOKEN_SECRET=<min-32-char-random-secret>`
   - `BOOTSTRAP_ADMIN_USERNAME=admin`
   - `BOOTSTRAP_ADMIN_INITIAL_PASSWORD=admin`
2. Run tests and start the backend (`npm test` and `npm start` in `admin-auth-backend/`). Check `GET /health` -> `storageMode: "local-json"`.
3. Only **after** deploying this backend to a secure HTTPS URL, set `ADMIN_AUTH_URL=https://...` in AI Studio Secrets for the Android app.
