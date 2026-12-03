package com.jian.nemo.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jian.nemo.core.data.local.entity.StudyRecordShardEntity

data class AggregatedStudyRecordTuple(
    val date: Long,
    val learnedWords: Int,
    val learnedGrammars: Int,
    val reviewedWords: Int,
    val reviewedGrammars: Int,
    val skippedWords: Int,
    val skippedGrammars: Int,
    val testCount: Int,
    val lastModifiedTime: Long
)

@Dao
interface StudyRecordShardDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shard: StudyRecordShardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(shards: List<StudyRecordShardEntity>)

    @Query("SELECT * FROM study_record_shards WHERE date = :date AND device_id = :deviceId LIMIT 1")
    suspend fun getByKey(date: Long, deviceId: String): StudyRecordShardEntity?

    @Query("SELECT * FROM study_record_shards WHERE date = :date")
    suspend fun getShardsForDate(date: Long): List<StudyRecordShardEntity>

    @Query("SELECT * FROM study_record_shards")
    suspend fun getAllSync(): List<StudyRecordShardEntity>

    @Query(
        """
        SELECT
            date,
            COALESCE(SUM(learned_words), 0) AS learnedWords,
            COALESCE(SUM(learned_grammars), 0) AS learnedGrammars,
            COALESCE(SUM(reviewed_words), 0) AS reviewedWords,
            COALESCE(SUM(reviewed_grammars), 0) AS reviewedGrammars,
            COALESCE(SUM(skipped_words), 0) AS skippedWords,
            COALESCE(SUM(skipped_grammars), 0) AS skippedGrammars,
            COALESCE(SUM(test_count), 0) AS testCount,
            COALESCE(MAX(last_modified_time), 0) AS lastModifiedTime
        FROM study_record_shards
        WHERE date = :date AND reset_epoch >= :minEpoch AND is_deleted = 0
        GROUP BY date
        """
    )
    suspend fun aggregateActiveForDate(date: Long, minEpoch: Long): AggregatedStudyRecordTuple?

    @Query(
        """
        SELECT
            date,
            COALESCE(SUM(learned_words), 0) AS learnedWords,
            COALESCE(SUM(learned_grammars), 0) AS learnedGrammars,
            COALESCE(SUM(reviewed_words), 0) AS reviewedWords,
            COALESCE(SUM(reviewed_grammars), 0) AS reviewedGrammars,
            COALESCE(SUM(skipped_words), 0) AS skippedWords,
            COALESCE(SUM(skipped_grammars), 0) AS skippedGrammars,
            COALESCE(SUM(test_count), 0) AS testCount,
            COALESCE(MAX(last_modified_time), 0) AS lastModifiedTime
        FROM study_record_shards
        WHERE reset_epoch >= :minEpoch AND is_deleted = 0
        GROUP BY date
        """
    )
    suspend fun aggregateAllActive(minEpoch: Long): List<AggregatedStudyRecordTuple>

    @Query("DELETE FROM study_record_shards")
    suspend fun clearAll()
}
