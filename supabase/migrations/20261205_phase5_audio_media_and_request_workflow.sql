-- Migration: Phase 5 non-destructive schema alignment for MOK
-- 1. Allows 'AUDIO' in public.media_items.media_type
-- 2. Allows 'HOUSE' in public.venues.venue_type
-- 3. Adds 'AMBASSADOR_APPLICATION' to public.user_requests.request_type
-- 4. Expands public.user_requests.status workflow & adds assigned_to / review_notes columns
-- Idempotent and safe to run multiple times on existing Supabase PostgreSQL databases.

BEGIN;

ALTER TABLE public.media_items
  DROP CONSTRAINT IF EXISTS media_items_media_type_check;
ALTER TABLE public.media_items
  ADD CONSTRAINT media_items_media_type_check CHECK (
    media_type IN ('APARAT', 'VIDEO', 'IMAGE', 'BANNER', 'AUDIO')
  );

ALTER TABLE public.venues
  DROP CONSTRAINT IF EXISTS venues_venue_type_check;
ALTER TABLE public.venues
  ADD CONSTRAINT venues_venue_type_check CHECK (
    venue_type IN ('HALL', 'CLUB', 'SOCIETY', 'HOUSE')
  );

ALTER TABLE public.user_requests
  ADD COLUMN IF NOT EXISTS assigned_to text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS review_notes text NOT NULL DEFAULT '';

ALTER TABLE public.user_requests
  DROP CONSTRAINT IF EXISTS user_requests_status_check;
ALTER TABLE public.user_requests
  ADD CONSTRAINT user_requests_status_check CHECK (
    status IN (
      'NEW', 'REVIEWED', 'REVIEWING', 'NEEDS_INFO',
      'APPROVED', 'REJECTED', 'RESOLVED', 'CLOSED'
    )
  );

ALTER TABLE public.user_requests
  DROP CONSTRAINT IF EXISTS user_requests_request_type_check;
ALTER TABLE public.user_requests
  ADD CONSTRAINT user_requests_request_type_check CHECK (
    request_type IN (
      'CONTACT', 'MEMBERSHIP', 'TALENT_PLAN', 'ARC_MUSIC',
      'ATLAS', 'ANGELS', 'SKILL_CENTER',
      'EVENT_PARTICIPANT', 'EVENT_SPECTATOR',
      'AMBASSADOR_REFERRAL', 'AMBASSADOR_LIAISON', 'AMBASSADOR_APPLICATION',
      'WORKSHOP', 'CAMPAIGN', 'CREATE_ORGANIZATION', 'SUGGESTION',
      'POSITION_SPECIALIZED', 'POSITION_ATLAS',
      'MUSIC_SERVICE', 'BAND_PATH', 'MUSIC_CLINIC', 'GENERAL'
    )
  );

COMMIT;
