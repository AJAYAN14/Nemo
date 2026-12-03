-- 纯增量实时同步表结构（保留既有 backups 桶与历史表，支持随时回退）

-- 1. 单词学习状态表（以词库 raw_id 作为跨设备稳定主键）
CREATE TABLE IF NOT EXISTS public.user_word_study_states (
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    word_raw_id TEXT NOT NULL,
    repetition_count INTEGER NOT NULL DEFAULT 0,
    stability REAL NOT NULL DEFAULT 0,
    difficulty REAL NOT NULL DEFAULT 0,
    interval INTEGER NOT NULL DEFAULT 0,
    next_review_date BIGINT NOT NULL DEFAULT 0,
    last_reviewed_date BIGINT,
    first_learned_date BIGINT,
    type INTEGER NOT NULL DEFAULT 0,
    is_favorite BOOLEAN NOT NULL DEFAULT FALSE,
    is_skipped BOOLEAN NOT NULL DEFAULT FALSE,
    buried_until_day BIGINT NOT NULL DEFAULT 0,
    last_modified_time BIGINT NOT NULL DEFAULT 0,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_time BIGINT NOT NULL DEFAULT 0,
    source_device_id TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, word_raw_id)
);

CREATE INDEX IF NOT EXISTS idx_user_word_study_states_cursor
    ON public.user_word_study_states (user_id, updated_at);

-- 2. 语法学习状态表（以词库 raw_id 作为跨设备稳定主键）
CREATE TABLE IF NOT EXISTS public.user_grammar_study_states (
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    grammar_raw_id TEXT NOT NULL,
    repetition_count INTEGER NOT NULL DEFAULT 0,
    stability REAL NOT NULL DEFAULT 0,
    difficulty REAL NOT NULL DEFAULT 0,
    interval INTEGER NOT NULL DEFAULT 0,
    next_review_date BIGINT NOT NULL DEFAULT 0,
    last_reviewed_date BIGINT,
    first_learned_date BIGINT,
    type INTEGER NOT NULL DEFAULT 0,
    is_favorite BOOLEAN NOT NULL DEFAULT FALSE,
    is_skipped BOOLEAN NOT NULL DEFAULT FALSE,
    buried_until_day BIGINT NOT NULL DEFAULT 0,
    last_modified_time BIGINT NOT NULL DEFAULT 0,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_time BIGINT NOT NULL DEFAULT 0,
    source_device_id TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, grammar_raw_id)
);

CREATE INDEX IF NOT EXISTS idx_user_grammar_study_states_cursor
    ON public.user_grammar_study_states (user_id, updated_at);

-- 3. 每日学习记录设备分片表（PN-Counter 架构，按 device_id 无锁累加与撤销）
CREATE TABLE IF NOT EXISTS public.user_study_record_shards (
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    date BIGINT NOT NULL,
    device_id TEXT NOT NULL,
    learned_words INTEGER NOT NULL DEFAULT 0,
    learned_grammars INTEGER NOT NULL DEFAULT 0,
    reviewed_words INTEGER NOT NULL DEFAULT 0,
    reviewed_grammars INTEGER NOT NULL DEFAULT 0,
    skipped_words INTEGER NOT NULL DEFAULT 0,
    skipped_grammars INTEGER NOT NULL DEFAULT 0,
    test_count INTEGER NOT NULL DEFAULT 0,
    reset_epoch BIGINT NOT NULL DEFAULT 0,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_time BIGINT NOT NULL DEFAULT 0,
    last_modified_time BIGINT NOT NULL DEFAULT 0,
    source_device_id TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, date, device_id)
);

CREATE INDEX IF NOT EXISTS idx_user_study_record_shards_cursor
    ON public.user_study_record_shards (user_id, updated_at);

