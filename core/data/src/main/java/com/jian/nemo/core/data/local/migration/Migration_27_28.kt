package com.jian.nemo.core.data.local.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_27_28 = object : Migration(27, 28) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `grammar_test_questions` (
                `id` TEXT NOT NULL,
                `level` TEXT NOT NULL,
                `target_grammar_id` TEXT NOT NULL,
                `target_usage_index` INTEGER NOT NULL,
                `type` TEXT NOT NULL,
                `question` TEXT NOT NULL,
                `options_json` TEXT NOT NULL,
                `correct_index` INTEGER NOT NULL,
                `explanation` TEXT NOT NULL,
                `is_delisted` INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(`id`)
            )
            """
        )
        database.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `index_grammar_test_questions_level`
            ON `grammar_test_questions` (`level`)
            """
        )
        database.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `index_grammar_test_questions_target_grammar_id`
            ON `grammar_test_questions` (`target_grammar_id`)
            """
        )
    }
}
