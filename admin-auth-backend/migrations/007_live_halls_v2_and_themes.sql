-- MOK Live Halls 2.0 Migration
-- Additive, non-destructive migration extending mok_music_halls with full lifecycle states,
-- ceremony/performer/location/link metadata, and administrator-controlled visual theme storage.

BEGIN;

-- 1. Extend hall metadata columns (all nullable/defaulted for full backward compatibility)
ALTER TABLE mok_music_halls
    ADD COLUMN IF NOT EXISTS event_type VARCHAR(160) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS location VARCHAR(240) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS latitude DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS event_date VARCHAR(40) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS start_time VARCHAR(20) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS end_time VARCHAR(20) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS performer_name VARCHAR(160) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS performer_image_url TEXT NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS external_links JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN IF NOT EXISTS scheduled_start_epoch_ms BIGINT,
    ADD COLUMN IF NOT EXISTS streaming_config JSONB NOT NULL DEFAULT '{}'::jsonb,
    ADD COLUMN IF NOT EXISTS last_error TEXT NOT NULL DEFAULT '';

-- 2. Extend lifecycle status constraint to include COUNTDOWN, FINISHED, CANCELLED
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'mok_music_halls_status_check'
          AND conrelid = 'mok_music_halls'::regclass
    ) THEN
        ALTER TABLE mok_music_halls DROP CONSTRAINT mok_music_halls_status_check;
    END IF;
END $$;

ALTER TABLE mok_music_halls
    ADD CONSTRAINT mok_music_halls_status_check
    CHECK (status IN ('OPEN', 'CLOSED', 'SCHEDULED', 'COUNTDOWN', 'LIVE', 'FINISHED', 'CANCELLED', 'ARCHIVED', 'INACTIVE'));

CREATE INDEX IF NOT EXISTS idx_mok_music_halls_scheduled_start
    ON mok_music_halls (scheduled_start_epoch_ms)
    WHERE deleted_at IS NULL AND scheduled_start_epoch_ms IS NOT NULL;

-- 3. Administrator-controlled Live Halls theme configuration (strictly scoped to Live Halls module)
CREATE TABLE IF NOT EXISTS mok_music_hall_theme_config (
    config_key VARCHAR(64) PRIMARY KEY,
    preset_key VARCHAR(64) NOT NULL DEFAULT 'MOK_BLACK_GOLD',
    custom_colors JSONB NOT NULL DEFAULT '{}'::jsonb,
    updated_by VARCHAR(120) NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT mok_music_hall_theme_preset_check
        CHECK (preset_key IN ('MOK_BLACK_GOLD', 'PURPLE_PINK', 'BLACK_NEON_GREEN', 'MIDNIGHT_PREMIUM', 'CUSTOM'))
);

INSERT INTO mok_music_hall_theme_config (config_key, preset_key, custom_colors, updated_by)
VALUES ('default', 'MOK_BLACK_GOLD', '{}'::jsonb, 'system-migration')
ON CONFLICT (config_key) DO NOTHING;

COMMIT;
