-- MOK Halls Experience Upgrade Migration (Additive & Non-Destructive)
-- Adds 10+ distinct hall theme presets including MOK_SIGNATURE HTML theme,
-- per-hall custom theme & revert history, and follower live-start notification controls.

BEGIN;

-- 1. Extend global theme config table with MOK Signature enable flag & previous theme revert slot
ALTER TABLE mok_music_hall_theme_config
    ADD COLUMN IF NOT EXISTS mok_signature_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS previous_theme JSONB NULL;

-- Replace preset CHECK constraint with expanded preset catalog
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'mok_music_hall_theme_preset_check'
          AND conrelid = 'mok_music_hall_theme_config'::regclass
    ) THEN
        ALTER TABLE mok_music_hall_theme_config DROP CONSTRAINT mok_music_hall_theme_preset_check;
    END IF;
END $$;

ALTER TABLE mok_music_hall_theme_config
    ADD CONSTRAINT mok_music_hall_theme_preset_check
    CHECK (preset_key IN (
        'MOK_BLACK_GOLD',
        'GOLDEN_ROYAL',
        'ROSE_GARDEN',
        'MIDNIGHT_LUXURY',
        'PERSIAN_HERITAGE',
        'CRYSTAL_BLUE',
        'EMERALD_PALACE',
        'PURPLE_GALAXY',
        'ROMANTIC_NIGHT',
        'MINIMAL_GOLD',
        'FLORAL_FANTASY',
        'MOK_SIGNATURE',
        'PURPLE_PINK',
        'BLACK_NEON_GREEN',
        'MIDNIGHT_PREMIUM',
        'CUSTOM'
    ));

-- 2. Support optional per-hall custom theme override, previous theme revert, and MOK Signature toggle
ALTER TABLE mok_music_halls
    ADD COLUMN IF NOT EXISTS theme_config JSONB NULL,
    ADD COLUMN IF NOT EXISTS previous_theme JSONB NULL,
    ADD COLUMN IF NOT EXISTS mok_signature_enabled BOOLEAN NOT NULL DEFAULT TRUE;

-- 3. Follower live-start notification preference (default enabled for followers)
ALTER TABLE mok_music_hall_followers
    ADD COLUMN IF NOT EXISTS notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE;

-- 4. Deduplication marker for live-start push notifications per livestream
ALTER TABLE mok_music_hall_livestreams
    ADD COLUMN IF NOT EXISTS live_start_notified_at TIMESTAMPTZ NULL;

CREATE INDEX IF NOT EXISTS idx_mok_hall_followers_notify
    ON mok_music_hall_followers (hall_id)
    WHERE notifications_enabled = TRUE;

COMMIT;
