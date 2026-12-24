package com.jian.nemo.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jian.nemo.core.data.local.entity.GrammarTestQuestionEntity

@Dao
interface GrammarTestQuestionDao {
    @Query("SELECT * FROM grammar_test_questions WHERE level = :level AND is_delisted = 0 ORDER BY id ASC")
    suspend fun getActiveByLevel(level: String): List<GrammarTestQuestionEntity>

    @Query("SELECT COUNT(*) FROM grammar_test_questions WHERE is_delisted = 0")
    suspend fun getActiveCount(): Int

    @Query("SELECT id FROM grammar_test_questions WHERE is_delisted = 0")
    suspend fun getActiveIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(questions: List<GrammarTestQuestionEntity>)

    @Query("UPDATE grammar_test_questions SET is_delisted = 1 WHERE id IN (:ids)")
    suspend fun markAsDelisted(ids: List<String>): Int
}
