CREATE OR REPLACE FUNCTION public.record_deleted_account_tombstone()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
BEGIN
    INSERT INTO public.deleted_accounts (user_id, deleted_at)
    VALUES (OLD.id, NOW())
    ON CONFLICT (user_id) DO NOTHING;
    RETURN OLD;
END;
$$;

REVOKE ALL ON FUNCTION public.record_deleted_account_tombstone() FROM PUBLIC, anon, authenticated;

DROP TRIGGER IF EXISTS on_auth_user_deleted_record_tombstone ON auth.users;
CREATE TRIGGER on_auth_user_deleted_record_tombstone
    AFTER DELETE ON auth.users
    FOR EACH ROW
    EXECUTE FUNCTION public.record_deleted_account_tombstone();
