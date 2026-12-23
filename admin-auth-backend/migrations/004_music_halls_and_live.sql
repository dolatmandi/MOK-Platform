-- ============================================================================
-- Migration 004: Music Halls & Live Experience Subsystem (NON-DESTRUCTIVE)
-- Database: PostgreSQL 16 (mokdb)
--
-- IMPORTANT — BACKUP FIRST:
--   pg_dump "$DATABASE_URL" -Fc -f "/opt/mok/backups/mokdb_pre_004_$(date +%Y%m%d_%H%M%S).dump"
--
-- ROLLBACK (only drops additive Music Hall tables; core 5 tables untouched):
--   DROP TABLE IF EXISTS mok_music_hall_audit_logs, mok_music_hall_blocks,
--     mok_music_hall_reports, mok_music_hall_followers, mok_music_hall_guests,
--     mok_music_hall_schedules, mok_music_hall_viewers, mok_music_hall_likes,
--     mok_music_hall_comments, mok_music_hall_livestreams,
--     mok_music_hall_media, mok_music_hall_events, mok_music_halls;
-- ============================================================================

CREATE TABLE IF NOT EXISTS mok_music_halls (
  hall_id             text PRIMARY KEY,
  module_id           text NOT NULL DEFAULT 'mok',
  section_id          text NOT NULL DEFAULT 'halls',
  organization_id     text NULL,
  name                text NOT NULL,
  intro_title         text NOT NULL DEFAULT '',
  history             text NOT NULL DEFAULT '',
  activity_type       text NOT NULL DEFAULT 'اجرای زنده موسیقی',
  address             text NOT NULL DEFAULT '',
  phone               text NOT NULL DEFAULT '',
  capacity            integer NOT NULL DEFAULT 0,
  music_genres        jsonb NOT NULL DEFAULT '[]'::jsonb,
  full_description    text NOT NULL DEFAULT '',
  cover_image_url     text NOT NULL DEFAULT '',
  gallery_urls        jsonb NOT NULL DEFAULT '[]'::jsonb,
  status              text NOT NULL DEFAULT 'OPEN'
    CHECK (status IN ('OPEN', 'CLOSED', 'SCHEDULED', 'LIVE', 'ARCHIVED', 'INACTIVE')),
  closed_message      text NOT NULL DEFAULT '',
  manager_name        text NOT NULL DEFAULT '',
  manager_phone       text NOT NULL DEFAULT '',
  manager_user_id     text NOT NULL DEFAULT '',
  views_count         bigint NOT NULL DEFAULT 0,
  created_by          text NOT NULL DEFAULT '',
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now(),
  deleted_at          timestamptz NULL
);
CREATE INDEX IF NOT EXISTS idx_mok_music_halls_status ON mok_music_halls (status) WHERE deleted_at IS NULL;

CREATE TABLE IF NOT EXISTS mok_music_hall_events (
  event_id            text PRIMARY KEY,
  hall_id             text NOT NULL REFERENCES mok_music_halls(hall_id),
  title               text NOT NULL,
  description         text NOT NULL DEFAULT '',
  event_date          text NOT NULL DEFAULT '',
  start_time          text NOT NULL DEFAULT '',
  end_time            text NOT NULL DEFAULT '',
  promo_image_url     text NOT NULL DEFAULT '',
  event_type          text NOT NULL DEFAULT 'اجرای زنده',
  status              text NOT NULL DEFAULT 'UPCOMING'
    CHECK (status IN ('UPCOMING', 'OPEN', 'LIVE', 'ENDED', 'DISABLED', 'ARCHIVED')),
  timezone            text NOT NULL DEFAULT 'Asia/Tehran',
  opens_at_iso        timestamptz NULL,
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now(),
  deleted_at          timestamptz NULL
);
CREATE INDEX IF NOT EXISTS idx_mok_hall_events_hall ON mok_music_hall_events (hall_id, opens_at_iso) WHERE deleted_at IS NULL;

