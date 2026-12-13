-- =============================================================================
-- BTMO (تشکل‌های جامعه موسیقی کرمانشاه) — PostgreSQL + RLS + Storage Schema
-- Idempotent & non-destructive: safe to run on a fresh or existing Supabase DB.
-- =============================================================================

BEGIN;

-- 1. Helper Functions for RLS & JWT Claims ------------------------------------
CREATE OR REPLACE FUNCTION public.btmo_actor_id()
RETURNS text
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT COALESCE(
    NULLIF(auth.jwt() ->> 'btmo_user_id', ''),
    NULLIF(auth.uid()::text, ''),
    ''
  );
$$;

CREATE OR REPLACE FUNCTION public.btmo_actor_role()
RETURNS text
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT COALESCE(
    NULLIF(auth.jwt() ->> 'btmo_role', ''),
    NULLIF(auth.jwt() -> 'app_metadata' ->> 'btmo_role', ''),
    ''
  );
$$;

CREATE OR REPLACE FUNCTION public.btmo_is_owner()
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT public.btmo_actor_role() = 'Owner';
$$;

CREATE OR REPLACE FUNCTION public.btmo_is_admin()
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT public.btmo_actor_role() IN ('Owner', 'Admin');
$$;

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

-- Updated-at trigger helper
CREATE OR REPLACE FUNCTION public.btmo_set_updated_at()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
  NEW.updated_at := now();
  RETURN NEW;
END;
$$;

-- 2. Core Community Structure Tables ------------------------------------------

