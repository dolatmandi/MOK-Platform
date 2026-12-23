-- Migration 002: Non-destructive centralized Media Management & Unified Membership tables
-- Target: PostgreSQL 16 (mokdb)
-- Safety: Strictly idempotent (CREATE TABLE IF NOT EXISTS / CREATE INDEX IF NOT EXISTS).
-- Preserves all 5 existing core tables:
--   mok_store_snapshots, mok_users, mok_admins, mok_requests, mok_audit_logs.
--
-- BEFORE RUNNING ON PRODUCTION:
--   pg_dump -U "$PGUSER" -d mokdb -Fc -f "/opt/mok/backups/mokdb_pre_002_$(date +%Y%m%d_%H%M%S).dump"

BEGIN;

-- 1. Centralized isolated media catalog (module/section/subsection isolation)
CREATE TABLE IF NOT EXISTS mok_media_items (
    media_id         TEXT PRIMARY KEY,
    module_id        TEXT NOT NULL DEFAULT 'mok',
    section_id       TEXT NOT NULL,
    subsection_id    TEXT NOT NULL DEFAULT 'general',
    uploader_id      TEXT NOT NULL,
    uploader_name    TEXT NOT NULL DEFAULT '',
    title            TEXT NOT NULL,
    description      TEXT NOT NULL DEFAULT '',
    tags             JSONB NOT NULL DEFAULT '[]'::jsonb,
    file_path        TEXT NOT NULL,
    thumbnail_path   TEXT NOT NULL DEFAULT '',
    media_type       TEXT NOT NULL DEFAULT 'VIDEO',
    mime_type        TEXT NOT NULL DEFAULT 'video/mp4',
    file_size        BIGINT NOT NULL DEFAULT 0,
    status           TEXT NOT NULL DEFAULT 'pending'
                     CHECK (status IN ('pending', 'approved', 'published', 'rejected', 'archived')),
    rejection_reason TEXT NOT NULL DEFAULT '',
    reviewed_by      TEXT NOT NULL DEFAULT '',
    legacy_source    TEXT NOT NULL DEFAULT '',
    legacy_ref_id    TEXT NOT NULL DEFAULT '',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    published_at     TIMESTAMPTZ NULL
);

CREATE INDEX IF NOT EXISTS idx_mok_media_scope_status
    ON mok_media_items (module_id, section_id, subsection_id, status, published_at DESC NULLS LAST, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_mok_media_uploader
    ON mok_media_items (uploader_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_mok_media_tags_gin
    ON mok_media_items USING GIN (tags);

-- 2. Media moderation & change audit trail
CREATE TABLE IF NOT EXISTS mok_media_audit_logs (
    id              TEXT PRIMARY KEY,
    media_id        TEXT NOT NULL REFERENCES mok_media_items(media_id) ON DELETE CASCADE,
    module_id       TEXT NOT NULL,
    section_id      TEXT NOT NULL,
    subsection_id   TEXT NOT NULL DEFAULT 'general',
    actor_username  TEXT NOT NULL,
    actor_role      TEXT NOT NULL DEFAULT '',
    action          TEXT NOT NULL,
    previous_status TEXT NOT NULL DEFAULT '',
    new_status      TEXT NOT NULL DEFAULT '',
    note            TEXT NOT NULL DEFAULT '',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_mok_media_audit_media
    ON mok_media_audit_logs (media_id, created_at DESC);

-- 3. Unified membership requests & 30-day server-enforced validity ledger
CREATE TABLE IF NOT EXISTS mok_membership_records (
    request_id        TEXT PRIMARY KEY,
    user_id           TEXT NOT NULL,
    module_id         TEXT NOT NULL DEFAULT 'mok',
    section_id        TEXT NOT NULL,
    membership_type   TEXT NOT NULL,
    request_status    TEXT NOT NULL DEFAULT 'PENDING'
                      CHECK (request_status IN ('PENDING', 'UNDER_REVIEW', 'APPROVED', 'ACTIVE', 'REJECTED', 'EXPIRED', 'SUSPENDED', 'REVOKED')),
    requested_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_at       TIMESTAMPTZ NULL,
    reviewed_by       TEXT NOT NULL DEFAULT '',
    rejection_reason  TEXT NOT NULL DEFAULT '',
    approved_at       TIMESTAMPTZ NULL,
    access_started_at TIMESTAMPTZ NULL,
    access_expires_at TIMESTAMPTZ NULL,
    renewal_status    TEXT NOT NULL DEFAULT 'NONE',
    source_system     TEXT NOT NULL DEFAULT 'SECTION',
    payload           JSONB NOT NULL DEFAULT '{}'::jsonb,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_mok_membership_user_scope
    ON mok_membership_records (user_id, module_id, section_id, request_status);

CREATE INDEX IF NOT EXISTS idx_mok_membership_expiry
    ON mok_membership_records (request_status, access_expires_at)
    WHERE access_expires_at IS NOT NULL;

-- 4. Membership audit & renewal history
CREATE TABLE IF NOT EXISTS mok_membership_audit_logs (
    id              TEXT PRIMARY KEY,
    request_id      TEXT NOT NULL REFERENCES mok_membership_records(request_id) ON DELETE CASCADE,
    user_id         TEXT NOT NULL,
    module_id       TEXT NOT NULL DEFAULT 'mok',
    section_id      TEXT NOT NULL,
    actor_username  TEXT NOT NULL,
    actor_role      TEXT NOT NULL DEFAULT '',
    action          TEXT NOT NULL,
    previous_status TEXT NOT NULL DEFAULT '',
    new_status      TEXT NOT NULL DEFAULT '',
    note            TEXT NOT NULL DEFAULT '',
    metadata        JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_mok_membership_audit_req
    ON mok_membership_audit_logs (request_id, created_at DESC);

COMMIT;
