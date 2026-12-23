-- ============================================================================
-- Migration 006: Global Editable Texts Registry (Locale + Version Rollback)
-- Database: PostgreSQL 16 (mokdb)
--
-- Non-destructive & idempotent:
--   - Extends existing mok_cms_elements & mok_cms_audit_logs with locale metadata
--   - Adds mok_cms_texts table keyed by (content_key, locale) for direct lookups,
--     bulk fetches, and previous-value rollback
--   - Adds mok_cms_text_versions for immutable version history
--   - Never drops or alters existing user/org/hall/media data
-- ============================================================================

ALTER TABLE IF EXISTS mok_cms_elements
  ADD COLUMN IF NOT EXISTS locale text NOT NULL DEFAULT 'fa';

ALTER TABLE IF EXISTS mok_cms_audit_logs
  ADD COLUMN IF NOT EXISTS locale text NOT NULL DEFAULT 'fa';

CREATE TABLE IF NOT EXISTS mok_cms_texts (
  content_key       text NOT NULL,
  locale            text NOT NULL DEFAULT 'fa',
  content_value     text NOT NULL,
  default_value     text NULL,
  module_id         text NOT NULL DEFAULT 'mok',
  section_id        text NOT NULL DEFAULT 'general',
  screen_id         text NOT NULL DEFAULT 'global',
  element_type      text NOT NULL DEFAULT 'TEXT',
  version           integer NOT NULL DEFAULT 1,
  updated_by        text NOT NULL DEFAULT '',
  updated_at        timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (content_key, locale)
);

CREATE INDEX IF NOT EXISTS idx_mok_cms_texts_locale
  ON mok_cms_texts (locale, updated_at DESC);

CREATE INDEX IF NOT EXISTS idx_mok_cms_texts_screen
  ON mok_cms_texts (screen_id, locale);

CREATE INDEX IF NOT EXISTS idx_mok_cms_texts_section
  ON mok_cms_texts (module_id, section_id);

CREATE TABLE IF NOT EXISTS mok_cms_text_versions (
  version_id        text PRIMARY KEY,
  content_key       text NOT NULL,
  locale            text NOT NULL DEFAULT 'fa',
  previous_value    text NULL,
  new_value         text NULL,
  version_number    integer NOT NULL DEFAULT 1,
  action            text NOT NULL DEFAULT 'EDIT_TEXT',
  actor_admin_id    text NOT NULL DEFAULT '',
  actor_username    text NOT NULL DEFAULT '',
  created_at        timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_mok_cms_text_versions_lookup
  ON mok_cms_text_versions (content_key, locale, created_at DESC);
