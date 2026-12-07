-- =============================================================================
-- Migration: Phase 7 Unified Event & Countdown Management System (MOK)
-- Idempotent & Non-Destructive: expands existing `events` and
-- `event_countdown_timers`, adds `event_categories` & server time RPC.
-- =============================================================================

BEGIN;

-- 1. Event Categories Table (Owner-managed, non-destructive deactivation) ----
CREATE TABLE IF NOT EXISTS public.event_categories (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 120),
  slug text NOT NULL DEFAULT '',
  scope_key text NOT NULL DEFAULT 'ALL' CHECK (scope_key IN ('ALL', 'MUSIC_NIGHTS', 'HALLS', 'CLUBS', 'BAND')),
  active boolean NOT NULL DEFAULT true,
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  created_by text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_event_categories_active
  ON public.event_categories(active, sort_order);

ALTER TABLE public.event_categories ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS event_categories_read ON public.event_categories;
CREATE POLICY event_categories_read ON public.event_categories
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());

DROP POLICY IF EXISTS event_categories_write ON public.event_categories;
CREATE POLICY event_categories_write ON public.event_categories
  FOR ALL TO authenticated
  USING (public.btmo_is_admin())
  WITH CHECK (public.btmo_is_admin());

INSERT INTO public.event_categories (id, title, slug, scope_key, active, sort_order) VALUES
  ('cat_music_nights', 'شب‌های موسیقی', 'music-nights', 'MUSIC_NIGHTS', true, 1),
  ('cat_festivals', 'جشنواره‌های موسیقی', 'music-festivals', 'MUSIC_NIGHTS', true, 2),
  ('cat_live_performances', 'اجراهای زنده', 'live-performances', 'HALLS', true, 3),
  ('cat_hall_programs', 'برنامه‌های تالارها', 'hall-programs', 'HALLS', true, 4),
  ('cat_club_events', 'رویدادهای باشگاه‌ها', 'club-events', 'CLUBS', true, 5),
  ('cat_band_programs', 'برنامه‌های گروه‌نوازی', 'band-programs', 'BAND', true, 6),
  ('cat_educational', 'برنامه‌های آموزشی', 'educational-programs', 'ALL', true, 7),
  ('cat_workshops', 'کارگاه‌ها و دوره‌ها', 'workshops-courses', 'ALL', true, 8),
  ('cat_chairs', 'کرسی‌های آزاداندیشی', 'free-thinking-chairs', 'MUSIC_NIGHTS', true, 9),
  ('cat_other_cultural', 'سایر رویدادهای فرهنگی و هنری', 'other-cultural', 'ALL', true, 10)
ON CONFLICT (id) DO NOTHING;

-- 2. Expand `public.events` with Unified Lifecycle, Schedule, Venue, Contact & Media ----
ALTER TABLE public.events
  DROP CONSTRAINT IF EXISTS events_status_check;

ALTER TABLE public.events
  ADD CONSTRAINT events_status_check CHECK (
    status IN (
      'ACTIVE', 'INACTIVE',
      'DRAFT', 'SCHEDULED', 'PUBLISHED', 'ONGOING', 'ENDED', 'CANCELLED', 'ARCHIVED'
    )
  );

ALTER TABLE public.events
  ADD COLUMN IF NOT EXISTS subtitle text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS short_description text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS category_id text NOT NULL DEFAULT 'cat_music_nights',
  ADD COLUMN IF NOT EXISTS organizer_name text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS organizing_group text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS gallery_images jsonb NOT NULL DEFAULT '[]'::jsonb,
  ADD COLUMN IF NOT EXISTS start_date_text text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS start_time_text text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS end_date_text text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS end_time_text text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS start_epoch_ms bigint NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS end_epoch_ms bigint NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS timezone_id text NOT NULL DEFAULT 'Asia/Tehran',
  ADD COLUMN IF NOT EXISTS publish_at_epoch_ms bigint NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS venue_name text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS city text NOT NULL DEFAULT 'کرمانشاه',
  ADD COLUMN IF NOT EXISTS full_address text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS venue_notes text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS map_url text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS organizer_phone text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS support_phone text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS ticket_url text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS website_url text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS capacity_text text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS attendance_conditions text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS registration_enabled boolean NOT NULL DEFAULT true,
  ADD COLUMN IF NOT EXISTS organization_id text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS priority_order integer NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS featured_on_home boolean NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS created_by text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS updated_by text NOT NULL DEFAULT '';

