-- 纯增量添加跨设备学习队列同步表

CREATE TABLE IF NOT EXISTS public.user_learning_sessions (
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    mode TEXT NOT NULL CHECK (mode IN ('word', 'grammar')),
    item_raw_ids TEXT[] NOT NULL DEFAULT '{}',
    current_index INTEGER NOT NULL DEFAULT 0,
    level TEXT NOT NULL DEFAULT 'GLOBAL',
    session_date BIGINT NOT NULL DEFAULT 0,
    steps_json TEXT NOT NULL DEFAULT '{}',
    waiting_until BIGINT NOT NULL DEFAULT 0,
    is_answer_shown BOOLEAN NOT NULL DEFAULT FALSE,
    is_cleared BOOLEAN NOT NULL DEFAULT FALSE,
    last_modified_time BIGINT NOT NULL DEFAULT 0,
    source_device_id TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, mode)
);

CREATE INDEX IF NOT EXISTS idx_user_learning_sessions_cursor
    ON public.user_learning_sessions (user_id, updated_at);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgname = 'trg_user_learning_sessions_lww') THEN
        CREATE TRIGGER trg_user_learning_sessions_lww
            BEFORE INSERT OR UPDATE ON public.user_learning_sessions
            FOR EACH ROW
            EXECUTE FUNCTION public.enforce_lww_and_touch_updated_at();
    END IF;
END $$;

GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.user_learning_sessions TO authenticated;
ALTER TABLE public.user_learning_sessions ENABLE ROW LEVEL SECURITY;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname = 'public' AND tablename = 'user_learning_sessions' AND policyname = 'learning_sessions_select_own') THEN
        CREATE POLICY "learning_sessions_select_own" ON public.user_learning_sessions FOR SELECT TO authenticated USING ((select auth.uid()) = user_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname = 'public' AND tablename = 'user_learning_sessions' AND policyname = 'learning_sessions_insert_own') THEN
        CREATE POLICY "learning_sessions_insert_own" ON public.user_learning_sessions FOR INSERT TO authenticated WITH CHECK ((select auth.uid()) = user_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname = 'public' AND tablename = 'user_learning_sessions' AND policyname = 'learning_sessions_update_own') THEN
        CREATE POLICY "learning_sessions_update_own" ON public.user_learning_sessions FOR UPDATE TO authenticated USING ((select auth.uid()) = user_id) WITH CHECK ((select auth.uid()) = user_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname = 'public' AND tablename = 'user_learning_sessions' AND policyname = 'learning_sessions_delete_own') THEN
        CREATE POLICY "learning_sessions_delete_own" ON public.user_learning_sessions FOR DELETE TO authenticated USING ((select auth.uid()) = user_id);
    END IF;
END $$;

ALTER TABLE public.user_learning_sessions REPLICA IDENTITY FULL;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
        IF NOT EXISTS (
            SELECT 1
            FROM pg_publication_tables
            WHERE pubname = 'supabase_realtime'
              AND schemaname = 'public'
              AND tablename = 'user_learning_sessions'
        ) THEN
            ALTER PUBLICATION supabase_realtime ADD TABLE public.user_learning_sessions;
        END IF;
    END IF;
END $$;