CREATE TABLE IF NOT EXISTS public.organizations (
  id text PRIMARY KEY,
  name text NOT NULL CHECK (char_length(name) BETWEEN 1 AND 160),
  short_title text NOT NULL DEFAULT '',
  category_type text NOT NULL DEFAULT 'انجمن',
  description text NOT NULL DEFAULT '',
  services text NOT NULL DEFAULT '',
  activities text NOT NULL DEFAULT '',
  contact_info text NOT NULL DEFAULT '',
  membership_link text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  active boolean NOT NULL DEFAULT true,
  sector_key text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.organizations
  ADD COLUMN IF NOT EXISTS sector_key text NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS public.houses (
  id text PRIMARY KEY,
  name text NOT NULL CHECK (char_length(name) BETWEEN 1 AND 160),
  instrument_name text NOT NULL CHECK (char_length(instrument_name) BETWEEN 1 AND 120),
  description text NOT NULL DEFAULT '',
  internal_space_note text NOT NULL DEFAULT '',
  coordinator_info text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.clubs (
  id text PRIMARY KEY,
  name text NOT NULL CHECK (char_length(name) BETWEEN 1 AND 160),
  genre_name text NOT NULL CHECK (char_length(genre_name) BETWEEN 1 AND 120),
  description text NOT NULL DEFAULT '',
  internal_space_note text NOT NULL DEFAULT '',
  coordinator_info text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.floors (
  id text PRIMARY KEY,
  floor_number integer NOT NULL CHECK (floor_number BETWEEN -5 AND 100),
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  section_name text NOT NULL DEFAULT '',
  intro text NOT NULL DEFAULT '',
  services text NOT NULL DEFAULT '',
  audience text NOT NULL DEFAULT '',
  route_key text NOT NULL DEFAULT 'HOME',
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.positions_config (
  id text PRIMARY KEY,
  position_key text NOT NULL UNIQUE CHECK (position_key IN ('PUBLIC', 'SPECIALIZED', 'ATLAS', 'ANGELS')),
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  subtitle text NOT NULL DEFAULT '',
  intro text NOT NULL DEFAULT '',
  conditions text NOT NULL DEFAULT '',
  services text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.social_links (
  id text PRIMARY KEY,
  platform text NOT NULL CHECK (char_length(platform) BETWEEN 1 AND 80),
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  url text NOT NULL CHECK (char_length(url) BETWEEN 1 AND 800),
  icon_key text NOT NULL DEFAULT 'link',
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

-- 3. Users, Credentials & Separated Admin Tables ------------------------------

CREATE TABLE IF NOT EXISTS public.btmo_users (
  id text PRIMARY KEY,
  first_name text NOT NULL CHECK (char_length(first_name) BETWEEN 1 AND 80),
  last_name text NOT NULL CHECK (char_length(last_name) BETWEEN 1 AND 80),
  full_name text NOT NULL CHECK (char_length(full_name) BETWEEN 1 AND 160),
  phone text NOT NULL UNIQUE CHECK (char_length(phone) BETWEEN 10 AND 20),
  role text NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'STUDENT', 'AMBASSADOR', 'ORG_MANAGER', 'GUEST')),
  angels_status text NOT NULL DEFAULT 'NONE' CHECK (angels_status IN ('NONE', 'PENDING', 'APPROVED', 'REJECTED')),
  organization_id text REFERENCES public.organizations(id) ON DELETE SET NULL,
  managed_organization_id text REFERENCES public.organizations(id) ON DELETE SET NULL,
  assigned_org_title text NOT NULL DEFAULT '',
  position text NOT NULL DEFAULT 'PUBLIC' CHECK (position IN ('PUBLIC', 'SPECIALIZED', 'ATLAS', 'ANGELS')),
  primary_house_id text REFERENCES public.houses(id) ON DELETE SET NULL,
  chat_rules_accepted boolean NOT NULL DEFAULT false,
  age_group text NOT NULL DEFAULT '',
  primary_instrument text NOT NULL DEFAULT '',
  goal_summary text NOT NULL DEFAULT '',
  national_id text,
  avatar_url text NOT NULL DEFAULT '',
  profile_meta jsonb NOT NULL DEFAULT '{}'::jsonb,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.btmo_users
  ADD COLUMN IF NOT EXISTS age_group text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS primary_instrument text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS goal_summary text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS national_id text,
  ADD COLUMN IF NOT EXISTS avatar_url text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS profile_meta jsonb NOT NULL DEFAULT '{}'::jsonb,
  ADD COLUMN IF NOT EXISTS managed_organization_id text REFERENCES public.organizations(id) ON DELETE SET NULL;

ALTER TABLE public.btmo_users
  DROP CONSTRAINT IF EXISTS btmo_users_national_id_format_check;

ALTER TABLE public.btmo_users
  ADD CONSTRAINT btmo_users_national_id_format_check
  CHECK (national_id IS NULL OR national_id = '' OR (national_id ~ '^[0-9]{10}$' AND national_id !~ '^(\d)\1{9}$'));

CREATE UNIQUE INDEX IF NOT EXISTS idx_btmo_users_national_id_unique
  ON public.btmo_users(national_id)
  WHERE national_id IS NOT NULL AND national_id <> '';

CREATE TABLE IF NOT EXISTS public.user_profile_photos (
  id text PRIMARY KEY,
  user_id text NOT NULL REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  image_url text NOT NULL CHECK (char_length(image_url) BETWEEN 1 AND 1200),
  thumbnail_url text NOT NULL DEFAULT '',
  media_id text NOT NULL DEFAULT '',
  thumb_media_id text NOT NULL DEFAULT '',
  mime_type text NOT NULL DEFAULT 'image/jpeg',
  width integer NOT NULL DEFAULT 0 CHECK (width >= 0),
  height integer NOT NULL DEFAULT 0 CHECK (height >= 0),
  size_bytes bigint NOT NULL DEFAULT 0 CHECK (size_bytes >= 0),
  thumb_size_bytes bigint NOT NULL DEFAULT 0 CHECK (thumb_size_bytes >= 0),
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 100),
  is_primary boolean NOT NULL DEFAULT false,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_user_profile_photos_user
  ON public.user_profile_photos(user_id, is_primary DESC, sort_order ASC, created_at ASC);

CREATE UNIQUE INDEX IF NOT EXISTS idx_user_profile_photos_single_primary
  ON public.user_profile_photos(user_id)
  WHERE is_primary = true;

CREATE OR REPLACE FUNCTION public.btmo_enforce_max_profile_photos()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
  existing_count integer;
BEGIN
  SELECT count(*) INTO existing_count
  FROM public.user_profile_photos
  WHERE user_id = NEW.user_id;

  IF existing_count >= 5 THEN
    RAISE EXCEPTION 'حداکثر ۵ تصویر پروفایل برای هر کاربر مجاز است';
  END IF;
  RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_user_profile_photos_max5 ON public.user_profile_photos;
CREATE TRIGGER trg_user_profile_photos_max5
  BEFORE INSERT ON public.user_profile_photos
  FOR EACH ROW EXECUTE FUNCTION public.btmo_enforce_max_profile_photos();

DROP TRIGGER IF EXISTS trg_user_profile_photos_updated_at ON public.user_profile_photos;
CREATE TRIGGER trg_user_profile_photos_updated_at
  BEFORE UPDATE ON public.user_profile_photos
  FOR EACH ROW EXECUTE FUNCTION public.btmo_set_updated_at();

ALTER TABLE public.user_profile_photos ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS user_profile_photos_select ON public.user_profile_photos;
CREATE POLICY user_profile_photos_select ON public.user_profile_photos
  FOR SELECT TO authenticated
  USING (true);

DROP POLICY IF EXISTS user_profile_photos_insert_own ON public.user_profile_photos;
CREATE POLICY user_profile_photos_insert_own ON public.user_profile_photos
  FOR INSERT TO authenticated
  WITH CHECK (user_id = public.btmo_actor_id() OR public.btmo_is_admin());

DROP POLICY IF EXISTS user_profile_photos_update_own ON public.user_profile_photos;
CREATE POLICY user_profile_photos_update_own ON public.user_profile_photos
  FOR UPDATE TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_admin())
  WITH CHECK (user_id = public.btmo_actor_id() OR public.btmo_is_admin());

DROP POLICY IF EXISTS user_profile_photos_delete_own ON public.user_profile_photos;
CREATE POLICY user_profile_photos_delete_own ON public.user_profile_photos
  FOR DELETE TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_admin());

-- Isolated credentials table: zero RLS policies -> completely inaccessible to anon/authenticated
CREATE TABLE IF NOT EXISTS public.btmo_user_credentials (
  user_id text PRIMARY KEY REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  password_hash text NOT NULL,
  token_version integer NOT NULL DEFAULT 1 CHECK (token_version >= 1),
  updated_at timestamptz NOT NULL DEFAULT now()
);

-- Isolated admin accounts table: zero RLS policies -> server-side SUPABASE_SECRET_KEY only
CREATE TABLE IF NOT EXISTS public.btmo_admins (
  username text PRIMARY KEY,
  role text NOT NULL CHECK (role IN ('Owner', 'Admin', 'Content Manager', 'Org Manager')),
  permissions text[] NOT NULL DEFAULT ARRAY['PAGES']::text[],
  managed_organization_id text NOT NULL DEFAULT '',
  display_title text NOT NULL DEFAULT '',
  is_revoked boolean NOT NULL DEFAULT false,
  revoked_at timestamptz,
  password_hash text NOT NULL,
  initial_password_digest text,
  initial_password_invalidated boolean NOT NULL DEFAULT false,
  must_change_password boolean NOT NULL DEFAULT true,
  token_version integer NOT NULL DEFAULT 1 CHECK (token_version >= 1),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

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

CREATE TABLE IF NOT EXISTS public.btmo_system_state (
  key text PRIMARY KEY,
  value jsonb NOT NULL DEFAULT '{}'::jsonb,
  updated_at timestamptz NOT NULL DEFAULT now()
);

-- Anti-escalation trigger: regular users cannot alter their own role, managed_organization_id, or angels_status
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

DROP TRIGGER IF EXISTS trg_btmo_users_no_escalation ON public.btmo_users;
CREATE TRIGGER trg_btmo_users_no_escalation
  BEFORE UPDATE ON public.btmo_users
  FOR EACH ROW EXECUTE FUNCTION public.btmo_prevent_user_privilege_escalation();

CREATE TABLE IF NOT EXISTS public.user_club_memberships (
  user_id text NOT NULL REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  club_id text NOT NULL REFERENCES public.clubs(id) ON DELETE CASCADE,
  joined_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (user_id, club_id)
);

CREATE TABLE IF NOT EXISTS public.user_rule_consents (
  user_id text PRIMARY KEY REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  rules_version integer NOT NULL DEFAULT 1,
  accepted boolean NOT NULL DEFAULT true,
  accepted_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.user_organization_memberships (
  id text PRIMARY KEY,
  user_id text NOT NULL REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  organization_id text NOT NULL REFERENCES public.organizations(id) ON DELETE CASCADE,
  track_key text NOT NULL DEFAULT 'PUBLIC' CHECK (track_key IN ('PUBLIC', 'SPECIALIZED', 'ATLAS', 'ANGELS')),
  sub_unit text NOT NULL DEFAULT '',
  status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED')),
  one_time_code text NOT NULL DEFAULT '',
  code_generated_at timestamptz,
  code_used_at timestamptz,
  reviewed_by text NOT NULL DEFAULT '',
  reviewed_at timestamptz,
  review_notes text NOT NULL DEFAULT '',
  status_history jsonb NOT NULL DEFAULT '[]'::jsonb,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (user_id, organization_id, track_key, sub_unit)
);

ALTER TABLE public.user_organization_memberships
  ADD COLUMN IF NOT EXISTS one_time_code text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS code_generated_at timestamptz,
  ADD COLUMN IF NOT EXISTS code_used_at timestamptz,
  ADD COLUMN IF NOT EXISTS reviewed_by text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS reviewed_at timestamptz,
  ADD COLUMN IF NOT EXISTS review_notes text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS status_history jsonb NOT NULL DEFAULT '[]'::jsonb;

ALTER TABLE public.user_organization_memberships
  DROP CONSTRAINT IF EXISTS user_organization_memberships_status_check;
ALTER TABLE public.user_organization_memberships
  ADD CONSTRAINT user_organization_memberships_status_check CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED'));

-- Anti-escalation trigger: regular users cannot self-approve organization memberships
CREATE OR REPLACE FUNCTION public.btmo_prevent_membership_self_approval()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
  IF current_user IN ('anon', 'authenticated') AND NOT public.btmo_is_editor() THEN
    IF NEW.status IS DISTINCT FROM OLD.status THEN
      RAISE EXCEPTION 'Unauthorized membership status modification';
    END IF;
  END IF;
  RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_user_org_memberships_no_self_approve ON public.user_organization_memberships;
CREATE TRIGGER trg_user_org_memberships_no_self_approve
  BEFORE UPDATE ON public.user_organization_memberships
  FOR EACH ROW EXECUTE FUNCTION public.btmo_prevent_membership_self_approval();

CREATE TABLE IF NOT EXISTS public.password_recovery_requests (
  id text PRIMARY KEY,
  phone text NOT NULL CHECK (char_length(phone) BETWEEN 10 AND 20),
  status text NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'DISPATCHED', 'COMPLETED', 'FAILED')),
  provider_ref text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

-- 4. CMS Content Tables (Controlled via In-App Admin Dashboard) ---------------

CREATE TABLE IF NOT EXISTS public.categories (
  id text PRIMARY KEY,
  parent_id text NOT NULL DEFAULT '',
  section_type text NOT NULL DEFAULT 'CUSTOM',
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 120),
  slug text NOT NULL DEFAULT '',
  description text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.pages (
  id text PRIMARY KEY,
  category_id text NOT NULL REFERENCES public.categories(id) ON DELETE RESTRICT,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  content text NOT NULL DEFAULT '',
  cover_image text NOT NULL DEFAULT '',
  status text NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED', 'DRAFT', 'DISABLED')),
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.media_items (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  description text NOT NULL DEFAULT '',
  media_type text NOT NULL DEFAULT 'APARAT' CHECK (media_type IN ('APARAT', 'VIDEO', 'IMAGE', 'BANNER', 'AUDIO')),
  source_url text NOT NULL DEFAULT '',
  embed_url text NOT NULL DEFAULT '',
  thumbnail_url text NOT NULL DEFAULT '',
  duration text NOT NULL DEFAULT '',
  category_id text REFERENCES public.categories(id) ON DELETE SET NULL,
  source_section text NOT NULL DEFAULT '',
  instrument_tag text NOT NULL DEFAULT '',
  genre_tag text NOT NULL DEFAULT '',
  view_count integer NOT NULL DEFAULT 0 CHECK (view_count >= 0),
  approved boolean NOT NULL DEFAULT true,
  featured boolean NOT NULL DEFAULT false,
  active boolean NOT NULL DEFAULT true,
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.media_items
  DROP CONSTRAINT IF EXISTS media_items_media_type_check;
ALTER TABLE public.media_items
  ADD CONSTRAINT media_items_media_type_check CHECK (media_type IN ('APARAT', 'VIDEO', 'IMAGE', 'BANNER', 'AUDIO'));

CREATE TABLE IF NOT EXISTS public.external_links (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  url text NOT NULL CHECK (char_length(url) BETWEEN 1 AND 800),
  link_type text NOT NULL DEFAULT 'WEBSITE',
  description text NOT NULL DEFAULT '',
  category_id text REFERENCES public.categories(id) ON DELETE SET NULL,
  image_url text NOT NULL DEFAULT '',
  open_mode text NOT NULL DEFAULT 'IN_APP' CHECK (open_mode IN ('IN_APP', 'EXTERNAL')),
  publish_date text NOT NULL DEFAULT '',
  expires_at text NOT NULL DEFAULT '',
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.events (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  subtitle text NOT NULL DEFAULT '',
  short_description text NOT NULL DEFAULT '',
  description text NOT NULL DEFAULT '',
  category_id text NOT NULL DEFAULT 'cat_music_nights',
  organizer_name text NOT NULL DEFAULT '',
  organizing_group text NOT NULL DEFAULT '',
  location text NOT NULL DEFAULT '',
  date_text text NOT NULL DEFAULT '',
  time_text text NOT NULL DEFAULT '',
  start_date_text text NOT NULL DEFAULT '',
  start_time_text text NOT NULL DEFAULT '',
  end_date_text text NOT NULL DEFAULT '',
  end_time_text text NOT NULL DEFAULT '',
  start_epoch_ms bigint NOT NULL DEFAULT 0,
  end_epoch_ms bigint NOT NULL DEFAULT 0,
  timezone_id text NOT NULL DEFAULT 'Asia/Tehran',
  publish_at_epoch_ms bigint NOT NULL DEFAULT 0,
  venue_name text NOT NULL DEFAULT '',
  city text NOT NULL DEFAULT 'کرمانشاه',
  full_address text NOT NULL DEFAULT '',
  venue_notes text NOT NULL DEFAULT '',
  map_url text NOT NULL DEFAULT '',
  organizer_phone text NOT NULL DEFAULT '',
  support_phone text NOT NULL DEFAULT '',
  artists_summary text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  gallery_images jsonb NOT NULL DEFAULT '[]'::jsonb,
  registration_link text NOT NULL DEFAULT '',
  ticket_url text NOT NULL DEFAULT '',
  website_url text NOT NULL DEFAULT '',
  video_link text NOT NULL DEFAULT '',
  capacity_text text NOT NULL DEFAULT '',
  attendance_conditions text NOT NULL DEFAULT '',
  registration_enabled boolean NOT NULL DEFAULT true,
  participant_form_hint text NOT NULL DEFAULT '',
  spectator_form_hint text NOT NULL DEFAULT '',
  organization_id text NOT NULL DEFAULT '',
  priority_order integer NOT NULL DEFAULT 0,
  featured_on_home boolean NOT NULL DEFAULT false,
  created_by text NOT NULL DEFAULT '',
  updated_by text NOT NULL DEFAULT '',
  status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'DRAFT', 'SCHEDULED', 'PUBLISHED', 'ONGOING', 'ENDED', 'CANCELLED', 'ARCHIVED')),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.workshops (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  instructor text NOT NULL DEFAULT '',
  free boolean NOT NULL DEFAULT true,
  price_text text NOT NULL DEFAULT '',
  date_text text NOT NULL DEFAULT '',
  time_text text NOT NULL DEFAULT '',
  location text NOT NULL DEFAULT '',
  conditions text NOT NULL DEFAULT '',
  description text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  registration_link text NOT NULL DEFAULT '',
  linked_event_id text NOT NULL DEFAULT '',
  capacity text NOT NULL DEFAULT '',
  category_key text NOT NULL DEFAULT '',
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.workshops
  ADD COLUMN IF NOT EXISTS linked_event_id text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS capacity text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS category_key text NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS public.artists (
  id text PRIMARY KEY,
  category_id text NOT NULL REFERENCES public.categories(id) ON DELETE RESTRICT,
  name text NOT NULL CHECK (char_length(name) BETWEEN 1 AND 120),
  instrument text NOT NULL CHECK (char_length(instrument) BETWEEN 1 AND 120),
  biography text NOT NULL DEFAULT '',
  resume text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  aparat_link text NOT NULL DEFAULT '',
  social_links text NOT NULL DEFAULT '',
  contact_info text NOT NULL DEFAULT '',
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.venues (
  id text PRIMARY KEY,
  venue_type text NOT NULL DEFAULT 'HALL' CHECK (venue_type IN ('HALL', 'CLUB', 'SOCIETY', 'HOUSE')),
  genre_key text NOT NULL DEFAULT 'intro',
  name text NOT NULL CHECK (char_length(name) BETWEEN 1 AND 160),
  activity_type text NOT NULL DEFAULT '',
  address text NOT NULL DEFAULT '',
  phone text NOT NULL DEFAULT '',
  capacity text NOT NULL DEFAULT '',
  styles text NOT NULL DEFAULT '',
  upcoming_programs text NOT NULL DEFAULT '',
  description text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  registration_link text NOT NULL DEFAULT '',
  reservation_link text NOT NULL DEFAULT '',
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.venues
  DROP CONSTRAINT IF EXISTS venues_venue_type_check;
ALTER TABLE public.venues
  ADD CONSTRAINT venues_venue_type_check CHECK (venue_type IN ('HALL', 'CLUB', 'SOCIETY', 'HOUSE'));

CREATE TABLE IF NOT EXISTS public.campaigns (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  color_category text NOT NULL DEFAULT 'RED' CHECK (color_category IN ('RED', 'DARK', 'BLUE', 'GREEN')),
  oun_ba_man boolean NOT NULL DEFAULT false,
  summary text NOT NULL DEFAULT '',
  description text NOT NULL DEFAULT '',
  goals text NOT NULL DEFAULT '',
  conditions text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  start_date text NOT NULL DEFAULT '',
  end_date text NOT NULL DEFAULT '',
  registration_link text NOT NULL DEFAULT '',
  participation_link text NOT NULL DEFAULT '',
  contact_info text NOT NULL DEFAULT '',
  status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.stores (
  id text PRIMARY KEY,
  name text NOT NULL CHECK (char_length(name) BETWEEN 1 AND 160),
  description text NOT NULL DEFAULT '',
  logo_url text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  address text NOT NULL DEFAULT '',
  phone text NOT NULL DEFAULT '',
  products text NOT NULL DEFAULT '',
  services text NOT NULL DEFAULT '',
  website text NOT NULL DEFAULT '',
  social_links text NOT NULL DEFAULT '',
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.contact_settings (
  id text PRIMARY KEY DEFAULT 'default' CHECK (id = 'default'),
  academy_name text NOT NULL DEFAULT 'BTMO | تشکل‌های جامعه موسیقی کرمانشاه',
  teacher_name text NOT NULL DEFAULT '',
  primary_phone text NOT NULL DEFAULT '+989183596901',
  support_text text NOT NULL DEFAULT 'هرجا سؤال یا مشکلی داشتید، با ما تماس بگیرید.',
  about_text text NOT NULL DEFAULT '',
  working_hours text NOT NULL DEFAULT '',
  address text NOT NULL DEFAULT 'کرمانشاه',
  social_links text NOT NULL DEFAULT '',
  updated_at timestamptz NOT NULL DEFAULT now()
);

-- 5. User Requests, Ambassador Referrals, Chat & Group Productions ------------

CREATE TABLE IF NOT EXISTS public.user_requests (
  id text PRIMARY KEY,
  user_id text NOT NULL REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  user_name text NOT NULL CHECK (char_length(user_name) BETWEEN 1 AND 120),
  phone text NOT NULL CHECK (char_length(phone) BETWEEN 3 AND 40),
  request_type text NOT NULL,
  target_title text NOT NULL DEFAULT '',
  description text NOT NULL CHECK (char_length(description) BETWEEN 1 AND 4000),
  organization_id text REFERENCES public.organizations(id) ON DELETE SET NULL,
  participant_role text NOT NULL DEFAULT '',
  instrument text NOT NULL DEFAULT '',
  ambassador_id text REFERENCES public.btmo_users(id) ON DELETE SET NULL,
  ambassador_name text NOT NULL DEFAULT '',
  status text NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'REVIEWED', 'REVIEWING', 'NEEDS_INFO', 'APPROVED', 'REJECTED', 'SUSPENDED', 'RESOLVED', 'CLOSED')),
  assigned_to text NOT NULL DEFAULT '',
  review_notes text NOT NULL DEFAULT '',
  one_time_code text NOT NULL DEFAULT '',
  code_generated_at timestamptz,
  code_used_at timestamptz,
  reviewed_by text NOT NULL DEFAULT '',
  reviewed_at timestamptz,
  status_history jsonb NOT NULL DEFAULT '[]'::jsonb,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.user_requests
  ADD COLUMN IF NOT EXISTS assigned_to text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS review_notes text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS one_time_code text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS code_generated_at timestamptz,
  ADD COLUMN IF NOT EXISTS code_used_at timestamptz,
  ADD COLUMN IF NOT EXISTS reviewed_by text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS reviewed_at timestamptz,
  ADD COLUMN IF NOT EXISTS status_history jsonb NOT NULL DEFAULT '[]'::jsonb;

ALTER TABLE public.user_requests
  DROP CONSTRAINT IF EXISTS user_requests_status_check;
ALTER TABLE public.user_requests
  ADD CONSTRAINT user_requests_status_check CHECK (status IN (
    'NEW', 'REVIEWED', 'REVIEWING', 'NEEDS_INFO',
    'APPROVED', 'REJECTED', 'SUSPENDED', 'RESOLVED', 'CLOSED'
  ));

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
    'STUDENT_ONBOARDING', 'CHAIR_PROPOSAL', 'CHAIR_REGISTRATION', 'GENERAL'
  ));

CREATE TABLE IF NOT EXISTS public.chat_rooms (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  room_type text NOT NULL DEFAULT 'HOUSE' CHECK (room_type IN ('HOUSE', 'CLUB', 'GROUP', 'DIRECT')),
  scope_key text NOT NULL DEFAULT '',
  member_ids text[] NOT NULL DEFAULT ARRAY[]::text[],
  created_by text NOT NULL DEFAULT 'system',
  description text NOT NULL DEFAULT '',
  allow_media boolean NOT NULL DEFAULT true,
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.chat_rooms
  ADD COLUMN IF NOT EXISTS description text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS allow_media boolean NOT NULL DEFAULT true;

CREATE TABLE IF NOT EXISTS public.chat_messages (
  id text PRIMARY KEY,
  room_id text NOT NULL REFERENCES public.chat_rooms(id) ON DELETE CASCADE,
  sender_id text NOT NULL,
  sender_name text NOT NULL,
  sender_role text NOT NULL DEFAULT 'USER',
  message_type text NOT NULL DEFAULT 'TEXT',
  text text NOT NULL DEFAULT '',
  attachment_url text NOT NULL DEFAULT '',
  shared_work_title text NOT NULL DEFAULT '',
  reply_to_id text NOT NULL DEFAULT '',
  reply_preview text NOT NULL DEFAULT '',
  attachment_name text NOT NULL DEFAULT '',
  attachment_size_bytes bigint NOT NULL DEFAULT 0,
  attachment_mime text NOT NULL DEFAULT '',
  read_by text[] NOT NULL DEFAULT ARRAY[]::text[],
  created_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.chat_messages
  ADD COLUMN IF NOT EXISTS reply_to_id text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS reply_preview text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS attachment_name text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS attachment_size_bytes bigint NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS attachment_mime text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS read_by text[] NOT NULL DEFAULT ARRAY[]::text[];

ALTER TABLE public.chat_messages
  DROP CONSTRAINT IF EXISTS chat_messages_message_type_check;
ALTER TABLE public.chat_messages
  ADD CONSTRAINT chat_messages_message_type_check
  CHECK (message_type IN ('TEXT', 'IMAGE', 'AUDIO_LINK', 'VIDEO_LINK', 'WORK_SHARE', 'FILE', 'AUDIO_FILE', 'DOCUMENT'));

CREATE TABLE IF NOT EXISTS public.chat_reports (
  id text PRIMARY KEY,
  reporter_id text NOT NULL REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  reporter_name text NOT NULL,
  room_id text NOT NULL REFERENCES public.chat_rooms(id) ON DELETE CASCADE,
  message_id text NOT NULL DEFAULT '',
  reported_user_id text NOT NULL,
  reported_user_name text NOT NULL,
  reason text NOT NULL CHECK (char_length(reason) BETWEEN 3 AND 1000),
  status text NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'REVIEWED', 'RESOLVED', 'DISMISSED')),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.blocked_users (
  id text PRIMARY KEY,
  blocker_id text NOT NULL REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  blocked_user_id text NOT NULL REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  blocked_user_name text NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (blocker_id, blocked_user_id)
);

CREATE TABLE IF NOT EXISTS public.group_productions (
  id text PRIMARY KEY,
  user_id text NOT NULL REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 160),
  members_summary text NOT NULL,
  organization_id text NOT NULL REFERENCES public.organizations(id) ON DELETE RESTRICT,
  organization_title text NOT NULL,
  activity_type text NOT NULL,
  genre text NOT NULL,
  needed_instruments text NOT NULL DEFAULT '',
  project_details text NOT NULL,
  rehearsal_venue text NOT NULL DEFAULT '',
  status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'COMPLETED')),
  admin_note text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

-- Indexes for fast queries & filtering
CREATE INDEX IF NOT EXISTS idx_btmo_users_phone ON public.btmo_users(phone);
CREATE INDEX IF NOT EXISTS idx_btmo_users_org ON public.btmo_users(organization_id);
CREATE INDEX IF NOT EXISTS idx_org_memberships_user ON public.user_organization_memberships(user_id);
CREATE INDEX IF NOT EXISTS idx_org_memberships_org ON public.user_organization_memberships(organization_id);
CREATE INDEX IF NOT EXISTS idx_requests_user ON public.user_requests(user_id);
CREATE INDEX IF NOT EXISTS idx_requests_ambassador ON public.user_requests(ambassador_id);
CREATE INDEX IF NOT EXISTS idx_chat_messages_room_time ON public.chat_messages(room_id, created_at);
CREATE INDEX IF NOT EXISTS idx_media_active_approved ON public.media_items(active, approved, sort_order);

-- 6. Enable Row Level Security (RLS) on ALL tables -----------------------------

ALTER TABLE public.organizations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.houses ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.clubs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.floors ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.positions_config ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.social_links ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.btmo_users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.btmo_user_credentials ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.btmo_admins ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.admin_audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.btmo_system_state ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_club_memberships ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_rule_consents ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_organization_memberships ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.password_recovery_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.media_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.external_links ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.workshops ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.artists ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.venues ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.campaigns ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.stores ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.contact_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.chat_rooms ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.chat_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.chat_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.blocked_users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.group_productions ENABLE ROW LEVEL SECURITY;

-- Note: btmo_user_credentials, btmo_admins, btmo_system_state, and password_recovery_requests
-- intentionally have ZERO policies for anon/authenticated (server-side secret key only).

-- 7. RLS Policies: Users & Private Records ------------------------------------

DROP POLICY IF EXISTS btmo_users_select_own_or_admin ON public.btmo_users;
CREATE POLICY btmo_users_select_own_or_admin ON public.btmo_users
  FOR SELECT TO authenticated
  USING (id = public.btmo_actor_id() OR public.btmo_is_admin());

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

DROP POLICY IF EXISTS btmo_users_update_own_or_admin ON public.btmo_users;
CREATE POLICY btmo_users_update_own_or_admin ON public.btmo_users
  FOR UPDATE TO authenticated
  USING (id = public.btmo_actor_id() OR public.btmo_is_admin())
  WITH CHECK (id = public.btmo_actor_id() OR public.btmo_is_admin());

DROP POLICY IF EXISTS club_memberships_own_all ON public.user_club_memberships;
CREATE POLICY club_memberships_own_all ON public.user_club_memberships
  FOR ALL TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_admin())
  WITH CHECK (user_id = public.btmo_actor_id() OR public.btmo_is_admin());

DROP POLICY IF EXISTS rule_consents_own_or_editor ON public.user_rule_consents;
CREATE POLICY rule_consents_own_or_editor ON public.user_rule_consents
  FOR ALL TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_editor())
  WITH CHECK (user_id = public.btmo_actor_id());

DROP POLICY IF EXISTS org_memberships_select_own_or_editor ON public.user_organization_memberships;
CREATE POLICY org_memberships_select_own_or_editor ON public.user_organization_memberships
  FOR SELECT TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_editor());

DROP POLICY IF EXISTS org_memberships_insert_own_pending ON public.user_organization_memberships;
CREATE POLICY org_memberships_insert_own_pending ON public.user_organization_memberships
  FOR INSERT TO authenticated
  WITH CHECK (
    (user_id = public.btmo_actor_id() AND status = 'PENDING')
    OR public.btmo_is_editor()
  );

DROP POLICY IF EXISTS org_memberships_update_editor ON public.user_organization_memberships;
CREATE POLICY org_memberships_update_editor ON public.user_organization_memberships
  FOR UPDATE TO authenticated
  USING (public.btmo_is_editor())
  WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS org_memberships_delete_own_or_editor ON public.user_organization_memberships;
DROP POLICY IF EXISTS org_memberships_no_delete ON public.user_organization_memberships;
CREATE POLICY org_memberships_no_delete ON public.user_organization_memberships
  FOR DELETE TO authenticated
  USING (false);

DROP POLICY IF EXISTS user_requests_select_scoped ON public.user_requests;
CREATE POLICY user_requests_select_scoped ON public.user_requests
  FOR SELECT TO authenticated
  USING (
    user_id = public.btmo_actor_id()
    OR ambassador_id = public.btmo_actor_id()
    OR public.btmo_is_editor()
  );

DROP POLICY IF EXISTS user_requests_insert_own ON public.user_requests;
CREATE POLICY user_requests_insert_own ON public.user_requests
  FOR INSERT TO authenticated
  WITH CHECK (
    (user_id = public.btmo_actor_id() OR ambassador_id = public.btmo_actor_id())
    AND status = 'NEW'
  );

DROP POLICY IF EXISTS user_requests_update_editor ON public.user_requests;
CREATE POLICY user_requests_update_editor ON public.user_requests
  FOR UPDATE TO authenticated
  USING (public.btmo_is_editor())
  WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS user_requests_no_delete ON public.user_requests;
CREATE POLICY user_requests_no_delete ON public.user_requests
  FOR DELETE TO authenticated
  USING (false);

-- Room membership & moderated-report access helper (prevents arbitrary DM snooping)
CREATE OR REPLACE FUNCTION public.btmo_can_access_room(p_room_id text)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT EXISTS (
    SELECT 1 FROM public.chat_rooms r
    WHERE r.id = p_room_id
      AND (
        (r.active = true AND r.room_type IN ('HOUSE', 'CLUB'))
        OR (r.room_type = 'MANAGEMENT' AND public.btmo_is_admin())
        OR (
          r.room_type = 'TEAM_FORUM'
          AND (
            public.btmo_is_admin()
            OR public.btmo_actor_role() = 'AMBASSADOR'
            OR EXISTS (
              SELECT 1 FROM public.btmo_system_state s
              WHERE s.key = 'mok_team_forum_access'
                AND (s.value->'authorizedUserIds') ? public.btmo_actor_id()
            )
          )
        )
        OR public.btmo_actor_id() = ANY(r.member_ids)
        OR r.created_by = public.btmo_actor_id()
        OR (
          public.btmo_is_editor()
          AND (
            r.room_type IN ('HOUSE', 'CLUB')
            OR EXISTS (SELECT 1 FROM public.chat_reports rep WHERE rep.room_id = r.id)
          )
        )
      )
  );
$$;

DROP POLICY IF EXISTS chat_rooms_select_member_or_public ON public.chat_rooms;
CREATE POLICY chat_rooms_select_member_or_public ON public.chat_rooms
  FOR SELECT TO authenticated
  USING (public.btmo_can_access_room(id));

DROP POLICY IF EXISTS chat_rooms_insert_authenticated ON public.chat_rooms;
CREATE POLICY chat_rooms_insert_authenticated ON public.chat_rooms
  FOR INSERT TO authenticated
  WITH CHECK (created_by = public.btmo_actor_id() OR public.btmo_is_editor());

DROP POLICY IF EXISTS chat_rooms_update_editor ON public.chat_rooms;
CREATE POLICY chat_rooms_update_editor ON public.chat_rooms
  FOR UPDATE TO authenticated
  USING (
    created_by = public.btmo_actor_id()
    OR public.btmo_is_admin()
    OR (public.btmo_is_editor() AND room_type IN ('HOUSE', 'CLUB'))
  )
  WITH CHECK (
    created_by = public.btmo_actor_id()
    OR public.btmo_is_admin()
    OR (public.btmo_is_editor() AND room_type IN ('HOUSE', 'CLUB'))
  );

DROP POLICY IF EXISTS chat_messages_select_scoped ON public.chat_messages;
CREATE POLICY chat_messages_select_scoped ON public.chat_messages
  FOR SELECT TO authenticated
  USING (public.btmo_can_access_room(room_id));

DROP POLICY IF EXISTS chat_messages_insert_rules_accepted ON public.chat_messages;
CREATE POLICY chat_messages_insert_rules_accepted ON public.chat_messages
  FOR INSERT TO authenticated
  WITH CHECK (
    sender_id = public.btmo_actor_id()
    AND public.btmo_can_access_room(room_id)
    AND (
      public.btmo_is_editor()
      OR EXISTS (
        SELECT 1 FROM public.btmo_users u
        WHERE u.id = public.btmo_actor_id() AND u.chat_rules_accepted = true
      )
    )
  );

DROP POLICY IF EXISTS chat_reports_select_own_or_editor ON public.chat_reports;
CREATE POLICY chat_reports_select_own_or_editor ON public.chat_reports
  FOR SELECT TO authenticated
  USING (reporter_id = public.btmo_actor_id() OR public.btmo_is_editor());

DROP POLICY IF EXISTS chat_reports_insert_own ON public.chat_reports;
CREATE POLICY chat_reports_insert_own ON public.chat_reports
  FOR INSERT TO authenticated
  WITH CHECK (reporter_id = public.btmo_actor_id() AND status = 'NEW');

DROP POLICY IF EXISTS chat_reports_update_editor ON public.chat_reports;
CREATE POLICY chat_reports_update_editor ON public.chat_reports
  FOR UPDATE TO authenticated
  USING (public.btmo_is_editor())
  WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS blocked_users_own_all ON public.blocked_users;
CREATE POLICY blocked_users_own_all ON public.blocked_users
  FOR ALL TO authenticated
  USING (blocker_id = public.btmo_actor_id())
  WITH CHECK (blocker_id = public.btmo_actor_id());

DROP POLICY IF EXISTS group_productions_select_own_or_editor ON public.group_productions;
CREATE POLICY group_productions_select_own_or_editor ON public.group_productions
  FOR SELECT TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_editor());

DROP POLICY IF EXISTS group_productions_insert_own ON public.group_productions;
CREATE POLICY group_productions_insert_own ON public.group_productions
  FOR INSERT TO authenticated
  WITH CHECK (user_id = public.btmo_actor_id() AND status = 'PENDING');

DROP POLICY IF EXISTS group_productions_update_editor ON public.group_productions;
CREATE POLICY group_productions_update_editor ON public.group_productions
  FOR UPDATE TO authenticated
  USING (public.btmo_is_editor())
  WITH CHECK (public.btmo_is_editor());

-- 8. RLS Policies: Public Read Catalogs & Editor/Admin CMS Write --------------

DROP POLICY IF EXISTS organizations_read ON public.organizations;
CREATE POLICY organizations_read ON public.organizations
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS organizations_write ON public.organizations;
CREATE POLICY organizations_write ON public.organizations
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS houses_read ON public.houses;
CREATE POLICY houses_read ON public.houses
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS houses_write ON public.houses;
CREATE POLICY houses_write ON public.houses
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS clubs_read ON public.clubs;
CREATE POLICY clubs_read ON public.clubs
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS clubs_write ON public.clubs;
CREATE POLICY clubs_write ON public.clubs
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS floors_read ON public.floors;
CREATE POLICY floors_read ON public.floors
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS floors_write ON public.floors;
CREATE POLICY floors_write ON public.floors
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS positions_config_read ON public.positions_config;
CREATE POLICY positions_config_read ON public.positions_config
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS positions_config_write ON public.positions_config;
CREATE POLICY positions_config_write ON public.positions_config
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS social_links_read ON public.social_links;
CREATE POLICY social_links_read ON public.social_links
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS social_links_write ON public.social_links;
CREATE POLICY social_links_write ON public.social_links
  FOR ALL TO authenticated
  USING (public.btmo_is_admin()) WITH CHECK (public.btmo_is_admin());

DROP POLICY IF EXISTS categories_read ON public.categories;
CREATE POLICY categories_read ON public.categories
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS categories_write ON public.categories;
CREATE POLICY categories_write ON public.categories
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS pages_read ON public.pages;
CREATE POLICY pages_read ON public.pages
  FOR SELECT TO anon, authenticated
  USING (status = 'PUBLISHED' OR public.btmo_is_editor());
DROP POLICY IF EXISTS pages_write ON public.pages;
CREATE POLICY pages_write ON public.pages
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS media_items_read ON public.media_items;
CREATE POLICY media_items_read ON public.media_items
  FOR SELECT TO anon, authenticated
  USING ((active = true AND approved = true) OR public.btmo_is_editor());
DROP POLICY IF EXISTS media_items_write ON public.media_items;
CREATE POLICY media_items_write ON public.media_items
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS external_links_read ON public.external_links;
CREATE POLICY external_links_read ON public.external_links
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS external_links_write ON public.external_links;
CREATE POLICY external_links_write ON public.external_links
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS events_read ON public.events;
CREATE POLICY events_read ON public.events
  FOR SELECT TO anon, authenticated
  USING (status = 'ACTIVE' OR public.btmo_is_editor());
DROP POLICY IF EXISTS events_write ON public.events;
CREATE POLICY events_write ON public.events
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS workshops_read ON public.workshops;
CREATE POLICY workshops_read ON public.workshops
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS workshops_write ON public.workshops;
CREATE POLICY workshops_write ON public.workshops
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS artists_read ON public.artists;
CREATE POLICY artists_read ON public.artists
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS artists_write ON public.artists;
CREATE POLICY artists_write ON public.artists
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS venues_read ON public.venues;
CREATE POLICY venues_read ON public.venues
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS venues_write ON public.venues;
CREATE POLICY venues_write ON public.venues
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS campaigns_read ON public.campaigns;
CREATE POLICY campaigns_read ON public.campaigns
  FOR SELECT TO anon, authenticated
  USING (status = 'ACTIVE' OR public.btmo_is_editor());
DROP POLICY IF EXISTS campaigns_write ON public.campaigns;
CREATE POLICY campaigns_write ON public.campaigns
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS stores_read ON public.stores;
CREATE POLICY stores_read ON public.stores
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());
DROP POLICY IF EXISTS stores_write ON public.stores;
CREATE POLICY stores_write ON public.stores
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS contact_settings_read ON public.contact_settings;
CREATE POLICY contact_settings_read ON public.contact_settings
  FOR SELECT TO anon, authenticated
  USING (id = 'default');
DROP POLICY IF EXISTS contact_settings_write ON public.contact_settings;
CREATE POLICY contact_settings_write ON public.contact_settings
  FOR ALL TO authenticated
  USING (public.btmo_is_admin()) WITH CHECK (public.btmo_is_admin());

-- 9. Supabase Storage Bucket (Images & Documents ONLY — NO Video Uploads) ----
-- Videos stay on Aparat and are embedded via Aparat links in media_items.

INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
  'btmo-media',
  'btmo-media',
  true,
  5242880,
  ARRAY['image/jpeg', 'image/png', 'image/webp', 'application/pdf']
)
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS btmo_media_public_read ON storage.objects;
CREATE POLICY btmo_media_public_read ON storage.objects
  FOR SELECT TO anon, authenticated
  USING (bucket_id = 'btmo-media');

DROP POLICY IF EXISTS btmo_media_editor_insert ON storage.objects;
CREATE POLICY btmo_media_editor_insert ON storage.objects
  FOR INSERT TO authenticated
  WITH CHECK (
    bucket_id = 'btmo-media'
    AND (
      public.btmo_is_editor()
      OR name LIKE ('chat/' || public.btmo_actor_id() || '/%')
    )
  );

DROP POLICY IF EXISTS btmo_media_editor_delete ON storage.objects;
CREATE POLICY btmo_media_editor_delete ON storage.objects
  FOR DELETE TO authenticated
  USING (
    bucket_id = 'btmo-media'
    AND (
      public.btmo_is_editor()
      OR name LIKE ('chat/' || public.btmo_actor_id() || '/%')
    )
  );

-- 10. Unified Products, Support Tickets, Notifications & Public Config -----

CREATE TABLE IF NOT EXISTS public.products (
  id text PRIMARY KEY,
  owner_type text NOT NULL DEFAULT 'STORE' CHECK (owner_type IN ('STORE', 'HOUSE', 'VENUE', 'ORG', 'EVENT')),
  owner_id text NOT NULL DEFAULT '',
  owner_title text NOT NULL DEFAULT '',
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 180),
  description text NOT NULL DEFAULT '',
  product_type text NOT NULL DEFAULT 'PHYSICAL',
  category_title text NOT NULL DEFAULT '',
  price_text text NOT NULL DEFAULT '',
  sale_status text NOT NULL DEFAULT 'AVAILABLE' CHECK (sale_status IN ('AVAILABLE', 'COMING_SOON', 'UNAVAILABLE')),
  purchase_link text NOT NULL DEFAULT '',
  image_url text NOT NULL DEFAULT '',
  media_url text NOT NULL DEFAULT '',
  related_event_id text NOT NULL DEFAULT '',
  published boolean NOT NULL DEFAULT true,
  featured_in_barg_rizan boolean NOT NULL DEFAULT false,
  showcase_category text NOT NULL DEFAULT '' CHECK (showcase_category IN ('', 'HALL', 'CLUB', 'HOUSE', 'SOCIETY')),
  showcase_rank integer NOT NULL DEFAULT 0 CHECK (showcase_rank BETWEEN 0 AND 10000),
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_products_owner ON public.products(owner_type, owner_id);
CREATE INDEX IF NOT EXISTS idx_products_barg_rizan ON public.products(featured_in_barg_rizan, showcase_category, showcase_rank);

ALTER TABLE public.products ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS products_read ON public.products;
CREATE POLICY products_read ON public.products
  FOR SELECT TO anon, authenticated
  USING ((active = true AND published = true) OR public.btmo_is_editor());

DROP POLICY IF EXISTS products_write ON public.products;
CREATE POLICY products_write ON public.products
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

CREATE TABLE IF NOT EXISTS public.support_tickets (
  id text PRIMARY KEY,
  user_id text NOT NULL REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  user_name text NOT NULL CHECK (char_length(user_name) BETWEEN 1 AND 120),
  user_phone text NOT NULL DEFAULT '',
  phone text NOT NULL DEFAULT '',
  subject text NOT NULL CHECK (char_length(subject) BETWEEN 2 AND 200),
  category text NOT NULL DEFAULT 'GENERAL',
  priority text NOT NULL DEFAULT 'NORMAL' CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
  status text NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'NEW', 'IN_PROGRESS', 'ANSWERED', 'CLOSED')),
  assigned_admin text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.support_tickets
  ADD COLUMN IF NOT EXISTS phone text NOT NULL DEFAULT '';
