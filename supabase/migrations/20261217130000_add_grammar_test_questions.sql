ALTER TABLE public.sync_meta
    ADD COLUMN IF NOT EXISTS question_bank_version INTEGER NOT NULL DEFAULT 1;

CREATE TABLE IF NOT EXISTS public.grammar_test_questions (
    id TEXT PRIMARY KEY,
    level TEXT NOT NULL,
    target_grammar_id TEXT NOT NULL,
    target_usage_index INTEGER NOT NULL DEFAULT 0,
    type TEXT NOT NULL DEFAULT 'CHOICE',
    question TEXT NOT NULL,
    options JSONB NOT NULL,
    correct_index INTEGER NOT NULL,
    explanation TEXT NOT NULL DEFAULT '',
    is_delisted BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_grammar_test_questions_level
    ON public.grammar_test_questions (level);

CREATE INDEX IF NOT EXISTS idx_grammar_test_questions_target_grammar_id
    ON public.grammar_test_questions (target_grammar_id);

CREATE INDEX IF NOT EXISTS idx_grammar_test_questions_updated_at
    ON public.grammar_test_questions (updated_at);

DROP TRIGGER IF EXISTS tr_grammar_test_questions_updated_at ON public.grammar_test_questions;
CREATE TRIGGER tr_grammar_test_questions_updated_at
    BEFORE UPDATE ON public.grammar_test_questions
    FOR EACH ROW
    EXECUTE FUNCTION public.handle_updated_at();

ALTER TABLE public.grammar_test_questions ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Public Read Grammar Test Questions" ON public.grammar_test_questions;
CREATE POLICY "Public Read Grammar Test Questions"
    ON public.grammar_test_questions
    FOR SELECT
    TO public
    USING (true);
