# BTMO Auth & Supabase Server Backend

Server-side authentication, RBAC, and Supabase PostgreSQL gateway for **BTMO | تشکل‌های جامعه موسیقی کرمانشاه** (without Google Sign-In / Gmail or SMS OTP).

## Security Boundary (CRITICAL)
- `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` are client-safe public identifiers (with RLS enabled).
- `SUPABASE_SECRET_KEY` (and `SUPABASE_JWT_SECRET` / `ADMIN_TOKEN_SECRET` / `BOOTSTRAP_ADMIN_INITIAL_PASSWORD`) **must ONLY exist in this server environment** — never place them inside the Android APK or root `.env` used by `BuildConfig`.

## Setup with Supabase
1. Run `supabase/schema.sql` and `supabase/seed.sql` in your Supabase SQL Editor.
2. Verify RLS policies using `supabase/rls_verification.sql` (executes inside a `ROLLBACK` transaction).
3. Configure server environment variables (see `admin-auth-backend/.env.example`):
   - `SUPABASE_URL=https://<project-ref>.supabase.co`
   - `SUPABASE_SECRET_KEY=<your-server-only-secret-key>`
   - `ADMIN_TOKEN_SECRET=<min-32-char-random-secret>`
   - `SUPABASE_JWT_SECRET=<optional-supabase-jwt-secret-for-client-rls>`
   - `BOOTSTRAP_ADMIN_USERNAME=admin`
   - `BOOTSTRAP_ADMIN_INITIAL_PASSWORD=admin`
4. Start the backend (`npm start` in `admin-auth-backend/`). Check `GET /health` -> `storageMode: "supabase"`.
5. Only **after** deploying this backend to a secure HTTPS URL, set `ADMIN_AUTH_URL=https://...` in AI Studio Secrets for the Android app.