CREATE TABLE IF NOT EXISTS mok_music_hall_media (
  media_id            text PRIMARY KEY,
  catalog_media_id    text NULL,
  module_id           text NOT NULL DEFAULT 'mok',
  section_id          text NOT NULL DEFAULT 'halls',
  subsection_id       text NOT NULL,
  hall_id             text NOT NULL REFERENCES mok_music_halls(hall_id),
  title               text NOT NULL,
  description         text NOT NULL DEFAULT '',
  video_url           text NOT NULL,
  cover_url           text NOT NULL DEFAULT '',
  tags                jsonb NOT NULL DEFAULT '[]'::jsonb,
  status              text NOT NULL DEFAULT 'PUBLISHED'
    CHECK (status IN ('DRAFT', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
  views_count         bigint NOT NULL DEFAULT 0,
  shares_count        bigint NOT NULL DEFAULT 0,
  publish_at          timestamptz NULL,
  published_at        timestamptz NULL,
  created_by          text NOT NULL DEFAULT '',
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now(),
  deleted_at          timestamptz NULL
);
CREATE INDEX IF NOT EXISTS idx_mok_hall_media_scope ON mok_music_hall_media (module_id, section_id, subsection_id, status) WHERE deleted_at IS NULL;

CREATE TABLE IF NOT EXISTS mok_music_hall_livestreams (
  live_id             text PRIMARY KEY,
  hall_id             text NOT NULL REFERENCES mok_music_halls(hall_id),
  sfu_room_name       text NOT NULL,
  title               text NOT NULL,
  status              text NOT NULL DEFAULT 'LIVE'
    CHECK (status IN ('SCHEDULED', 'LIVE', 'PAUSED', 'ENDED', 'ARCHIVED')),
  host_username       text NOT NULL DEFAULT '',
  host_display_name   text NOT NULL DEFAULT '',
  comments_enabled    boolean NOT NULL DEFAULT true,
  quality_profile     text NOT NULL DEFAULT 'AUTO_720P',
  viewer_count        integer NOT NULL DEFAULT 0,
  peak_viewer_count   integer NOT NULL DEFAULT 0,
  likes_count         integer NOT NULL DEFAULT 0,
  archived_media_id   text NULL,
  started_at          timestamptz NOT NULL DEFAULT now(),
  ended_at            timestamptz NULL,
  created_at          timestamptz NOT NULL DEFAULT now(),
  deleted_at          timestamptz NULL
);
CREATE INDEX IF NOT EXISTS idx_mok_hall_live_hall_status ON mok_music_hall_livestreams (hall_id, status) WHERE deleted_at IS NULL;

CREATE TABLE IF NOT EXISTS mok_music_hall_guests (
  guest_id            text PRIMARY KEY,
  first_name          text NOT NULL,
  last_name           text NOT NULL,
  phone_hash          text NOT NULL UNIQUE,
  phone_masked        text NOT NULL,
  phone_private       text NOT NULL,
  consent_accepted_at timestamptz NOT NULL DEFAULT now(),
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mok_music_hall_comments (
  comment_id          text PRIMARY KEY,
  hall_id             text NOT NULL REFERENCES mok_music_halls(hall_id),
  target_type         text NOT NULL CHECK (target_type IN ('VIDEO', 'LIVE')),
  target_id           text NOT NULL,
  parent_comment_id   text NULL,
  actor_key           text NOT NULL,
  user_id             text NULL,
  guest_id            text NULL REFERENCES mok_music_hall_guests(guest_id),
  author_name         text NOT NULL,
  author_avatar_url   text NOT NULL DEFAULT '',
  is_registered_user  boolean NOT NULL DEFAULT false,
  is_verified         boolean NOT NULL DEFAULT false,
  is_admin_reply      boolean NOT NULL DEFAULT false,
  body                text NOT NULL,
  likes_count         integer NOT NULL DEFAULT 0,
  created_at          timestamptz NOT NULL DEFAULT now(),
  deleted_at          timestamptz NULL,
  deleted_by          text NULL
);
CREATE INDEX IF NOT EXISTS idx_mok_hall_comments_target ON mok_music_hall_comments (target_type, target_id, created_at) WHERE deleted_at IS NULL;

CREATE TABLE IF NOT EXISTS mok_music_hall_likes (
  id                  text PRIMARY KEY,
  hall_id             text NOT NULL REFERENCES mok_music_halls(hall_id),
  target_type         text NOT NULL CHECK (target_type IN ('VIDEO', 'LIVE', 'COMMENT')),
  target_id           text NOT NULL,
  actor_key           text NOT NULL,
  is_guest            boolean NOT NULL DEFAULT false,
  created_at          timestamptz NOT NULL DEFAULT now(),
  UNIQUE (target_type, target_id, actor_key)
);

CREATE TABLE IF NOT EXISTS mok_music_hall_followers (
  id                  text PRIMARY KEY,
  hall_id             text NOT NULL REFERENCES mok_music_halls(hall_id),
  actor_key           text NOT NULL,
  created_at          timestamptz NOT NULL DEFAULT now(),
  UNIQUE (hall_id, actor_key)
);

CREATE TABLE IF NOT EXISTS mok_music_hall_viewers (
  id                  text PRIMARY KEY,
  live_id             text NOT NULL REFERENCES mok_music_hall_livestreams(live_id),
  hall_id             text NOT NULL REFERENCES mok_music_halls(hall_id),
  actor_key           text NOT NULL,
  joined_at           timestamptz NOT NULL DEFAULT now(),
  left_at             timestamptz NULL
);

CREATE TABLE IF NOT EXISTS mok_music_hall_schedules (
  schedule_id         text PRIMARY KEY,
  hall_id             text NOT NULL REFERENCES mok_music_halls(hall_id),
  event_id            text NULL,
  open_date           text NOT NULL DEFAULT '',
  open_time           text NOT NULL DEFAULT '',
  timezone            text NOT NULL DEFAULT 'Asia/Tehran',
  opens_at_iso        timestamptz NOT NULL,
  pre_open_message    text NOT NULL DEFAULT '',
  destination_type    text NOT NULL DEFAULT 'MUSIC_PAGE'
    CHECK (destination_type IN ('LIVE', 'VIDEO', 'MUSIC_PAGE', 'EVENT_PAGE')),
  destination_id      text NOT NULL DEFAULT '',
  status              text NOT NULL DEFAULT 'SCHEDULED'
    CHECK (status IN ('SCHEDULED', 'OPEN', 'CANCELLED', 'ENDED')),
  is_active           boolean NOT NULL DEFAULT true,
  auto_opened_at      timestamptz NULL,
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now(),
  deleted_at          timestamptz NULL
);
CREATE INDEX IF NOT EXISTS idx_mok_hall_schedules_due ON mok_music_hall_schedules (status, opens_at_iso) WHERE deleted_at IS NULL AND is_active = true;

CREATE TABLE IF NOT EXISTS mok_music_hall_reports (
  id                  text PRIMARY KEY,
  hall_id             text NOT NULL REFERENCES mok_music_halls(hall_id),
  comment_id          text NOT NULL,
  comment_excerpt     text NOT NULL DEFAULT '',
  author_name         text NOT NULL DEFAULT '',
  reason              text NOT NULL,
  reporter_key        text NOT NULL,
  status              text NOT NULL DEFAULT 'OPEN',
  created_at          timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mok_music_hall_blocks (
  id                  text PRIMARY KEY,
  hall_id             text NOT NULL REFERENCES mok_music_halls(hall_id),
  actor_key           text NOT NULL,
  display_name        text NOT NULL DEFAULT '',
  reason              text NOT NULL DEFAULT '',
  active              boolean NOT NULL DEFAULT true,
  blocked_by          text NOT NULL DEFAULT '',
  created_at          timestamptz NOT NULL DEFAULT now(),
  updated_at          timestamptz NOT NULL DEFAULT now(),
  UNIQUE (hall_id, actor_key)
);

CREATE TABLE IF NOT EXISTS mok_music_hall_audit_logs (
  id                  text PRIMARY KEY,
  hall_id             text NOT NULL,
  actor_username      text NOT NULL DEFAULT '',
  actor_role          text NOT NULL DEFAULT '',
  actor_display_name  text NOT NULL DEFAULT '',
  action              text NOT NULL,
  target_type         text NOT NULL DEFAULT 'hall',
  target_id           text NOT NULL DEFAULT '',
  summary             text NOT NULL DEFAULT '',
  meta                jsonb NULL,
  created_at          timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_mok_hall_audit_hall ON mok_music_hall_audit_logs (hall_id, created_at DESC);
