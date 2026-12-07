-- =============================================================================
-- Migration: Phase 6 MOK RBAC, Student Onboarding, Countdown Timers,
-- Free-Thinking Chairs & Admin Audit Logs (Idempotent & Non-Destructive)
-- =============================================================================

BEGIN;

-- 1. Extend Helper Functions for RBAC & Org Scoping --------------------------
CREATE OR REPLACE FUNCTION public.btmo_actor_managed_org()
RETURNS text
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT COALESCE(
    NULLIF(auth.jwt() ->> 'managed_org_id', ''),
    NULLIF(auth.jwt() -> 'app_metadata' ->> 'managed_org_id', ''),
    ''
  );
$$;

CREATE OR REPLACE FUNCTION public.btmo_is_editor()
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT public.btmo_actor_role() IN ('Owner', 'Admin', 'Content Manager', 'Org Manager');
$$;

-- 2. Extend btmo_users for 6-Role Model (GUEST, USER, STUDENT, AMBASSADOR, ORG_MANAGER, OWNER/ADMIN)
ALTER TABLE public.btmo_users
  ADD COLUMN IF NOT EXISTS managed_organization_id text REFERENCES public.organizations(id) ON DELETE SET NULL;

ALTER TABLE public.btmo_users
  DROP CONSTRAINT IF EXISTS btmo_users_role_check;
ALTER TABLE public.btmo_users
  ADD CONSTRAINT btmo_users_role_check CHECK (
    role IN ('USER', 'STUDENT', 'AMBASSADOR', 'ORG_MANAGER', 'GUEST')
  );

DROP POLICY IF EXISTS btmo_users_insert_own ON public.btmo_users;
CREATE POLICY btmo_users_insert_own ON public.btmo_users
  FOR INSERT TO authenticated
  WITH CHECK (
    id = public.btmo_actor_id()
    AND role IN ('USER', 'STUDENT')
    AND angels_status = 'NONE'
    AND position = 'PUBLIC'
    AND managed_organization_id IS NULL
  );

CREATE OR REPLACE FUNCTION public.btmo_prevent_user_privilege_escalation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
  IF current_user IN ('anon', 'authenticated') AND NOT public.btmo_is_admin() THEN
    IF NEW.role IS DISTINCT FROM OLD.role
       OR NEW.angels_status IS DISTINCT FROM OLD.angels_status
       OR NEW.position IS DISTINCT FROM OLD.position
       OR NEW.managed_organization_id IS DISTINCT FROM OLD.managed_organization_id THEN
      RAISE EXCEPTION 'Unauthorized role, position, managed_organization_id, or angels_status modification';
    END IF;
  END IF;
  RETURN NEW;
END;
$$;

-- 3. Extend btmo_admins for Granular Permissions, Org Manager & Revocation ----
ALTER TABLE public.btmo_admins
  ADD COLUMN IF NOT EXISTS managed_organization_id text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS is_revoked boolean NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS revoked_at timestamptz,
  ADD COLUMN IF NOT EXISTS display_title text NOT NULL DEFAULT '';

ALTER TABLE public.btmo_admins
  DROP CONSTRAINT IF EXISTS btmo_admins_role_check;
ALTER TABLE public.btmo_admins
  ADD CONSTRAINT btmo_admins_role_check CHECK (
    role IN ('Owner', 'Admin', 'Content Manager', 'Org Manager')
  );

-- 4. Admin Audit Logs (Isolated to Server-Side & Owner Audit Viewer) ----------
CREATE TABLE IF NOT EXISTS public.admin_audit_logs (
  id text PRIMARY KEY,
  actor_username text NOT NULL,
  actor_role text NOT NULL DEFAULT '',
  action text NOT NULL CHECK (char_length(action) BETWEEN 1 AND 80),
  target_type text NOT NULL DEFAULT '',
  target_id text NOT NULL DEFAULT '',
  summary text NOT NULL DEFAULT '',
  metadata jsonb NOT NULL DEFAULT '{}'::jsonb,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_admin_audit_logs_created ON public.admin_audit_logs(created_at DESC);
ALTER TABLE public.admin_audit_logs ENABLE ROW LEVEL SECURITY;

-- Zero anon/authenticated policies on admin_audit_logs (enforced via backend SUPABASE_SECRET_KEY)

-- 5. Expand user_requests Types for Student Onboarding & Chairs ---------------
ALTER TABLE public.user_requests
  DROP CONSTRAINT IF EXISTS user_requests_request_type_check;
ALTER TABLE public.user_requests
  ADD CONSTRAINT user_requests_request_type_check CHECK (request_type IN (
    'CONTACT', 'MEMBERSHIP', 'TALENT_PLAN', 'ARC_MUSIC',
    'ATLAS', 'ANGELS', 'SKILL_CENTER',
    'EVENT_PARTICIPANT', 'EVENT_SPECTATOR',
    'AMBASSADOR_REFERRAL', 'AMBASSADOR_LIAISON', 'AMBASSADOR_APPLICATION',
    'WORKSHOP', 'CAMPAIGN', 'CREATE_ORGANIZATION', 'SUGGESTION',
    'POSITION_SPECIALIZED', 'POSITION_ATLAS',
    'MUSIC_SERVICE', 'BAND_PATH', 'MUSIC_CLINIC',
    'STUDENT_ONBOARDING', 'CHAIR_PROPOSAL', 'CHAIR_REGISTRATION',
    'GENERAL'
  ));

-- 6. Event Countdown Timers Table ---------------------------------------------
CREATE TABLE IF NOT EXISTS public.event_countdown_timers (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 180),
  event_date_text text NOT NULL DEFAULT '',
  event_time_text text NOT NULL DEFAULT '',
  target_epoch_ms bigint NOT NULL CHECK (target_epoch_ms > 0),
  description text NOT NULL DEFAULT '',
  location text NOT NULL DEFAULT '',
  contact_phone text NOT NULL DEFAULT '',
  ticket_url text NOT NULL DEFAULT '',
  category_scope text NOT NULL DEFAULT 'ALL' CHECK (category_scope IN ('ALL', 'MUSIC_NIGHTS', 'HALLS', 'CLUBS', 'BAND')),
  organization_id text NOT NULL DEFAULT '',
  active boolean NOT NULL DEFAULT true,
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_event_countdown_timers_active
  ON public.event_countdown_timers(active, category_scope, sort_order, target_epoch_ms);

ALTER TABLE public.event_countdown_timers ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS event_countdown_timers_read ON public.event_countdown_timers;
CREATE POLICY event_countdown_timers_read ON public.event_countdown_timers
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());