ALTER TABLE public.support_tickets
  DROP CONSTRAINT IF EXISTS support_tickets_priority_check;
ALTER TABLE public.support_tickets
  ADD CONSTRAINT support_tickets_priority_check CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT'));
ALTER TABLE public.support_tickets
  DROP CONSTRAINT IF EXISTS support_tickets_status_check;
ALTER TABLE public.support_tickets
  ADD CONSTRAINT support_tickets_status_check CHECK (status IN ('OPEN', 'NEW', 'IN_PROGRESS', 'ANSWERED', 'CLOSED'));

CREATE TABLE IF NOT EXISTS public.support_ticket_messages (
  id text PRIMARY KEY,
  ticket_id text NOT NULL REFERENCES public.support_tickets(id) ON DELETE CASCADE,
  sender_id text NOT NULL,
  sender_name text NOT NULL,
  sender_role text NOT NULL DEFAULT 'USER',
  is_admin boolean NOT NULL DEFAULT false,
  body text NOT NULL CHECK (char_length(body) BETWEEN 1 AND 4000),
  attachment_url text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.support_ticket_messages
  ADD COLUMN IF NOT EXISTS is_admin boolean NOT NULL DEFAULT false;

CREATE INDEX IF NOT EXISTS idx_tickets_user ON public.support_tickets(user_id, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_ticket_messages_ticket ON public.support_ticket_messages(ticket_id, created_at ASC);

ALTER TABLE public.support_tickets ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.support_ticket_messages ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS support_tickets_select ON public.support_tickets;
CREATE POLICY support_tickets_select ON public.support_tickets
  FOR SELECT TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_editor());

DROP POLICY IF EXISTS support_tickets_insert ON public.support_tickets;
CREATE POLICY support_tickets_insert ON public.support_tickets
  FOR INSERT TO authenticated
  WITH CHECK (user_id = public.btmo_actor_id() AND status IN ('OPEN', 'NEW'));

DROP POLICY IF EXISTS support_tickets_update ON public.support_tickets;
CREATE POLICY support_tickets_update ON public.support_tickets
  FOR UPDATE TO authenticated
  USING (public.btmo_is_editor() OR (user_id = public.btmo_actor_id() AND status IN ('OPEN', 'NEW', 'IN_PROGRESS', 'ANSWERED', 'CLOSED')))
  WITH CHECK (public.btmo_is_editor() OR (user_id = public.btmo_actor_id() AND status = 'CLOSED'));

DROP POLICY IF EXISTS support_ticket_messages_select ON public.support_ticket_messages;
CREATE POLICY support_ticket_messages_select ON public.support_ticket_messages
  FOR SELECT TO authenticated
  USING (
    EXISTS (
      SELECT 1 FROM public.support_tickets t
      WHERE t.id = ticket_id
        AND (t.user_id = public.btmo_actor_id() OR public.btmo_is_editor())
    )
  );

DROP POLICY IF EXISTS support_ticket_messages_insert ON public.support_ticket_messages;
CREATE POLICY support_ticket_messages_insert ON public.support_ticket_messages
  FOR INSERT TO authenticated
  WITH CHECK (
    sender_id = public.btmo_actor_id()
    AND (
      public.btmo_is_editor()
      OR EXISTS (
        SELECT 1 FROM public.support_tickets t
        WHERE t.id = ticket_id AND t.user_id = public.btmo_actor_id()
      )
    )
  );

CREATE TABLE IF NOT EXISTS public.notifications (
  id text PRIMARY KEY,
  target_user_id text,
  target_role text NOT NULL DEFAULT '',
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 180),
  body text NOT NULL DEFAULT '',
  route_key text NOT NULL DEFAULT '',
  category text NOT NULL DEFAULT 'SYSTEM',
  read_by text[] NOT NULL DEFAULT ARRAY[]::text[],
  is_read boolean NOT NULL DEFAULT false,
  created_by text NOT NULL DEFAULT 'system',
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_notifications_target ON public.notifications(target_user_id, created_at DESC);

ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS notifications_select ON public.notifications;
CREATE POLICY notifications_select ON public.notifications
  FOR SELECT TO authenticated
  USING (
    target_user_id IS NULL
    OR target_user_id = ''
    OR target_user_id = public.btmo_actor_id()
    OR public.btmo_is_admin()
  );

DROP POLICY IF EXISTS notifications_insert_editor ON public.notifications;
CREATE POLICY notifications_insert_editor ON public.notifications
  FOR INSERT TO authenticated
  WITH CHECK (public.btmo_is_editor());

CREATE OR REPLACE FUNCTION public.btmo_restrict_notification_user_update()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
  IF current_user IN ('anon', 'authenticated') AND NOT public.btmo_is_admin() THEN
    IF NEW.target_user_id IS DISTINCT FROM OLD.target_user_id
       OR NEW.target_role IS DISTINCT FROM OLD.target_role
       OR NEW.title IS DISTINCT FROM OLD.title
       OR NEW.body IS DISTINCT FROM OLD.body
       OR NEW.route_key IS DISTINCT FROM OLD.route_key
       OR NEW.category IS DISTINCT FROM OLD.category
       OR NEW.created_by IS DISTINCT FROM OLD.created_by THEN
      RAISE EXCEPTION 'Unauthorized modification of notification content';
    END IF;
  END IF;
  RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_notifications_restrict_user_update ON public.notifications;
CREATE TRIGGER trg_notifications_restrict_user_update
  BEFORE UPDATE ON public.notifications
  FOR EACH ROW EXECUTE FUNCTION public.btmo_restrict_notification_user_update();

DROP POLICY IF EXISTS notifications_update_own ON public.notifications;
CREATE POLICY notifications_update_own ON public.notifications
  FOR UPDATE TO authenticated
  USING (
    target_user_id = public.btmo_actor_id()
    OR target_user_id IS NULL
    OR target_user_id = ''
    OR public.btmo_is_admin()
  )
  WITH CHECK (
    target_user_id = public.btmo_actor_id()
    OR target_user_id IS NULL
    OR target_user_id = ''
    OR public.btmo_is_admin()
  );

-- Public read ONLY for safe non-sensitive UI config keys in btmo_system_state
DROP POLICY IF EXISTS btmo_system_state_public_config_read ON public.btmo_system_state;
CREATE POLICY btmo_system_state_public_config_read ON public.btmo_system_state
  FOR SELECT TO anon, authenticated
  USING (key IN ('oun_ba_man_config', 'registration_form_config', 'mok_notable_members', 'mok_suggestions_public', 'mok_events_display_config', 'mok_event_categories', 'mok_club_public_programs', 'mok_clinic_problems'));

DROP POLICY IF EXISTS btmo_system_state_config_write ON public.btmo_system_state;
CREATE POLICY btmo_system_state_config_write ON public.btmo_system_state
  FOR ALL TO authenticated
  USING (public.btmo_is_editor() AND key IN ('oun_ba_man_config', 'registration_form_config', 'mok_notable_members', 'mok_suggestions_public', 'mok_events_display_config', 'mok_event_categories', 'mok_club_public_programs', 'mok_clinic_problems'))
  WITH CHECK (public.btmo_is_editor() AND key IN ('oun_ba_man_config', 'registration_form_config', 'mok_notable_members', 'mok_suggestions_public', 'mok_events_display_config', 'mok_event_categories', 'mok_club_public_programs', 'mok_clinic_problems'));

-- 11. Chat File Storage Bucket (50MB Max, Non-Executable Safe Media/Docs) -----
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
  'btmo-chat-files',
  'btmo-chat-files',
  false,
  52428800,
  ARRAY[
    'image/jpeg', 'image/png', 'image/webp',
    'application/pdf', 'text/plain', 'application/zip',
    'audio/mpeg', 'audio/mp4', 'audio/wav', 'audio/ogg', 'audio/aac'
  ]
)
ON CONFLICT (id) DO UPDATE SET
  file_size_limit = EXCLUDED.file_size_limit,
  allowed_mime_types = EXCLUDED.allowed_mime_types;

