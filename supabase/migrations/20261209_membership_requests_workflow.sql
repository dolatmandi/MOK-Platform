BEGIN;

-- Phase 6: Membership & Request Review Workflow
-- Adds:
--   1. SUSPENDED status support
--   2. Automatic 6-digit one-time code fields (generated only on APPROVED)
--   3. Admin audit attribution (reviewed_by, reviewed_at) and full status_history JSONB array
--   4. Hard anti-deletion RLS policies on user_organization_memberships and user_requests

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
  ADD CONSTRAINT user_organization_memberships_status_check
  CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED'));

DROP POLICY IF EXISTS org_memberships_delete_own_or_editor ON public.user_organization_memberships;
DROP POLICY IF EXISTS org_memberships_no_delete ON public.user_organization_memberships;
CREATE POLICY org_memberships_no_delete ON public.user_organization_memberships
  FOR DELETE TO authenticated
  USING (false);

ALTER TABLE public.user_requests
  ADD COLUMN IF NOT EXISTS one_time_code text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS code_generated_at timestamptz,
  ADD COLUMN IF NOT EXISTS code_used_at timestamptz,
  ADD COLUMN IF NOT EXISTS reviewed_by text NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS reviewed_at timestamptz,
  ADD COLUMN IF NOT EXISTS status_history jsonb NOT NULL DEFAULT '[]'::jsonb;

ALTER TABLE public.user_requests
  DROP CONSTRAINT IF EXISTS user_requests_status_check;

ALTER TABLE public.user_requests
  ADD CONSTRAINT user_requests_status_check
  CHECK (status IN (
    'NEW', 'REVIEWED', 'REVIEWING', 'NEEDS_INFO',
    'APPROVED', 'REJECTED', 'SUSPENDED', 'RESOLVED', 'CLOSED'
  ));

DROP POLICY IF EXISTS user_requests_no_delete ON public.user_requests;
CREATE POLICY user_requests_no_delete ON public.user_requests
  FOR DELETE TO authenticated
  USING (false);

COMMIT;
