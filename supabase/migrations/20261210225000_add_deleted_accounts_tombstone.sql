CREATE TABLE IF NOT EXISTS public.deleted_accounts (
    user_id UUID PRIMARY KEY,
    deleted_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.deleted_accounts ENABLE ROW LEVEL SECURITY;

REVOKE ALL ON TABLE public.deleted_accounts FROM PUBLIC, anon, authenticated;

CREATE OR REPLACE FUNCTION public.is_account_deleted(target_user_id UUID)
RETURNS BOOLEAN
LANGUAGE SQL
STABLE
SECURITY DEFINER
SET search_path = ''
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.deleted_accounts
        WHERE user_id = target_user_id
    );
$$;

REVOKE ALL ON FUNCTION public.is_account_deleted(UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.is_account_deleted(UUID) TO anon, authenticated;