DROP POLICY IF EXISTS btmo_chat_files_read ON storage.objects;
CREATE POLICY btmo_chat_files_read ON storage.objects
  FOR SELECT TO authenticated
  USING (
    bucket_id = 'btmo-chat-files'
    AND public.btmo_can_access_room(split_part(name, '/', 1))
  );

DROP POLICY IF EXISTS btmo_chat_files_insert ON storage.objects;
CREATE POLICY btmo_chat_files_insert ON storage.objects
  FOR INSERT TO authenticated
  WITH CHECK (
    bucket_id = 'btmo-chat-files'
    AND public.btmo_can_access_room(split_part(name, '/', 1))
  );

DROP POLICY IF EXISTS btmo_chat_files_delete ON storage.objects;
CREATE POLICY btmo_chat_files_delete ON storage.objects
  FOR DELETE TO authenticated
  USING (
    bucket_id = 'btmo-chat-files'
    AND (
      public.btmo_is_editor()
      OR owner = auth.uid()
    )
  );

-- 12. MOK News, Banners, Barg Rizan, Notable Members, Suggestions & Realtime --

CREATE TABLE IF NOT EXISTS public.news_posts (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 220),
  summary text NOT NULL DEFAULT '',
  body text NOT NULL DEFAULT '',
  category text NOT NULL DEFAULT 'PROGRAMS',
  publisher_name text NOT NULL DEFAULT 'روابط عمومی MOK',
  published_at_text text NOT NULL DEFAULT '',
  media_type text NOT NULL DEFAULT 'TEXT' CHECK (media_type IN ('TEXT', 'IMAGE', 'VIDEO', 'APARAT')),
  image_url text NOT NULL DEFAULT '',
  video_url text NOT NULL DEFAULT '',
  download_url text NOT NULL DEFAULT '',
  external_link text NOT NULL DEFAULT '',
  likes_count integer NOT NULL DEFAULT 0 CHECK (likes_count >= 0),
  comments_count integer NOT NULL DEFAULT 0 CHECK (comments_count >= 0),
  published boolean NOT NULL DEFAULT true,
  pinned boolean NOT NULL DEFAULT false,
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.news_comments (
  id text PRIMARY KEY,
  news_id text NOT NULL REFERENCES public.news_posts(id) ON DELETE CASCADE,
  user_id text NOT NULL,
  user_name text NOT NULL CHECK (char_length(user_name) BETWEEN 1 AND 120),
  body text NOT NULL CHECK (char_length(body) BETWEEN 1 AND 1500),
  created_at_text text NOT NULL DEFAULT 'هم‌اکنون',
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_news_posts_published ON public.news_posts(published, pinned, sort_order);
CREATE INDEX IF NOT EXISTS idx_news_comments_news ON public.news_comments(news_id, created_at DESC);

ALTER TABLE public.news_posts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.news_comments ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS news_posts_read ON public.news_posts;
CREATE POLICY news_posts_read ON public.news_posts
  FOR SELECT TO anon, authenticated
  USING (published = true OR public.btmo_is_editor());

DROP POLICY IF EXISTS news_posts_write ON public.news_posts;
CREATE POLICY news_posts_write ON public.news_posts
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS news_comments_read ON public.news_comments;
CREATE POLICY news_comments_read ON public.news_comments
  FOR SELECT TO anon, authenticated
  USING (
    EXISTS (
      SELECT 1 FROM public.news_posts p
      WHERE p.id = news_id AND (p.published = true OR public.btmo_is_editor())
    )
  );

DROP POLICY IF EXISTS news_comments_insert_own ON public.news_comments;
CREATE POLICY news_comments_insert_own ON public.news_comments
  FOR INSERT TO authenticated
  WITH CHECK (user_id = public.btmo_actor_id());

DROP POLICY IF EXISTS news_comments_delete_own_or_editor ON public.news_comments;
CREATE POLICY news_comments_delete_own_or_editor ON public.news_comments
  FOR DELETE TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_editor());

