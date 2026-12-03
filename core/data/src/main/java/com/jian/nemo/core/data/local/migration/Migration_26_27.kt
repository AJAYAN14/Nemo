package com.jian.nemo.core.data.local.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_26_27 = object : Migration(26, 27) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `sync_outbox` (
                `entity_key` TEXT NOT NULL,
                `entity_type` TEXT NOT NULL,
                `payload_json` TEXT NOT NULL,
                `client_timestamp` INTEGER NOT NULL,
                `retry_count` INTEGER NOT NULL,
                `next_retry_at` INTEGER NOT NULL,
                PRIMARY KEY(`entity_key`)
            )
            """
        )
        database.execSQL(
            """
            CREATE INDEX IF NOT EXISTS `index_sync_outbox_next_retry_at_client_timestamp`
            ON `sync_outbox` (`next_retry_at`, `client_timestamp`)
            """
        )
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `study_record_shards` (
                `date` INTEGER NOT NULL,
                `device_id` TEXT NOT NULL,
                `learned_words` INTEGER NOT NULL,
                `learned_grammars` INTEGER NOT NULL,
                `reviewed_words` INTEGER NOT NULL,
                `reviewed_grammars` INTEGER NOT NULL,
                `skipped_words` INTEGER NOT NULL,
                `skipped_grammars` INTEGER NOT NULL,
                `test_count` INTEGER NOT NULL,
                `reset_epoch` INTEGER NOT NULL,
                `is_deleted` INTEGER NOT NULL,
                `deleted_time` INTEGER NOT NULL,
                `last_modified_time` INTEGER NOT NULL,
                PRIMARY KEY(`date`, `device_id`)
            )
            """
        )
    }
}
