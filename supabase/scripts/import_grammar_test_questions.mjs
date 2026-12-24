import fs from "node:fs";
import path from "node:path";

const LEVELS = ["N1", "N2", "N3", "N4", "N5"];

function loadQuestionsFromDir(questionsDir) {
  const all = [];
  const seenIds = new Set();

  for (const level of LEVELS) {
    const filePath = path.join(questionsDir, `${level}.json`);
    if (!fs.existsSync(filePath)) continue;
    const raw = JSON.parse(fs.readFileSync(filePath, "utf8"));
    for (const item of raw) {
      if (seenIds.has(item.id)) {
        throw new Error(`Duplicate question id detected: ${item.id}`);
      }
      seenIds.add(item.id);
      all.push({
        id: item.id,
        level,
        target_grammar_id: item.targetGrammarId,
        target_usage_index: item.targetUsageIndex ?? 0,
        type: item.type ?? "CHOICE",
        question: item.question,
        options: item.options,
        correct_index: item.correctIndex,
        explanation: item.explanation ?? "",
        is_delisted: false,
      });
    }
  }

  return all;
}

function buildBatchSql(rows) {
  const payload = JSON.stringify(rows);
  if (payload.includes("$NEMO_JSON$")) {
    throw new Error("Payload unexpectedly contains $NEMO_JSON$ delimiter");
  }
  return `
INSERT INTO public.grammar_test_questions (
    id, level, target_grammar_id, target_usage_index, type,
    question, options, correct_index, explanation, is_delisted
)
SELECT
    id, level, target_grammar_id, target_usage_index, type,
    question, options, correct_index, explanation, is_delisted
FROM jsonb_to_recordset($NEMO_JSON$${payload}$NEMO_JSON$::jsonb) AS x(
    id TEXT,
    level TEXT,
    target_grammar_id TEXT,
    target_usage_index INTEGER,
    type TEXT,
    question TEXT,
    options JSONB,
    correct_index INTEGER,
    explanation TEXT,
    is_delisted BOOLEAN
)
ON CONFLICT (id) DO UPDATE SET
    level = EXCLUDED.level,
    target_grammar_id = EXCLUDED.target_grammar_id,
    target_usage_index = EXCLUDED.target_usage_index,
    type = EXCLUDED.type,
    question = EXCLUDED.question,
    options = EXCLUDED.options,
    correct_index = EXCLUDED.correct_index,
    explanation = EXCLUDED.explanation,
    is_delisted = EXCLUDED.is_delisted,
    updated_at = NOW();
`.trim();
}

async function uploadViaRest(rows, supabaseUrl, serviceRoleKey) {
  const batchSize = 500;
  for (let i = 0; i < rows.length; i += batchSize) {
    const batch = rows.slice(i, i + batchSize);
    const res = await fetch(`${supabaseUrl}/rest/v1/grammar_test_questions`, {
      method: "POST",
      headers: {
        apikey: serviceRoleKey,
        Authorization: `Bearer ${serviceRoleKey}`,
        "Content-Type": "application/json",
        Prefer: "resolution=merge-duplicates",
      },
      body: JSON.stringify(batch),
    });
    if (!res.ok) {
      const text = await res.text();
      throw new Error(`Upload batch ${i} failed (${res.status}): ${text}`);
    }
    console.log(`Uploaded ${Math.min(i + batchSize, rows.length)} / ${rows.length}`);
  }
}

async function main() {
  const args = process.argv.slice(2);
  const questionsDir =
    args[0] || path.resolve(process.cwd(), "app/src/main/assets/grammar/questions");
  const sqlOutDirIndex = args.indexOf("--emit-sql-dir");
  const rows = loadQuestionsFromDir(questionsDir);
  console.log(`Loaded ${rows.length} grammar test questions from ${questionsDir}`);

  if (sqlOutDirIndex !== -1 && args[sqlOutDirIndex + 1]) {
    const outDir = args[sqlOutDirIndex + 1];
    fs.mkdirSync(outDir, { recursive: true });
    const batchSize = 500;
    let part = 1;
    for (let i = 0; i < rows.length; i += batchSize) {
      const sql = buildBatchSql(rows.slice(i, i + batchSize));
      const outPath = path.join(outDir, `batch_${String(part).padStart(2, "0")}.sql`);
      fs.writeFileSync(outPath, sql, "utf8");
      console.log(`Wrote ${outPath} (${Buffer.byteLength(sql, "utf8")} bytes)`);
      part++;
    }
    return;
  }

  const supabaseUrl = process.env.SUPABASE_URL;
  const serviceRoleKey = process.env.SUPABASE_SERVICE_ROLE_KEY;
  if (!supabaseUrl || !serviceRoleKey) {
    console.error("Set SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY, or pass --emit-sql-dir <dir>.");
    process.exit(1);
  }
  await uploadViaRest(rows, supabaseUrl, serviceRoleKey);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
