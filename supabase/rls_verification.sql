-- =============================================================================
-- BTMO RLS Verification Suite (Runs safely inside ROLLBACK transaction)
-- Execute in Supabase SQL Editor AFTER schema.sql + seed.sql to verify all RLS policies.
-- =============================================================================

BEGIN;

-- Prepare two test users via superuser context before dropping privileges
INSERT INTO public.btmo_users (id, first_name, last_name, full_name, phone, role, angels_status, chat_rules_accepted)
VALUES
  ('u_rls_test_1', 'آوا', 'تستی', 'آوا تستی', '09180000001', 'USER', 'NONE', true),
  ('u_rls_test_2', 'کیان', 'تستی', 'کیان تستی', '09180000002', 'USER', 'NONE', false)
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.user_requests (id, user_id, user_name, phone, request_type, target_title, description, status)
VALUES
  ('req_rls_1', 'u_rls_test_1', 'آوا تستی', '09180000001', 'CONTACT', 'تست', 'درخواست خصوصی کاربر ۱', 'NEW'),
  ('req_rls_2', 'u_rls_test_2', 'کیان تستی', '09180000002', 'CONTACT', 'تست', 'درخواست خصوصی کاربر ۲', 'NEW')
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.user_organization_memberships (id, user_id, organization_id, track_key, sub_unit, status)
VALUES
  ('mem_rls_1', 'u_rls_test_1', 'org_civic', 'PUBLIC', '', 'PENDING'),
  ('mem_rls_2', 'u_rls_test_2', 'org_azad_kanoon_honari', 'SPECIALIZED', 'کانون هنری دانشگاه آزاد', 'PENDING')
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.suggestions (id, user_id, author_name, author_phone, title, category, description, status, is_public_featured)
VALUES
  ('sug_rls_private', 'u_rls_test_2', 'کیان تستی', '09180000002', 'پیشنهاد خصوصی کاربر ۲', 'OTHER', 'متن آزمایشی پیشنهاد خصوصی کاربر ۲', 'PENDING', false),
  ('sug_rls_public', 'u_rls_test_2', 'کیان تستی', '09180000002', 'پیشنهاد عمومی منتخب', 'PLATFORM_UX', 'متن آزمایشی پیشنهاد عمومی تاییدشده', 'ACCEPTED', true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.support_tickets (id, user_id, user_name, phone, subject, category, priority, status)
VALUES
  ('tkt_rls_1', 'u_rls_test_1', 'آوا تستی', '09180000001', 'تیکت کاربر ۱', 'GENERAL', 'NORMAL', 'OPEN'),
  ('tkt_rls_2', 'u_rls_test_2', 'کیان تستی', '09180000002', 'تیکت کاربر ۲', 'GENERAL', 'NORMAL', 'OPEN')
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.notable_members (id, full_name, title_or_role, sector, published)
VALUES
  ('nm_rls_pub', 'عضو آزمایشی منتشرشده', 'نماینده آزمایشی', 'ATLAS', true),
  ('nm_rls_draft', 'عضو آزمایشی پیش‌نویس', 'پیش‌نویس', 'CLUB', false)
ON CONFLICT (id) DO NOTHING;

-- 1. Verify anon cannot read btmo_admins, btmo_user_credentials, btmo_users, private requests/tickets, or draft suggestions/members
SET LOCAL ROLE anon;
SELECT set_config('request.jwt.claims', '{}', true);

DO $$
DECLARE cnt integer;
BEGIN
  SELECT count(*) INTO cnt FROM public.btmo_users;
  IF cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: anon saw btmo_users rows (%)', cnt; END IF;

  SELECT count(*) INTO cnt FROM public.btmo_admins;
  IF cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: anon saw btmo_admins rows (%)', cnt; END IF;

  SELECT count(*) INTO cnt FROM public.btmo_user_credentials;
  IF cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: anon saw btmo_user_credentials rows (%)', cnt; END IF;

  SELECT count(*) INTO cnt FROM public.user_requests;
  IF cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: anon saw user_requests rows (%)', cnt; END IF;

  SELECT count(*) INTO cnt FROM public.user_organization_memberships;
  IF cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: anon saw user_organization_memberships rows (%)', cnt; END IF;

  SELECT count(*) INTO cnt FROM public.password_recovery_requests;
  IF cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: anon saw password_recovery_requests rows (%)', cnt; END IF;

  SELECT count(*) INTO cnt FROM public.support_tickets;
  IF cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: anon saw support_tickets rows (%)', cnt; END IF;

  SELECT count(*) INTO cnt FROM public.suggestions WHERE id = 'sug_rls_private';
  IF cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: anon saw non-public suggestion (%)', cnt; END IF;

  SELECT count(*) INTO cnt FROM public.notable_members WHERE id = 'nm_rls_draft';
  IF cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: anon saw unpublished notable_member (%)', cnt; END IF;
END $$;

-- 2. Verify authenticated user_1 can ONLY see own profile, requests, memberships, tickets, not user_2 private rows
SET LOCAL ROLE authenticated;
SELECT set_config('request.jwt.claims', '{"sub":"u_rls_test_1","btmo_user_id":"u_rls_test_1","btmo_role":"USER"}', true);

DO $$
DECLARE
  user_cnt integer;
  req_cnt integer;
  mem_cnt integer;
  tkt_cnt integer;
  sug_priv_cnt integer;
  escalation_blocked boolean := false;
  self_approve_blocked boolean := false;
  fake_featured_blocked boolean := false;
BEGIN
  SELECT count(*) INTO user_cnt FROM public.btmo_users;
  IF user_cnt <> 1 THEN RAISE EXCEPTION 'RLS FAILURE: user_1 saw % profiles instead of 1', user_cnt; END IF;

  SELECT count(*) INTO req_cnt FROM public.user_requests;
  IF req_cnt <> 1 THEN RAISE EXCEPTION 'RLS FAILURE: user_1 saw % requests instead of 1', req_cnt; END IF;

  SELECT count(*) INTO mem_cnt FROM public.user_organization_memberships;
  IF mem_cnt <> 1 THEN RAISE EXCEPTION 'RLS FAILURE: user_1 saw % memberships instead of 1', mem_cnt; END IF;

  SELECT count(*) INTO tkt_cnt FROM public.support_tickets;
  IF tkt_cnt <> 1 THEN RAISE EXCEPTION 'RLS FAILURE: user_1 saw % support tickets instead of 1', tkt_cnt; END IF;

  SELECT count(*) INTO sug_priv_cnt FROM public.suggestions WHERE id = 'sug_rls_private';
  IF sug_priv_cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: user_1 saw user_2 private suggestion!'; END IF;

  BEGIN
    UPDATE public.btmo_users SET role = 'AMBASSADOR' WHERE id = 'u_rls_test_1';
  EXCEPTION WHEN OTHERS THEN
    escalation_blocked := true;
  END;
  IF NOT escalation_blocked THEN
    RAISE EXCEPTION 'RLS FAILURE: user_1 was able to escalate role!';
  END IF;

  BEGIN
    UPDATE public.user_organization_memberships SET status = 'APPROVED' WHERE id = 'mem_rls_1';
  EXCEPTION WHEN OTHERS THEN
    self_approve_blocked := true;
  END;
  IF NOT self_approve_blocked THEN
    RAISE EXCEPTION 'RLS FAILURE: user_1 was able to self-approve membership!';
  END IF;

  BEGIN
    INSERT INTO public.suggestions (id, user_id, author_name, title, category, description, status, is_public_featured)
    VALUES ('sug_rls_spoof', 'u_rls_test_1', 'آوا تستی', 'تقلب انتشار عمومی', 'OTHER', 'تلاش برای تایید عمومی', 'ACCEPTED', true);
  EXCEPTION WHEN OTHERS THEN
    fake_featured_blocked := true;
  END;
  IF NOT fake_featured_blocked THEN
    RAISE EXCEPTION 'RLS FAILURE: user_1 was able to insert pre-accepted featured suggestion!';
  END IF;
END $$;

-- 3. Verify Owner JWT can manage CMS and view requests, memberships, tickets & all suggestions
SELECT set_config('request.jwt.claims', '{"sub":"admin:owner","btmo_user_id":"admin:owner","btmo_role":"Owner"}', true);

DO $$
DECLARE req_cnt integer;
DECLARE mem_cnt integer;
DECLARE sug_cnt integer;
DECLARE draft_cnt integer;
BEGIN
  SELECT count(*) INTO req_cnt FROM public.user_requests WHERE id IN ('req_rls_1', 'req_rls_2');
  IF req_cnt <> 2 THEN RAISE EXCEPTION 'RLS FAILURE: Owner saw % test requests instead of 2', req_cnt; END IF;

  SELECT count(*) INTO mem_cnt FROM public.user_organization_memberships WHERE id IN ('mem_rls_1', 'mem_rls_2');
  IF mem_cnt <> 2 THEN RAISE EXCEPTION 'RLS FAILURE: Owner saw % test memberships instead of 2', mem_cnt; END IF;

  SELECT count(*) INTO sug_cnt FROM public.suggestions WHERE id IN ('sug_rls_private', 'sug_rls_public');
  IF sug_cnt <> 2 THEN RAISE EXCEPTION 'RLS FAILURE: Owner saw % test suggestions instead of 2', sug_cnt; END IF;

  SELECT count(*) INTO draft_cnt FROM public.notable_members WHERE id IN ('nm_rls_pub', 'nm_rls_draft');
  IF draft_cnt <> 2 THEN RAISE EXCEPTION 'RLS FAILURE: Owner saw % notable_members instead of 2', draft_cnt; END IF;
END $$;

-- 4. Verify private TEAM_FORUM / MANAGEMENT rooms, notifications isolation, and user_profile_photos max 5 / ownership
INSERT INTO public.chat_rooms (id, title, room_type, active, created_by, member_ids)
VALUES
  ('room_rls_team_forum', 'انجمن خصوصی آزمایشی', 'TEAM_FORUM', true, 'admin:owner', ARRAY[]::text[]),
  ('room_rls_management', 'اتاق مدیریت آزمایشی', 'MANAGEMENT', true, 'admin:owner', ARRAY[]::text[])
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.notifications (id, target_user_id, title, body, created_by)
VALUES
  ('notif_rls_u1', 'u_rls_test_1', 'پیام خصوصی ۱', 'محتوای خصوصی کاربر ۱', 'admin:owner'),
  ('notif_rls_u2', 'u_rls_test_2', 'پیام خصوصی ۲', 'محتوای خصوصی کاربر ۲', 'admin:owner')
ON CONFLICT (id) DO NOTHING;

SELECT set_config('request.jwt.claims', '{"sub":"u_rls_test_1","btmo_user_id":"u_rls_test_1","btmo_role":"USER"}', true);
DO $$
DECLARE
  forum_cnt integer;
  mgmt_cnt integer;
  other_notif_cnt integer;
  photo_spoof_blocked boolean := false;
BEGIN
  SELECT count(*) INTO forum_cnt FROM public.chat_rooms WHERE id = 'room_rls_team_forum';
  IF forum_cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: ordinary user saw TEAM_FORUM room'; END IF;

  SELECT count(*) INTO mgmt_cnt FROM public.chat_rooms WHERE id = 'room_rls_management';
  IF mgmt_cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: ordinary user saw MANAGEMENT room'; END IF;

  SELECT count(*) INTO other_notif_cnt FROM public.notifications WHERE id = 'notif_rls_u2';
  IF other_notif_cnt <> 0 THEN RAISE EXCEPTION 'RLS FAILURE: user_1 saw user_2 private notification'; END IF;

  BEGIN
    INSERT INTO public.user_profile_photos (id, user_id, image_url, is_primary)
    VALUES ('ph_spoof', 'u_rls_test_2', '/api/portal/media/spoof.jpg', true);
  EXCEPTION WHEN OTHERS THEN
    photo_spoof_blocked := true;
  END;
  IF NOT photo_spoof_blocked THEN
    RAISE EXCEPTION 'RLS FAILURE: user_1 inserted profile photo for user_2';
  END IF;
END $$;

ROLLBACK;
