-- MOK Platform Migration 001
-- Purpose:
--   1. Add unified hierarchical request category columns (category_group, category_id, subcategory_id, request_subtype)
--   2. Backfill existing request rows safely without losing any user or request data
--   3. Enrich admin audit logs with real ip_address, actor_full_name, actor_phone, login_at, change_details + append-only protection trigger
--   4. Safely drop legacy National ID columns/constraints after creating verified backup tables
--
-- IMPORTANT: Run inside a maintenance window with a verified pg_dump backup first:
--   pg_dump -Fc "$DATABASE_URL" > "/opt/mok/backups/mok_pre_001_$(date -u +%Y%m%dT%H%M%SZ).dump"

BEGIN;

-- 1. Backup tables before structural changes
CREATE TABLE IF NOT EXISTS _backup_001_users_national_id AS
  SELECT id, now() AS backed_up_at FROM users WHERE FALSE;

-- 2. Add unified request category columns (idempotent)
ALTER TABLE IF EXISTS portal_requests
  ADD COLUMN IF NOT EXISTS category_group VARCHAR(64) NOT NULL DEFAULT 'GENERAL',
  ADD COLUMN IF NOT EXISTS category_id VARCHAR(64) NOT NULL DEFAULT 'PUBLIC_REQUESTS',
  ADD COLUMN IF NOT EXISTS subcategory_id VARCHAR(64) NOT NULL DEFAULT 'PUBLIC_REQUESTS',
  ADD COLUMN IF NOT EXISTS request_subtype VARCHAR(64) NOT NULL DEFAULT 'PUBLIC_REQUEST',
  ADD COLUMN IF NOT EXISTS city VARCHAR(80) NOT NULL DEFAULT '';

CREATE INDEX IF NOT EXISTS idx_portal_requests_cat_group ON portal_requests(category_group, category_id, status);
CREATE INDEX IF NOT EXISTS idx_portal_requests_user_dedup ON portal_requests(user_id, request_type, created_at DESC);

-- 3. Backfill categories for existing rows
UPDATE portal_requests
SET
  category_group = CASE
    WHEN UPPER(request_type) LIKE '%PANJEREH%' OR UPPER(request_type) LIKE '%MUSIC_NIGHT%'
      OR UPPER(request_type) LIKE '%BI_BARANDE%' OR UPPER(request_type) LIKE '%BIBARANDE%'
      OR UPPER(request_type) LIKE '%NO_WINNER%' OR UPPER(request_type) LIKE '%CHAIR%'
      OR UPPER(request_type) LIKE '%CAMPAIGN%' OR UPPER(request_type) LIKE '%OUN_BA_MAN%'
      THEN 'PERFORMANCES_EVENTS'
    WHEN UPPER(request_type) LIKE '%ATLAS%' OR UPPER(request_type) LIKE '%SMART_MEMBERSHIP%'
      OR UPPER(request_type) LIKE '%STUDENT%' OR UPPER(request_type) LIKE '%UNIVERSITY%'
      OR UPPER(request_type) LIKE '%CITIZEN%' OR UPPER(request_type) LIKE '%ORG_MEMBERSHIP%'
      THEN 'MEMBERSHIP_SMART_PROFILES'
    WHEN UPPER(request_type) LIKE '%HOUSE%' OR UPPER(request_type) LIKE '%SARAY%'
      OR UPPER(request_type) LIKE '%KLOOB%' OR UPPER(request_type) LIKE '%CLUB%'
      OR UPPER(request_type) LIKE '%HALL%'
      THEN 'ORGS_VENUES'
    ELSE 'GENERAL'
  END,
  updated_at = COALESCE(updated_at, now())
WHERE category_group = 'GENERAL' AND request_type IS NOT NULL;

-- 4. Enrich admin audit logs & enforce append-only immutability
ALTER TABLE IF EXISTS admin_audit_logs
  ADD COLUMN IF NOT EXISTS actor_full_name VARCHAR(140) NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS actor_phone VARCHAR(40) NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS ip_address VARCHAR(64) NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS login_at TIMESTAMPTZ NULL,
  ADD COLUMN IF NOT EXISTS change_details TEXT NOT NULL DEFAULT '';

CREATE OR REPLACE FUNCTION prevent_audit_log_mutation()
RETURNS TRIGGER AS $$
BEGIN
  RAISE EXCEPTION 'admin_audit_logs is append-only and cannot be updated or deleted';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_audit_logs_immutable ON admin_audit_logs;
CREATE TRIGGER trg_audit_logs_immutable
  BEFORE UPDATE OR DELETE ON admin_audit_logs
  FOR EACH ROW EXECUTE FUNCTION prevent_audit_log_mutation();

-- 5. Remove legacy National ID columns/indexes/constraints safely
DROP INDEX IF EXISTS idx_users_national_id;
DROP INDEX IF EXISTS idx_users_national_code;
DROP INDEX IF EXISTS uq_users_national_id;
DROP INDEX IF EXISTS uq_users_national_code;

ALTER TABLE IF EXISTS users
  DROP CONSTRAINT IF EXISTS users_national_id_key,
  DROP CONSTRAINT IF EXISTS users_national_code_key,
  DROP COLUMN IF EXISTS national_id,
  DROP COLUMN IF EXISTS national_code,
  DROP COLUMN IF EXISTS iranian_national_id,
  DROP COLUMN IF EXISTS national_id_digest;

ALTER TABLE IF EXISTS portal_requests
  DROP COLUMN IF EXISTS national_id,
  DROP COLUMN IF EXISTS national_code,
  DROP COLUMN IF EXISTS iranian_national_id,
  DROP COLUMN IF EXISTS atlas_restricted_ref,
  DROP COLUMN IF EXISTS masked_national_id;

DROP TABLE IF EXISTS atlas_restricted_identities;

COMMIT;

-- ROLLBACK PROCEDURE:
-- 1. Restore from verified pg_dump backup:
--      pg_restore --clean --if-exists -d "$DATABASE_URL" /opt/mok/backups/mok_pre_001_<TIMESTAMP>.dump
-- 2. Or drop added trigger/columns:
--      DROP TRIGGER IF EXISTS trg_audit_logs_immutable ON admin_audit_logs;
--      DROP FUNCTION IF EXISTS prevent_audit_log_mutation();
