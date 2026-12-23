-- ============================================================================
-- Migration 005: Unified Social Interactions & Multi-Image Albums (NON-DESTRUCTIVE)
-- Database: PostgreSQL 16 (mokdb)
--
-- IMPORTANT — BACKUP FIRST:
--   pg_dump "$DATABASE_URL" -Fc -f "/opt/mok/backups/mokdb_pre_005_$(date +%Y%m%d_%H%M%S).dump"
--
-- Backward Compatibility:
--   - Existing single-image posts and music hall records remain intact and valid.
--   - Adds additive tables only; no existing tables or rows are dropped or reset.
--
-- ROLLBACK (only drops additive 005 tables):
--   DROP TABLE IF EXISTS mok_media_albums, mok_content_reactions,
--     mok_content_likes, mok_content_comments;
-- ============================================================================

CREATE TABLE IF NOT EXISTS mok_content_comments (
  comment_id          text PRIMARY KEY,
  content_type        text NOT NULL,
  content_id          text NOT NULL,
  parent_comment_id   text NULL,
  reply_to_user_id    text NULL,
  reply_to_name       text NOT NULL DEFAULT '',
  actor_key           text NOT NULL,
  user_id             text NULL,
  author_name         text NOT NULL,
  author_avatar_url   text NOT NULL DEFAULT '',
  is_registered_user  boolean NOT NULL DEFAULT false,
  is_verified         boolean NOT NULL DEFAULT false,
  is_admin_reply      boolean NOT NULL DEFAULT false,
  body                text NOT NULL,
  likes_count         integer NOT NULL DEFAULT 0,
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now(),
  deleted_at          timestamptz NULL,
  deleted_by          text NULL
);

CREATE INDEX IF NOT EXISTS idx_mok_content_comments_target
  ON mok_content_comments (content_type, content_id, created_at DESC)
  WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_mok_content_comments_parent
  ON mok_content_comments (parent_comment_id, created_at ASC)
  WHERE deleted_at IS NULL AND parent_comment_id IS NOT NULL;

CREATE TABLE IF NOT EXISTS mok_content_likes (
  id                  text PRIMARY KEY,
  content_type        text NOT NULL,
  content_id          text NOT NULL,
  actor_key           text NOT NULL,
  created_at          timestamptz NOT NULL DEFAULT now(),
  UNIQUE (content_type, content_id, actor_key)
);

CREATE INDEX IF NOT EXISTS idx_mok_content_likes_target
  ON mok_content_likes (content_type, content_id);

CREATE TABLE IF NOT EXISTS mok_content_reactions (
  id                  text PRIMARY KEY,
  content_type        text NOT NULL,
  content_id          text NOT NULL,
  actor_key           text NOT NULL,
  emoji               text NOT NULL,
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now(),
  UNIQUE (content_type, content_id, actor_key)
);

CREATE INDEX IF NOT EXISTS idx_mok_content_reactions_target
  ON mok_content_reactions (content_type, content_id, emoji);

CREATE TABLE IF NOT EXISTS mok_media_albums (
  media_id            text PRIMARY KEY,
  owner_id            text NOT NULL,
  content_type        text NOT NULL,
  content_id          text NOT NULL,
  media_url           text NOT NULL,
  sort_order          integer NOT NULL DEFAULT 0,
  is_cover            boolean NOT NULL DEFAULT false,
  media_type          text NOT NULL DEFAULT 'IMAGE',
  mime_type           text NOT NULL DEFAULT 'image/jpeg',
  size_bytes          bigint NOT NULL DEFAULT 0,
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now(),
  deleted_at          timestamptz NULL
);

CREATE INDEX IF NOT EXISTS idx_mok_media_albums_content
  ON mok_media_albums (content_type, content_id, sort_order ASC)
  WHERE deleted_at IS NULL;

-- Additive columns on existing Music Hall comments table for reply metadata.
ALTER TABLE mok_music_hall_comments
  ADD COLUMN IF NOT EXISTS reply_to_user_id text NULL;

ALTER TABLE mok_music_hall_comments
  ADD COLUMN IF NOT EXISTS reply_to_name text NOT NULL DEFAULT '';
