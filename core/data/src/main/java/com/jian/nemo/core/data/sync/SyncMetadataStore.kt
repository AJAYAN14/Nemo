package com.jian.nemo.core.data.sync

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.jian.nemo.core.common.util.DateTimeUtils
import com.jian.nemo.core.data.datastore.PreferencesKeys
import com.jian.nemo.core.data.local.dao.StudyRecordDao
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class LocalSessionSnapshot(
    val mode: String,
    val ids: List<Int>,
    val currentIndex: Int,
    val level: String,
    val sessionDate: Long,
    val steps: Map<Int, Int>,
    val waitingUntil: Long,
    val isAnswerShown: Boolean,
    val lastModifiedTime: Long
)

@Singleton
class SyncMetadataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val studyRecordDao: StudyRecordDao
) {
    suspend fun getOrCreateDeviceId(): String {
        val current = dataStore.data.first()[PreferencesKeys.SYNC_DEVICE_ID]
        if (!current.isNullOrBlank()) return current
        val created = UUID.randomUUID().toString()
        dataStore.edit { prefs ->
            val existing = prefs[PreferencesKeys.SYNC_DEVICE_ID]
            if (existing.isNullOrBlank()) {
                prefs[PreferencesKeys.SYNC_DEVICE_ID] = created
            }
        }
        return dataStore.data.first()[PreferencesKeys.SYNC_DEVICE_ID] ?: created
    }

    suspend fun getWordCursor(): String? = dataStore.data.first()[PreferencesKeys.SYNC_LAST_WORD_CURSOR]
    suspend fun setWordCursor(cursor: String) {
        dataStore.edit { it[PreferencesKeys.SYNC_LAST_WORD_CURSOR] = cursor }
    }

    suspend fun getGrammarCursor(): String? = dataStore.data.first()[PreferencesKeys.SYNC_LAST_GRAMMAR_CURSOR]
    suspend fun setGrammarCursor(cursor: String) {
        dataStore.edit { it[PreferencesKeys.SYNC_LAST_GRAMMAR_CURSOR] = cursor }
    }

    suspend fun getShardCursor(): String? = dataStore.data.first()[PreferencesKeys.SYNC_LAST_SHARD_CURSOR]
    suspend fun setShardCursor(cursor: String) {
        dataStore.edit { it[PreferencesKeys.SYNC_LAST_SHARD_CURSOR] = cursor }
    }

    suspend fun getSessionCursor(): String? = dataStore.data.first()[PreferencesKeys.SYNC_LAST_SESSION_CURSOR]
    suspend fun setSessionCursor(cursor: String) {
        dataStore.edit { it[PreferencesKeys.SYNC_LAST_SESSION_CURSOR] = cursor }
    }

    suspend fun getResetEpoch(): Long = dataStore.data.first()[PreferencesKeys.SYNC_RESET_EPOCH] ?: 0L
    suspend fun setResetEpoch(epoch: Long) {
        dataStore.edit { it[PreferencesKeys.SYNC_RESET_EPOCH] = epoch }
    }

    suspend fun getInitialMigratedUserId(): String? =
        dataStore.data.first()[PreferencesKeys.SYNC_INITIAL_MIGRATED_USER_ID]

    suspend fun setInitialMigratedUserId(userId: String) {
        dataStore.edit { it[PreferencesKeys.SYNC_INITIAL_MIGRATED_USER_ID] = userId }
    }

    suspend fun clearInitialMigratedUserId() {
        dataStore.edit { it.remove(PreferencesKeys.SYNC_INITIAL_MIGRATED_USER_ID) }
    }

    suspend fun getLearningDayResetHour(): Int =
        dataStore.data.first()[PreferencesKeys.LEARNING_DAY_RESET_HOUR] ?: 4

    suspend fun readLocalLearningPreferences(): LearningPreferencesSnapshot {
        val prefs = dataStore.data.first()
        return LearningPreferencesSnapshot(
            dailyGoal = prefs[PreferencesKeys.DAILY_GOAL] ?: LearningPreferencesDefaults.DAILY_GOAL,
            grammarDailyGoal = prefs[PreferencesKeys.GRAMMAR_DAILY_GOAL] ?: LearningPreferencesDefaults.GRAMMAR_DAILY_GOAL,
            learningDayResetHour = prefs[PreferencesKeys.LEARNING_DAY_RESET_HOUR] ?: LearningPreferencesDefaults.RESET_HOUR,
            isRandomNewContentEnabled = prefs[PreferencesKeys.IS_RANDOM_NEW_CONTENT_ENABLED] ?: LearningPreferencesDefaults.RANDOM_NEW_CONTENT,
            targetRetention = prefs[PreferencesKeys.TARGET_RETENTION] ?: LearningPreferencesDefaults.TARGET_RETENTION,
            learningSteps = prefs[PreferencesKeys.LEARNING_STEPS] ?: LearningPreferencesDefaults.STEPS,
            relearningSteps = prefs[PreferencesKeys.RELEARNING_STEPS] ?: LearningPreferencesDefaults.STEPS,
            sessionBatchSize = prefs[PreferencesKeys.SESSION_BATCH_SIZE] ?: LearningPreferencesDefaults.SESSION_BATCH_SIZE,
            maxDailyReviews = prefs[PreferencesKeys.MAX_DAILY_REVIEWS] ?: LearningPreferencesDefaults.MAX_DAILY_REVIEWS,
            backlogNewItemStrategy = prefs[PreferencesKeys.BACKLOG_NEW_ITEM_STRATEGY] ?: LearningPreferencesDefaults.BACKLOG_STRATEGY,
            leechThreshold = prefs[PreferencesKeys.LEECH_THRESHOLD] ?: LearningPreferencesDefaults.LEECH_THRESHOLD,
            leechAction = prefs[PreferencesKeys.LEECH_ACTION] ?: LearningPreferencesDefaults.LEECH_ACTION,
            learnAheadLimit = prefs[PreferencesKeys.LEARN_AHEAD_LIMIT] ?: LearningPreferencesDefaults.LEARN_AHEAD_LIMIT,
            lastModifiedTime = prefs[PreferencesKeys.LEARNING_PREFS_LAST_MODIFIED_TIME] ?: 0L
        ).normalized()
    }

    suspend fun getLocalLearningPreferencesModifiedTime(): Long =
        dataStore.data.first()[PreferencesKeys.LEARNING_PREFS_LAST_MODIFIED_TIME] ?: 0L

    suspend fun setLocalLearningPreferencesModifiedTime(timestamp: Long) {
        dataStore.edit { it[PreferencesKeys.LEARNING_PREFS_LAST_MODIFIED_TIME] = timestamp }
    }

    /**
     * 将远端学习偏好整体写入本地，不回写云端，也不改动 LAST_SETTINGS_MODIFIED_TIME。
     * @return 学习日重置时间是否发生变化
     */
    suspend fun applyRemoteLearningPreferences(remote: LearningPreferencesSnapshot): Boolean {
        val n = remote.normalized()
        var resetHourChanged = false
        dataStore.edit { prefs ->
            val oldResetHour = prefs[PreferencesKeys.LEARNING_DAY_RESET_HOUR] ?: LearningPreferencesDefaults.RESET_HOUR
            resetHourChanged = oldResetHour != n.learningDayResetHour
            prefs[PreferencesKeys.DAILY_GOAL] = n.dailyGoal
            prefs[PreferencesKeys.GRAMMAR_DAILY_GOAL] = n.grammarDailyGoal
            prefs.remove(PreferencesKeys.PENDING_DAILY_GOAL)
            prefs.remove(PreferencesKeys.PENDING_GRAMMAR_DAILY_GOAL)
            prefs.remove(PreferencesKeys.PENDING_GOAL_SET_DATE)
            prefs[PreferencesKeys.LEARNING_DAY_RESET_HOUR] = n.learningDayResetHour
            prefs[PreferencesKeys.IS_RANDOM_NEW_CONTENT_ENABLED] = n.isRandomNewContentEnabled
            prefs[PreferencesKeys.TARGET_RETENTION] = n.targetRetention
            prefs[PreferencesKeys.LEARNING_STEPS] = n.learningSteps
            prefs[PreferencesKeys.RELEARNING_STEPS] = n.relearningSteps
            prefs[PreferencesKeys.SESSION_BATCH_SIZE] = n.sessionBatchSize
            prefs[PreferencesKeys.MAX_DAILY_REVIEWS] = n.maxDailyReviews
            prefs[PreferencesKeys.BACKLOG_NEW_ITEM_STRATEGY] = n.backlogNewItemStrategy
            prefs[PreferencesKeys.LEECH_THRESHOLD] = n.leechThreshold
            prefs[PreferencesKeys.LEECH_ACTION] = n.leechAction
            prefs[PreferencesKeys.LEARN_AHEAD_LIMIT] = n.learnAheadLimit
            prefs[PreferencesKeys.LEARNING_PREFS_LAST_MODIFIED_TIME] = n.lastModifiedTime
        }
        return resetHourChanged
    }

    suspend fun getLocalSessionModifiedTime(mode: String): Long {
        val prefs = dataStore.data.first()
        return if (mode == "word") {
            prefs[PreferencesKeys.SESSION_WORD_LAST_MODIFIED] ?: 0L
        } else {
            prefs[PreferencesKeys.SESSION_GRAMMAR_LAST_MODIFIED] ?: 0L
        }
    }

    suspend fun readLocalSessionSnapshot(mode: String): LocalSessionSnapshot? {
        val prefs = dataStore.data.first()
        val resetHour = prefs[PreferencesKeys.LEARNING_DAY_RESET_HOUR] ?: 4
        val today = DateTimeUtils.getLearningDay(resetHour)
        val isWord = mode == "word"
        val idsString = prefs[if (isWord) PreferencesKeys.SESSION_WORD_IDS else PreferencesKeys.SESSION_GRAMMAR_IDS].orEmpty()
        val level = prefs[if (isWord) PreferencesKeys.SESSION_LEVEL else PreferencesKeys.SESSION_GRAMMAR_LEVEL]
        val startDate = prefs[if (isWord) PreferencesKeys.SESSION_START_DATE else PreferencesKeys.SESSION_GRAMMAR_START_DATE] ?: 0L
        if (idsString.isBlank() || level.isNullOrBlank() || startDate != today) return null

        val ids = idsString.split(",").mapNotNull { it.toIntOrNull() }
        if (ids.isEmpty()) return null

        val stepsString = prefs[if (isWord) PreferencesKeys.SESSION_WORD_STEPS else PreferencesKeys.SESSION_GRAMMAR_STEPS].orEmpty()
        val steps = if (stepsString.isNotBlank()) {
            stepsString.split("|").mapNotNull { entry ->
                val parts = entry.split(":")
                val k = parts.getOrNull(0)?.toIntOrNull()
                val v = parts.getOrNull(1)?.toIntOrNull()
                if (k != null && v != null) k to v else null
            }.toMap()
        } else {
            emptyMap()
        }

        val currentIndex = prefs[if (isWord) PreferencesKeys.SESSION_CURRENT_INDEX else PreferencesKeys.SESSION_GRAMMAR_CURRENT_INDEX] ?: 0
        val waitingUntil = prefs[PreferencesKeys.SESSION_WAITING_UNTIL] ?: 0L
        val isAnswerShown = prefs[if (isWord) PreferencesKeys.SESSION_WORD_ANSWER_SHOWN else PreferencesKeys.SESSION_GRAMMAR_ANSWER_SHOWN] ?: false
        val lastModified = prefs[if (isWord) PreferencesKeys.SESSION_WORD_LAST_MODIFIED else PreferencesKeys.SESSION_GRAMMAR_LAST_MODIFIED]
            ?: DateTimeUtils.getCurrentCompensatedMillis()

        return LocalSessionSnapshot(
            mode = mode,
            ids = ids,
            currentIndex = currentIndex,
            level = level,
            sessionDate = startDate,
            steps = steps,
            waitingUntil = waitingUntil,
            isAnswerShown = isAnswerShown,
            lastModifiedTime = lastModified
        )
    }

    suspend fun applyRemoteSessionToLocal(
        mode: String,
        ids: List<Int>,
        currentIndex: Int,
        level: String,
        sessionDate: Long,
        steps: Map<Int, Int>,
        waitingUntil: Long,
        isAnswerShown: Boolean,
        isCleared: Boolean,
        lastModifiedTime: Long
    ) {
        val isWord = mode == "word"
        dataStore.edit { prefs ->
            if (isCleared || ids.isEmpty()) {
                if (isWord) {
                    prefs.remove(PreferencesKeys.SESSION_WORD_IDS)
                    prefs.remove(PreferencesKeys.SESSION_CURRENT_INDEX)
                    prefs.remove(PreferencesKeys.SESSION_LEVEL)
                    prefs.remove(PreferencesKeys.SESSION_START_DATE)
                    prefs.remove(PreferencesKeys.SESSION_WORD_STEPS)
                    prefs.remove(PreferencesKeys.SESSION_WORD_ANSWER_SHOWN)
                    prefs.remove(PreferencesKeys.SESSION_WORD_DUE_TIMES)
                    prefs[PreferencesKeys.SESSION_WORD_LAST_MODIFIED] = lastModifiedTime
                } else {
                    prefs.remove(PreferencesKeys.SESSION_GRAMMAR_IDS)
                    prefs.remove(PreferencesKeys.SESSION_GRAMMAR_CURRENT_INDEX)
                    prefs.remove(PreferencesKeys.SESSION_GRAMMAR_LEVEL)
                    prefs.remove(PreferencesKeys.SESSION_GRAMMAR_START_DATE)
                    prefs.remove(PreferencesKeys.SESSION_GRAMMAR_STEPS)
                    prefs.remove(PreferencesKeys.SESSION_GRAMMAR_ANSWER_SHOWN)
                    prefs.remove(PreferencesKeys.SESSION_GRAMMAR_DUE_TIMES)
                    prefs[PreferencesKeys.SESSION_GRAMMAR_LAST_MODIFIED] = lastModifiedTime
                }
            } else {
                val safeIndex = currentIndex.coerceIn(0, (ids.size - 1).coerceAtLeast(0))
                val idsString = ids.joinToString(",")
                val stepsString = steps.entries.joinToString("|") { "${it.key}:${it.value}" }
                if (isWord) {
                    prefs[PreferencesKeys.SESSION_WORD_IDS] = idsString
                    prefs[PreferencesKeys.SESSION_CURRENT_INDEX] = safeIndex
                    prefs[PreferencesKeys.SESSION_LEVEL] = level
                    prefs[PreferencesKeys.SESSION_START_DATE] = sessionDate
                    prefs[PreferencesKeys.SESSION_WORD_STEPS] = stepsString
                    prefs[PreferencesKeys.SESSION_WAITING_UNTIL] = waitingUntil
                    prefs[PreferencesKeys.SESSION_WORD_ANSWER_SHOWN] = isAnswerShown
                    prefs[PreferencesKeys.SESSION_WORD_LAST_MODIFIED] = lastModifiedTime
                } else {
                    prefs[PreferencesKeys.SESSION_GRAMMAR_IDS] = idsString
                    prefs[PreferencesKeys.SESSION_GRAMMAR_CURRENT_INDEX] = safeIndex
                    prefs[PreferencesKeys.SESSION_GRAMMAR_LEVEL] = level
                    prefs[PreferencesKeys.SESSION_GRAMMAR_START_DATE] = sessionDate
                    prefs[PreferencesKeys.SESSION_GRAMMAR_STEPS] = stepsString
                    prefs[PreferencesKeys.SESSION_WAITING_UNTIL] = waitingUntil
                    prefs[PreferencesKeys.SESSION_GRAMMAR_ANSWER_SHOWN] = isAnswerShown
                    prefs[PreferencesKeys.SESSION_GRAMMAR_LAST_MODIFIED] = lastModifiedTime
                }
            }
        }
    }

    suspend fun refreshDerivedStreakStats() {
        val prefs = dataStore.data.first()
        val resetHour = prefs[PreferencesKeys.LEARNING_DAY_RESET_HOUR] ?: 4
        val today = DateTimeUtils.getLearningDay(resetHour)
        val records = studyRecordDao.getAllStudyRecordsSync()
        val activeDates = records.filter {
            !it.isDeleted && (
                it.learnedWords > 0 ||
                    it.learnedGrammars > 0 ||
                    it.reviewedWords > 0 ||
                    it.reviewedGrammars > 0 ||
                    it.skippedWords > 0 ||
                    it.skippedGrammars > 0 ||
                    it.testCount > 0
                )
        }.map { it.date }
        val (streak, latestDate, totalDays) = SyncMergeRules.computeStreakSummary(activeDates, today)
        dataStore.edit { mutable ->
            mutable[PreferencesKeys.DAILY_STREAK] = streak
            mutable[PreferencesKeys.TOTAL_STUDY_DAYS] = totalDays
            if (latestDate > 0L) {
                mutable[PreferencesKeys.LAST_STUDY_DATE] = latestDate
            } else {
                mutable.remove(PreferencesKeys.LAST_STUDY_DATE)
            }
        }
    }

    suspend fun clearSyncCursors() {
        dataStore.edit { prefs ->
            prefs.remove(PreferencesKeys.SYNC_LAST_WORD_CURSOR)
            prefs.remove(PreferencesKeys.SYNC_LAST_GRAMMAR_CURSOR)
            prefs.remove(PreferencesKeys.SYNC_LAST_SHARD_CURSOR)
            prefs.remove(PreferencesKeys.SYNC_LAST_SESSION_CURSOR)
            prefs.remove(PreferencesKeys.SYNC_RESET_EPOCH)
            prefs.remove(PreferencesKeys.SYNC_INITIAL_MIGRATED_USER_ID)
            prefs.remove(PreferencesKeys.SESSION_WORD_LAST_MODIFIED)
            prefs.remove(PreferencesKeys.SESSION_GRAMMAR_LAST_MODIFIED)
            prefs.remove(PreferencesKeys.LEARNING_PREFS_LAST_MODIFIED_TIME)
        }
    }
}