CREATE OR REPLACE FUNCTION public.mok_sync_news_comments_count()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
  IF TG_OP = 'INSERT' THEN
    UPDATE public.news_posts
      SET comments_count = comments_count + 1
      WHERE id = NEW.news_id;
    RETURN NEW;
  ELSIF TG_OP = 'DELETE' THEN
    UPDATE public.news_posts
      SET comments_count = GREATEST(0, comments_count - 1)
      WHERE id = OLD.news_id;
    RETURN OLD;
  END IF;
  RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS trg_news_comments_count ON public.news_comments;
CREATE TRIGGER trg_news_comments_count
  AFTER INSERT OR DELETE ON public.news_comments
  FOR EACH ROW EXECUTE FUNCTION public.mok_sync_news_comments_count();

CREATE OR REPLACE FUNCTION public.mok_increment_news_like(p_news_id text, p_delta integer)
RETURNS integer
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_step integer;
  v_next integer;
BEGIN
  v_step := CASE WHEN p_delta >= 0 THEN 1 ELSE -1 END;
  UPDATE public.news_posts
    SET likes_count = GREATEST(0, likes_count + v_step)
    WHERE id = p_news_id AND published = true
    RETURNING likes_count INTO v_next;
  RETURN COALESCE(v_next, 0);
END;
$$;

