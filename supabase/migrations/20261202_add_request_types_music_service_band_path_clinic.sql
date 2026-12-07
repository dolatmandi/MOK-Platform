-- Migration: Expand public.user_requests request_type CHECK constraint
-- Adds MUSIC_SERVICE, BAND_PATH, and MUSIC_CLINIC emitted by MOK client UI flows.
-- Idempotent and safe to run multiple times on existing Supabase PostgreSQL databases.

BEGIN;

ALTER TABLE public.user_requests
  DROP CONSTRAINT IF EXISTS user_requests_request_type_check;

ALTER TABLE public.user_requests
  ADD CONSTRAINT user_requests_request_type_check CHECK (request_type IN (
    'CONTACT', 'MEMBERSHIP', 'TALENT_PLAN', 'ARC_MUSIC',
    'ATLAS', 'ANGELS', 'SKILL_CENTER',
    'EVENT_PARTICIPANT', 'EVENT_SPECTATOR',
    'AMBASSADOR_REFERRAL', 'AMBASSADOR_LIAISON',
    'WORKSHOP', 'CAMPAIGN', 'CREATE_ORGANIZATION', 'SUGGESTION',
    'POSITION_SPECIALIZED', 'POSITION_ATLAS',
    'MUSIC_SERVICE', 'BAND_PATH', 'MUSIC_CLINIC', 'GENERAL'
  ));

COMMIT;

-- Rollback (only after migrating/removing rows with MUSIC_SERVICE, BAND_PATH, or MUSIC_CLINIC):
-- BEGIN;
-- ALTER TABLE public.user_requests DROP CONSTRAINT IF EXISTS user_requests_request_type_check;
-- ALTER TABLE public.user_requests ADD CONSTRAINT user_requests_request_type_check CHECK (request_type IN (
--   'CONTACT', 'MEMBERSHIP', 'TALENT_PLAN', 'ARC_MUSIC',
--   'ATLAS', 'ANGELS', 'SKILL_CENTER',
--   'EVENT_PARTICIPANT', 'EVENT_SPECTATOR',
--   'AMBASSADOR_REFERRAL', 'AMBASSADOR_LIAISON',
--   'WORKSHOP', 'CAMPAIGN', 'CREATE_ORGANIZATION', 'SUGGESTION',
--   'POSITION_SPECIALIZED', 'POSITION_ATLAS', 'GENERAL'
-- ));
-- COMMIT;