CREATE INDEX IF NOT EXISTS idx_events_lifecycle_priority
  ON public.events(status, category_id, priority_order, start_epoch_ms);

DROP POLICY IF EXISTS events_read_policy ON public.events;
CREATE POLICY events_read_policy ON public.events
  FOR SELECT TO anon, authenticated
  USING (
    status IN ('ACTIVE', 'PUBLISHED', 'ONGOING', 'ENDED', 'CANCELLED')
    OR public.btmo_is_editor()
  );

DROP POLICY IF EXISTS events_write_policy ON public.events;
CREATE POLICY events_write_policy ON public.events
  FOR ALL TO authenticated
  USING (
    public.btmo_is_admin()
    OR (
      public.btmo_is_editor()
      AND (public.btmo_actor_managed_org() = '' OR organization_id = public.btmo_actor_managed_org())
    )
  )
  WITH CHECK (
    public.btmo_is_admin()
    OR (
      public.btmo_is_editor()
      AND (public.btmo_actor_managed_org() = '' OR organization_id = public.btmo_actor_managed_org())
    )
  );

-- 3. Expand `public.event_countdown_timers` Linked to Events --------------------
ALTER TABLE public.event_countdown_timers
  ADD COLUMN IF NOT EXISTS event_id text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS display_title text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS sub_text text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS poster_url text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS display_start_epoch_ms bigint NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS show_days boolean NOT NULL DEFAULT true,
  ADD COLUMN IF NOT EXISTS show_hours boolean NOT NULL DEFAULT true,
  ADD COLUMN IF NOT EXISTS show_minutes boolean NOT NULL DEFAULT true,
  ADD COLUMN IF NOT EXISTS show_seconds boolean NOT NULL DEFAULT true,
  ADD COLUMN IF NOT EXISTS expired_message text NOT NULL DEFAULT 'این رویداد به پایان رسید',
  ADD COLUMN IF NOT EXISTS cancelled_message text NOT NULL DEFAULT 'این رویداد لغو شده است',
  ADD COLUMN IF NOT EXISTS display_placement text NOT NULL DEFAULT 'HOME_AND_EVENT',
  ADD COLUMN IF NOT EXISTS registration_url text NOT NULL DEFAULT '';

ALTER TABLE public.event_countdown_timers
  DROP CONSTRAINT IF EXISTS event_countdown_timers_placement_check;
ALTER TABLE public.event_countdown_timers
  ADD CONSTRAINT event_countdown_timers_placement_check
  CHECK (display_placement IN ('HOME_AND_EVENT', 'HOME_ONLY', 'EVENT_ONLY'));

CREATE INDEX IF NOT EXISTS idx_event_countdown_timers_event_id
  ON public.event_countdown_timers(event_id);

-- 4. Server Clock RPC for T = T_event - T_server ------------------------------
CREATE OR REPLACE FUNCTION public.mok_server_time()
RETURNS jsonb
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT jsonb_build_object(
    'server_epoch_ms', (extract(epoch FROM now()) * 1000)::bigint,
    'iso', to_char(now() AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"')
  );
$$;

GRANT EXECUTE ON FUNCTION public.mok_server_time() TO anon, authenticated;

-- 5. Updated-at triggers & Realtime publication -------------------------------
DO $$
DECLARE tbl text;
BEGIN
  FOREACH tbl IN ARRAY ARRAY['event_categories', 'events'] LOOP
    EXECUTE format('DROP TRIGGER IF EXISTS trg_%I_updated_at ON public.%I;', tbl, tbl);
    EXECUTE format('CREATE TRIGGER trg_%I_updated_at BEFORE UPDATE ON public.%I FOR EACH ROW EXECUTE FUNCTION public.btmo_set_updated_at();', tbl, tbl);
  END LOOP;
END $$;

DO $$
DECLARE rt_table text;
BEGIN
  IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
    FOREACH rt_table IN ARRAY ARRAY['events', 'event_categories', 'event_countdown_timers'] LOOP
      BEGIN
        EXECUTE format('ALTER PUBLICATION supabase_realtime ADD TABLE public.%I;', rt_table);
      EXCEPTION WHEN duplicate_object THEN
        NULL;
      END;
    END LOOP;
  END IF;
END $$;

COMMIT;