-- 4. 用户同步元数据表（记录全量重置世代号）
CREATE TABLE IF NOT EXISTS public.user_sync_meta (
    user_id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    reset_epoch BIGINT NOT NULL DEFAULT 0,
    source_device_id TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 5. 服务端 LWW 保护与单调 updated_at 触发器（SECURITY INVOKER）
CREATE OR REPLACE FUNCTION public.enforce_lww_and_touch_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $$
BEGIN
    IF TG_OP = 'UPDATE' AND NEW.last_modified_time < OLD.last_modified_time THEN
        RETURN OLD;
    END IF;
    NEW.updated_at := clock_timestamp();
    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION public.enforce_sync_meta_epoch_and_touch_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $$
BEGIN
    IF TG_OP = 'UPDATE' AND NEW.reset_epoch < OLD.reset_epoch THEN
        NEW.reset_epoch := OLD.reset_epoch;
    END IF;
    NEW.updated_at := clock_timestamp();
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_user_word_study_states_lww ON public.user_word_study_states;
CREATE TRIGGER trg_user_word_study_states_lww
    BEFORE INSERT OR UPDATE ON public.user_word_study_states
    FOR EACH ROW
    EXECUTE FUNCTION public.enforce_lww_and_touch_updated_at();

DROP TRIGGER IF EXISTS trg_user_grammar_study_states_lww ON public.user_grammar_study_states;
CREATE TRIGGER trg_user_grammar_study_states_lww
    BEFORE INSERT OR UPDATE ON public.user_grammar_study_states
    FOR EACH ROW
    EXECUTE FUNCTION public.enforce_lww_and_touch_updated_at();

DROP TRIGGER IF EXISTS trg_user_study_record_shards_lww ON public.user_study_record_shards;
CREATE TRIGGER trg_user_study_record_shards_lww
    BEFORE INSERT OR UPDATE ON public.user_study_record_shards
    FOR EACH ROW
    EXECUTE FUNCTION public.enforce_lww_and_touch_updated_at();

DROP TRIGGER IF EXISTS trg_user_sync_meta_epoch ON public.user_sync_meta;
CREATE TRIGGER trg_user_sync_meta_epoch
    BEFORE INSERT OR UPDATE ON public.user_sync_meta
    FOR EACH ROW
    EXECUTE FUNCTION public.enforce_sync_meta_epoch_and_touch_updated_at();

-- 6. 显式授权与严格 RLS 策略
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.user_word_study_states TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.user_grammar_study_states TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.user_study_record_shards TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.user_sync_meta TO authenticated;

ALTER TABLE public.user_word_study_states ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_grammar_study_states ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_study_record_shards ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_sync_meta ENABLE ROW LEVEL SECURITY;

-- user_word_study_states RLS
DROP POLICY IF EXISTS "word_states_select_own" ON public.user_word_study_states;
CREATE POLICY "word_states_select_own" ON public.user_word_study_states
    FOR SELECT TO authenticated
    USING ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "word_states_insert_own" ON public.user_word_study_states;
CREATE POLICY "word_states_insert_own" ON public.user_word_study_states
    FOR INSERT TO authenticated
    WITH CHECK ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "word_states_update_own" ON public.user_word_study_states;
CREATE POLICY "word_states_update_own" ON public.user_word_study_states
    FOR UPDATE TO authenticated
    USING ((select auth.uid()) = user_id)
    WITH CHECK ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "word_states_delete_own" ON public.user_word_study_states;
CREATE POLICY "word_states_delete_own" ON public.user_word_study_states
    FOR DELETE TO authenticated
    USING ((select auth.uid()) = user_id);

-- user_grammar_study_states RLS
DROP POLICY IF EXISTS "grammar_states_select_own" ON public.user_grammar_study_states;
CREATE POLICY "grammar_states_select_own" ON public.user_grammar_study_states
    FOR SELECT TO authenticated
    USING ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "grammar_states_insert_own" ON public.user_grammar_study_states;
CREATE POLICY "grammar_states_insert_own" ON public.user_grammar_study_states
    FOR INSERT TO authenticated
    WITH CHECK ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "grammar_states_update_own" ON public.user_grammar_study_states;
CREATE POLICY "grammar_states_update_own" ON public.user_grammar_study_states
    FOR UPDATE TO authenticated
    USING ((select auth.uid()) = user_id)
    WITH CHECK ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "grammar_states_delete_own" ON public.user_grammar_study_states;
CREATE POLICY "grammar_states_delete_own" ON public.user_grammar_study_states
    FOR DELETE TO authenticated
    USING ((select auth.uid()) = user_id);

-- user_study_record_shards RLS
DROP POLICY IF EXISTS "study_record_shards_select_own" ON public.user_study_record_shards;
CREATE POLICY "study_record_shards_select_own" ON public.user_study_record_shards
    FOR SELECT TO authenticated
    USING ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "study_record_shards_insert_own" ON public.user_study_record_shards;
CREATE POLICY "study_record_shards_insert_own" ON public.user_study_record_shards
    FOR INSERT TO authenticated
    WITH CHECK ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "study_record_shards_update_own" ON public.user_study_record_shards;
CREATE POLICY "study_record_shards_update_own" ON public.user_study_record_shards
    FOR UPDATE TO authenticated
    USING ((select auth.uid()) = user_id)
    WITH CHECK ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "study_record_shards_delete_own" ON public.user_study_record_shards;
CREATE POLICY "study_record_shards_delete_own" ON public.user_study_record_shards
    FOR DELETE TO authenticated
    USING ((select auth.uid()) = user_id);

-- user_sync_meta RLS
DROP POLICY IF EXISTS "sync_meta_select_own" ON public.user_sync_meta;
CREATE POLICY "sync_meta_select_own" ON public.user_sync_meta
    FOR SELECT TO authenticated
    USING ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "sync_meta_insert_own" ON public.user_sync_meta;
CREATE POLICY "sync_meta_insert_own" ON public.user_sync_meta
    FOR INSERT TO authenticated
    WITH CHECK ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "sync_meta_update_own" ON public.user_sync_meta;
CREATE POLICY "sync_meta_update_own" ON public.user_sync_meta
    FOR UPDATE TO authenticated
    USING ((select auth.uid()) = user_id)
    WITH CHECK ((select auth.uid()) = user_id);

DROP POLICY IF EXISTS "sync_meta_delete_own" ON public.user_sync_meta;
CREATE POLICY "sync_meta_delete_own" ON public.user_sync_meta
    FOR DELETE TO authenticated
    USING ((select auth.uid()) = user_id);

-- 7. 开启 Realtime Publication 与完整变更字段投递
ALTER TABLE public.user_word_study_states REPLICA IDENTITY FULL;
ALTER TABLE public.user_grammar_study_states REPLICA IDENTITY FULL;
ALTER TABLE public.user_study_record_shards REPLICA IDENTITY FULL;
ALTER TABLE public.user_sync_meta REPLICA IDENTITY FULL;

DO $$
DECLARE
    tbl TEXT;
BEGIN
    IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
        FOREACH tbl IN ARRAY ARRAY[
            'user_word_study_states',
            'user_grammar_study_states',
            'user_study_record_shards',
            'user_sync_meta'
        ]
        LOOP
            IF NOT EXISTS (
                SELECT 1
                FROM pg_publication_tables
                WHERE pubname = 'supabase_realtime'
                  AND schemaname = 'public'
                  AND tablename = tbl
            ) THEN
                EXECUTE format('ALTER PUBLICATION supabase_realtime ADD TABLE public.%I', tbl);
            END IF;
        END LOOP;
    END IF;
END $$;
