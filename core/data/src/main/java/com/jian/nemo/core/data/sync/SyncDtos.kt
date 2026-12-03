package com.jian.nemo.core.data.sync

import com.jian.nemo.core.data.local.entity.GrammarStudyStateEntity
import com.jian.nemo.core.data.local.entity.StudyRecordEntity
import com.jian.nemo.core.data.local.entity.StudyRecordShardEntity
import com.jian.nemo.core.data.local.entity.WordStudyStateEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object SyncEntityTypes {
    const val WORD_STATE = "word_state"
    const val GRAMMAR_STATE = "grammar_state"
    const val STUDY_SHARD = "study_shard"
    const val SYNC_META = "sync_meta"
    const val LEARNING_SESSION = "learning_session"
    const val LEARNING_PREFERENCES = "learning_preferences"
    const val LEGACY_SHARD_DEVICE_ID = "legacy_migration"
}

@Serializable
data class RemoteWordStudyStateDto(
    @SerialName("user_id") val userId: String,
    @SerialName("word_raw_id") val wordRawId: String,
    @SerialName("repetition_count") val repetitionCount: Int = 0,
    @SerialName("stability") val stability: Float = 0f,
    @SerialName("difficulty") val difficulty: Float = 0f,
    @SerialName("interval") val interval: Int = 0,
    @SerialName("next_review_date") val nextReviewDate: Long = 0L,
    @SerialName("last_reviewed_date") val lastReviewedDate: Long? = null,
    @SerialName("first_learned_date") val firstLearnedDate: Long? = null,
    @SerialName("type") val type: Int = 0,
    @SerialName("is_favorite") val isFavorite: Boolean = false,
    @SerialName("is_skipped") val isSkipped: Boolean = false,
    @SerialName("buried_until_day") val buriedUntilDay: Long = 0L,
    @SerialName("last_modified_time") val lastModifiedTime: Long = 0L,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("deleted_time") val deletedTime: Long = 0L,
    @SerialName("source_device_id") val sourceDeviceId: String = "",
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class RemoteGrammarStudyStateDto(
    @SerialName("user_id") val userId: String,
    @SerialName("grammar_raw_id") val grammarRawId: String,
    @SerialName("repetition_count") val repetitionCount: Int = 0,
    @SerialName("stability") val stability: Float = 0f,
    @SerialName("difficulty") val difficulty: Float = 0f,
    @SerialName("interval") val interval: Int = 0,
    @SerialName("next_review_date") val nextReviewDate: Long = 0L,
    @SerialName("last_reviewed_date") val lastReviewedDate: Long? = null,
    @SerialName("first_learned_date") val firstLearnedDate: Long? = null,
    @SerialName("type") val type: Int = 0,
    @SerialName("is_favorite") val isFavorite: Boolean = false,
    @SerialName("is_skipped") val isSkipped: Boolean = false,
    @SerialName("buried_until_day") val buriedUntilDay: Long = 0L,
    @SerialName("last_modified_time") val lastModifiedTime: Long = 0L,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("deleted_time") val deletedTime: Long = 0L,
    @SerialName("source_device_id") val sourceDeviceId: String = "",
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class RemoteStudyRecordShardDto(
    @SerialName("user_id") val userId: String,
    @SerialName("date") val date: Long,
    @SerialName("device_id") val deviceId: String,
    @SerialName("learned_words") val learnedWords: Int = 0,
    @SerialName("learned_grammars") val learnedGrammars: Int = 0,
    @SerialName("reviewed_words") val reviewedWords: Int = 0,
    @SerialName("reviewed_grammars") val reviewedGrammars: Int = 0,
    @SerialName("skipped_words") val skippedWords: Int = 0,
    @SerialName("skipped_grammars") val skippedGrammars: Int = 0,
    @SerialName("test_count") val testCount: Int = 0,
    @SerialName("reset_epoch") val resetEpoch: Long = 0L,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("deleted_time") val deletedTime: Long = 0L,
    @SerialName("last_modified_time") val lastModifiedTime: Long = 0L,
    @SerialName("source_device_id") val sourceDeviceId: String = "",
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class RemoteSyncMetaDto(
    @SerialName("user_id") val userId: String,
    @SerialName("reset_epoch") val resetEpoch: Long = 0L,
    @SerialName("source_device_id") val sourceDeviceId: String = "",
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class RemoteLearningSessionDto(
    @SerialName("user_id") val userId: String,
    @SerialName("mode") val mode: String,
    @SerialName("item_raw_ids") val itemRawIds: List<String> = emptyList(),
    @SerialName("current_index") val currentIndex: Int = 0,
    @SerialName("level") val level: String = "GLOBAL",
    @SerialName("session_date") val sessionDate: Long = 0L,
    @SerialName("steps_json") val stepsJson: String = "{}",
    @SerialName("waiting_until") val waitingUntil: Long = 0L,
    @SerialName("is_answer_shown") val isAnswerShown: Boolean = false,
    @SerialName("is_cleared") val isCleared: Boolean = false,
    @SerialName("last_modified_time") val lastModifiedTime: Long = 0L,
    @SerialName("source_device_id") val sourceDeviceId: String = "",
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class RemoteLearningPreferencesDto(
    @SerialName("user_id") val userId: String,
    @SerialName("daily_goal") val dailyGoal: Int = LearningPreferencesDefaults.DAILY_GOAL,
    @SerialName("grammar_daily_goal") val grammarDailyGoal: Int = LearningPreferencesDefaults.GRAMMAR_DAILY_GOAL,
    @SerialName("learning_day_reset_hour") val learningDayResetHour: Int = LearningPreferencesDefaults.RESET_HOUR,
    @SerialName("is_random_new_content_enabled") val isRandomNewContentEnabled: Boolean = LearningPreferencesDefaults.RANDOM_NEW_CONTENT,
    @SerialName("target_retention") val targetRetention: Float = LearningPreferencesDefaults.TARGET_RETENTION,
    @SerialName("learning_steps") val learningSteps: String = LearningPreferencesDefaults.STEPS,
    @SerialName("relearning_steps") val relearningSteps: String = LearningPreferencesDefaults.STEPS,
    @SerialName("session_batch_size") val sessionBatchSize: Int = LearningPreferencesDefaults.SESSION_BATCH_SIZE,
    @SerialName("max_daily_reviews") val maxDailyReviews: Int = LearningPreferencesDefaults.MAX_DAILY_REVIEWS,
    @SerialName("backlog_new_item_strategy") val backlogNewItemStrategy: String = LearningPreferencesDefaults.BACKLOG_STRATEGY,
    @SerialName("leech_threshold") val leechThreshold: Int = LearningPreferencesDefaults.LEECH_THRESHOLD,
    @SerialName("leech_action") val leechAction: String = LearningPreferencesDefaults.LEECH_ACTION,
    @SerialName("learn_ahead_limit") val learnAheadLimit: Int = LearningPreferencesDefaults.LEARN_AHEAD_LIMIT,
    @SerialName("last_modified_time") val lastModifiedTime: Long = 0L,
    @SerialName("source_device_id") val sourceDeviceId: String = "",
    @SerialName("updated_at") val updatedAt: String? = null
)

object LearningPreferencesDefaults {
    const val DAILY_GOAL = 20
    const val GRAMMAR_DAILY_GOAL = 10
    const val RESET_HOUR = 4
    const val RANDOM_NEW_CONTENT = true
    const val TARGET_RETENTION = 0.9f
    const val STEPS = "1 10"
    const val SESSION_BATCH_SIZE = 20
    const val MAX_DAILY_REVIEWS = 0
    const val BACKLOG_STRATEGY = "taste"
    const val LEECH_THRESHOLD = 5
    const val LEECH_ACTION = "skip"
    const val LEARN_AHEAD_LIMIT = 20
}

/**
 * 13 项学习偏好的本地快照，字段取值已按本地写入规则归一化。
 */
data class LearningPreferencesSnapshot(
    val dailyGoal: Int,
    val grammarDailyGoal: Int,
    val learningDayResetHour: Int,
    val isRandomNewContentEnabled: Boolean,
    val targetRetention: Float,
    val learningSteps: String,
    val relearningSteps: String,
    val sessionBatchSize: Int,
    val maxDailyReviews: Int,
    val backlogNewItemStrategy: String,
    val leechThreshold: Int,
    val leechAction: String,
    val learnAheadLimit: Int,
    val lastModifiedTime: Long
) {
    fun normalized(): LearningPreferencesSnapshot = copy(
        dailyGoal = dailyGoal.coerceAtLeast(1),
        grammarDailyGoal = grammarDailyGoal.coerceAtLeast(1),
        learningDayResetHour = learningDayResetHour.coerceIn(0, 23),
        targetRetention = if (targetRetention.isNaN()) LearningPreferencesDefaults.TARGET_RETENTION else targetRetention.coerceIn(0.7f, 0.99f),
        learningSteps = learningSteps.trim().ifEmpty { LearningPreferencesDefaults.STEPS },
        relearningSteps = relearningSteps.trim().ifEmpty { LearningPreferencesDefaults.STEPS },
        sessionBatchSize = sessionBatchSize.coerceIn(10, 30),
        maxDailyReviews = maxDailyReviews.coerceAtLeast(0),
        backlogNewItemStrategy = if (backlogNewItemStrategy == "review_only") "review_only" else "taste",
        leechThreshold = leechThreshold.coerceAtLeast(1),
        leechAction = if (leechAction == "bury_today") "bury_today" else "skip",
        learnAheadLimit = learnAheadLimit.coerceAtLeast(0)
    )
}

fun LearningPreferencesSnapshot.toRemoteDto(userId: String, sourceDeviceId: String): RemoteLearningPreferencesDto {
    val n = normalized()
    return RemoteLearningPreferencesDto(
        userId = userId,
        dailyGoal = n.dailyGoal,
        grammarDailyGoal = n.grammarDailyGoal,
        learningDayResetHour = n.learningDayResetHour,
        isRandomNewContentEnabled = n.isRandomNewContentEnabled,
        targetRetention = n.targetRetention,
        learningSteps = n.learningSteps,
        relearningSteps = n.relearningSteps,
        sessionBatchSize = n.sessionBatchSize,
        maxDailyReviews = n.maxDailyReviews,
        backlogNewItemStrategy = n.backlogNewItemStrategy,
        leechThreshold = n.leechThreshold,
        leechAction = n.leechAction,
        learnAheadLimit = n.learnAheadLimit,
        lastModifiedTime = n.lastModifiedTime,
        sourceDeviceId = sourceDeviceId
    )
}

fun RemoteLearningPreferencesDto.toSnapshot(): LearningPreferencesSnapshot = LearningPreferencesSnapshot(
    dailyGoal = dailyGoal,
    grammarDailyGoal = grammarDailyGoal,
    learningDayResetHour = learningDayResetHour,
    isRandomNewContentEnabled = isRandomNewContentEnabled,
    targetRetention = targetRetention,
    learningSteps = learningSteps,
    relearningSteps = relearningSteps,
    sessionBatchSize = sessionBatchSize,
    maxDailyReviews = maxDailyReviews,
    backlogNewItemStrategy = backlogNewItemStrategy,
    leechThreshold = leechThreshold,
    leechAction = leechAction,
    learnAheadLimit = learnAheadLimit,
    lastModifiedTime = lastModifiedTime
).normalized()

object SyncMergeRules {
    /**
     * 学习偏好整行 LWW：仅当远端时间戳严格晚于本地专属时间戳时采用远端。
     * 本地从未修改过时时间戳为 0，因此任何已存在的远端记录都会被采用。
     */
    fun shouldAcceptRemoteLearningPreferences(localModifiedTime: Long, remote: RemoteLearningPreferencesDto): Boolean {
        return remote.lastModifiedTime > localModifiedTime
    }

    /**
     * 云端尚无学习偏好记录时，本机需要上传初始化。
     */
    fun shouldInitializeRemoteLearningPreferences(remote: RemoteLearningPreferencesDto?): Boolean {
        return remote == null
    }

    fun shouldAcceptRemoteWord(local: WordStudyStateEntity?, remote: RemoteWordStudyStateDto): Boolean {
        if (local == null) return true
        return remote.lastModifiedTime > local.lastModifiedTime
    }

    fun shouldAcceptRemoteGrammar(local: GrammarStudyStateEntity?, remote: RemoteGrammarStudyStateDto): Boolean {
        if (local == null) return true
        return remote.lastModifiedTime > local.lastModifiedTime
    }

    fun shouldAcceptRemoteShard(local: StudyRecordShardEntity?, remote: RemoteStudyRecordShardDto): Boolean {
        if (local == null) return true
        if (remote.resetEpoch > local.resetEpoch) return true
        if (remote.resetEpoch < local.resetEpoch) return false
        return remote.lastModifiedTime > local.lastModifiedTime
    }

    fun shouldAcceptRemoteSession(localModifiedTime: Long, remote: RemoteLearningSessionDto): Boolean {
        return remote.lastModifiedTime > localModifiedTime
    }

    fun isWordCompletedOrUnavailable(state: WordStudyStateEntity, todayEpochDay: Long): Boolean {
        if (state.isDeleted || state.isSkipped) return true
        if (state.buriedUntilDay >= todayEpochDay) return true
        if (state.nextReviewDate > todayEpochDay) return true
        if (state.type == 2 && state.lastReviewedDate == todayEpochDay) return true
        return false
    }

    fun isGrammarCompletedOrUnavailable(state: GrammarStudyStateEntity, todayEpochDay: Long): Boolean {
        if (state.isDeleted || state.isSkipped) return true
        if (state.buriedUntilDay >= todayEpochDay) return true
        if (state.nextReviewDate > todayEpochDay) return true
        if (state.type == 2 && state.lastReviewedDate == todayEpochDay) return true
        return false
    }

    fun mergeLegacyStudyRecord(
        localRecord: StudyRecordEntity,
        remoteShardsForDate: List<RemoteStudyRecordShardDto>,
        resetEpoch: Long,
        timestamp: Long
    ): StudyRecordShardEntity {
        val remoteMaxLearnedWords = remoteShardsForDate.maxOfOrNull { it.learnedWords } ?: 0
        val remoteMaxLearnedGrammars = remoteShardsForDate.maxOfOrNull { it.learnedGrammars } ?: 0
        val remoteMaxReviewedWords = remoteShardsForDate.maxOfOrNull { it.reviewedWords } ?: 0
        val remoteMaxReviewedGrammars = remoteShardsForDate.maxOfOrNull { it.reviewedGrammars } ?: 0
        val remoteMaxSkippedWords = remoteShardsForDate.maxOfOrNull { it.skippedWords } ?: 0
        val remoteMaxSkippedGrammars = remoteShardsForDate.maxOfOrNull { it.skippedGrammars } ?: 0
        val remoteMaxTestCount = remoteShardsForDate.maxOfOrNull { it.testCount } ?: 0

        return StudyRecordShardEntity(
            date = localRecord.date,
            deviceId = SyncEntityTypes.LEGACY_SHARD_DEVICE_ID,
            learnedWords = maxOf(localRecord.learnedWords, remoteMaxLearnedWords),
            learnedGrammars = maxOf(localRecord.learnedGrammars, remoteMaxLearnedGrammars),
            reviewedWords = maxOf(localRecord.reviewedWords, remoteMaxReviewedWords),
            reviewedGrammars = maxOf(localRecord.reviewedGrammars, remoteMaxReviewedGrammars),
            skippedWords = maxOf(localRecord.skippedWords, remoteMaxSkippedWords),
            skippedGrammars = maxOf(localRecord.skippedGrammars, remoteMaxSkippedGrammars),
            testCount = maxOf(localRecord.testCount, remoteMaxTestCount),
            resetEpoch = resetEpoch,
            isDeleted = localRecord.isDeleted,
            deletedTime = localRecord.deletedTime,
            lastModifiedTime = maxOf(localRecord.timestamp, timestamp)
        )
    }

    fun computeStreakSummary(activeDates: List<Long>, todayEpochDay: Long): Triple<Int, Long, Int> {
        val distinctSorted = activeDates.distinct().sortedDescending()
        if (distinctSorted.isEmpty()) {
            return Triple(0, 0L, 0)
        }
        val latest = distinctSorted.first()
        val totalDays = distinctSorted.size
        if (latest < todayEpochDay - 1) {
            return Triple(0, latest, totalDays)
        }
        var streak = 1
        var cursor = latest
        for (i in 1 until distinctSorted.size) {
            if (distinctSorted[i] == cursor - 1) {
                streak++
                cursor = distinctSorted[i]
            } else {
                break
            }
        }
        return Triple(streak, latest, totalDays)
    }
}

fun WordStudyStateEntity.toRemoteDto(userId: String, rawId: String, sourceDeviceId: String): RemoteWordStudyStateDto {
    return RemoteWordStudyStateDto(
        userId = userId,
        wordRawId = rawId,
        repetitionCount = repetitionCount,
        stability = stability,
        difficulty = difficulty,
        interval = interval,
        nextReviewDate = nextReviewDate,
        lastReviewedDate = lastReviewedDate,
        firstLearnedDate = firstLearnedDate,
        type = type,
        isFavorite = isFavorite,
        isSkipped = isSkipped,
        buriedUntilDay = buriedUntilDay,
        lastModifiedTime = lastModifiedTime,
        isDeleted = isDeleted,
        deletedTime = deletedTime,
        sourceDeviceId = sourceDeviceId
    )
}

fun RemoteWordStudyStateDto.toLocalEntity(wordId: Int): WordStudyStateEntity {
    return WordStudyStateEntity(
        wordId = wordId,
        repetitionCount = repetitionCount,
        stability = stability,
        difficulty = difficulty,
        interval = interval,
        nextReviewDate = nextReviewDate,
        lastReviewedDate = lastReviewedDate,
        firstLearnedDate = firstLearnedDate,
        type = type,
        isFavorite = isFavorite,
        isSkipped = isSkipped,
        buriedUntilDay = buriedUntilDay,
        lastModifiedTime = lastModifiedTime,
        isDeleted = isDeleted,
        deletedTime = deletedTime
    )
}

fun GrammarStudyStateEntity.toRemoteDto(userId: String, rawId: String, sourceDeviceId: String): RemoteGrammarStudyStateDto {
    return RemoteGrammarStudyStateDto(
        userId = userId,
        grammarRawId = rawId,
        repetitionCount = repetitionCount,
        stability = stability,
        difficulty = difficulty,
        interval = interval,
        nextReviewDate = nextReviewDate,
        lastReviewedDate = lastReviewedDate,
        firstLearnedDate = firstLearnedDate,
        type = type,
        isFavorite = isFavorite,
        isSkipped = isSkipped,
        buriedUntilDay = buriedUntilDay,
        lastModifiedTime = lastModifiedTime,
        isDeleted = isDeleted,
        deletedTime = deletedTime,
        sourceDeviceId = sourceDeviceId
    )
}

fun RemoteGrammarStudyStateDto.toLocalEntity(grammarId: Int): GrammarStudyStateEntity {
    return GrammarStudyStateEntity(
        grammarId = grammarId,
        repetitionCount = repetitionCount,
        stability = stability,
        difficulty = difficulty,
        interval = interval,
        nextReviewDate = nextReviewDate,
        lastReviewedDate = lastReviewedDate,
        firstLearnedDate = firstLearnedDate,
        type = type,
        isFavorite = isFavorite,
        isSkipped = isSkipped,
        buriedUntilDay = buriedUntilDay,
        lastModifiedTime = lastModifiedTime,
        isDeleted = isDeleted,
        deletedTime = deletedTime
    )
}

fun StudyRecordShardEntity.toRemoteDto(userId: String, sourceDeviceId: String): RemoteStudyRecordShardDto {
    return RemoteStudyRecordShardDto(
        userId = userId,
        date = date,
        deviceId = deviceId,
        learnedWords = learnedWords,
        learnedGrammars = learnedGrammars,
        reviewedWords = reviewedWords,
        reviewedGrammars = reviewedGrammars,
        skippedWords = skippedWords,
        skippedGrammars = skippedGrammars,
        testCount = testCount,
        resetEpoch = resetEpoch,
        isDeleted = isDeleted,
        deletedTime = deletedTime,
        lastModifiedTime = lastModifiedTime,
        sourceDeviceId = sourceDeviceId
    )
}

fun RemoteStudyRecordShardDto.toLocalEntity(): StudyRecordShardEntity {
    return StudyRecordShardEntity(
        date = date,
        deviceId = deviceId,
        learnedWords = learnedWords,
        learnedGrammars = learnedGrammars,
        reviewedWords = reviewedWords,
        reviewedGrammars = reviewedGrammars,
        skippedWords = skippedWords,
        skippedGrammars = skippedGrammars,
        testCount = testCount,
        resetEpoch = resetEpoch,
        isDeleted = isDeleted,
        deletedTime = deletedTime,
        lastModifiedTime = lastModifiedTime
    )
}
