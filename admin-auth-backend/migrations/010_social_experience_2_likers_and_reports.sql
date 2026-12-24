-- ============================================================================
-- Migration 010: MOK Social Experience 2.0 — Likers Metadata & Comment Reports
-- Database: PostgreSQL 16 (mokdb)
--
-- IMPORTANT — BACKUP FIRST:
--   pg_dump "$DATABASE_URL" -Fc -f "/opt/mok/backups/mokdb_pre_010_$(date +%Y%m%d_%H%M%S).dump"
--
-- Backward Compatibility:
--   - Strictly additive. Existing likes, comments, reactions, and albums are preserved.
--   - Legacy rows in mok_content_likes without metadata gracefully fall back to users/admins lookup.
--
-- ROLLBACK:
--   DROP TABLE IF EXISTS mok_content_comment_reports;
--   ALTER TABLE mok_content_likes
--     DROP COLUMN IF EXISTS user_id,
--     DROP COLUMN IF EXISTS display_name,
--     DROP COLUMN IF EXISTS avatar_url,
--     DROP COLUMN IF EXISTS is_verified;
-- ============================================================================

ALTER TABLE mok_content_likes
  ADD COLUMN IF NOT EXISTS user_id text NULL;

ALTER TABLE mok_content_likes
  ADD COLUMN IF NOT EXISTS display_name text NOT NULL DEFAULT '';

ALTER TABLE mok_content_likes
  ADD COLUMN IF NOT EXISTS avatar_url text NOT NULL DEFAULT '';

ALTER TABLE mok_content_likes
  ADD COLUMN IF NOT EXISTS is_verified boolean NOT NULL DEFAULT false;

CREATE INDEX IF NOT EXISTS idx_mok_content_likes_target_created
  ON mok_content_likes (content_type, content_id, created_at DESC);

CREATE TABLE IF NOT EXISTS mok_content_comment_reports (
  report_id           text PRIMARY KEY,
  content_type        text NOT NULL,
  content_id          text NOT NULL,
  comment_id          text NOT NULL,
  reporter_actor_key  text NOT NULL,
  reporter_user_id    text NULL,
  reporter_name       text NOT NULL DEFAULT '',
  reason              text NOT NULL DEFAULT 'INAPPROPRIATE',
  status              text NOT NULL DEFAULT 'OPEN',
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now(),
  UNIQUE (comment_id, reporter_actor_key)
);

CREATE INDEX IF NOT EXISTS idx_mok_content_comment_reports_status
  ON mok_content_comment_reports (status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_mok_content_comment_reports_target
  ON mok_content_comment_reports (content_type, content_id, created_at DESC);
