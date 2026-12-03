package com.jian.nemo.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
    tableName = "study_record_shards",
    primaryKeys = ["date", "device_id"]
)
data class StudyRecordShardEntity(
    @ColumnInfo(name = "date")
    val date: Long,

    @ColumnInfo(name = "device_id")
    val deviceId: String,

    @ColumnInfo(name = "learned_words")
    val learnedWords: Int = 0,

    @ColumnInfo(name = "learned_grammars")
    val learnedGrammars: Int = 0,

    @ColumnInfo(name = "reviewed_words")
    val reviewedWords: Int = 0,

    @ColumnInfo(name = "reviewed_grammars")
    val reviewedGrammars: Int = 0,

    @ColumnInfo(name = "skipped_words")
    val skippedWords: Int = 0,

    @ColumnInfo(name = "skipped_grammars")
    val skippedGrammars: Int = 0,

    @ColumnInfo(name = "test_count")
    val testCount: Int = 0,

    @ColumnInfo(name = "reset_epoch")
    val resetEpoch: Long = 0L,

    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,

    @ColumnInfo(name = "deleted_time")
    val deletedTime: Long = 0L,

    @ColumnInfo(name = "last_modified_time")
    val lastModifiedTime: Long = 0L
)
