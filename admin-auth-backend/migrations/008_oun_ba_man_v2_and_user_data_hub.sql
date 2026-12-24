-- MOK Migration 008: Oun Ba Man V2 & Unified User Data at a Glance Hub Audit Log
-- Purely additive, non-destructive, reversible migration. Zero financial columns.

BEGIN;

-- 1. Oun Ba Man V2 listings table (4 explicit content types: IMAGE, VIDEO, TEXT, GALLERY)
CREATE TABLE IF NOT EXISTS mok_oun_ba_man_needs (
    id VARCHAR(120) PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    short_description VARCHAR(300) NOT NULL DEFAULT '',
    description TEXT NOT NULL DEFAULT '',
    category VARCHAR(120) NOT NULL DEFAULT '',
    city VARCHAR(120) NOT NULL DEFAULT 'کرمانشاه',
    content_type VARCHAR(16) NOT NULL DEFAULT 'TEXT'
        CHECK (content_type IN ('IMAGE', 'VIDEO', 'TEXT', 'GALLERY')),
    urgency_level VARCHAR(16) NOT NULL DEFAULT 'NORMAL'
        CHECK (urgency_level IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    publication_status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED'
        CHECK (publication_status IN ('DRAFT', 'PUBLISHED', 'PAUSED', 'COMPLETED')),
    status_key VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status_key IN ('ACTIVE', 'FULL', 'PAUSED', 'HIDDEN', 'CLOSED')),
    cover_image_url TEXT NOT NULL DEFAULT '',
    video_url TEXT NOT NULL DEFAULT '',
    media_items JSONB NOT NULL DEFAULT '[]'::jsonb,
    total_capacity INTEGER NOT NULL DEFAULT 0 CHECK (total_capacity >= 0),
    registered_count INTEGER NOT NULL DEFAULT 0 CHECK (registered_count >= 0),
    view_count BIGINT NOT NULL DEFAULT 0 CHECK (view_count >= 0),
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    archived_at TIMESTAMPTZ,
    created_by_admin_id VARCHAR(120) NOT NULL DEFAULT '',
    updated_by_admin_id VARCHAR(120) NOT NULL DEFAULT '',
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_mok_obm_needs_filter
    ON mok_oun_ba_man_needs (publication_status, content_type, urgency_level, is_archived, created_at DESC);

-- 2. Oun Ba Man V2 participation requests (7 specialist statuses, NO OTP required, internal notes isolated)
CREATE TABLE IF NOT EXISTS mok_oun_ba_man_participations (
    id VARCHAR(120) PRIMARY KEY,
    need_id VARCHAR(120) REFERENCES mok_oun_ba_man_needs(id) ON DELETE SET NULL,
    video_id VARCHAR(120) NOT NULL DEFAULT '',
    applicant_user_id VARCHAR(120) NOT NULL DEFAULT '',
    is_guest BOOLEAN NOT NULL DEFAULT FALSE,
    linking_status VARCHAR(48) NOT NULL DEFAULT 'GUEST_NO_ACCOUNT',
    first_name VARCHAR(80) NOT NULL DEFAULT '',
    last_name VARCHAR(80) NOT NULL DEFAULT '',
    applicant_name VARCHAR(160) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    city VARCHAR(120) NOT NULL DEFAULT 'کرمانشاه',
    skill_or_plan TEXT NOT NULL DEFAULT '',
    message TEXT NOT NULL DEFAULT '',
    status_key VARCHAR(24) NOT NULL DEFAULT 'NEW'
        CHECK (status_key IN ('NEW', 'PENDING', 'PENDING_REVIEW', 'CONTACTED', 'APPROVED', 'IN_PROGRESS', 'COMPLETED', 'REJECTED', 'CANCELLED')),
    assigned_specialist_id VARCHAR(120) NOT NULL DEFAULT '',
    assigned_specialist_name VARCHAR(160) NOT NULL DEFAULT '',
    internal_notes TEXT NOT NULL DEFAULT '',
    public_response TEXT NOT NULL DEFAULT '',
    call_outcomes JSONB NOT NULL DEFAULT '[]'::jsonb,
    follow_up_history JSONB NOT NULL DEFAULT '[]'::jsonb,
    status_history JSONB NOT NULL DEFAULT '[]'::jsonb,
    idempotency_key VARCHAR(120) NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_mok_obm_part_status_created
    ON mok_oun_ba_man_participations (status_key, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_mok_obm_part_user
    ON mok_oun_ba_man_participations (applicant_user_id) WHERE applicant_user_id <> '';
CREATE UNIQUE INDEX IF NOT EXISTS idx_mok_obm_part_idempotency
    ON mok_oun_ba_man_participations (idempotency_key) WHERE idempotency_key <> '';

-- 3. Audit trail for sensitive actions inside User Data at a Glance Hub & On Ba Man
CREATE TABLE IF NOT EXISTS mok_user_data_hub_audit_logs (
    id VARCHAR(120) PRIMARY KEY,
    actor_username VARCHAR(120) NOT NULL,
    actor_role VARCHAR(60) NOT NULL,
    action VARCHAR(100) NOT NULL,
    section_key VARCHAR(60) NOT NULL DEFAULT 'HUB',
    record_id VARCHAR(160) NOT NULL DEFAULT '',
    summary VARCHAR(500) NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_mok_hub_audit_created
    ON mok_user_data_hub_audit_logs (created_at DESC);

COMMIT;
