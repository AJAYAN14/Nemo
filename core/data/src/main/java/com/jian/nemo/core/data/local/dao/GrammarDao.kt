package com.jian.nemo.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.jian.nemo.core.data.local.entity.GrammarEntity
import com.jian.nemo.core.data.local.entity.GrammarStudyStateUpdate
import com.jian.nemo.core.data.local.entity.GrammarStudyStateEntity
import com.jian.nemo.core.data.local.entity.relations.GrammarWithUsages
import kotlinx.coroutines.flow.Flow

/**
 * 语法数据访问对象
 */
@Dao
interface GrammarDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(grammars: List<GrammarEntity>)

    /**
     * 插入单条语法
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(grammar: GrammarEntity)

    @Update
    suspend fun update(grammar: GrammarEntity)

    /**
     * 批量更新进度
     */
    @Update(entity = GrammarStudyStateEntity::class)
    suspend fun updateStudyState(updates: List<GrammarStudyStateUpdate>): Int

    @Query("SELECT id FROM grammars WHERE id IN (:ids)")
    suspend fun getIdsIn(ids: List<Int>): List<Int>

    /**
     * 批量插入或更新（ON CONFLICT DO UPDATE，避免 DELETE+INSERT 触发外键约束或级联删除错题）
     */
    @Upsert
    suspend fun upsertAll(grammars: List<GrammarEntity>)

    /**
     * 逻辑删除语法
     */
    @Query("""
        UPDATE grammar_study_states SET
        is_deleted = 1,
        deleted_time = :deletedTime,
        last_modified_time = :deletedTime
        WHERE grammar_id IN (:ids)
    """)
    suspend fun softDeleteByIds(ids: List<Int>, deletedTime: Long)

    @Query("DELETE FROM grammars WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Int>)

    /**
     * 清空所有语法 (用于数据重置)
     */
    @Query("DELETE FROM grammars")
    suspend fun deleteAll()

    /**
     * 获取所有语法 (包含已逻辑删除的)
     */
    /**
     * 获取所有语法 (包含已逻辑删除的)
     */
    @Query("SELECT * FROM grammars")
    suspend fun getAllGrammarsWithDeletedSync(): List<GrammarEntity>

    /**
     * 获取自指定时间以来修改过的语法 (用于增量同步)
     */
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.last_modified_time > :sinceTime
    """)
    suspend fun getModifiedSince(sinceTime: Long): List<GrammarEntity>

    @Query("""
        SELECT COUNT(*) FROM grammar_study_states
        WHERE last_modified_time > :timestamp
    """)
    suspend fun countModifiedSince(timestamp: Long): Int

    @Query("SELECT * FROM grammars WHERE raw_id = :rawId LIMIT 1")
    suspend fun getGrammarByRawId(rawId: String): GrammarEntity?

    @Query("SELECT * FROM grammars WHERE raw_id IN (:rawIds)")
    suspend fun getGrammarsByRawIds(rawIds: List<String>): List<GrammarEntity>

    @Query("SELECT raw_id FROM grammars WHERE id = :id LIMIT 1")
    suspend fun getRawIdByIdSync(id: Int): String?

    @Query("SELECT id, raw_id FROM grammars WHERE id IN (:ids)")
    suspend fun getIdAndRawIdsByIds(ids: List<Int>): List<GrammarIdRawIdTuple>

    @Transaction
    @Query("SELECT * FROM grammars WHERE id = :id LIMIT 1")
    suspend fun getGrammarWithUsagesSync(id: Int): GrammarWithUsages?

    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE g.id = :id
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
    """)
    fun getById(id: Int): Flow<GrammarEntity?>

    /**
     * 获取语法（含用法和例句）
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE g.id = :id
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
    """)
    fun getGrammarWithUsages(id: Int): Flow<GrammarWithUsages?>

    /**
     * 获取所有语法（含用法和例句）
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
    """)
    fun getAllGrammarsWithUsages(): Flow<List<GrammarWithUsages>>

    /**
     * 根据等级获取语法（含用法和例句）
     * 忽略大小写匹配
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE UPPER(g.grammar_level) IN (:levels)
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
    """)
    fun getGrammarsByLevelsWithUsages(levels: List<String>): Flow<List<GrammarWithUsages>>

    /**
     * 一次性订阅 N1~N5 全部未删除且未下架的活跃语法（含用法与例句，按 ID 升序）
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE UPPER(g.grammar_level) IN ('N1', 'N2', 'N3', 'N4', 'N5')
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
        ORDER BY g.id ASC
    """)
    fun observeAllActiveGrammarsWithUsages(): Flow<List<GrammarWithUsages>>

    /**
     * 获取全局新语法（未学习且未跳过，含用法）
     * 自动遵循 N5 -> N1 的进阶顺序
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE (s.repetition_count IS NULL OR s.repetition_count = 0)
        AND (s.type IS NULL OR s.type = 0)
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
        ORDER BY 
            CASE UPPER(g.grammar_level)
                WHEN 'N5' THEN 1
                WHEN 'N4' THEN 2
                WHEN 'N3' THEN 3
                WHEN 'N2' THEN 4
                WHEN 'N1' THEN 5
                ELSE 99 
            END ASC,
            g.id ASC
    """)
    fun getGlobalNewGrammarsWithUsages(): Flow<List<GrammarWithUsages>>

    /**
     * 获取全局新语法（同等级内随机，含用法）
     * 自动遵循 N5 -> N1 的进阶顺序
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE (s.repetition_count IS NULL OR s.repetition_count = 0)
        AND (s.type IS NULL OR s.type = 0)
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
        ORDER BY 
            CASE UPPER(g.grammar_level)
                WHEN 'N5' THEN 1
                WHEN 'N4' THEN 2
                WHEN 'N3' THEN 3
                WHEN 'N2' THEN 4
                WHEN 'N1' THEN 5
                ELSE 99 
            END ASC,
            RANDOM()
    """)
    fun getGlobalNewGrammarsWithUsagesRandom(): Flow<List<GrammarWithUsages>>

    /**
     * 获取学习中/重学中的语法 (type 为 1 或 3，且未毕业)
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.type IN (1, 3)
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
        ORDER BY s.last_modified_time ASC
    """)
    fun getLearningGrammarsWithUsages(): Flow<List<GrammarWithUsages>>

    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.next_review_date <= :currentDate
        AND s.repetition_count > 0
        AND s.is_skipped = 0
        AND s.is_deleted = 0
        AND g.is_delisted = 0
        ORDER BY s.next_review_date ASC
    """)
    fun getDueGrammarsWithUsages(currentDate: Long): Flow<List<GrammarWithUsages>>

    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.first_learned_date = :todayEpochDay
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND s.is_deleted = 0
        AND g.is_delisted = 0
        ORDER BY g.id DESC
    """)
    fun getTodayLearnedGrammarsWithUsages(todayEpochDay: Long): Flow<List<GrammarWithUsages>>

    @Query("""
        SELECT COUNT(*) FROM grammar_study_states s
        JOIN grammars g ON s.grammar_id = g.id
        WHERE s.first_learned_date = :todayEpochDay
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND s.is_deleted = 0
        AND g.is_delisted = 0
    """)
    fun getTodayLearnedGrammarsCount(todayEpochDay: Long): Flow<Int>

    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.last_reviewed_date = :todayEpochDay
        AND s.repetition_count > 0
        AND s.first_learned_date < :todayEpochDay
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND s.is_deleted = 0
        AND g.is_delisted = 0
        ORDER BY g.id DESC
    """)
    fun getTodayReviewedGrammarsWithUsages(todayEpochDay: Long): Flow<List<GrammarWithUsages>>

    @Query("""
        SELECT COUNT(*) FROM grammar_study_states s
        JOIN grammars g ON s.grammar_id = g.id
        WHERE s.last_reviewed_date = :todayEpochDay
        AND s.repetition_count > 0
        AND s.first_learned_date < :todayEpochDay
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND s.is_deleted = 0
        AND g.is_delisted = 0
    """)
    fun getTodayReviewedGrammarsCount(todayEpochDay: Long): Flow<Int>

    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.is_favorite = 1 AND s.is_deleted = 0 AND g.is_delisted = 0 ORDER BY g.id DESC
    """)
    fun getFavoriteGrammarsWithUsages(): Flow<List<GrammarWithUsages>>

    /**
     * 获取跳过的语法（含用法和例句）
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.is_skipped = 1 AND s.is_deleted = 0 AND g.is_delisted = 0
        ORDER BY g.id DESC LIMIT :limit
    """)
    fun getSkippedGrammarsWithUsages(limit: Int): Flow<List<GrammarWithUsages>>

    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.repetition_count > 0
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND s.is_deleted = 0
        AND g.is_delisted = 0
        ORDER BY g.id DESC
    """)
    fun getAllLearnedGrammarsWithUsages(): Flow<List<GrammarWithUsages>>

    @Query("""
        SELECT COUNT(*) FROM grammar_study_states s
        JOIN grammars g ON s.grammar_id = g.id
        WHERE s.repetition_count > 0
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND s.is_deleted = 0
        AND g.is_delisted = 0
    """)
    fun getLearnedGrammarCount(): Flow<Int>

    /**
     * 获取指定等级的已学习语法（含用法和例句）
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.repetition_count > 0
        AND UPPER(g.grammar_level) = UPPER(:level)
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND s.is_deleted = 0
        AND g.is_delisted = 0
        ORDER BY g.id DESC
    """)
    fun getLearnedGrammarsByLevelWithUsages(level: String): Flow<List<GrammarWithUsages>>

    /**
     * 根据ID批量获取语法（含用法和例句）
     */
    @Transaction
    @Query("SELECT * FROM grammars WHERE id IN (:ids)")
    suspend fun getGrammarsByIdsWithUsages(ids: List<Int>): List<GrammarWithUsages>

    /**
     * 搜索语法（含用法和例句）
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE g.grammar LIKE '%' || :query || '%'
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
        ORDER BY g.id ASC
    """)
    fun searchGrammarsWithUsages(query: String): Flow<List<GrammarWithUsages>>

    /**
     * 获取所有语法 (同步) - 用于导出
     */


    /**
     * 获取所有语法 (Cursor) - 用于流式导出
     * 优化：仅导出有进度或状态的语法
     */
    @Query("""
        SELECT
            g.id, g.grammar, g.grammar_level, g.raw_id,
            s.repetition_count AS repetitionCount,
            s.stability AS stability,
            s.difficulty AS difficulty,
            s.interval AS interval,
            s.next_review_date AS nextReviewDate,
            s.is_favorite AS isFavorite,
            s.is_skipped AS isSkipped,
            s.is_deleted AS isDeleted,
            s.deleted_time AS deletedTime,
            s.last_modified_time AS lastModifiedTime,
            s.last_reviewed_date AS lastReviewedDate,
            s.first_learned_date AS firstLearnedDate
        FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.repetition_count > 0
        OR s.is_favorite = 1
        OR s.is_skipped = 1
        OR s.is_deleted = 1
        OR s.first_learned_date IS NOT NULL
        OR s.last_modified_time > 0
    """)
    fun getExportGrammarsCursor(): android.database.Cursor

    @Query("SELECT * FROM grammars")
    suspend fun getAllGrammarsSync(): List<GrammarEntity>

    /**
     * 获取所有语法
     */
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
    """)
    fun getAllGrammars(): Flow<List<GrammarEntity>>

    /**
     * 获取所有已学习的语法 (不包含跳过的)
     */
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.repetition_count > 0
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND s.is_deleted = 0
        AND g.is_delisted = 0
        ORDER BY g.id DESC
    """)
    fun getAllLearnedGrammars(): Flow<List<GrammarEntity>>

    /**
     * 根据等级列表获取语法
     * 数据库中grammar_level存储为大写（N1, N2, N3, N4, N5）
     */
    /**
     * 根据等级列表获取语法
     * 数据库中grammar_level存储为大写（N1, N2, N3, N4, N5）
     * 忽略大小写
     */
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE UPPER(g.grammar_level) IN (:levels)
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
    """)
    fun getAllGrammarsByLevels(levels: List<String>): Flow<List<GrammarEntity>>

    /**
     * 获取全局新语法（未学习且未跳过）
     * 自动遵循 N5 -> N1 的进阶顺序
     */
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE (s.repetition_count IS NULL OR s.repetition_count = 0)
        AND (s.is_skipped = 0 OR s.is_skipped IS NULL)
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
        ORDER BY 
            CASE UPPER(g.grammar_level)
                WHEN 'N5' THEN 1
                WHEN 'N4' THEN 2
                WHEN 'N3' THEN 3
                WHEN 'N2' THEN 4
                WHEN 'N1' THEN 5
                ELSE 99 
            END ASC,
            g.id ASC
    """)
    fun getGlobalNewGrammars(): Flow<List<GrammarEntity>>

    /**
     * 获取到期复习语法
     */
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.next_review_date <= :currentDate
        AND s.repetition_count > 0
        AND s.is_skipped = 0
        AND s.is_deleted = 0
        AND g.is_delisted = 0
        ORDER BY s.next_review_date ASC
    """)
    fun getDueGrammars(currentDate: Long): Flow<List<GrammarEntity>>

    @Query("""
        SELECT COUNT(*) FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.next_review_date <= :currentDate
        AND s.repetition_count > 0
        AND s.is_skipped = 0
        AND s.is_deleted = 0
        AND g.is_delisted = 0
    """)
    fun getDueGrammarsCount(currentDate: Long): Flow<Int>

    /**
     * 获取今日学习的语法
     */
    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.first_learned_date = :todayEpochDay
        AND g.is_delisted = 0
        ORDER BY g.id DESC
    """)
    fun getTodayLearnedGrammars(todayEpochDay: Long): Flow<List<GrammarEntity>>


    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.is_favorite = 1 AND s.is_deleted = 0 AND g.is_delisted = 0 ORDER BY g.id DESC
    """)
    fun getFavoriteGrammars(): Flow<List<GrammarEntity>>

    @Query("UPDATE grammar_study_states SET is_favorite = :isFavorite, last_modified_time = :lastModifiedTime WHERE grammar_id = :grammarId")
    suspend fun updateFavoriteStatus(grammarId: Int, isFavorite: Boolean, lastModifiedTime: Long)

    @Query("""
        SELECT g.* FROM grammars g
        JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE s.is_skipped = 1 AND s.is_deleted = 0 AND g.is_delisted = 0 ORDER BY g.id DESC LIMIT :limit
    """)
    fun getSkippedGrammars(limit: Int): Flow<List<GrammarEntity>>

    @Query("""
        SELECT COUNT(*) FROM grammar_study_states s
        JOIN grammars g ON s.grammar_id = g.id
        WHERE s.is_skipped = 1 AND s.is_deleted = 0 AND g.is_delisted = 0
    """)
    fun getSkippedGrammarsCount(): Flow<Int>

    @Query("SELECT * FROM grammars WHERE id IN (:ids)")
    suspend fun getGrammarsByIds(ids: List<Int>): List<GrammarEntity>

    /**
     * 搜索语法 (匹配标题)
     * 注意：explanation 字段已迁移到 grammar_usages 表
     */
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE g.grammar LIKE '%' || :query || '%'
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
        ORDER BY g.id ASC
    """)
    fun searchGrammars(query: String): Flow<List<GrammarEntity>>

    @Query("DELETE FROM grammar_study_states")
    suspend fun resetAllProgress()

    /**
     * 清空所有收藏
     */
    @Query("UPDATE grammar_study_states SET is_favorite = 0 WHERE is_favorite = 1")
    suspend fun clearAllFavorites()

    /**
     * 获取复习预测
     */
    @Query("""
        SELECT s.next_review_date AS date, COUNT(*) AS count
        FROM grammar_study_states s
        WHERE s.next_review_date BETWEEN :startDateEpochDay AND :endDateEpochDay
        AND s.is_skipped = 0
        GROUP BY s.next_review_date
    """)
    fun getReviewForecast(startDateEpochDay: Long, endDateEpochDay: Long): Flow<List<GrammarReviewForecastTuple>>

    // ========== 等级查询 ==========

    @Query("""
        SELECT DISTINCT w.grammar_level
        FROM grammar_study_states s
        JOIN grammars w ON s.grammar_id = w.id
        WHERE s.last_reviewed_date = :todayEpochDay
    """)
    fun getTodayReviewedGrammarLevels(todayEpochDay: Long): Flow<List<String>>

    @Query("""
        SELECT DISTINCT w.grammar_level
        FROM grammar_study_states s
        JOIN grammars w ON s.grammar_id = w.id
        WHERE s.first_learned_date = :todayEpochDay
    """)
    fun getTodayLearnedGrammarLevels(todayEpochDay: Long): Flow<List<String>>

    @Query("""
        SELECT DISTINCT w.grammar_level
        FROM grammar_study_states s
        JOIN grammars w ON s.grammar_id = w.id
        WHERE s.is_favorite = 1
    """)
    fun getFavoriteGrammarLevels(): Flow<List<String>>

    @Query("""
        SELECT DISTINCT w.grammar_level
        FROM grammar_study_states s
        JOIN grammars w ON s.grammar_id = w.id
        WHERE s.repetition_count > 0
    """)
    fun getLearnedGrammarLevels(): Flow<List<String>>

    @Query("SELECT DISTINCT T2.grammar_level FROM grammar_wrong_answers T1 JOIN grammars T2 ON T1.grammar_id = T2.id")
    fun getWrongAnswerGrammarLevels(): Flow<List<String>>

    /**
     * 获取语法总数
     */
    @Query("SELECT COUNT(*) FROM grammars WHERE is_delisted = 0")
    suspend fun getGrammarCount(): Int

    /**
     * 获取语法等级数（用于判断数据是否完整）
     */
    @Query("SELECT COUNT(DISTINCT grammar_level) FROM grammars WHERE is_delisted = 0")
    suspend fun getGrammarLevelCount(): Int

    // ========== 数据修复 ==========

    /**
     * 获取去重后的保留ID列表 (每个语法只保留ID最小的一个)
     */
    @Query("SELECT MIN(id) FROM grammars GROUP BY grammar, grammar_level")
    suspend fun getDuplicateKeepIds(): List<Int>

    @Query("UPDATE grammars SET is_delisted = 1 WHERE id IN (:ids)")
    suspend fun markAsDelisted(ids: List<Int>): Int

    @Query("SELECT id FROM grammars WHERE is_delisted = 0")
    suspend fun getActiveGrammarIds(): List<Int>

    @Query("SELECT id FROM grammars WHERE UPPER(grammar_level) = UPPER(:level) AND is_delisted = 0")
    suspend fun getActiveGrammarIdsByLevel(level: String): List<Int>

    /**
     * 将指定等级下，不在给定 ID 列表中的语法标记为已下架
     */
    @Query("UPDATE grammars SET is_delisted = 1 WHERE UPPER(grammar_level) = UPPER(:level) AND id NOT IN (:jsonIds)")
    suspend fun markMissingAsDelisted(level: String, jsonIds: List<Int>): Int

    @Query("UPDATE grammars SET is_delisted = 1 WHERE id NOT IN (:ids)")
    suspend fun markAllMissingAsDelisted(ids: List<Int>): Int

    // ========== AI 工坊专用 ==========

    /**
     * 随机获取指定等级的一个语法（含用法和例句）
     * 用于 AI 工坊语法专项模式的随机抽题
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE UPPER(g.grammar_level) = UPPER(:level)
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
        ORDER BY RANDOM()
        LIMIT 1
    """)
    suspend fun getRandomGrammarWithUsagesByLevel(level: String): GrammarWithUsages?

    /**
     * 随机获取指定等级的一个语法（含用法和例句），并排除已给定的 ID 列表
     */
    @Transaction
    @Query("""
        SELECT g.* FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE UPPER(g.grammar_level) = UPPER(:level)
        AND g.id NOT IN (:excludeIds)
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
        ORDER BY RANDOM()
        LIMIT 1
    """)
    suspend fun getRandomGrammarWithUsagesByLevelExcept(level: String, excludeIds: List<Int>): GrammarWithUsages?

    /**
     * 获取指定等级的语法总数
     * 用于 AI 工坊语法专项模式的空数据兜底判断
     */
    @Query("""
        SELECT COUNT(*) FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE UPPER(g.grammar_level) = UPPER(:level)
        AND (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
    """)
    suspend fun getGrammarCountByLevel(level: String): Int

    /**
     * 按等级统计可用语法总数
     */
    @Query("""
        SELECT UPPER(g.grammar_level) AS level, COUNT(*) AS count
        FROM grammars g
        LEFT JOIN grammar_study_states s ON g.id = s.grammar_id
        WHERE (s.is_deleted = 0 OR s.is_deleted IS NULL)
        AND g.is_delisted = 0
        GROUP BY UPPER(g.grammar_level)
    """)
    fun getGrammarTotalCountsByLevel(): Flow<List<GrammarLevelCountTuple>>
}

data class GrammarReviewForecastTuple(
    val date: Long,
    val count: Int
)

data class GrammarLevelCountTuple(
    val level: String,
    val count: Int
)

data class GrammarIdRawIdTuple(
    val id: Int,
    @androidx.room.ColumnInfo(name = "raw_id")
    val rawId: String
)