GRANT EXECUTE ON FUNCTION public.mok_increment_news_like(text, integer) TO anon, authenticated;

CREATE TABLE IF NOT EXISTS public.internal_banners (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 180),
  subtitle text NOT NULL DEFAULT '',
  cta_label text NOT NULL DEFAULT 'مشاهده',
  placement text NOT NULL DEFAULT 'ALL',
  target_route_key text NOT NULL DEFAULT 'PROGRAMS',
  accent_color_hex bigint NOT NULL DEFAULT 4287372580,
  active boolean NOT NULL DEFAULT true,
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.internal_banners ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS internal_banners_read ON public.internal_banners;
CREATE POLICY internal_banners_read ON public.internal_banners
  FOR SELECT TO anon, authenticated
  USING (active = true OR public.btmo_is_editor());

DROP POLICY IF EXISTS internal_banners_write ON public.internal_banners;
CREATE POLICY internal_banners_write ON public.internal_banners
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

CREATE TABLE IF NOT EXISTS public.barg_rizan_entries (
  id text PRIMARY KEY,
  month_key text NOT NULL DEFAULT 'esfand_1404',
  month_title text NOT NULL DEFAULT 'اسفند ۱۴۰۴',
  is_current_month boolean NOT NULL DEFAULT true,
  performer_or_group_name text NOT NULL CHECK (char_length(performer_or_group_name) BETWEEN 1 AND 160),
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 180),
  intro text NOT NULL DEFAULT '',
  full_story text NOT NULL DEFAULT '',
  organization_title text NOT NULL DEFAULT '',
  genre_or_instrument text NOT NULL DEFAULT '',
  media_id text NOT NULL DEFAULT '',
  video_url text NOT NULL DEFAULT '',
  likes_count integer NOT NULL DEFAULT 0 CHECK (likes_count >= 0),
  comments_count integer NOT NULL DEFAULT 0 CHECK (comments_count >= 0),
  emoji_counts jsonb NOT NULL DEFAULT '{}'::jsonb,
  status text NOT NULL DEFAULT 'APPROVED' CHECK (status IN ('APPROVED', 'PENDING_CHALLENGER', 'REPLACED')),
  challenger_note text NOT NULL DEFAULT '',
  submitted_by text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.barg_rizan_comments (
  id text PRIMARY KEY,
  entry_id text NOT NULL REFERENCES public.barg_rizan_entries(id) ON DELETE CASCADE,
  user_id text NOT NULL,
  user_name text NOT NULL CHECK (char_length(user_name) BETWEEN 1 AND 120),
  body text NOT NULL CHECK (char_length(body) BETWEEN 1 AND 1000),
  created_at_text text NOT NULL DEFAULT 'هم‌اکنون',
  created_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.barg_rizan_entries ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.barg_rizan_comments ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS barg_rizan_entries_read ON public.barg_rizan_entries;
CREATE POLICY barg_rizan_entries_read ON public.barg_rizan_entries
  FOR SELECT TO anon, authenticated
  USING (status = 'APPROVED' OR submitted_by = public.btmo_actor_id() OR public.btmo_is_editor());

DROP POLICY IF EXISTS barg_rizan_entries_insert_challenger ON public.barg_rizan_entries;
CREATE POLICY barg_rizan_entries_insert_challenger ON public.barg_rizan_entries
  FOR INSERT TO authenticated
  WITH CHECK (
    public.btmo_is_editor()
    OR (submitted_by = public.btmo_actor_id() AND status = 'PENDING_CHALLENGER')
  );

DROP POLICY IF EXISTS barg_rizan_entries_write_editor ON public.barg_rizan_entries;
CREATE POLICY barg_rizan_entries_write_editor ON public.barg_rizan_entries
  FOR UPDATE TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS barg_rizan_entries_delete_editor ON public.barg_rizan_entries;
CREATE POLICY barg_rizan_entries_delete_editor ON public.barg_rizan_entries
  FOR DELETE TO authenticated
  USING (public.btmo_is_editor());

DROP POLICY IF EXISTS barg_rizan_comments_read ON public.barg_rizan_comments;
CREATE POLICY barg_rizan_comments_read ON public.barg_rizan_comments
  FOR SELECT TO anon, authenticated
  USING (true);

DROP POLICY IF EXISTS barg_rizan_comments_insert_own ON public.barg_rizan_comments;
CREATE POLICY barg_rizan_comments_insert_own ON public.barg_rizan_comments
  FOR INSERT TO authenticated
  WITH CHECK (user_id = public.btmo_actor_id());

DROP POLICY IF EXISTS barg_rizan_comments_delete_own_or_editor ON public.barg_rizan_comments;
CREATE POLICY barg_rizan_comments_delete_own_or_editor ON public.barg_rizan_comments
  FOR DELETE TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_editor());