DROP POLICY IF EXISTS event_countdown_timers_write ON public.event_countdown_timers;
CREATE POLICY event_countdown_timers_write ON public.event_countdown_timers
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

-- 7. Free-Thinking Chairs (کرسی‌های آزاداندیشی) & Registrations ---------------
CREATE TABLE IF NOT EXISTS public.free_thinking_chairs (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 180),
  topic text NOT NULL DEFAULT '',
  description text NOT NULL DEFAULT '',
  moderator_name text NOT NULL DEFAULT '',
  speakers text NOT NULL DEFAULT '',
  date_text text NOT NULL DEFAULT '',
  time_text text NOT NULL DEFAULT '',
  location text NOT NULL DEFAULT '',
  organization_id text NOT NULL DEFAULT '',
  organization_title text NOT NULL DEFAULT '',
  capacity text NOT NULL DEFAULT '',
  status text NOT NULL DEFAULT 'UPCOMING' CHECK (status IN ('UPCOMING', 'OPEN', 'COMPLETED', 'CANCELLED')),
  active boolean NOT NULL DEFAULT true,
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_free_thinking_chairs_active
  ON public.free_thinking_chairs(active, status, sort_order);

ALTER TABLE public.free_thinking_chairs ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS free_thinking_chairs_read ON public.free_thinking_chairs;
CREATE POLICY free_thinking_chairs_read ON public.free_thinking_chairs
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());

DROP POLICY IF EXISTS free_thinking_chairs_write ON public.free_thinking_chairs;
CREATE POLICY free_thinking_chairs_write ON public.free_thinking_chairs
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

CREATE TABLE IF NOT EXISTS public.chair_registrations (
  id text PRIMARY KEY,
  chair_id text REFERENCES public.free_thinking_chairs(id) ON DELETE CASCADE,
  user_id text NOT NULL,
  user_name text NOT NULL CHECK (char_length(user_name) BETWEEN 1 AND 120),
  phone text NOT NULL CHECK (char_length(phone) BETWEEN 3 AND 40),
  submission_kind text NOT NULL DEFAULT 'ATTENDEE' CHECK (submission_kind IN ('ATTENDEE', 'SPEAKER', 'TOPIC_PROPOSAL')),
  proposed_topic text NOT NULL DEFAULT '',
  notes text NOT NULL DEFAULT '',
  status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
  admin_note text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_chair_registrations_user ON public.chair_registrations(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_chair_registrations_chair ON public.chair_registrations(chair_id, status);

ALTER TABLE public.chair_registrations ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS chair_registrations_select ON public.chair_registrations;
CREATE POLICY chair_registrations_select ON public.chair_registrations
  FOR SELECT TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_editor());

DROP POLICY IF EXISTS chair_registrations_insert_own ON public.chair_registrations;
CREATE POLICY chair_registrations_insert_own ON public.chair_registrations
  FOR INSERT TO authenticated
  WITH CHECK (
    user_id = public.btmo_actor_id()
    AND status = 'PENDING'
  );

DROP POLICY IF EXISTS chair_registrations_update_editor ON public.chair_registrations;
CREATE POLICY chair_registrations_update_editor ON public.chair_registrations
  FOR UPDATE TO authenticated
  USING (public.btmo_is_editor())
  WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS chair_registrations_delete_editor ON public.chair_registrations;
CREATE POLICY chair_registrations_delete_editor ON public.chair_registrations
  FOR DELETE TO authenticated
  USING (public.btmo_is_admin() OR user_id = public.btmo_actor_id());

-- Updated-at triggers
DO $$
DECLARE tbl text;
BEGIN
  FOREACH tbl IN ARRAY ARRAY['event_countdown_timers', 'free_thinking_chairs', 'chair_registrations'] LOOP
    EXECUTE format('DROP TRIGGER IF EXISTS trg_%I_updated_at ON public.%I;', tbl, tbl);
    EXECUTE format('CREATE TRIGGER trg_%I_updated_at BEFORE UPDATE ON public.%I FOR EACH ROW EXECUTE FUNCTION public.btmo_set_updated_at();', tbl, tbl);
  END LOOP;
END $$;

-- Realtime publication registration
DO $$
DECLARE rt_table text;
BEGIN
  IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
    FOREACH rt_table IN ARRAY ARRAY['event_countdown_timers', 'free_thinking_chairs', 'chair_registrations'] LOOP
      BEGIN
        EXECUTE format('ALTER PUBLICATION supabase_realtime ADD TABLE public.%I;', rt_table);
      EXCEPTION WHEN duplicate_object THEN
        NULL;
      END;
    END LOOP;
  END IF;
END $$;

COMMIT;
