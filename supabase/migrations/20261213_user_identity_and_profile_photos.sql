-- =============================================================================
-- Migration: MOK Identity (National ID), Multi-Photo Profile Gallery,
-- Private Team Forum / Management Room RLS, Notification Privacy & Private Ticket Bucket
-- Safe, idempotent, non-destructive migration.
-- =============================================================================

BEGIN;

-- 1. Required Identity Columns & Uniqueness on btmo_users
ALTER TABLE public.btmo_users
  ADD COLUMN IF NOT EXISTS national_id text,
  ADD COLUMN IF NOT EXISTS avatar_url text NOT NULL DEFAULT '';

-- Safely backfill national_id from legacy profile_meta only when valid 10 digits & non-duplicate
WITH candidate_nids AS (
  SELECT
    id,
    regexp_replace(
      translate(
        coalesce(profile_meta->>'nationalId', profile_meta->>'national_id', ''),
        '۰۱۲۳۴۵۶۷۸۹٠١٢٣٤٥٦٧٨٩',
        '01234567890123456789'
      ),
      '[^0-9]',
      '',
      'g'
    ) AS norm_nid,
    created_at
  FROM public.btmo_users
  WHERE national_id IS NULL OR national_id = ''
),
ranked_nids AS (
  SELECT
    id,
    norm_nid,
    row_number() OVER (PARTITION BY norm_nid ORDER BY created_at ASC, id ASC) AS rn
  FROM candidate_nids
  WHERE norm_nid ~ '^[0-9]{10}$'
    AND norm_nid !~ '^(\d)\1{9}$'
    AND NOT EXISTS (
      SELECT 1 FROM public.btmo_users u2 WHERE u2.national_id = candidate_nids.norm_nid
    )
)
UPDATE public.btmo_users u
SET national_id = r.norm_nid
FROM ranked_nids r
WHERE u.id = r.id
  AND r.rn = 1;

ALTER TABLE public.btmo_users
  DROP CONSTRAINT IF EXISTS btmo_users_national_id_format_check;

ALTER TABLE public.btmo_users
  ADD CONSTRAINT btmo_users_national_id_format_check
  CHECK (national_id IS NULL OR national_id = '' OR (national_id ~ '^[0-9]{10}$' AND national_id !~ '^(\d)\1{9}$'));

CREATE UNIQUE INDEX IF NOT EXISTS idx_btmo_users_national_id_unique
  ON public.btmo_users(national_id)
  WHERE national_id IS NOT NULL AND national_id <> '';

-- 2. User Multi-Photo Profile Gallery (max 5 photos per user, primary + thumbnail)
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

-- 3. Private Room Access (Management & MOK Team Forum)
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

-- 4. Tighten Private Notification Privacy
DROP POLICY IF EXISTS notifications_select ON public.notifications;
CREATE POLICY notifications_select ON public.notifications
  FOR SELECT TO authenticated
  USING (
    target_user_id IS NULL
    OR target_user_id = ''
    OR target_user_id = public.btmo_actor_id()
    OR public.btmo_is_admin()
  );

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

-- 5. Private Support Ticket Files Storage Bucket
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

COMMIT;
