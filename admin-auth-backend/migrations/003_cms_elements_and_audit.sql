-- ============================================================================
-- Migration 003: Centralized CMS UI Elements & Audit Logs (NON-DESTRUCTIVE)
-- Database: PostgreSQL 16 (mokdb)
--
-- IMPORTANT — BACKUP FIRST:
--   pg_dump "$DATABASE_URL" -Fc -f "/opt/mok/backups/mokdb_pre_003_$(date +%Y%m%d_%H%M%S).dump"
--
-- ROLLBACK (only removes new additive tables, leaves core 5 tables untouched):
--   DROP TABLE IF EXISTS mok_cms_audit_logs;
--   DROP TABLE IF EXISTS mok_cms_elements;
--
-- Guarantees:
--   - Does NOT drop, truncate, or alter any of the 5 core tables:
--     mok_store_snapshots, mok_users, mok_admins, mok_requests, mok_audit_logs
--   - Idempotent: safe to re-run multiple times.
-- ============================================================================

CREATE TABLE IF NOT EXISTS mok_cms_elements (
  element_key         text PRIMARY KEY,
  module_id           text NOT NULL DEFAULT 'mok',
  section_id          text NOT NULL DEFAULT 'general',
  subsection_id       text NOT NULL DEFAULT 'general',
  screen_id           text NOT NULL DEFAULT 'global',
  element_id          text NOT NULL,
  text_key            text NULL,
  element_type        text NOT NULL DEFAULT 'COMPONENT',
  default_value       text NULL,
  customized_value    text NULL,
  visibility_status   text NOT NULL DEFAULT 'VISIBLE'
    CHECK (visibility_status IN ('VISIBLE', 'HIDDEN')),
  is_protected        boolean NOT NULL DEFAULT false,
  updated_by          text NULL,
  updated_at          timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_mok_cms_elements_scope
  ON mok_cms_elements (module_id, section_id, subsection_id);

CREATE INDEX IF NOT EXISTS idx_mok_cms_elements_screen
  ON mok_cms_elements (screen_id);

CREATE INDEX IF NOT EXISTS idx_mok_cms_elements_element_id
  ON mok_cms_elements (element_id);

CREATE INDEX IF NOT EXISTS idx_mok_cms_elements_visibility
  ON mok_cms_elements (visibility_status);

CREATE TABLE IF NOT EXISTS mok_cms_audit_logs (
  id                    text PRIMARY KEY,
  actor_username        text NOT NULL DEFAULT '',
  actor_role            text NOT NULL DEFAULT '',
  actor_display_name    text NOT NULL DEFAULT '',
  action                text NOT NULL,
  module_id             text NOT NULL DEFAULT 'mok',
  section_id            text NOT NULL DEFAULT 'general',
  subsection_id         text NOT NULL DEFAULT 'general',
  screen_id             text NOT NULL DEFAULT 'global',
  element_id            text NOT NULL,
  text_key              text NULL,
  previous_value        text NULL,
  new_value             text NULL,
  previous_visibility   text NULL,
  new_visibility        text NULL,
  created_at            timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_mok_cms_audit_element
  ON mok_cms_audit_logs (element_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_mok_cms_audit_scope
  ON mok_cms_audit_logs (module_id, section_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_mok_cms_audit_actor
  ON mok_cms_audit_logs (actor_username, created_at DESC);
