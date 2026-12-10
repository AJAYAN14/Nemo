GRANT SELECT ON TABLE public.deleted_accounts TO authenticated;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_policies
        WHERE schemaname = 'public'
          AND tablename = 'deleted_accounts'
          AND policyname = 'deleted_accounts_select_own'
    ) THEN
        CREATE POLICY "deleted_accounts_select_own"
            ON public.deleted_accounts
            FOR SELECT
            TO authenticated
            USING ((select auth.uid()) = user_id);
    END IF;
END $$;

ALTER TABLE public.deleted_accounts REPLICA IDENTITY FULL;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
        IF NOT EXISTS (
            SELECT 1
            FROM pg_publication_tables
            WHERE pubname = 'supabase_realtime'
              AND schemaname = 'public'
              AND tablename = 'deleted_accounts'
        ) THEN
            ALTER PUBLICATION supabase_realtime ADD TABLE public.deleted_accounts;
        END IF;
    END IF;
END $$;
