-- 纯增量添加学习偏好（每日目标、学习日重置时间、新内容乱序、记忆算法配置）实时同步表

CREATE TABLE IF NOT EXISTS public.user_learning_preferences (
    user_id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    daily_goal INTEGER NOT NULL DEFAULT 20,
    grammar_daily_goal INTEGER NOT NULL DEFAULT 10,
    learning_day_reset_hour INTEGER NOT NULL DEFAULT 4,
    is_random_new_content_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    target_retention REAL NOT NULL DEFAULT 0.9,
    learning_steps TEXT NOT NULL DEFAULT '1 10',
    relearning_steps TEXT NOT NULL DEFAULT '1 10',
    session_batch_size INTEGER NOT NULL DEFAULT 20,
    max_daily_reviews INTEGER NOT NULL DEFAULT 0,
    backlog_new_item_strategy TEXT NOT NULL DEFAULT 'taste',
    leech_threshold INTEGER NOT NULL DEFAULT 5,
    leech_action TEXT NOT NULL DEFAULT 'skip',
    learn_ahead_limit INTEGER NOT NULL DEFAULT 20,
    last_modified_time BIGINT NOT NULL DEFAULT 0,
    source_device_id TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_user_learning_preferences_cursor
    ON public.user_learning_preferences (user_id, updated_at);

DROP TRIGGER IF EXISTS trg_user_learning_preferences_lww ON public.user_learning_preferences;
CREATE TRIGGER trg_user_learning_preferences_lww
    BEFORE INSERT OR UPDATE ON public.user_learning_preferences
    FOR EACH ROW
    EXECUTE FUNCTION public.enforce_lww_and_touch_updated_at();

GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.user_learning_preferences TO authenticated;
ALTER TABLE public.user_learning_preferences ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "learning_preferences_select_own" ON public.user_learning_preferences;
CREATE POLICY "learning_preferences_select_own" ON public.user_learning_preferences
    FOR SELECT TO authenticated
    USING ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "learning_preferences_insert_own" ON public.user_learning_preferences;
CREATE POLICY "learning_preferences_insert_own" ON public.user_learning_preferences
    FOR INSERT TO authenticated
    WITH CHECK ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "learning_preferences_update_own" ON public.user_learning_preferences;
CREATE POLICY "learning_preferences_update_own" ON public.user_learning_preferences
    FOR UPDATE TO authenticated
    USING ((select auth.uid()) = user_id)
    WITH CHECK ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "learning_preferences_delete_own" ON public.user_learning_preferences;
CREATE POLICY "learning_preferences_delete_own" ON public.user_learning_preferences
    FOR DELETE TO authenticated
    USING ((select auth.uid()) = user_id);

ALTER TABLE public.user_learning_preferences REPLICA IDENTITY FULL;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
        IF NOT EXISTS (
            SELECT 1
            FROM pg_publication_tables
            WHERE pubname = 'supabase_realtime'
              AND schemaname = 'public'
              AND tablename = 'user_learning_preferences'
        ) THEN
            ALTER PUBLICATION supabase_realtime ADD TABLE public.user_learning_preferences;
        END IF;
    END IF;
END $$;