CREATE TABLE IF NOT EXISTS public.notable_members (
  id text PRIMARY KEY,
  full_name text NOT NULL CHECK (char_length(full_name) BETWEEN 1 AND 160),
  title_or_role text NOT NULL CHECK (char_length(title_or_role) BETWEEN 1 AND 200),
  sector text NOT NULL DEFAULT 'GOLDEN_ANGELS' CHECK (sector IN ('GOLDEN_ANGELS', 'CLUB', 'HALL', 'ATLAS')),
  organization_or_group text NOT NULL DEFAULT '',
  instrument_or_specialty text NOT NULL DEFAULT '',
  achievement_quote text NOT NULL DEFAULT '',
  story text NOT NULL DEFAULT '',
  photo_url text NOT NULL DEFAULT '',
  edition_title text NOT NULL DEFAULT 'ویژه‌نامه افتخار MOK',
  featured boolean NOT NULL DEFAULT false,
  published boolean NOT NULL DEFAULT true,
  sort_order integer NOT NULL DEFAULT 0 CHECK (sort_order BETWEEN 0 AND 10000),
  created_at_text text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_notable_members_sector ON public.notable_members(sector, published, featured, sort_order);

ALTER TABLE public.notable_members ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS notable_members_read ON public.notable_members;
CREATE POLICY notable_members_read ON public.notable_members
  FOR SELECT TO anon, authenticated
  USING (published = true OR public.btmo_is_editor());

DROP POLICY IF EXISTS notable_members_write ON public.notable_members;
CREATE POLICY notable_members_write ON public.notable_members
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

CREATE TABLE IF NOT EXISTS public.suggestions (
  id text PRIMARY KEY,
  user_id text NOT NULL,
  author_name text NOT NULL CHECK (char_length(author_name) BETWEEN 1 AND 120),
  author_phone text NOT NULL DEFAULT '',
  title text NOT NULL CHECK (char_length(title) BETWEEN 3 AND 200),
  category text NOT NULL DEFAULT 'PLATFORM_UX' CHECK (category IN ('PLATFORM_UX', 'NEW_ORG_OR_EVENT', 'EDUCATION_WORKSHOP', 'COMMUNITY_CLUBS', 'OTHER')),
  description text NOT NULL CHECK (char_length(description) BETWEEN 5 AND 4000),
  status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'REVIEWED', 'ACCEPTED', 'IMPLEMENTED', 'ARCHIVED')),
  admin_response text NOT NULL DEFAULT '',
  is_public_featured boolean NOT NULL DEFAULT false,
  created_at_text text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_suggestions_user ON public.suggestions(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_suggestions_public ON public.suggestions(is_public_featured, status, created_at DESC);

ALTER TABLE public.suggestions ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS suggestions_select_scoped ON public.suggestions;
CREATE POLICY suggestions_select_scoped ON public.suggestions
  FOR SELECT TO anon, authenticated
  USING (
    is_public_featured = true
    OR user_id = public.btmo_actor_id()
    OR public.btmo_is_editor()
  );

DROP POLICY IF EXISTS suggestions_insert_own ON public.suggestions;
CREATE POLICY suggestions_insert_own ON public.suggestions
  FOR INSERT TO authenticated
  WITH CHECK (
    user_id = public.btmo_actor_id()
    AND status = 'PENDING'
    AND is_public_featured = false
  );

DROP POLICY IF EXISTS suggestions_update_editor ON public.suggestions;
CREATE POLICY suggestions_update_editor ON public.suggestions
  FOR UPDATE TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS suggestions_delete_editor ON public.suggestions;
CREATE POLICY suggestions_delete_editor ON public.suggestions
  FOR DELETE TO authenticated
  USING (public.btmo_is_editor());

-- 13. Event Countdown Timers & Free-Thinking Chairs --------------------------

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

-- Phase 7 Unified Events, Event Categories, Countdown Fields & Server Clock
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

-- Updated-at triggers for new MOK tables
DO $$
DECLARE tbl text;
BEGIN
  FOREACH tbl IN ARRAY ARRAY['news_posts', 'internal_banners', 'barg_rizan_entries', 'notable_members', 'suggestions', 'event_countdown_timers', 'free_thinking_chairs', 'chair_registrations', 'event_categories', 'events'] LOOP
    EXECUTE format('DROP TRIGGER IF EXISTS trg_%I_updated_at ON public.%I;', tbl, tbl);
    EXECUTE format('CREATE TRIGGER trg_%I_updated_at BEFORE UPDATE ON public.%I FOR EACH ROW EXECUTE FUNCTION public.btmo_set_updated_at();', tbl, tbl);
  END LOOP;
END $$;

-- Idempotent Realtime publication registration for live chat, notifications, tickets, news & Phase 6/7
DO $$
DECLARE rt_table text;
BEGIN
  IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
    FOREACH rt_table IN ARRAY ARRAY['chat_messages', 'notifications', 'support_tickets', 'support_ticket_messages', 'news_posts', 'news_comments', 'suggestions', 'event_countdown_timers', 'free_thinking_chairs', 'chair_registrations', 'events', 'event_categories'] LOOP
      BEGIN
        EXECUTE format('ALTER PUBLICATION supabase_realtime ADD TABLE public.%I;', rt_table);
      EXCEPTION WHEN duplicate_object THEN
        NULL;
      END;
    END LOOP;
  END IF;
END $$;

-- Private Support Ticket Files Storage Bucket
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
  'btmo-support-files',
  'btmo-support-files',
  false,
  15728640,
  ARRAY[
    'image/jpeg', 'image/png', 'image/webp',
    'application/pdf',
    'audio/mpeg', 'audio/mp4', 'audio/wav', 'audio/ogg', 'audio/aac'
  ]
)
ON CONFLICT (id) DO UPDATE SET
  public = false,
  file_size_limit = EXCLUDED.file_size_limit,
  allowed_mime_types = EXCLUDED.allowed_mime_types;

