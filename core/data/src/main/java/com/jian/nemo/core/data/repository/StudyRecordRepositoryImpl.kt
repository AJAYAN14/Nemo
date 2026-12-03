package com.jian.nemo.core.data.repository

import androidx.room.withTransaction
import com.jian.nemo.core.common.Result
import com.jian.nemo.core.common.util.DateTimeUtils
import com.jian.nemo.core.data.local.NemoDatabase
import com.jian.nemo.core.data.local.dao.StudyRecordDao
import com.jian.nemo.core.data.local.dao.StudyRecordShardDao
import com.jian.nemo.core.data.local.entity.StudyRecordEntity
import com.jian.nemo.core.data.local.entity.StudyRecordShardEntity
import com.jian.nemo.core.data.mapper.StudyRecordMapper.toDomainModel
import com.jian.nemo.core.data.mapper.StudyRecordMapper.toDomainModels
import com.jian.nemo.core.data.mapper.StudyRecordMapper.toEntity
import com.jian.nemo.core.data.sync.RealtimeSyncEngine
import com.jian.nemo.core.domain.model.StudyRecord
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.repository.StudyRecordRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StudyRecordRepositoryImpl @Inject constructor(
    private val database: NemoDatabase,
    private val studyRecordDao: StudyRecordDao,
    private val studyRecordShardDao: StudyRecordShardDao,
    private val settingsRepository: SettingsRepository,
    private val syncEngine: RealtimeSyncEngine
) : StudyRecordRepository {

    override fun getRecordByDate(date: Long): Flow<StudyRecord?> {
        return studyRecordDao.getByDate(date)
            .map { it?.toDomainModel() }
            .catch { e ->
                println("❌ 获取学习记录失败: date=$date, error=${e.message}")
                emit(null)
            }.flowOn(kotlinx.coroutines.Dispatchers.IO)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getTodayRecord(): Flow<StudyRecord?> {
        return settingsRepository.learningDayResetHourFlow.flatMapLatest { resetHour ->
            val today = DateTimeUtils.getLearningDay(resetHour)
            getRecordByDate(today)
        }
    }

    override fun getAllRecords(): Flow<List<StudyRecord>> {
        return studyRecordDao.getAllRecords()
            .map { it.toDomainModels() }
            .catch { e ->
                println("❌ 获取所有学习记录失败: error=${e.message}")
                emit(emptyList())
            }.flowOn(kotlinx.coroutines.Dispatchers.IO)
    }

    override fun getRecordsBetween(startDate: Long, endDate: Long): Flow<List<StudyRecord>> {
        return studyRecordDao.getRecordsBetween(startDate, endDate)
            .map { it.toDomainModels() }
            .catch { e ->
                println("❌ 获取学习记录范围失败: error=${e.message}")
                emit(emptyList())
            }.flowOn(kotlinx.coroutines.Dispatchers.IO)
    }

    override fun getTotalStudyDays(): Flow<Int> {
        return studyRecordDao.getTotalStudyDays()
            .catch { e ->
                println("❌ 获取总学习天数失败: error=${e.message}")
                emit(0)
            }.flowOn(kotlinx.coroutines.Dispatchers.IO)
    }

    override fun getDailyActivityCounts(startDate: Long, endDate: Long): Flow<Map<Long, Int>> {
        return studyRecordDao.getDailyActivityCounts(startDate, endDate)
            .map { list ->
                list.associate { it.date to it.totalCount }
            }
            .catch { e ->
                println("❌ 获取热力图数据失败: error=${e.message}")
                emit(emptyMap())
            }.flowOn(kotlinx.coroutines.Dispatchers.IO)
    }

    override suspend fun upsertRecord(record: StudyRecord): Result<Unit> = withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val deviceId = syncEngine.getLocalDeviceId()
            val resetEpoch = syncEngine.getCurrentResetEpoch()
            val now = DateTimeUtils.getCurrentCompensatedMillis()
            val entity = record.toEntity()
            val shard = database.withTransaction {
                val allShards = studyRecordShardDao.getShardsForDate(record.date)
                val otherSum = allShards.filter { it.deviceId != deviceId && it.resetEpoch >= resetEpoch && !it.isDeleted }
                val ownShard = StudyRecordShardEntity(
                    date = record.date,
                    deviceId = deviceId,
                    learnedWords = (record.learnedWords - otherSum.sumOf { it.learnedWords }).coerceAtLeast(0),
                    learnedGrammars = (record.learnedGrammars - otherSum.sumOf { it.learnedGrammars }).coerceAtLeast(0),
                    reviewedWords = (record.reviewedWords - otherSum.sumOf { it.reviewedWords }).coerceAtLeast(0),
                    reviewedGrammars = (record.reviewedGrammars - otherSum.sumOf { it.reviewedGrammars }).coerceAtLeast(0),
                    skippedWords = (record.skippedWords - otherSum.sumOf { it.skippedWords }).coerceAtLeast(0),
                    skippedGrammars = (record.skippedGrammars - otherSum.sumOf { it.skippedGrammars }).coerceAtLeast(0),
                    testCount = (record.testCount - otherSum.sumOf { it.testCount }).coerceAtLeast(0),
                    resetEpoch = resetEpoch,
                    isDeleted = entity.isDeleted,
                    deletedTime = entity.deletedTime,
                    lastModifiedTime = now
                )
                studyRecordShardDao.upsert(ownShard)
                studyRecordDao.insert(entity)
                ownShard
            }
            syncEngine.enqueueStudyShard(shard)
            Result.Success(Unit)
        } catch (e: Exception) {
            println("❌ 保存学习记录失败: error=${e.message}")
            Result.Error(e)
        }
    }

    private suspend fun updateShardForDate(
        targetDate: Long? = null,
        transform: (StudyRecordShardEntity) -> StudyRecordShardEntity
    ): Result<Unit> = withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val today = targetDate ?: run {
                val resetHour = settingsRepository.learningDayResetHourFlow.first()
                DateTimeUtils.getLearningDay(resetHour)
            }

            runCatching {
                if (targetDate != null) {
                    settingsRepository.updateDailyStreakForDate(today)
                } else {
                    settingsRepository.updateDailyStreak()
                }
            }.onFailure { e -> println("⚠️ 更新连续学习天数失败: ${e.message}") }

            val deviceId = syncEngine.getLocalDeviceId()
            val resetEpoch = syncEngine.getCurrentResetEpoch()
            val now = DateTimeUtils.getCurrentCompensatedMillis()

            val updatedShard = database.withTransaction {
                val existingShards = studyRecordShardDao.getShardsForDate(today)
                if (existingShards.isEmpty()) {
                    val legacyToday = studyRecordDao.getByDate(today).first()
                    if (legacyToday != null && !legacyToday.isDeleted) {
                        studyRecordShardDao.upsert(
                            StudyRecordShardEntity(
                                date = today,
                                deviceId = deviceId,
                                learnedWords = legacyToday.learnedWords,
                                learnedGrammars = legacyToday.learnedGrammars,
                                reviewedWords = legacyToday.reviewedWords,
                                reviewedGrammars = legacyToday.reviewedGrammars,
                                skippedWords = legacyToday.skippedWords,
                                skippedGrammars = legacyToday.skippedGrammars,
                                testCount = legacyToday.testCount,
                                resetEpoch = resetEpoch,
                                lastModifiedTime = legacyToday.timestamp
                            )
                        )
                    }
                }

                val currentOwn = studyRecordShardDao.getByKey(today, deviceId)
                    ?: StudyRecordShardEntity(
                        date = today,
                        deviceId = deviceId,
                        resetEpoch = resetEpoch,
                        lastModifiedTime = now
                    )

                val nextOwn = transform(currentOwn).copy(
                    resetEpoch = resetEpoch,
                    isDeleted = false,
                    deletedTime = 0L,
                    lastModifiedTime = now
                )
                studyRecordShardDao.upsert(nextOwn)

                val agg = studyRecordShardDao.aggregateActiveForDate(today, resetEpoch)
                if (agg != null) {
                    studyRecordDao.insert(
                        StudyRecordEntity(
                            date = agg.date,
                            learnedWords = agg.learnedWords.coerceAtLeast(0),
                            learnedGrammars = agg.learnedGrammars.coerceAtLeast(0),
                            reviewedWords = agg.reviewedWords.coerceAtLeast(0),
                            reviewedGrammars = agg.reviewedGrammars.coerceAtLeast(0),
                            skippedWords = agg.skippedWords.coerceAtLeast(0),
                            skippedGrammars = agg.skippedGrammars.coerceAtLeast(0),
                            testCount = agg.testCount.coerceAtLeast(0),
                            isDeleted = false,
                            deletedTime = 0L,
                            timestamp = now
                        )
                    )
                }
                nextOwn
            }

            syncEngine.enqueueStudyShard(updatedShard)
            Result.Success(Unit)
        } catch (e: Exception) {
            println("❌ 更新今日学习分片失败: error=${e.message}")
            Result.Error(e)
        }
    }

    override suspend fun incrementLearnedWords(count: Int): Result<Unit> =
        updateShardForDate { it.copy(learnedWords = (it.learnedWords + count).coerceAtLeast(0)) }

    override suspend fun incrementLearnedWordsOnDate(count: Int, date: Long): Result<Unit> =
        updateShardForDate(targetDate = date) { it.copy(learnedWords = (it.learnedWords + count).coerceAtLeast(0)) }

    override suspend fun incrementLearnedGrammars(count: Int): Result<Unit> =
        updateShardForDate { it.copy(learnedGrammars = (it.learnedGrammars + count).coerceAtLeast(0)) }

    override suspend fun incrementLearnedGrammarsOnDate(count: Int, date: Long): Result<Unit> =
        updateShardForDate(targetDate = date) { it.copy(learnedGrammars = (it.learnedGrammars + count).coerceAtLeast(0)) }

    override suspend fun incrementReviewedWords(count: Int): Result<Unit> =
        updateShardForDate { it.copy(reviewedWords = (it.reviewedWords + count).coerceAtLeast(0)) }

    override suspend fun incrementReviewedWordsOnDate(count: Int, date: Long): Result<Unit> =
        updateShardForDate(targetDate = date) { it.copy(reviewedWords = (it.reviewedWords + count).coerceAtLeast(0)) }

    override suspend fun incrementReviewedGrammars(count: Int): Result<Unit> =
        updateShardForDate { it.copy(reviewedGrammars = (it.reviewedGrammars + count).coerceAtLeast(0)) }

    override suspend fun incrementReviewedGrammarsOnDate(count: Int, date: Long): Result<Unit> =
        updateShardForDate(targetDate = date) { it.copy(reviewedGrammars = (it.reviewedGrammars + count).coerceAtLeast(0)) }

    override suspend fun incrementSkippedWords(count: Int): Result<Unit> =
        updateShardForDate { it.copy(skippedWords = (it.skippedWords + count).coerceAtLeast(0)) }

    override suspend fun incrementSkippedGrammars(count: Int): Result<Unit> =
        updateShardForDate { it.copy(skippedGrammars = (it.skippedGrammars + count).coerceAtLeast(0)) }

    override suspend fun incrementTestCount(count: Int): Result<Unit> =
        updateShardForDate { it.copy(testCount = (it.testCount + count).coerceAtLeast(0)) }

    override suspend fun deleteByDate(date: Long): Result<Unit> = withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val now = DateTimeUtils.getCurrentCompensatedMillis()
            val deviceId = syncEngine.getLocalDeviceId()
            val resetEpoch = syncEngine.getCurrentResetEpoch()
            val deletedShard = database.withTransaction {
                val own = studyRecordShardDao.getByKey(date, deviceId)
                    ?: StudyRecordShardEntity(date = date, deviceId = deviceId, resetEpoch = resetEpoch)
                val marked = own.copy(
                    isDeleted = true,
                    deletedTime = now,
                    lastModifiedTime = now,
                    resetEpoch = resetEpoch
                )
                studyRecordShardDao.upsert(marked)
                val agg = studyRecordShardDao.aggregateActiveForDate(date, resetEpoch)
                if (agg == null) {
                    studyRecordDao.markDeletedByDate(date, now)
                } else {
                    studyRecordDao.insert(
                        StudyRecordEntity(
                            date = agg.date,
                            learnedWords = agg.learnedWords.coerceAtLeast(0),
                            learnedGrammars = agg.learnedGrammars.coerceAtLeast(0),
                            reviewedWords = agg.reviewedWords.coerceAtLeast(0),
                            reviewedGrammars = agg.reviewedGrammars.coerceAtLeast(0),
                            skippedWords = agg.skippedWords.coerceAtLeast(0),
                            skippedGrammars = agg.skippedGrammars.coerceAtLeast(0),
                            testCount = agg.testCount.coerceAtLeast(0),
                            isDeleted = false,
                            deletedTime = 0L,
                            timestamp = now
                        )
                    )
                }
                marked
            }
            syncEngine.enqueueStudyShard(deletedShard)
            Result.Success(Unit)
        } catch (e: Exception) {
            println("❌ 删除学习记录失败: error=${e.message}")
            Result.Error(e)
        }
    }

    override suspend fun deleteAll(): Result<Unit> = withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            studyRecordDao.deleteAll()
            studyRecordShardDao.clearAll()
            println("✅ 所有学习记录已删除")
            Result.Success(Unit)
        } catch (e: Exception) {
            println("❌ 删除所有学习记录失败: error=${e.message}")
            Result.Error(e)
        }
    }
}