DROP POLICY IF EXISTS btmo_support_files_read ON storage.objects;
CREATE POLICY btmo_support_files_read ON storage.objects
  FOR SELECT TO authenticated
  USING (
    bucket_id = 'btmo-support-files'
    AND (
      public.btmo_is_admin()
      OR EXISTS (
        SELECT 1 FROM public.support_tickets t
        WHERE t.id = split_part(name, '/', 1)
          AND t.user_id = public.btmo_actor_id()
      )
    )
  );

DROP POLICY IF EXISTS btmo_support_files_insert ON storage.objects;
CREATE POLICY btmo_support_files_insert ON storage.objects
  FOR INSERT TO authenticated
  WITH CHECK (
    bucket_id = 'btmo-support-files'
    AND (
      public.btmo_is_admin()
      OR EXISTS (
        SELECT 1 FROM public.support_tickets t
        WHERE t.id = split_part(name, '/', 1)
          AND t.user_id = public.btmo_actor_id()
      )
    )
  );

DROP POLICY IF EXISTS btmo_support_files_delete ON storage.objects;
CREATE POLICY btmo_support_files_delete ON storage.objects
  FOR DELETE TO authenticated
  USING (
    bucket_id = 'btmo-support-files'
    AND public.btmo_is_admin()
  );

-- 14. Account Recovery Security, Section Memberships & Live Audio Rooms --------

CREATE TABLE IF NOT EXISTS public.recovery_attempts (
  id text PRIMARY KEY,
  attempt_key text NOT NULL UNIQUE,
  phone_hash text NOT NULL DEFAULT '',
  client_ip text NOT NULL DEFAULT '',
  failed_count integer NOT NULL DEFAULT 0 CHECK (failed_count >= 0),
  suspicious_score integer NOT NULL DEFAULT 0 CHECK (suspicious_score >= 0),
  locked_until_ms bigint NOT NULL DEFAULT 0,
  last_attempt_ms bigint NOT NULL DEFAULT 0,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.recovery_audit_logs (
  id text PRIMARY KEY,
  user_id text NOT NULL DEFAULT '',
  phone text NOT NULL DEFAULT '',
  event_type text NOT NULL CHECK (event_type IN (
    'VERIFY_SUCCESS', 'VERIFY_FAILED', 'STEP_UP_REQUIRED', 'STEP_UP_FAILED',
    'TEMP_BLOCKED', 'IDENTITY_CHANGE_REQUESTED', 'IDENTITY_CHANGE_APPROVED', 'IDENTITY_CHANGE_REJECTED'
  )),
  client_ip text NOT NULL DEFAULT '',
  device_hint text NOT NULL DEFAULT '',
  details jsonb NOT NULL DEFAULT '{}'::jsonb,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.identity_change_requests (
  id text PRIMARY KEY,
  current_phone text NOT NULL CHECK (char_length(current_phone) BETWEEN 3 AND 40),
  new_phone text NOT NULL CHECK (char_length(new_phone) BETWEEN 3 AND 40),
  claimed_full_name text NOT NULL CHECK (char_length(claimed_full_name) BETWEEN 2 AND 160),
  reason text NOT NULL CHECK (char_length(reason) BETWEEN 5 AND 2000),
  evidence_note text NOT NULL DEFAULT '',
  status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'NEEDS_VERIFICATION')),
  resolved_user_id text NOT NULL DEFAULT '',
  reviewed_by text NOT NULL DEFAULT '',
  reviewed_at timestamptz,
  admin_note text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.section_memberships (
  id text PRIMARY KEY,
  user_id text NOT NULL REFERENCES public.btmo_users(id) ON DELETE CASCADE,
  section_type text NOT NULL CHECK (section_type IN ('HALL', 'CLUB', 'HOUSE', 'ORGANIZATION')),
  section_id text NOT NULL CHECK (char_length(section_id) BETWEEN 1 AND 128),
  section_title text NOT NULL DEFAULT '',
  track_key text NOT NULL DEFAULT 'PUBLIC',
  sub_unit text NOT NULL DEFAULT '',
  status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'UNDER_REVIEW', 'ACTIVE', 'SUSPENDED', 'REJECTED', 'REVOKED')),
  request_note text NOT NULL DEFAULT '',
  admin_note text NOT NULL DEFAULT '',
  reviewed_by text NOT NULL DEFAULT '',
  reviewed_at timestamptz,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (user_id, section_type, section_id)
);

CREATE INDEX IF NOT EXISTS idx_section_memberships_section
  ON public.section_memberships(section_type, section_id, status, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_section_memberships_user
  ON public.section_memberships(user_id, section_type, status);

CREATE TABLE IF NOT EXISTS public.section_membership_audit_logs (
  id text PRIMARY KEY,
  membership_id text NOT NULL,
  user_id text NOT NULL,
  section_type text NOT NULL CHECK (section_type IN ('HALL', 'CLUB', 'HOUSE', 'ORGANIZATION')),
  section_id text NOT NULL,
  actor_username text NOT NULL,
  actor_role text NOT NULL DEFAULT '',
  action text NOT NULL CHECK (action IN ('REQUEST', 'APPROVE', 'REJECT', 'REVOKE', 'REVIEW', 'SUSPEND')),
  previous_status text NOT NULL DEFAULT '',
  new_status text NOT NULL,
  note text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_section_membership_audit_section
  ON public.section_membership_audit_logs(section_type, section_id, created_at DESC);

CREATE TABLE IF NOT EXISTS public.audio_rooms (
  id text PRIMARY KEY,
  title text NOT NULL CHECK (char_length(title) BETWEEN 1 AND 180),
  description text NOT NULL DEFAULT '',
  section_type text NOT NULL CHECK (section_type IN ('HALL', 'CLUB', 'HOUSE', 'ORGANIZATION', 'GENERAL')),
  section_id text NOT NULL DEFAULT '',
  section_title text NOT NULL DEFAULT '',
  access_level text NOT NULL DEFAULT 'PUBLIC' CHECK (access_level IN ('PUBLIC', 'PRIVATE', 'ADMINISTRATIVE')),
  status text NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ENDED')),
  owner_user_id text NOT NULL,
  owner_name text NOT NULL DEFAULT '',
  sfu_room_name text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now(),
  ended_at timestamptz,
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_audio_rooms_section
  ON public.audio_rooms(section_type, section_id, status, created_at DESC);

CREATE TABLE IF NOT EXISTS public.audio_room_participants (
  id text PRIMARY KEY,
  room_id text NOT NULL REFERENCES public.audio_rooms(id) ON DELETE CASCADE,
  user_id text NOT NULL,
  display_name text NOT NULL DEFAULT '',
  user_role text NOT NULL DEFAULT 'USER',
  room_role text NOT NULL DEFAULT 'LISTENER' CHECK (room_role IN ('OWNER', 'MODERATOR', 'SPEAKER', 'LISTENER')),
  can_speak boolean NOT NULL DEFAULT false,
  is_mic_on boolean NOT NULL DEFAULT false,
  is_server_muted boolean NOT NULL DEFAULT false,
  hand_raised boolean NOT NULL DEFAULT false,
  hand_raised_at timestamptz,
  is_kicked boolean NOT NULL DEFAULT false,
  connection_state text NOT NULL DEFAULT 'CONNECTED',
  joined_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (room_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_audio_room_participants_room
  ON public.audio_room_participants(room_id, is_kicked, can_speak, joined_at);

ALTER TABLE public.recovery_attempts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.recovery_audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.identity_change_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.section_memberships ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.section_membership_audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.audio_rooms ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.audio_room_participants ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS section_memberships_select ON public.section_memberships;
CREATE POLICY section_memberships_select ON public.section_memberships
  FOR SELECT TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_editor());

DROP POLICY IF EXISTS section_memberships_insert_own ON public.section_memberships;
CREATE POLICY section_memberships_insert_own ON public.section_memberships
  FOR INSERT TO authenticated
  WITH CHECK (user_id = public.btmo_actor_id() AND status = 'PENDING');

DROP POLICY IF EXISTS section_memberships_update_editor ON public.section_memberships;
CREATE POLICY section_memberships_update_editor ON public.section_memberships
  FOR UPDATE TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS section_membership_audit_select ON public.section_membership_audit_logs;
CREATE POLICY section_membership_audit_select ON public.section_membership_audit_logs
  FOR SELECT TO authenticated
  USING (user_id = public.btmo_actor_id() OR public.btmo_is_editor());

DROP POLICY IF EXISTS audio_rooms_select ON public.audio_rooms;
CREATE POLICY audio_rooms_select ON public.audio_rooms
  FOR SELECT TO anon, authenticated
  USING (access_level = 'PUBLIC' OR public.btmo_is_editor() OR owner_user_id = public.btmo_actor_id());

DROP POLICY IF EXISTS audio_rooms_write_editor ON public.audio_rooms;
CREATE POLICY audio_rooms_write_editor ON public.audio_rooms
  FOR ALL TO authenticated
  USING (public.btmo_is_editor()) WITH CHECK (public.btmo_is_editor());

DROP POLICY IF EXISTS audio_room_participants_select ON public.audio_room_participants;
CREATE POLICY audio_room_participants_select ON public.audio_room_participants
  FOR SELECT TO authenticated
  USING (true);

DO $$
DECLARE tbl text;
BEGIN
  FOREACH tbl IN ARRAY ARRAY['recovery_attempts', 'identity_change_requests', 'section_memberships', 'audio_rooms', 'audio_room_participants'] LOOP
    EXECUTE format('DROP TRIGGER IF EXISTS trg_%I_updated_at ON public.%I;', tbl, tbl);
    EXECUTE format('CREATE TRIGGER trg_%I_updated_at BEFORE UPDATE ON public.%I FOR EACH ROW EXECUTE FUNCTION public.btmo_set_updated_at();', tbl, tbl);
  END LOOP;
END $$;

DO $$
DECLARE rt_table text;
BEGIN
  IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
    FOREACH rt_table IN ARRAY ARRAY['section_memberships', 'audio_rooms', 'audio_room_participants'] LOOP
      BEGIN
        EXECUTE format('ALTER PUBLICATION supabase_realtime ADD TABLE public.%I;', rt_table);
      EXCEPTION WHEN duplicate_object THEN
        NULL;
      END;
    END LOOP;
  END IF;
END $$;

COMMIT;
