package com.jian.nemo.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.jian.nemo.core.common.util.DateTimeUtils
import com.jian.nemo.core.data.datastore.PreferencesKeys
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.repository.SessionData
import com.jian.nemo.core.domain.repository.ToggleStyle
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.domain.repository.AppIconStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import com.jian.nemo.core.domain.model.AppSettings
import com.jian.nemo.core.domain.model.LearningBodyWeight
import com.jian.nemo.core.domain.model.LearningDisplaySettings
import com.jian.nemo.core.domain.model.LearningFontWeightOption
import com.jian.nemo.core.domain.model.LearningJapaneseFontStyle
import com.jian.nemo.core.domain.model.LearningLetterSpacing
import com.jian.nemo.core.domain.model.TestPreferences
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import android.util.Log
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import com.jian.nemo.core.domain.repository.AIConfig
import kotlinx.coroutines.flow.combine

/**
 * 设置 Repository 实现
 *
 * 管理用户配置和学习统计（连续学习天数等）
 */
import com.jian.nemo.core.data.local.NemoDatabase
import com.jian.nemo.core.data.local.dao.WordDao
import com.jian.nemo.core.data.local.dao.GrammarDao
import com.jian.nemo.core.data.sync.LearningPreferencesDefaults
import com.jian.nemo.core.data.sync.LearningPreferencesSnapshot
import com.jian.nemo.core.data.sync.RealtimeSyncEngine
import com.jian.nemo.core.data.sync.SyncMergeRules

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val database: NemoDatabase,
    private val wordDao: WordDao,
    private val grammarDao: GrammarDao,
    private val syncEngineProvider: dagger.Lazy<RealtimeSyncEngine>
) : SettingsRepository {
    // ========== 用户设置 ==========

    /** 是否在启动时检测更新 Flow */
    override val checkUpdateOnStartupFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.CHECK_UPDATE_ON_STARTUP] ?: true
    }

    /**
     * 设置是否在启动时检测更新
     */
    override suspend fun setCheckUpdateOnStartup(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.CHECK_UPDATE_ON_STARTUP] = enabled
        }
    }

    /** 用户头像路径 Flow */
    override val userAvatarPathFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.USER_AVATAR_PATH] ?: ""
    }

    /**
     * 设置用户头像路径
     */
    override suspend fun setUserAvatarPath(path: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_AVATAR_PATH] = path
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    /**
     * 清除用户头像
     */
    override suspend fun clearUserAvatar() {
        dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.USER_AVATAR_PATH)
            preferences.remove(PreferencesKeys.PENDING_AVATAR_SYNC_PATH)
        }
    }

    override suspend fun getPendingAvatarSyncPath(): String? {
        return dataStore.data.first()[PreferencesKeys.PENDING_AVATAR_SYNC_PATH]?.takeIf { it.isNotBlank() }
    }

    override suspend fun setPendingAvatarSyncPath(path: String?) {
        dataStore.edit { preferences ->
            if (path.isNullOrBlank()) {
                preferences.remove(PreferencesKeys.PENDING_AVATAR_SYNC_PATH)
            } else {
                preferences[PreferencesKeys.PENDING_AVATAR_SYNC_PATH] = path
            }
        }
    }

/** 每日学习目标 Flow */
    override val dailyGoalFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.DAILY_GOAL] ?: 20
    }.distinctUntilChanged()

    /**
     * 设置每日目标 (立即生效)
     * @param goal 每日学习单词数
     */
    override suspend fun setDailyGoal(goal: Int) {
        val validGoal = goal.coerceAtLeast(1)
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.DAILY_GOAL] = validGoal
            preferences.remove(PreferencesKeys.PENDING_DAILY_GOAL)
            preferences.remove(PreferencesKeys.PENDING_GOAL_SET_DATE)
        }
        Log.d(TAG, "每日单词目标已更新: $validGoal (立即生效)")
    }

    /** 每日语法学习目标 Flow */
    override val grammarDailyGoalFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.GRAMMAR_DAILY_GOAL] ?: 10
    }.distinctUntilChanged()

    /** 默认加餐单组数量 Flow */
    override val defaultBonusBatchSizeFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.DEFAULT_BONUS_BATCH_SIZE] ?: 10
    }

    /**
     * 设置默认加餐单组数量
     */
    override suspend fun setDefaultBonusBatchSize(size: Int) {
        val validSize = size.coerceIn(1, 200)
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DEFAULT_BONUS_BATCH_SIZE] = validSize
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    /** 单组微会话容量 Flow (默认 20, 范围 5..100) */
    override val sessionBatchSizeFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.SESSION_BATCH_SIZE] ?: 20
    }

    /** 设置单组微会话容量 */
    override suspend fun setSessionBatchSize(size: Int) {
        val validSize = size.coerceIn(5, 100)
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.SESSION_BATCH_SIZE] = validSize
        }
        Log.d(TAG, "单组微会话容量已更新: $validSize")
    }

    /** 每日复习上限 Flow (默认 0 表示不限制) */
    override val maxDailyReviewsFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.MAX_DAILY_REVIEWS] ?: 0
    }

    /** 设置每日复习上限 */
    override suspend fun setMaxDailyReviews(limit: Int) {
        val validLimit = limit.coerceAtLeast(0)
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.MAX_DAILY_REVIEWS] = validLimit
        }
        Log.d(TAG, "每日复习上限已更新: $validLimit")
    }

    /** 积压期间新词策略 Flow (默认 taste 微量尝鲜, 可选 review_only 纯复习) */
    override val backlogNewItemStrategyFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.BACKLOG_NEW_ITEM_STRATEGY] ?: "taste"
    }

    /** 设置积压期间新词策略 */
    override suspend fun setBacklogNewItemStrategy(strategy: String) {
        val validStrategy = if (strategy == "review_only") "review_only" else "taste"
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.BACKLOG_NEW_ITEM_STRATEGY] = validStrategy
        }
        Log.d(TAG, "积压期新词策略已更新: $validStrategy")
    }

    /**
     * 设置每日语法目标 (立即生效)
     * @param goal 每日学习语法条数
     */
    override suspend fun setGrammarDailyGoal(goal: Int) {
        val validGoal = goal.coerceAtLeast(1)
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.GRAMMAR_DAILY_GOAL] = validGoal
            preferences.remove(PreferencesKeys.PENDING_GRAMMAR_DAILY_GOAL)
            preferences.remove(PreferencesKeys.PENDING_GOAL_SET_DATE)
        }
        Log.d(TAG, "每日语法目标已更新: $validGoal (立即生效)")
    }

    /** 主题色 Flow (ARGB Long, null = 默认品牌蓝) */
    override val themeColorFlow: Flow<Long?> = dataStore.data.map { preferences ->
        if (preferences.contains(PreferencesKeys.THEME_COLOR)) {
            preferences[PreferencesKeys.THEME_COLOR]
        } else null
    }

    /**
     * 设置主题色
     * @param colorArgb ARGB Long 值，null 表示恢复默认
     */
    override suspend fun setThemeColor(colorArgb: Long?) {
        dataStore.edit { preferences ->
            if (colorArgb == null) {
                preferences.remove(PreferencesKeys.THEME_COLOR)
            } else {
                preferences[PreferencesKeys.THEME_COLOR] = colorArgb
            }
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    /** 深色模式 Flow (null = 跟随系统) */
    override val isDarkModeFlow: Flow<Boolean?> = dataStore.data.map { preferences ->
        if (preferences.contains(PreferencesKeys.IS_DARK_MODE)) {
            preferences[PreferencesKeys.IS_DARK_MODE]
        } else {
            null  // null = 跟随系统
        }
    }.distinctUntilChanged()

    /**
     * 设置深色模式
     * @param enabled true=深色, false=浅色, null=跟随系统
     */
    override suspend fun setDarkMode(enabled: Boolean?) {
        dataStore.edit { preferences ->
            if (enabled == null) {
                preferences.remove(PreferencesKeys.IS_DARK_MODE)
            } else {
                preferences[PreferencesKeys.IS_DARK_MODE] = enabled
            }
        }
    }

    override val darkModeStrategyFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.DARK_MODE_STRATEGY] ?: "system"
    }

    override suspend fun setDarkModeStrategy(strategy: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DARK_MODE_STRATEGY] = strategy
        }
    }

    override val darkModeStartTimeFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.DARK_MODE_START_TIME] ?: "22:00"
    }

    override suspend fun setDarkModeStartTime(time: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DARK_MODE_START_TIME] = time
        }
    }

    override val darkModeEndTimeFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.DARK_MODE_END_TIME] ?: "07:00"
    }

    override suspend fun setDarkModeEndTime(time: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DARK_MODE_END_TIME] = time
        }
    }

    /** 动态颜色 Flow */
    override val isDynamicColorEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.IS_DYNAMIC_COLOR_ENABLED] ?: false
    }

    /**
     * 设置动态颜色
     * @param enabled 是否启用（Android 12+）
     */
    override suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_DYNAMIC_COLOR_ENABLED] = enabled
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    /** 学习日重置时间 Flow (默认 4:00) */
    override val learningDayResetHourFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LEARNING_DAY_RESET_HOUR] ?: 4
    }.distinctUntilChanged()

    /**
     * 设置学习日重置时间
     * @param hour 重置小时 (0-23)
     */
    override suspend fun setLearningDayResetHour(hour: Int) {
        val validHour = hour.coerceIn(0, 23)
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.LEARNING_DAY_RESET_HOUR] = validHour
        }
        runCatching {
            refreshDerivedStreakStatsInternal(validHour)
            isDateChanged()
        }.onFailure { e ->
            Log.w(TAG, "刷新重置时间关联统计失败: ${e.message}")
        }
        Log.d(TAG, "学习日重置时间已更新: $validHour:00")
    }

    private suspend fun refreshDerivedStreakStatsInternal(resetHour: Int) {
        val today = DateTimeUtils.getLearningDay(resetHour)
        val records = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            database.studyRecordDao().getAllStudyRecordsSync()
        }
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

    // ========== 学习统计 ==========

    /** 连续学习天数 Flow */
    override val dailyStreakFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.DAILY_STREAK] ?: 0
    }

    /** 最后学习日期 Flow */
    override val lastStudyDateFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_STUDY_DATE] ?: 0L
    }

    /** 累计学习天数 Flow */
    override val totalStudyDaysFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.TOTAL_STUDY_DAYS] ?: 0
    }

    /**
     * 更新连续学习天数
     *
     * 逻辑:
     * 1. 如果今天已经更新过，不重复更新
     * 2. 如果昨天有学习，streak +1
     * 3. 如果超过1天没学习，streak重置为1
     *

     */
    override suspend fun updateDailyStreak() {
        val resetHour = learningDayResetHourFlow.first()
        val today = DateTimeUtils.getLearningDay(resetHour)
        updateDailyStreakForDate(today)
    }

    override suspend fun updateDailyStreakForDate(date: Long) {
        dataStore.edit { preferences ->
            val lastStudyDate = preferences[PreferencesKeys.LAST_STUDY_DATE] ?: 0L
            val currentStreak = preferences[PreferencesKeys.DAILY_STREAK] ?: 0

            when {
                lastStudyDate == date -> {
                    Log.d(TAG, "今天已更新过连续学习天数: $currentStreak")
                }
                lastStudyDate > date -> {
                    Log.d(TAG, "历史锁定学习日打卡，保留较新最后学习日: last=$lastStudyDate, target=$date")
                }
                lastStudyDate == date - 1 -> {
                    val newStreak = currentStreak + 1
                    preferences[PreferencesKeys.DAILY_STREAK] = newStreak
                    preferences[PreferencesKeys.LAST_STUDY_DATE] = date
                    Log.i(TAG, "✨ 连续学习 $newStreak 天！")
                }
                else -> {
                    preferences[PreferencesKeys.DAILY_STREAK] = 1
                    preferences[PreferencesKeys.LAST_STUDY_DATE] = date
                    Log.w(TAG, "连续学习中断，重新开始")
                }
            }

            if (lastStudyDate < date) {
                val totalDays = preferences[PreferencesKeys.TOTAL_STUDY_DAYS] ?: 0
                preferences[PreferencesKeys.TOTAL_STUDY_DAYS] = totalDays + 1
                clearPendingGoals(preferences)
            }
        }
    }

    /** 连续测试天数 Flow */
    override val testStreakFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.TEST_STREAK] ?: 0
    }

    /** 最高连续测试天数 Flow */
    override val maxTestStreakFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.MAX_TEST_STREAK] ?: 0
    }

    /**
     * 更新连续测试天数
     */
    override suspend fun updateTestStreak() {
        val resetHour = learningDayResetHourFlow.first()
        val today = DateTimeUtils.getLearningDay(resetHour)

        dataStore.edit { preferences ->
            val lastTestDate = preferences[PreferencesKeys.LAST_TEST_DATE] ?: 0L
            val currentStreak = preferences[PreferencesKeys.TEST_STREAK] ?: 0
            val maxStreak = preferences[PreferencesKeys.MAX_TEST_STREAK] ?: 0

            var newStreak = currentStreak

            when {
                lastTestDate == today -> {
                    // 今天已经更新过，跳过
                    Log.d(TAG, "今天已更新过连续测试天数: $currentStreak")
                }
                lastTestDate == today - 1 -> {
                    // 昨天也测试了，连续天数+1
                    newStreak = currentStreak + 1
                    preferences[PreferencesKeys.TEST_STREAK] = newStreak
                    preferences[PreferencesKeys.LAST_TEST_DATE] = today
                    Log.i(TAG, "✨ 连续测试 $newStreak 天！")
                }
                else -> {
                    // 中断了，重置为1
                    newStreak = 1
                    preferences[PreferencesKeys.TEST_STREAK] = 1
                    preferences[PreferencesKeys.LAST_TEST_DATE] = today
                    Log.w(TAG, "连续测试中断，重新开始")
                }
            }

            // 更新最高连续测试天数
            if (newStreak > maxStreak) {
                preferences[PreferencesKeys.MAX_TEST_STREAK] = newStreak
                Log.i(TAG, "🏆 新的最高连续测试记录: $newStreak")
            }
        }
    }

    /**
     * 检查日期是否变化
     *
     * 用于清空每日进度
     * @return true 如果日期变化
     */
    override suspend fun isDateChanged(): Boolean {
        val resetHour = learningDayResetHourFlow.first()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val lastDate = dataStore.data.map { it[PreferencesKeys.LAST_STUDY_DATE] ?: 0L }.first()
        val changed = today != lastDate

        if (changed) {
            // 清理今日统计
            dataStore.edit { preferences ->
                preferences[PreferencesKeys.TODAY_TESTED_WORD_IDS] = emptySet<String>()
                preferences[PreferencesKeys.TODAY_WRONG_WORD_IDS] = emptySet<String>()
                preferences[PreferencesKeys.TODAY_TESTED_GRAMMAR_IDS] = emptySet<String>()
                preferences[PreferencesKeys.TODAY_WRONG_GRAMMAR_IDS] = emptySet<String>()
                clearPendingGoals(preferences)
            }
        }

        return changed
    }

    override suspend fun restoreStudyStats(
        totalStudyDays: Int,
        dailyStreak: Int,
        lastStudyDate: Long,
        maxTestStreak: Int,
        testStreak: Int
    ) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.TOTAL_STUDY_DAYS] = totalStudyDays
            preferences[PreferencesKeys.DAILY_STREAK] = dailyStreak
            preferences[PreferencesKeys.LAST_STUDY_DATE] = lastStudyDate
            preferences[PreferencesKeys.MAX_TEST_STREAK] = maxTestStreak
            preferences[PreferencesKeys.TEST_STREAK] = testStreak

            Log.d(TAG, "已恢复学习统计: 累计=$totalStudyDays, 连续=$dailyStreak, 最后=$lastStudyDate")
        }
    }

    // ========== 应用配置 ==========

    /** 是否首次启动 Flow */
    override val isFirstLaunchFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.IS_FIRST_LAUNCH] ?: true
    }

    /**
     * 标记首次启动已完成
     */
    override suspend fun setFirstLaunchCompleted() {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_FIRST_LAUNCH] = false
        }
    }

    // ========== 通知管理 ==========

    override val dismissedNotificationIdsFlow: Flow<Set<String>> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.DISMISSED_NOTIFICATION_IDS] ?: emptySet()
    }

    override suspend fun addDismissedNotificationId(id: String) {
        dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.DISMISSED_NOTIFICATION_IDS] ?: emptySet()
            preferences[PreferencesKeys.DISMISSED_NOTIFICATION_IDS] = current + id
        }
    }

    // ========== 今日复习记录 (临时统计) ==========

    override suspend fun addTodayTestedWordId(id: Int) {
        dataStore.edit { preferences ->
            val set = preferences[PreferencesKeys.TODAY_TESTED_WORD_IDS] ?: emptySet<String>()
            preferences[PreferencesKeys.TODAY_TESTED_WORD_IDS] = set + id.toString()
        }
    }

    override suspend fun addTodayWrongWordId(id: Int) {
        dataStore.edit { preferences ->
            val set = preferences[PreferencesKeys.TODAY_WRONG_WORD_IDS] ?: emptySet<String>()
            preferences[PreferencesKeys.TODAY_WRONG_WORD_IDS] = set + id.toString()
        }
    }

    override suspend fun addTodayTestedGrammarId(id: Int) {
        dataStore.edit { preferences ->
            val set = preferences[PreferencesKeys.TODAY_TESTED_GRAMMAR_IDS] ?: emptySet<String>()
            preferences[PreferencesKeys.TODAY_TESTED_GRAMMAR_IDS] = set + id.toString()
        }
    }

    override suspend fun addTodayWrongGrammarId(id: Int) {
        dataStore.edit { preferences ->
            val set = preferences[PreferencesKeys.TODAY_WRONG_GRAMMAR_IDS] ?: emptySet<String>()
            preferences[PreferencesKeys.TODAY_WRONG_GRAMMAR_IDS] = set + id.toString()
        }
    }

    // 🎯 P3修复: 获取今日测试的单词/语法ID
    override suspend fun getTodayTestedWordIds(): Set<Int> {
        return dataStore.data.map { preferences ->
            val stringSet = preferences[PreferencesKeys.TODAY_TESTED_WORD_IDS] ?: emptySet<String>()
            stringSet.mapNotNull { it.toIntOrNull() }.toSet()
        }.first()
    }

    override suspend fun getTodayTestedGrammarIds(): Set<Int> {
        return dataStore.data.map { preferences ->
            val stringSet = preferences[PreferencesKeys.TODAY_TESTED_GRAMMAR_IDS] ?: emptySet<String>()
            stringSet.mapNotNull { it.toIntOrNull() }.toSet()
        }.first()
    }

    override suspend fun clearTodayTestedIds() {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.TODAY_TESTED_WORD_IDS] = emptySet<String>()
            preferences[PreferencesKeys.TODAY_TESTED_GRAMMAR_IDS] = emptySet<String>()
        }
    }

    // ========== 测试配置实现 ==========

    private val currentTestModeFlow = MutableStateFlow<String?>(null)

    override fun setContextTestMode(mode: String?) {
        currentTestModeFlow.value = mode
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testPreferencesFlow: Flow<TestPreferences> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            TestPreferences(
                questionCount = preferences[PreferencesKeys.getTestQuestionCountKey(mode)] ?: 10,
                timeLimitMinutes = preferences[PreferencesKeys.getTestTimeLimitKey(mode)] ?: 10,
                shuffleQuestions = preferences[PreferencesKeys.getTestShuffleQuestionsKey(mode)] ?: true,
                shuffleOptions = preferences[PreferencesKeys.getTestShuffleOptionsKey(mode)] ?: true,
                autoAdvance = preferences[PreferencesKeys.getTestAutoAdvanceKey(mode)] ?: true,
                prioritizeWrong = preferences[PreferencesKeys.getTestPrioritizeWrongKey(mode)] ?: false,
                prioritizeNew = preferences[PreferencesKeys.getTestPrioritizeNewKey(mode)] ?: false,
                questionSource = preferences[PreferencesKeys.getTestQuestionSourceKey(mode)] ?: "today",
                wrongAnswerRemovalThreshold = preferences[PreferencesKeys.getTestWrongAnswerRemovalThresholdKey(mode)] ?: 0,
                testContentType = preferences[PreferencesKeys.getTestContentTypeKey(mode)] ?: "mixed",
                selectedWordLevels = (preferences[PreferencesKeys.getTestSelectedWordLevelsKey(mode)] ?: setOf("N5", "N4", "N3", "N2", "N1")).sorted(),
                selectedGrammarLevels = (preferences[PreferencesKeys.getTestSelectedGrammarLevelsKey(mode)] ?: setOf("N5", "N4", "N3", "N2", "N1")).sorted(),
                autoPlayAudio = preferences[PreferencesKeys.getTestAutoPlayAudioKey(mode)] ?: true
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testQuestionCountFlow: Flow<Int> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestQuestionCountKey(mode)] ?: 10
        }
    }

    override suspend fun setTestQuestionCount(count: Int) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestQuestionCountKey(mode)] = count
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testTimeLimitMinutesFlow: Flow<Int> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestTimeLimitKey(mode)] ?: 10
        }
    }

    override suspend fun setTestTimeLimitMinutes(minutes: Int) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestTimeLimitKey(mode)] = minutes
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testShuffleQuestionsFlow: Flow<Boolean> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestShuffleQuestionsKey(mode)] ?: true
        }
    }

    override suspend fun setTestShuffleQuestions(enabled: Boolean) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestShuffleQuestionsKey(mode)] = enabled
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testShuffleOptionsFlow: Flow<Boolean> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestShuffleOptionsKey(mode)] ?: true
        }
    }

    override suspend fun setTestShuffleOptions(enabled: Boolean) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestShuffleOptionsKey(mode)] = enabled
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testAutoAdvanceFlow: Flow<Boolean> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestAutoAdvanceKey(mode)] ?: true
        }
    }

    override suspend fun setTestAutoAdvance(enabled: Boolean) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestAutoAdvanceKey(mode)] = enabled
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testPrioritizeWrongFlow: Flow<Boolean> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestPrioritizeWrongKey(mode)] ?: false
        }
    }

    override suspend fun setTestPrioritizeWrong(enabled: Boolean) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestPrioritizeWrongKey(mode)] = enabled
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testPrioritizeNewFlow: Flow<Boolean> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestPrioritizeNewKey(mode)] ?: false
        }
    }

    override suspend fun setTestPrioritizeNew(enabled: Boolean) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestPrioritizeNewKey(mode)] = enabled
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testQuestionSourceFlow: Flow<String> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestQuestionSourceKey(mode)] ?: "today"
        }
    }

    override suspend fun setTestQuestionSource(source: String) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestQuestionSourceKey(mode)] = source
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testWrongAnswerRemovalThresholdFlow: Flow<Int> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestWrongAnswerRemovalThresholdKey(mode)] ?: 0
        }
    }

    override suspend fun setTestWrongAnswerRemovalThreshold(threshold: Int) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestWrongAnswerRemovalThresholdKey(mode)] = threshold
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testContentTypeFlow: Flow<String> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestContentTypeKey(mode)] ?: "mixed"
        }
    }

    override suspend fun setTestContentType(type: String) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestContentTypeKey(mode)] = type
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testSelectedWordLevelsFlow: Flow<Set<String>> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestSelectedWordLevelsKey(mode)] ?: setOf("N5", "N4", "N3", "N2", "N1")
        }
    }

    override suspend fun setTestSelectedWordLevels(levels: Set<String>) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestSelectedWordLevelsKey(mode)] = levels
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testSelectedGrammarLevelsFlow: Flow<Set<String>> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestSelectedGrammarLevelsKey(mode)] ?: setOf("N5", "N4", "N3", "N2", "N1")
        }
    }

    override suspend fun setTestSelectedGrammarLevels(levels: Set<String>) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestSelectedGrammarLevelsKey(mode)] = levels
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override suspend fun saveTestConfig(
        questionCount: Int,
        timeLimitMinutes: Int,
        shuffleQuestions: Boolean,
        shuffleOptions: Boolean,
        autoAdvance: Boolean,
        prioritizeWrong: Boolean,
        prioritizeNew: Boolean,
        questionSource: String,
        wrongAnswerRemovalThreshold: Int,
        testContentType: String,
        selectedWordLevels: Set<String>,
        selectedGrammarLevels: Set<String>,
        autoPlayAudio: Boolean
    ) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestQuestionCountKey(mode)] = questionCount
            preferences[PreferencesKeys.getTestTimeLimitKey(mode)] = timeLimitMinutes
            preferences[PreferencesKeys.getTestShuffleQuestionsKey(mode)] = shuffleQuestions
            preferences[PreferencesKeys.getTestShuffleOptionsKey(mode)] = shuffleOptions
            preferences[PreferencesKeys.getTestAutoAdvanceKey(mode)] = autoAdvance
            preferences[PreferencesKeys.getTestPrioritizeWrongKey(mode)] = prioritizeWrong
            preferences[PreferencesKeys.getTestPrioritizeNewKey(mode)] = prioritizeNew
            preferences[PreferencesKeys.getTestQuestionSourceKey(mode)] = questionSource
            preferences[PreferencesKeys.getTestWrongAnswerRemovalThresholdKey(mode)] = wrongAnswerRemovalThreshold
            preferences[PreferencesKeys.getTestContentTypeKey(mode)] = testContentType
            preferences[PreferencesKeys.getTestSelectedWordLevelsKey(mode)] = selectedWordLevels
            preferences[PreferencesKeys.getTestSelectedGrammarLevelsKey(mode)] = selectedGrammarLevels
            preferences[PreferencesKeys.getTestAutoPlayAudioKey(mode)] = autoPlayAudio
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }



    // ========== 学习状态持久化 ==========

    override val lastLearningModeFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_LEARNING_MODE] ?: "word"
    }.distinctUntilChanged()

    override suspend fun setLastLearningMode(mode: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_LEARNING_MODE] = mode
        }
    }

    override val preferredWordLevelFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.PREFERRED_WORD_LEVEL] ?: "N5"
    }

    override suspend fun setPreferredWordLevel(level: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.PREFERRED_WORD_LEVEL] = level
        }
    }

    override val preferredGrammarLevelFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.PREFERRED_GRAMMAR_LEVEL] ?: "N5"
    }

    override suspend fun setPreferredGrammarLevel(level: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.PREFERRED_GRAMMAR_LEVEL] = level
        }
    }

    // ========== 学习会话持久化 (单词) ==========

    override suspend fun saveWordSession(ids: List<Int>, currentIndex: Int, level: String, steps: Map<Int, Int>, waitingUntil: Long, isAnswerShown: Boolean) {
        saveWordSession(ids, currentIndex, level, steps, waitingUntil, isAnswerShown, emptyMap())
    }

    override suspend fun saveWordSession(
        ids: List<Int>,
        currentIndex: Int,
        level: String,
        steps: Map<Int, Int>,
        waitingUntil: Long,
        isAnswerShown: Boolean,
        dueTimes: Map<Int, Long>
    ) {
        val resetHour = learningDayResetHourFlow.first()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val now = DateTimeUtils.getCurrentCompensatedMillis()
        val idsString = ids.joinToString(",")
        val stepsString = steps.entries.joinToString("|") { "${it.key}:${it.value}" }
        val dueTimesString = dueTimes.entries.filter { it.value > 0L }.joinToString("|") { "${it.key}:${it.value}" }

        dataStore.edit { preferences ->
            preferences[PreferencesKeys.SESSION_WORD_IDS] = idsString
            preferences[PreferencesKeys.SESSION_CURRENT_INDEX] = currentIndex
            preferences[PreferencesKeys.SESSION_LEVEL] = level
            preferences[PreferencesKeys.SESSION_START_DATE] = today
            preferences[PreferencesKeys.SESSION_WORD_STEPS] = stepsString
            preferences[PreferencesKeys.SESSION_WORD_DUE_TIMES] = dueTimesString
            preferences[PreferencesKeys.SESSION_WAITING_UNTIL] = waitingUntil
            preferences[PreferencesKeys.SESSION_WORD_ANSWER_SHOWN] = isAnswerShown
            preferences[PreferencesKeys.SESSION_WORD_LAST_MODIFIED] = now
        }
        runCatching {
            syncEngineProvider.get().enqueueLearningSession(
                mode = "word",
                ids = ids,
                currentIndex = currentIndex,
                level = level,
                sessionDate = today,
                steps = steps,
                waitingUntil = waitingUntil,
                isAnswerShown = isAnswerShown,
                isCleared = false,
                lastModifiedTime = now
            )
        }
    }

    // ========== 新内容策略 ==========

    override val isRandomNewContentEnabledFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.IS_RANDOM_NEW_CONTENT_ENABLED] ?: true
    }

    override suspend fun setRandomNewContentEnabled(enabled: Boolean) {
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.IS_RANDOM_NEW_CONTENT_ENABLED] = enabled
        }
    }

    override suspend fun getWordSession(): Flow<SessionData?> {
        return dataStore.data.map { preferences ->
            val idsString = preferences[PreferencesKeys.SESSION_WORD_IDS] ?: ""
            val currentIndex = preferences[PreferencesKeys.SESSION_CURRENT_INDEX] ?: 0
            val level = preferences[PreferencesKeys.SESSION_LEVEL]
            val startDate = preferences[PreferencesKeys.SESSION_START_DATE] ?: 0L
            val stepsString = preferences[PreferencesKeys.SESSION_WORD_STEPS] ?: ""
            val dueTimesString = preferences[PreferencesKeys.SESSION_WORD_DUE_TIMES] ?: ""
            val resetHour = preferences[PreferencesKeys.LEARNING_DAY_RESET_HOUR] ?: 4
            val today = DateTimeUtils.getLearningDay(resetHour)

            // 只有当会话存在、不为空且是今天的会话时才返回
            if (idsString.isNotEmpty() && level != null && startDate == today) {
                try {
                    val ids = idsString.split(",").map { it.toInt() }

                    // Deserialize steps
                    val steps = if (stepsString.isNotEmpty()) {
                        stepsString.split("|").mapNotNull { entry ->
                            val parts = entry.split(":")
                            val k = parts.getOrNull(0)?.toIntOrNull()
                            val v = parts.getOrNull(1)?.toIntOrNull()
                            if (k != null && v != null) k to v else null
                        }.toMap()
                    } else {
                        emptyMap()
                    }

                    val dueTimes = if (dueTimesString.isNotEmpty()) {
                        dueTimesString.split("|").mapNotNull { entry ->
                            val parts = entry.split(":")
                            val k = parts.getOrNull(0)?.toIntOrNull()
                            val v = parts.getOrNull(1)?.toLongOrNull()
                            if (k != null && v != null && v > 0L) k to v else null
                        }.toMap()
                    } else {
                        emptyMap()
                    }

                    if (ids.isNotEmpty()) {
                         val waitingUntil = preferences[PreferencesKeys.SESSION_WAITING_UNTIL] ?: 0L
                         val isAnswerShown = preferences[PreferencesKeys.SESSION_WORD_ANSWER_SHOWN] ?: false
                         SessionData(ids, currentIndex, level, steps, waitingUntil, isAnswerShown, dueTimes)
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    null
                }
            } else {
                null
            }
        }
    }

    override suspend fun clearWordSession() {
        val resetHour = learningDayResetHourFlow.first()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val now = DateTimeUtils.getCurrentCompensatedMillis()
        dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.SESSION_WORD_IDS)
            preferences.remove(PreferencesKeys.SESSION_CURRENT_INDEX)
            preferences.remove(PreferencesKeys.SESSION_LEVEL)
            preferences.remove(PreferencesKeys.SESSION_START_DATE)
            preferences.remove(PreferencesKeys.SESSION_WORD_STEPS)
            preferences.remove(PreferencesKeys.SESSION_WORD_DUE_TIMES)
            preferences.remove(PreferencesKeys.SESSION_WORD_ANSWER_SHOWN)
            preferences[PreferencesKeys.SESSION_WORD_LAST_MODIFIED] = now
        }
        runCatching {
            syncEngineProvider.get().enqueueLearningSession(
                mode = "word",
                ids = emptyList(),
                currentIndex = 0,
                level = "GLOBAL",
                sessionDate = today,
                steps = emptyMap(),
                waitingUntil = 0L,
                isAnswerShown = false,
                isCleared = true,
                lastModifiedTime = now
            )
        }
    }


    // ========== 学习会话持久化 (语法) ==========

    override suspend fun saveGrammarSession(ids: List<Int>, currentIndex: Int, level: String, steps: Map<Int, Int>, waitingUntil: Long, isAnswerShown: Boolean) {
        saveGrammarSession(ids, currentIndex, level, steps, waitingUntil, isAnswerShown, emptyMap())
    }

    override suspend fun saveGrammarSession(
        ids: List<Int>,
        currentIndex: Int,
        level: String,
        steps: Map<Int, Int>,
        waitingUntil: Long,
        isAnswerShown: Boolean,
        dueTimes: Map<Int, Long>
    ) {
        val resetHour = learningDayResetHourFlow.first()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val now = DateTimeUtils.getCurrentCompensatedMillis()
        val idsString = ids.joinToString(",")
        val stepsString = steps.entries.joinToString("|") { "${it.key}:${it.value}" }
        val dueTimesString = dueTimes.entries.filter { it.value > 0L }.joinToString("|") { "${it.key}:${it.value}" }

        dataStore.edit { preferences ->
            preferences[PreferencesKeys.SESSION_GRAMMAR_IDS] = idsString
            preferences[PreferencesKeys.SESSION_GRAMMAR_CURRENT_INDEX] = currentIndex
            preferences[PreferencesKeys.SESSION_GRAMMAR_LEVEL] = level
            preferences[PreferencesKeys.SESSION_GRAMMAR_START_DATE] = today
            preferences[PreferencesKeys.SESSION_GRAMMAR_STEPS] = stepsString
            preferences[PreferencesKeys.SESSION_GRAMMAR_DUE_TIMES] = dueTimesString
            preferences[PreferencesKeys.SESSION_WAITING_UNTIL] = waitingUntil
            preferences[PreferencesKeys.SESSION_GRAMMAR_ANSWER_SHOWN] = isAnswerShown
            preferences[PreferencesKeys.SESSION_GRAMMAR_LAST_MODIFIED] = now
        }
        runCatching {
            syncEngineProvider.get().enqueueLearningSession(
                mode = "grammar",
                ids = ids,
                currentIndex = currentIndex,
                level = level,
                sessionDate = today,
                steps = steps,
                waitingUntil = waitingUntil,
                isAnswerShown = isAnswerShown,
                isCleared = false,
                lastModifiedTime = now
            )
        }
    }

    override suspend fun getGrammarSession(): Flow<SessionData?> {
        return dataStore.data.map { preferences ->
            val idsString = preferences[PreferencesKeys.SESSION_GRAMMAR_IDS] ?: ""
            val currentIndex = preferences[PreferencesKeys.SESSION_GRAMMAR_CURRENT_INDEX] ?: 0
            val level = preferences[PreferencesKeys.SESSION_GRAMMAR_LEVEL]
            val startDate = preferences[PreferencesKeys.SESSION_GRAMMAR_START_DATE] ?: 0L
            val stepsString = preferences[PreferencesKeys.SESSION_GRAMMAR_STEPS] ?: ""
            val dueTimesString = preferences[PreferencesKeys.SESSION_GRAMMAR_DUE_TIMES] ?: ""
            val resetHour = preferences[PreferencesKeys.LEARNING_DAY_RESET_HOUR] ?: 4
            val today = DateTimeUtils.getLearningDay(resetHour)

            // 只有当会话存在、不为空且是今天的会话时才返回
            if (idsString.isNotEmpty() && level != null && startDate == today) {
                try {
                    val ids = idsString.split(",").map { it.toInt() }

                    val steps = if (stepsString.isNotEmpty()) {
                        stepsString.split("|").mapNotNull { entry ->
                            val parts = entry.split(":")
                            val k = parts.getOrNull(0)?.toIntOrNull()
                            val v = parts.getOrNull(1)?.toIntOrNull()
                            if (k != null && v != null) k to v else null
                        }.toMap()
                    } else {
                        emptyMap()
                    }

                    val dueTimes = if (dueTimesString.isNotEmpty()) {
                        dueTimesString.split("|").mapNotNull { entry ->
                            val parts = entry.split(":")
                            val k = parts.getOrNull(0)?.toIntOrNull()
                            val v = parts.getOrNull(1)?.toLongOrNull()
                            if (k != null && v != null && v > 0L) k to v else null
                        }.toMap()
                    } else {
                        emptyMap()
                    }

                    if (ids.isNotEmpty()) {
                        val waitingUntil = preferences[PreferencesKeys.SESSION_WAITING_UNTIL] ?: 0L
                        val isAnswerShown = preferences[PreferencesKeys.SESSION_GRAMMAR_ANSWER_SHOWN] ?: false
                        SessionData(ids, currentIndex, level, steps, waitingUntil, isAnswerShown, dueTimes)
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    null
                }
            } else {
                null
            }
        }
    }

    override suspend fun clearGrammarSession() {
        val resetHour = learningDayResetHourFlow.first()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val now = DateTimeUtils.getCurrentCompensatedMillis()
        dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_IDS)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_CURRENT_INDEX)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_LEVEL)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_START_DATE)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_STEPS)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_DUE_TIMES)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_ANSWER_SHOWN)
            preferences[PreferencesKeys.SESSION_GRAMMAR_LAST_MODIFIED] = now
        }
        runCatching {
            syncEngineProvider.get().enqueueLearningSession(
                mode = "grammar",
                ids = emptyList(),
                currentIndex = 0,
                level = "GLOBAL",
                sessionDate = today,
                steps = emptyMap(),
                waitingUntil = 0L,
                isAnswerShown = false,
                isCleared = true,
                lastModifiedTime = now
            )
        }
    }

    // ========== Leech/Lapse Management (Phase 3) ==========

    override val wordLapsesFlow: Flow<Map<Int, Int>> = dataStore.data
        .map { preferences -> preferences[PreferencesKeys.KEY_WORD_LAPSES] }
        .distinctUntilChanged()
        .map { parseLapseMap(it) }

    override val grammarLapsesFlow: Flow<Map<Int, Int>> = dataStore.data
        .map { preferences -> preferences[PreferencesKeys.KEY_GRAMMAR_LAPSES] }
        .distinctUntilChanged()
        .map { parseLapseMap(it) }

    override suspend fun incrementWordLapse(wordId: Int) {
        dataStore.edit { preferences ->
            val currentMap = parseLapseMap(preferences[PreferencesKeys.KEY_WORD_LAPSES]).toMutableMap()
            val currentLapse = currentMap[wordId] ?: 0
            currentMap[wordId] = currentLapse + 1
            preferences[PreferencesKeys.KEY_WORD_LAPSES] = serializeLapseMap(currentMap)
            Log.d(TAG, "单词 Lapse +1: id=$wordId, newLapse=${currentMap[wordId]}")
        }
    }

    override suspend fun incrementGrammarLapse(grammarId: Int) {
        dataStore.edit { preferences ->
            val currentMap = parseLapseMap(preferences[PreferencesKeys.KEY_GRAMMAR_LAPSES]).toMutableMap()
            val currentLapse = currentMap[grammarId] ?: 0
            currentMap[grammarId] = currentLapse + 1
            preferences[PreferencesKeys.KEY_GRAMMAR_LAPSES] = serializeLapseMap(currentMap)
            Log.d(TAG, "语法 Lapse +1: id=$grammarId, newLapse=${currentMap[grammarId]}")
        }
    }

    override suspend fun resetWordLapse(wordId: Int) {
        dataStore.edit { preferences ->
            val currentMap = parseLapseMap(preferences[PreferencesKeys.KEY_WORD_LAPSES]).toMutableMap()
            if (currentMap.containsKey(wordId)) {
                currentMap.remove(wordId) // 或者设为 0
                preferences[PreferencesKeys.KEY_WORD_LAPSES] = serializeLapseMap(currentMap)
                Log.d(TAG, "单词 Lapse 重置: id=$wordId")
            }
        }
    }

    override suspend fun resetGrammarLapse(grammarId: Int) {
        dataStore.edit { preferences ->
            val currentMap = parseLapseMap(preferences[PreferencesKeys.KEY_GRAMMAR_LAPSES]).toMutableMap()
            if (currentMap.containsKey(grammarId)) {
                currentMap.remove(grammarId)
                preferences[PreferencesKeys.KEY_GRAMMAR_LAPSES] = serializeLapseMap(currentMap)
                Log.d(TAG, "语法 Lapse 重置: id=$grammarId")
            }
        }
    }

    // Helper to parse "id:count|id:count"
    private fun parseLapseMap(json: String?): Map<Int, Int> {
        if (json.isNullOrEmpty()) return emptyMap()
        return try {
            json.split("|").associate {
                val parts = it.split(":")
                parts[0].toInt() to parts[1].toInt()
            }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    // Helper to serialize
    private fun serializeLapseMap(map: Map<Int, Int>): String {
        return map.entries.joinToString("|") { "${it.key}:${it.value}" }
    }








    override suspend fun repairLocalData(): Int {
        Log.d(TAG, "Starting local data repair (deduplication)...")
        var deletedCount = 0

        // 1. Repair Words
        try {
            val keepIds = wordDao.getDuplicateKeepIds()
            val allWords = wordDao.getAllWordsSync()
            val toDeleteIds = allWords.map { it.id }.filter { !keepIds.contains(it) }

            if (toDeleteIds.isNotEmpty()) {
                Log.d(TAG, "Found ${toDeleteIds.size} duplicate words. Deleting...")
                // Use physical delete for cleanup
                wordDao.deleteByIds(toDeleteIds)
                // 同步清理对应的状态表 (虽然理论上 ID 不同，但为了完整性)
                database.wordStudyStateDao().markDeletedByIds(toDeleteIds, com.jian.nemo.core.common.util.DateTimeUtils.getCurrentCompensatedMillis())
                deletedCount += toDeleteIds.size
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error repairing words", e)
        }

        // 2. Repair Grammars
        try {
            val keepIds = grammarDao.getDuplicateKeepIds()
            val allGrammars = grammarDao.getAllGrammarsSync()
            val toDeleteIds = allGrammars.map { it.id }.filter { !keepIds.contains(it) }

            if (toDeleteIds.isNotEmpty()) {
                Log.d(TAG, "Found ${toDeleteIds.size} duplicate grammars. Deleting...")
                grammarDao.deleteByIds(toDeleteIds)
                // 同步清理对应的状态表
                database.grammarStudyStateDao().markDeletedByIds(toDeleteIds, com.jian.nemo.core.common.util.DateTimeUtils.getCurrentCompensatedMillis())
                deletedCount += toDeleteIds.size
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error repairing grammars", e)
        }

        Log.d(TAG, "Repair completed. Deleted $deletedCount items.")
        return deletedCount
    }

    override val lastContentVersionFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_CONTENT_VERSION] ?: 0
    }


    override suspend fun getLastContentVersion(): Int {
        return dataStore.data.map { it[PreferencesKeys.LAST_CONTENT_VERSION] ?: 0 }.first()
    }

    override suspend fun setLastContentVersion(version: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_CONTENT_VERSION] = version
        }
    }

    override val isFullDictionarySyncedFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.IS_FULL_DICTIONARY_SYNCED] ?: false
    }

    override suspend fun getIsFullDictionarySynced(): Boolean {
        return dataStore.data.map { it[PreferencesKeys.IS_FULL_DICTIONARY_SYNCED] ?: false }.first()
    }

    override suspend fun setIsFullDictionarySynced(synced: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_FULL_DICTIONARY_SYNCED] = synced
        }
    }

    override suspend fun getHasAppliedV23Fix(): Boolean {
        return dataStore.data.first()[PreferencesKeys.HAS_APPLIED_V23_FIX] ?: false
    }

    override suspend fun setHasAppliedV23Fix(applied: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.HAS_APPLIED_V23_FIX] = applied
        }
    }

    override val lastDictionarySyncTimestampFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_DICTIONARY_SYNC_TIMESTAMP] ?: 0L
    }

    override suspend fun getLastDictionarySyncTimestamp(): Long {
        return dataStore.data.map { it[PreferencesKeys.LAST_DICTIONARY_SYNC_TIMESTAMP] ?: 0L }.first()
    }

    override suspend fun setLastDictionarySyncTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_DICTIONARY_SYNC_TIMESTAMP] = timestamp
        }
    }

    override val lastWordSyncTimestampFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_WORD_SYNC_TIMESTAMP] ?: 0L
    }

    override suspend fun getLastWordSyncTimestamp(): Long {
        return dataStore.data.map { it[PreferencesKeys.LAST_WORD_SYNC_TIMESTAMP] ?: 0L }.first()
    }

    override suspend fun setLastWordSyncTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_WORD_SYNC_TIMESTAMP] = timestamp
        }
    }

    override val lastGrammarSyncTimestampFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_GRAMMAR_SYNC_TIMESTAMP] ?: 0L
    }

    override suspend fun getLastGrammarSyncTimestamp(): Long {
        return dataStore.data.map { it[PreferencesKeys.LAST_GRAMMAR_SYNC_TIMESTAMP] ?: 0L }.first()
    }

    override suspend fun setLastGrammarSyncTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_GRAMMAR_SYNC_TIMESTAMP] = timestamp
        }
    }
    
    override val lastWordRelationSyncTimestampFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_WORD_RELATION_SYNC_TIMESTAMP] ?: 0L
    }

    override suspend fun getLastWordRelationSyncTimestamp(): Long {
        return dataStore.data.map { it[PreferencesKeys.LAST_WORD_RELATION_SYNC_TIMESTAMP] ?: 0L }.first()
    }

    override suspend fun setLastWordRelationSyncTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_WORD_RELATION_SYNC_TIMESTAMP] = timestamp
        }
    }

    override val lastQuestionBankVersionFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_QUESTION_BANK_VERSION] ?: 0
    }

    override suspend fun getLastQuestionBankVersion(): Int {
        return dataStore.data.map { it[PreferencesKeys.LAST_QUESTION_BANK_VERSION] ?: 0 }.first()
    }

    override suspend fun setLastQuestionBankVersion(version: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_QUESTION_BANK_VERSION] = version
        }
    }

    override val lastGrammarQuestionSyncTimestampFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_GRAMMAR_QUESTION_SYNC_TIMESTAMP] ?: 0L
    }

    override suspend fun getLastGrammarQuestionSyncTimestamp(): Long {
        return dataStore.data.map { it[PreferencesKeys.LAST_GRAMMAR_QUESTION_SYNC_TIMESTAMP] ?: 0L }.first()
    }

    override suspend fun setLastGrammarQuestionSyncTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_GRAMMAR_QUESTION_SYNC_TIMESTAMP] = timestamp
        }
    }



    // ========== 学习高级设置 ==========

    override val learningStepsFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LEARNING_STEPS] ?: "1 10"
    }

    override suspend fun setLearningSteps(steps: String) {
        val normalized = steps.trim().ifEmpty { LearningPreferencesDefaults.STEPS }
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.LEARNING_STEPS] = normalized
        }
        Log.d(TAG, "学习步进已更新: $normalized")
    }

    override val learnAheadLimitFlow: Flow<Int> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LEARN_AHEAD_LIMIT] ?: 20
    }

    override suspend fun setLearnAheadLimit(minutes: Int) {
        val validMinutes = minutes.coerceAtLeast(0)
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.LEARN_AHEAD_LIMIT] = validMinutes
        }
        Log.d(TAG, "提前学习限制已更新: $validMinutes mins")
    }

    override val leechThresholdFlow: Flow<Int> = dataStore.data.map { preferences ->
        (preferences[PreferencesKeys.LEECH_THRESHOLD] ?: 5).coerceAtLeast(1)
    }.distinctUntilChanged()

    override suspend fun setLeechThreshold(threshold: Int) {
        val validThreshold = threshold.coerceAtLeast(1)
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.LEECH_THRESHOLD] = validThreshold
        }
        Log.d(TAG, "Leech阈值已更新: $validThreshold")
    }

    override val leechActionFlow: Flow<String> = dataStore.data.map { preferences ->
        val raw = preferences[PreferencesKeys.LEECH_ACTION] ?: "skip"
        if (raw == "skip" || raw == "bury_today") raw else "skip"
    }.distinctUntilChanged()

    override suspend fun setLeechAction(action: String) {
        val normalized = if (action == "bury_today") "bury_today" else "skip"
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.LEECH_ACTION] = normalized
        }
        Log.d(TAG, "Leech行为已更新: $normalized")
    }

    override val relearningStepsFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.RELEARNING_STEPS] ?: "1 10"
    }

    override suspend fun setRelearningSteps(steps: String) {
        val normalized = steps.trim().ifEmpty { LearningPreferencesDefaults.STEPS }
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.RELEARNING_STEPS] = normalized
        }
    }

    override val targetRetentionFlow: Flow<Float> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.TARGET_RETENTION] ?: 0.9f
    }.distinctUntilChanged()

    override suspend fun setTargetRetention(retention: Float) {
        val validRetention = if (retention.isNaN()) LearningPreferencesDefaults.TARGET_RETENTION else retention.coerceIn(0.7f, 0.99f)
        editLearningPreferencesAndSync { preferences, _ ->
            preferences[PreferencesKeys.TARGET_RETENTION] = validRetention
        }
    }

    override suspend fun saveAdvancedLearningSettings(
        learningSteps: String,
        relearningSteps: String,
        learnAheadLimit: Int,
        leechThreshold: Int,
        leechAction: String,
        targetRetention: Float,
        sessionBatchSize: Int,
        maxDailyReviews: Int,
        backlogNewItemStrategy: String
    ) {
        // 使用 NonCancellable 确保在页面关闭/ViewModel 销毁时，写入与入队操作不会被取消
        withContext(NonCancellable) {
            editLearningPreferencesAndSync { preferences, _ ->
                preferences[PreferencesKeys.LEARNING_STEPS] = learningSteps.trim().ifEmpty { LearningPreferencesDefaults.STEPS }
                preferences[PreferencesKeys.RELEARNING_STEPS] = relearningSteps.trim().ifEmpty { LearningPreferencesDefaults.STEPS }
                preferences[PreferencesKeys.LEARN_AHEAD_LIMIT] = learnAheadLimit.coerceAtLeast(0)
                preferences[PreferencesKeys.LEECH_THRESHOLD] = leechThreshold.coerceAtLeast(1)
                preferences[PreferencesKeys.LEECH_ACTION] = if (leechAction == "bury_today") "bury_today" else "skip"
                preferences[PreferencesKeys.TARGET_RETENTION] = if (targetRetention.isNaN()) {
                    LearningPreferencesDefaults.TARGET_RETENTION
                } else {
                    targetRetention.coerceIn(0.7f, 0.99f)
                }
                preferences[PreferencesKeys.SESSION_BATCH_SIZE] = sessionBatchSize.coerceIn(5, 100)
                preferences[PreferencesKeys.MAX_DAILY_REVIEWS] = maxDailyReviews.coerceAtLeast(0)
                preferences[PreferencesKeys.BACKLOG_NEW_ITEM_STRATEGY] = if (backlogNewItemStrategy == "review_only") "review_only" else "taste"
            }
            Log.d(TAG, "高级学习设置已批量更新并入队同步")
        }
    }

    // ========== TTS 设置 ==========

    override val ttsSpeechRateFlow: Flow<Float> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.TTS_SPEECH_RATE] ?: 1.0f
    }.distinctUntilChanged()

    override suspend fun setTtsSpeechRate(rate: Float) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.TTS_SPEECH_RATE] = rate
        }
    }

    override val ttsPitchFlow: Flow<Float> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.TTS_PITCH] ?: 1.0f
    }.distinctUntilChanged()

    override suspend fun setTtsPitch(pitch: Float) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.TTS_PITCH] = pitch
        }
    }

    override val ttsVoiceNameFlow: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.TTS_VOICE_NAME]
    }.distinctUntilChanged()

    override suspend fun setTtsVoiceName(voiceName: String?) {
        dataStore.edit { preferences ->
            if (voiceName == null) {
                preferences.remove(PreferencesKeys.TTS_VOICE_NAME)
            } else {
                preferences[PreferencesKeys.TTS_VOICE_NAME] = voiceName
            }
        }
    }

    override val ttsChineseVoiceNameFlow: Flow<String?> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.TTS_CHINESE_VOICE_NAME]
    }.distinctUntilChanged()

    override suspend fun setTtsChineseVoiceName(voiceName: String?) {
        dataStore.edit { preferences ->
            if (voiceName == null) {
                preferences.remove(PreferencesKeys.TTS_CHINESE_VOICE_NAME)
            } else {
                preferences[PreferencesKeys.TTS_CHINESE_VOICE_NAME] = voiceName
            }
        }
    }

    override val isAutoPlayAudioEnabledFlow: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[PreferencesKeys.IS_AUTO_PLAY_AUDIO_ENABLED] ?: true }
        .distinctUntilChanged()

    override suspend fun setAutoPlayAudioEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_AUTO_PLAY_AUDIO_ENABLED] = enabled
        }
    }

    override val isWhiteboardEnabledFlow: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[PreferencesKeys.IS_WHITEBOARD_ENABLED] ?: true }
        .distinctUntilChanged()

    override suspend fun setWhiteboardEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_WHITEBOARD_ENABLED] = enabled
        }
    }

    override val whiteboardPenColorIndexFlow: Flow<Int> = dataStore.data
        .map { preferences -> (preferences[PreferencesKeys.WHITEBOARD_PEN_COLOR_INDEX] ?: 0).coerceIn(0, 3) }
        .distinctUntilChanged()

    override suspend fun setWhiteboardPenColorIndex(index: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.WHITEBOARD_PEN_COLOR_INDEX] = index.coerceIn(0, 3)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val testAutoPlayAudioFlow: Flow<Boolean> = currentTestModeFlow.flatMapLatest { mode ->
        dataStore.data.map { preferences ->
            preferences[PreferencesKeys.getTestAutoPlayAudioKey(mode)] ?: true
        }
    }

    override suspend fun setTestAutoPlayAudio(enabled: Boolean) {
        val mode = currentTestModeFlow.value
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getTestAutoPlayAudioKey(mode)] = enabled
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val isAutoRevealAnswerEnabledFlow: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[PreferencesKeys.IS_AUTO_REVEAL_ANSWER_ENABLED] ?: false }
        .distinctUntilChanged()

    override suspend fun setAutoRevealAnswerEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_AUTO_REVEAL_ANSWER_ENABLED] = enabled
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val autoRevealAnswerMsFlow: Flow<Long> = dataStore.data
        .map { preferences ->
            (preferences[PreferencesKeys.AUTO_REVEAL_ANSWER_MS] ?: 5000L).coerceIn(1000L, 20000L)
        }
        .distinctUntilChanged()

    override suspend fun setAutoRevealAnswerMs(ms: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AUTO_REVEAL_ANSWER_MS] = ms.coerceIn(1000L, 20000L)
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val isGrammarAutoRevealAnswerEnabledFlow: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[PreferencesKeys.IS_GRAMMAR_AUTO_REVEAL_ANSWER_ENABLED] ?: false }
        .distinctUntilChanged()

    override suspend fun setGrammarAutoRevealAnswerEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_GRAMMAR_AUTO_REVEAL_ANSWER_ENABLED] = enabled
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val grammarAutoRevealAnswerMsFlow: Flow<Long> = dataStore.data
        .map { preferences ->
            (preferences[PreferencesKeys.GRAMMAR_AUTO_REVEAL_ANSWER_MS] ?: 10000L).coerceIn(1000L, 20000L)
        }
        .distinctUntilChanged()

    override suspend fun setGrammarAutoRevealAnswerMs(ms: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.GRAMMAR_AUTO_REVEAL_ANSWER_MS] = ms.coerceIn(1000L, 20000L)
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val isShowAnswerDelayEnabledFlow: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[PreferencesKeys.IS_SHOW_ANSWER_DELAY_ENABLED] ?: false }
        .distinctUntilChanged()

    override val isGrammarShowAnswerDelayEnabledFlow: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[PreferencesKeys.IS_GRAMMAR_SHOW_ANSWER_DELAY_ENABLED] ?: false }
        .distinctUntilChanged()

    override suspend fun setShowAnswerDelayEnabled(enabled: Boolean, isGrammar: Boolean) {
        dataStore.edit { preferences ->
            val key = if (isGrammar) PreferencesKeys.IS_GRAMMAR_SHOW_ANSWER_DELAY_ENABLED else PreferencesKeys.IS_SHOW_ANSWER_DELAY_ENABLED
            preferences[key] = enabled
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val showAnswerDelayMsFlow: Flow<Long> = dataStore.data
        .map { preferences ->
            (preferences[PreferencesKeys.SHOW_ANSWER_DELAY_MS] ?: 5000L).coerceIn(1000L, 20000L)
        }
        .distinctUntilChanged()

    override val grammarShowAnswerDelayMsFlow: Flow<Long> = dataStore.data
        .map { preferences ->
            (preferences[PreferencesKeys.GRAMMAR_SHOW_ANSWER_DELAY_MS] ?: 5000L).coerceIn(1000L, 20000L)
        }
        .distinctUntilChanged()

    override suspend fun setShowAnswerDelayMs(ms: Long, isGrammar: Boolean) {
        dataStore.edit { preferences ->
            val key = if (isGrammar) PreferencesKeys.GRAMMAR_SHOW_ANSWER_DELAY_MS else PreferencesKeys.SHOW_ANSWER_DELAY_MS
            preferences[key] = ms.coerceIn(1000L, 20000L)
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override suspend fun clearUserData() {
        dataStore.edit { preferences ->
            // 用户设置
            preferences.remove(PreferencesKeys.USER_AVATAR_PATH)
            preferences.remove(PreferencesKeys.PENDING_AVATAR_SYNC_PATH)
            preferences.remove(PreferencesKeys.DAILY_GOAL)
            preferences.remove(PreferencesKeys.GRAMMAR_DAILY_GOAL)

            // 学习统计
            preferences.remove(PreferencesKeys.DAILY_STREAK)
            preferences.remove(PreferencesKeys.LAST_STUDY_DATE)
            preferences.remove(PreferencesKeys.TOTAL_STUDY_DAYS)
            preferences.remove(PreferencesKeys.TEST_STREAK)
            preferences.remove(PreferencesKeys.MAX_TEST_STREAK)
            preferences.remove(PreferencesKeys.LAST_TEST_DATE)

            // 今日缓存
            preferences.remove(PreferencesKeys.TODAY_TESTED_WORD_IDS)
            preferences.remove(PreferencesKeys.TODAY_WRONG_WORD_IDS)
            preferences.remove(PreferencesKeys.TODAY_TESTED_GRAMMAR_IDS)
            preferences.remove(PreferencesKeys.TODAY_WRONG_GRAMMAR_IDS)

            // 学习会话
            preferences.remove(PreferencesKeys.SESSION_WORD_IDS)
            preferences.remove(PreferencesKeys.SESSION_CURRENT_INDEX)
            preferences.remove(PreferencesKeys.SESSION_LEVEL)
            preferences.remove(PreferencesKeys.SESSION_START_DATE)
            preferences.remove(PreferencesKeys.SESSION_WORD_STEPS)
            preferences.remove(PreferencesKeys.SESSION_WORD_DUE_TIMES)
            preferences.remove(PreferencesKeys.SESSION_WORD_ANSWER_SHOWN)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_IDS)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_CURRENT_INDEX)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_LEVEL)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_START_DATE)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_STEPS)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_DUE_TIMES)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_ANSWER_SHOWN)
            preferences.remove(PreferencesKeys.SESSION_WAITING_UNTIL)

            // Leech/Lapse
            preferences.remove(PreferencesKeys.KEY_WORD_LAPSES)
            preferences.remove(PreferencesKeys.KEY_GRAMMAR_LAPSES)

            // 学习配置
            preferences.remove(PreferencesKeys.LAST_LEARNING_MODE)
            preferences.remove(PreferencesKeys.IS_RANDOM_NEW_CONTENT_ENABLED)
            preferences.remove(PreferencesKeys.LEARNING_STEPS)
            preferences.remove(PreferencesKeys.RELEARNING_STEPS)
            preferences.remove(PreferencesKeys.LEARN_AHEAD_LIMIT)
            preferences.remove(PreferencesKeys.LEECH_THRESHOLD)
            preferences.remove(PreferencesKeys.LEECH_ACTION)
            preferences.remove(PreferencesKeys.TARGET_RETENTION)
            preferences.remove(PreferencesKeys.SESSION_BATCH_SIZE)
            preferences.remove(PreferencesKeys.MAX_DAILY_REVIEWS)
            preferences.remove(PreferencesKeys.BACKLOG_NEW_ITEM_STRATEGY)
            preferences.remove(PreferencesKeys.LEARNING_DAY_RESET_HOUR)
            preferences.remove(PreferencesKeys.PREFERRED_WORD_LEVEL)
            preferences.remove(PreferencesKeys.PREFERRED_GRAMMAR_LEVEL)

            // 个人目标与等级达成记录
            preferences.remove(PreferencesKeys.PENDING_DAILY_GOAL)
            preferences.remove(PreferencesKeys.PENDING_GRAMMAR_DAILY_GOAL)
            preferences.remove(PreferencesKeys.PENDING_GOAL_SET_DATE)
            preferences.remove(PreferencesKeys.WORD_LEVEL_COMPLETION_DATES)
            preferences.remove(PreferencesKeys.GRAMMAR_LEVEL_COMPLETION_DATES)

            // 账号归属与同步时间戳
            preferences.remove(PreferencesKeys.LAST_LOCAL_DATA_OWNER_USER_ID)
            preferences.remove(PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME)

            // 测试配置
            preferences.remove(PreferencesKeys.TEST_QUESTION_COUNT)
            preferences.remove(PreferencesKeys.TEST_TIME_LIMIT_MINUTES)
            preferences.remove(PreferencesKeys.TEST_SHUFFLE_QUESTIONS)
            preferences.remove(PreferencesKeys.TEST_SHUFFLE_OPTIONS)
            preferences.remove(PreferencesKeys.TEST_AUTO_ADVANCE)
            preferences.remove(PreferencesKeys.TEST_PRIORITIZE_WRONG)
            preferences.remove(PreferencesKeys.TEST_PRIORITIZE_NEW)
            preferences.remove(PreferencesKeys.TEST_QUESTION_SOURCE)
            preferences.remove(PreferencesKeys.TEST_WRONG_ANSWER_REMOVAL_THRESHOLD)
            preferences.remove(PreferencesKeys.TEST_CONTENT_TYPE)
            preferences.remove(PreferencesKeys.TEST_SELECTED_WORD_LEVELS)
            preferences.remove(PreferencesKeys.TEST_SELECTED_GRAMMAR_LEVELS)

            // AI 临时练习上下文（保留用户填写的 API Key / Base URL / 模型配置）
            preferences.remove(PreferencesKeys.AI_CURRENT_EXERCISE)
            preferences.remove(PreferencesKeys.AI_CURRENT_ANSWER)
            preferences.remove(PreferencesKeys.AI_CURRENT_GRADE_RESULT)
            preferences.remove(PreferencesKeys.AI_CURRENT_GRAMMAR_STATE)
            preferences.remove(PreferencesKeys.AI_READING_THEME)
            preferences.remove(PreferencesKeys.AI_RECENT_GRAMMAR_IDS)

            Log.w(TAG, "已清除用户个人数据 (保留设备配置、词库锚点与 AI 接口配置)")
        }
    }

    override suspend fun getLastLocalDataOwnerUserId(): String? {
        return dataStore.data.first()[PreferencesKeys.LAST_LOCAL_DATA_OWNER_USER_ID]
            ?.takeIf { it.isNotBlank() }
    }

    override suspend fun setLastLocalDataOwnerUserId(userId: String?) {
        dataStore.edit { preferences ->
            if (userId.isNullOrBlank()) {
                preferences.remove(PreferencesKeys.LAST_LOCAL_DATA_OWNER_USER_ID)
            } else {
                preferences[PreferencesKeys.LAST_LOCAL_DATA_OWNER_USER_ID] = userId
            }
        }
    }


    override suspend fun resetLearningStats() {
        dataStore.edit { preferences ->
            // 连续学习统计
            preferences.remove(PreferencesKeys.DAILY_STREAK)
            preferences.remove(PreferencesKeys.TOTAL_STUDY_DAYS)
            preferences.remove(PreferencesKeys.LAST_STUDY_DATE)

            // 连续测试统计
            preferences.remove(PreferencesKeys.TEST_STREAK)
            preferences.remove(PreferencesKeys.MAX_TEST_STREAK)
            preferences.remove(PreferencesKeys.LAST_TEST_DATE)

            // 记忆算法参数 (Lapse)
            preferences.remove(PreferencesKeys.KEY_WORD_LAPSES)
            preferences.remove(PreferencesKeys.KEY_GRAMMAR_LAPSES)

            // 今日临时数据
            preferences.remove(PreferencesKeys.TODAY_TESTED_WORD_IDS)
            preferences.remove(PreferencesKeys.TODAY_WRONG_WORD_IDS)
            preferences.remove(PreferencesKeys.TODAY_TESTED_GRAMMAR_IDS)
            preferences.remove(PreferencesKeys.TODAY_WRONG_GRAMMAR_IDS)

            // 清除会话缓存
            preferences.remove(PreferencesKeys.SESSION_WORD_IDS)
            preferences.remove(PreferencesKeys.SESSION_CURRENT_INDEX)
            preferences.remove(PreferencesKeys.SESSION_LEVEL)
            preferences.remove(PreferencesKeys.SESSION_START_DATE)
            preferences.remove(PreferencesKeys.SESSION_WORD_STEPS)
            preferences.remove(PreferencesKeys.SESSION_WORD_DUE_TIMES)
            preferences.remove(PreferencesKeys.SESSION_WORD_ANSWER_SHOWN)
            preferences.remove(PreferencesKeys.SESSION_WAITING_UNTIL)

            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_IDS)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_CURRENT_INDEX)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_LEVEL)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_START_DATE)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_STEPS)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_DUE_TIMES)
            preferences.remove(PreferencesKeys.SESSION_GRAMMAR_ANSWER_SHOWN)

            Log.w(TAG, "已重置所有学习统计数据 (Streak, Lapses, Session)")
        }
    }

    // ========== App Settings Sync ==========

    override suspend fun getAppSettingsSnapshot(): AppSettings {
        val prefs = dataStore.data.first()
        return AppSettings(
            theme = if (prefs.contains(PreferencesKeys.IS_DARK_MODE)) {
                if (prefs[PreferencesKeys.IS_DARK_MODE] == true) "dark" else "light"
            } else "system",
            dailyGoal = prefs[PreferencesKeys.DAILY_GOAL] ?: 20,
            grammarDailyGoal = prefs[PreferencesKeys.GRAMMAR_DAILY_GOAL] ?: 10,
            isUnmasteredOnlyMode = false,

            isDynamicColorEnabled = prefs[PreferencesKeys.IS_DYNAMIC_COLOR_ENABLED] ?: false,
            learningDayResetHour = prefs[PreferencesKeys.LEARNING_DAY_RESET_HOUR] ?: 4,

            testQuestionCount = prefs[PreferencesKeys.TEST_QUESTION_COUNT] ?: 10,
            testTimeLimitMinutes = prefs[PreferencesKeys.TEST_TIME_LIMIT_MINUTES] ?: 10,
            testShuffleQuestions = prefs[PreferencesKeys.TEST_SHUFFLE_QUESTIONS] ?: true,
            testShuffleOptions = prefs[PreferencesKeys.TEST_SHUFFLE_OPTIONS] ?: true,
            testAutoAdvance = prefs[PreferencesKeys.TEST_AUTO_ADVANCE] ?: true,
            testPrioritizeWrong = prefs[PreferencesKeys.TEST_PRIORITIZE_WRONG] ?: false,
            testPrioritizeNew = prefs[PreferencesKeys.TEST_PRIORITIZE_NEW] ?: false,
            testQuestionSource = prefs[PreferencesKeys.TEST_QUESTION_SOURCE] ?: "today",
            testWrongAnswerRemovalThreshold = prefs[PreferencesKeys.TEST_WRONG_ANSWER_REMOVAL_THRESHOLD] ?: 0,
            testContentType = prefs[PreferencesKeys.TEST_CONTENT_TYPE] ?: "mixed",
            testSelectedWordLevels = prefs[PreferencesKeys.TEST_SELECTED_WORD_LEVELS] ?: setOf("N5", "N4", "N3", "N2", "N1"),
            testSelectedGrammarLevels = prefs[PreferencesKeys.TEST_SELECTED_GRAMMAR_LEVELS] ?: setOf("N5", "N4", "N3", "N2", "N1"),


            ttsSpeechRate = prefs[PreferencesKeys.TTS_SPEECH_RATE] ?: 1.0f,
            ttsPitch = prefs[PreferencesKeys.TTS_PITCH] ?: 1.0f,
            ttsVoiceName = prefs[PreferencesKeys.TTS_VOICE_NAME],
            ttsChineseVoiceName = prefs[PreferencesKeys.TTS_CHINESE_VOICE_NAME],
            isAutoPlayAudioEnabled = prefs[PreferencesKeys.IS_AUTO_PLAY_AUDIO_ENABLED] ?: true,

            learningSteps = prefs[PreferencesKeys.LEARNING_STEPS] ?: "1 10",
            learnAheadLimit = prefs[PreferencesKeys.LEARN_AHEAD_LIMIT] ?: 20,
            relearningSteps = prefs[PreferencesKeys.RELEARNING_STEPS] ?: "1 10",
            isRandomNewContentEnabled = prefs[PreferencesKeys.IS_RANDOM_NEW_CONTENT_ENABLED] ?: true,
            targetRetention = prefs[PreferencesKeys.TARGET_RETENTION] ?: 0.9f,


            aiPlatform = prefs[PreferencesKeys.AI_PLATFORM] ?: "openai",
            aiApiKey = prefs[PreferencesKeys.AI_API_KEY] ?: "",
            aiBaseUrl = prefs[PreferencesKeys.AI_BASE_URL] ?: "",
            aiModel = prefs[PreferencesKeys.AI_MODEL] ?: "",
            aiWorkshopDifficulty = prefs[PreferencesKeys.AI_WORKSHOP_DIFFICULTY] ?: "N5",
            aiReadingDifficulty = prefs[PreferencesKeys.AI_READING_DIFFICULTY] ?: "N5",
            aiCurrentExercise = prefs[PreferencesKeys.AI_CURRENT_EXERCISE] ?: "",
            aiCurrentAnswer = prefs[PreferencesKeys.AI_CURRENT_ANSWER] ?: "",
            aiWorkshopMode = prefs[PreferencesKeys.AI_WORKSHOP_MODE] ?: "FREE",
            aiReadingTheme = prefs[PreferencesKeys.AI_READING_THEME] ?: "日常生活"
        )
    }

    override suspend fun applyAppSettingsSnapshot(settings: AppSettings) {
        dataStore.edit { prefs ->
            // [MOD] 排除主题同步：不再从快照中应用主题设置
            /*
            when (settings.theme) {
                "dark" -> prefs[PreferencesKeys.IS_DARK_MODE] = true
                "light" -> prefs[PreferencesKeys.IS_DARK_MODE] = false
                else -> prefs.remove(PreferencesKeys.IS_DARK_MODE)
            }
            */

            prefs[PreferencesKeys.DAILY_GOAL] = settings.dailyGoal
            prefs[PreferencesKeys.GRAMMAR_DAILY_GOAL] = settings.grammarDailyGoal

            prefs[PreferencesKeys.IS_DYNAMIC_COLOR_ENABLED] = settings.isDynamicColorEnabled
            prefs[PreferencesKeys.LEARNING_DAY_RESET_HOUR] = settings.learningDayResetHour

            prefs[PreferencesKeys.TEST_QUESTION_COUNT] = settings.testQuestionCount
            prefs[PreferencesKeys.TEST_TIME_LIMIT_MINUTES] = settings.testTimeLimitMinutes
            prefs[PreferencesKeys.TEST_SHUFFLE_QUESTIONS] = settings.testShuffleQuestions
            prefs[PreferencesKeys.TEST_SHUFFLE_OPTIONS] = settings.testShuffleOptions
            prefs[PreferencesKeys.TEST_AUTO_ADVANCE] = settings.testAutoAdvance
            prefs[PreferencesKeys.TEST_PRIORITIZE_WRONG] = settings.testPrioritizeWrong
            prefs[PreferencesKeys.TEST_PRIORITIZE_NEW] = settings.testPrioritizeNew
            prefs[PreferencesKeys.TEST_QUESTION_SOURCE] = settings.testQuestionSource
            prefs[PreferencesKeys.TEST_WRONG_ANSWER_REMOVAL_THRESHOLD] = settings.testWrongAnswerRemovalThreshold
            prefs[PreferencesKeys.TEST_CONTENT_TYPE] = settings.testContentType
            prefs[PreferencesKeys.TEST_SELECTED_WORD_LEVELS] = settings.testSelectedWordLevels
            prefs[PreferencesKeys.TEST_SELECTED_GRAMMAR_LEVELS] = settings.testSelectedGrammarLevels


            prefs[PreferencesKeys.TTS_SPEECH_RATE] = settings.ttsSpeechRate
            prefs[PreferencesKeys.TTS_PITCH] = settings.ttsPitch

            val voiceName = settings.ttsVoiceName
            if (voiceName != null) {
                prefs[PreferencesKeys.TTS_VOICE_NAME] = voiceName
            } else {
                prefs.remove(PreferencesKeys.TTS_VOICE_NAME)
            }

            val chineseVoiceName = settings.ttsChineseVoiceName
            if (chineseVoiceName != null) {
                prefs[PreferencesKeys.TTS_CHINESE_VOICE_NAME] = chineseVoiceName
            } else {
                prefs.remove(PreferencesKeys.TTS_CHINESE_VOICE_NAME)
            }

            prefs[PreferencesKeys.IS_AUTO_PLAY_AUDIO_ENABLED] = settings.isAutoPlayAudioEnabled

            prefs[PreferencesKeys.LEARNING_STEPS] = settings.learningSteps
            prefs[PreferencesKeys.LEARN_AHEAD_LIMIT] = settings.learnAheadLimit
            prefs[PreferencesKeys.RELEARNING_STEPS] = settings.relearningSteps
            prefs[PreferencesKeys.IS_RANDOM_NEW_CONTENT_ENABLED] = settings.isRandomNewContentEnabled
            prefs[PreferencesKeys.TARGET_RETENTION] = settings.targetRetention


            prefs[PreferencesKeys.AI_PLATFORM] = settings.aiPlatform
            prefs[PreferencesKeys.AI_API_KEY] = settings.aiApiKey
            prefs[PreferencesKeys.AI_BASE_URL] = settings.aiBaseUrl
            prefs[PreferencesKeys.AI_MODEL] = settings.aiModel
            prefs[PreferencesKeys.AI_WORKSHOP_DIFFICULTY] = settings.aiWorkshopDifficulty
            prefs[PreferencesKeys.AI_READING_DIFFICULTY] = settings.aiReadingDifficulty
            prefs[PreferencesKeys.AI_CURRENT_EXERCISE] = settings.aiCurrentExercise
            prefs[PreferencesKeys.AI_CURRENT_ANSWER] = settings.aiCurrentAnswer
            prefs[PreferencesKeys.AI_WORKSHOP_MODE] = settings.aiWorkshopMode
            prefs[PreferencesKeys.AI_READING_THEME] = settings.aiReadingTheme

            // Update timestamp
            prefs[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
        Log.d(TAG, "已应用云端设置快照 (不含主题)")
    }

    override val lastSettingsModifiedTimeFlow: Flow<Long> = dataStore.data.map { prefs ->
        prefs[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] ?: 0L
    }

    override suspend fun updateLastSettingsModifiedTime() {
        dataStore.edit { prefs ->
            prefs[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }


    // ========== AI 工坊配置 ==========

    private fun getActiveConfigFromPrefs(preferences: Preferences): AIConfig? {
        val listJson = preferences[PreferencesKeys.AI_CONFIG_LIST]
        val activeId = preferences[PreferencesKeys.AI_ACTIVE_CONFIG_ID]
        
        if (!listJson.isNullOrEmpty()) {
            val configs = parseAiConfigs(listJson)
            val validConfigs = configs.filterNot { it.id == "default_active_id" && it.apiKey.isBlank() }
            val active = validConfigs.find { it.id == activeId }
            if (active != null) return active
            if (validConfigs.isNotEmpty()) return validConfigs[0]
        }
        
        // 兼容性迁移：如果列表为空，且旧配置中有有效的 API Key，才打包生成默认配置
        val oldPlatform = preferences[PreferencesKeys.AI_PLATFORM]
        val oldKey = oldPlatform?.let { preferences[PreferencesKeys.getAiApiKeyKey(it)] } ?: preferences[PreferencesKeys.AI_API_KEY] ?: ""
        val oldUrl = oldPlatform?.let { preferences[PreferencesKeys.getAiBaseUrlKey(it)] } ?: preferences[PreferencesKeys.AI_BASE_URL] ?: ""
        val oldModel = oldPlatform?.let { preferences[PreferencesKeys.getAiModelKey(it)] } ?: preferences[PreferencesKeys.AI_MODEL] ?: ""
        
        if (oldKey.isNotBlank()) {
            val platform = oldPlatform ?: "openai"
            return AIConfig(
                id = "default_active_id",
                name = when(platform) {
                    "openai" -> "OpenAI 默认配置"
                    "gemini" -> "Gemini 默认配置"
                    "deepseek" -> "DeepSeek 默认配置"
                    else -> "自定义 默认配置"
                },
                platform = platform,
                model = oldModel,
                apiKey = oldKey,
                baseUrl = oldUrl
            )
        }
        return null
    }

    private fun parseAiConfigs(json: String?): List<AIConfig> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            Json.decodeFromString<List<AIConfig>>(json)
        } catch (e: Exception) {
            emptyList()
        }
    }

    override val aiConfigListFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_CONFIG_LIST] ?: ""
    }

    override suspend fun setAiConfigList(json: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_CONFIG_LIST] = json
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiActiveConfigIdFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_ACTIVE_CONFIG_ID] ?: ""
    }

    override suspend fun setAiActiveConfigId(id: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_ACTIVE_CONFIG_ID] = id
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiPlatformFlow: Flow<String> = dataStore.data.map { preferences ->
        getActiveConfigFromPrefs(preferences)?.platform ?: "openai"
    }

    override suspend fun setAiPlatform(platform: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_PLATFORM] = platform
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    // --- API Key ---
    override val aiApiKeyFlow: Flow<String> = dataStore.data.map { preferences ->
        getActiveConfigFromPrefs(preferences)?.apiKey ?: ""
    }

    override fun getAiApiKeyFlow(platform: String): Flow<String> = dataStore.data.map { preferences ->
        val active = getActiveConfigFromPrefs(preferences)
        if (active != null && active.platform == platform) {
            active.apiKey
        } else {
            preferences[PreferencesKeys.getAiApiKeyKey(platform)] ?: ""
        }
    }

    override suspend fun setAiApiKey(platform: String, key: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getAiApiKeyKey(platform)] = key
            preferences[PreferencesKeys.AI_API_KEY] = key
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    // --- Base URL ---
    override val aiBaseUrlFlow: Flow<String> = dataStore.data.map { preferences ->
        getActiveConfigFromPrefs(preferences)?.baseUrl ?: ""
    }

    override fun getAiBaseUrlFlow(platform: String): Flow<String> = dataStore.data.map { preferences ->
        val active = getActiveConfigFromPrefs(preferences)
        if (active != null && active.platform == platform) {
            active.baseUrl
        } else {
            preferences[PreferencesKeys.getAiBaseUrlKey(platform)] ?: ""
        }
    }

    override suspend fun setAiBaseUrl(platform: String, url: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getAiBaseUrlKey(platform)] = url
            preferences[PreferencesKeys.AI_BASE_URL] = url
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    // --- Model ---
    override val aiModelFlow: Flow<String> = dataStore.data.map { preferences ->
        getActiveConfigFromPrefs(preferences)?.model ?: ""
    }

    override fun getAiModelFlow(platform: String): Flow<String> = dataStore.data.map { preferences ->
        val active = getActiveConfigFromPrefs(preferences)
        if (active != null && active.platform == platform) {
            active.model
        } else {
            preferences[PreferencesKeys.getAiModelKey(platform)] ?: ""
        }
    }

    override suspend fun setAiModel(platform: String, model: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.getAiModelKey(platform)] = model
            preferences[PreferencesKeys.AI_MODEL] = model
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiWorkshopDifficultyFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_WORKSHOP_DIFFICULTY] ?: "N5"
    }

    override suspend fun setAiWorkshopDifficulty(difficulty: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_WORKSHOP_DIFFICULTY] = difficulty
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiReadingThemeFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_READING_THEME] ?: "日常生活"
    }

    override suspend fun setAiReadingTheme(theme: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_READING_THEME] = theme
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiReadingDifficultyFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_READING_DIFFICULTY] ?: "N5"
    }

    override suspend fun setAiReadingDifficulty(difficulty: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_READING_DIFFICULTY] = difficulty
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiCurrentExerciseFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_CURRENT_EXERCISE] ?: ""
    }

    override suspend fun setAiCurrentExercise(json: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_CURRENT_EXERCISE] = json
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiCurrentAnswerFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_CURRENT_ANSWER] ?: ""
    }

    override suspend fun setAiCurrentAnswer(answer: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_CURRENT_ANSWER] = answer
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiCurrentGradeResultFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_CURRENT_GRADE_RESULT] ?: ""
    }

    override suspend fun setAiCurrentGradeResult(json: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_CURRENT_GRADE_RESULT] = json
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiCurrentGrammarStateFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_CURRENT_GRAMMAR_STATE] ?: ""
    }

    override suspend fun setAiCurrentGrammarState(json: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_CURRENT_GRAMMAR_STATE] = json
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiWorkshopModeFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_WORKSHOP_MODE] ?: "FREE"
    }

    override suspend fun setAiWorkshopMode(mode: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_WORKSHOP_MODE] = mode
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val aiRecentGrammarIdsFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[PreferencesKeys.AI_RECENT_GRAMMAR_IDS] ?: ""
    }

    override suspend fun setAiRecentGrammarIds(json: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AI_RECENT_GRAMMAR_IDS] = json
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    /** 单词各等级达成日期Flow (Level -> Epoch Day) */
    override val wordLevelCompletionDatesFlow: Flow<Map<String, Long>> = dataStore.data.map { preferences ->
        val jsonStr = preferences[PreferencesKeys.WORD_LEVEL_COMPLETION_DATES]
        if (!jsonStr.isNullOrBlank()) {
            try {
                Json.decodeFromString<Map<String, Long>>(jsonStr)
            } catch (e: Exception) {
                Log.e(TAG, "解析单词等级达成日期失败", e)
                emptyMap()
            }
        } else {
            emptyMap()
        }
    }

    override suspend fun setWordLevelCompletionDate(level: String, epochDay: Long) {
        dataStore.edit { preferences ->
            val jsonStr = preferences[PreferencesKeys.WORD_LEVEL_COMPLETION_DATES]
            val currentMap = if (!jsonStr.isNullOrBlank()) {
                try {
                    Json.decodeFromString<Map<String, Long>>(jsonStr).toMutableMap()
                } catch (_: Exception) {
                    mutableMapOf()
                }
            } else {
                mutableMapOf()
            }
            currentMap[level.uppercase()] = epochDay
            preferences[PreferencesKeys.WORD_LEVEL_COMPLETION_DATES] = Json.encodeToString(currentMap)
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    /** 语法各等级达成日期Flow (Level -> Epoch Day) */
    override val grammarLevelCompletionDatesFlow: Flow<Map<String, Long>> = dataStore.data.map { preferences ->
        val jsonStr = preferences[PreferencesKeys.GRAMMAR_LEVEL_COMPLETION_DATES]
        if (!jsonStr.isNullOrBlank()) {
            try {
                Json.decodeFromString<Map<String, Long>>(jsonStr)
            } catch (e: Exception) {
                Log.e(TAG, "解析语法等级达成日期失败", e)
                emptyMap()
            }
        } else {
            emptyMap()
        }
    }

    override suspend fun setGrammarLevelCompletionDate(level: String, epochDay: Long) {
        dataStore.edit { preferences ->
            val jsonStr = preferences[PreferencesKeys.GRAMMAR_LEVEL_COMPLETION_DATES]
            val currentMap = if (!jsonStr.isNullOrBlank()) {
                try {
                    Json.decodeFromString<Map<String, Long>>(jsonStr).toMutableMap()
                } catch (_: Exception) {
                    mutableMapOf()
                }
            } else {
                mutableMapOf()
            }
            currentMap[level.uppercase()] = epochDay
            preferences[PreferencesKeys.GRAMMAR_LEVEL_COMPLETION_DATES] = Json.encodeToString(currentMap)
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    private fun clearPendingGoals(preferences: MutablePreferences) {
        preferences.remove(PreferencesKeys.PENDING_DAILY_GOAL)
        preferences.remove(PreferencesKeys.PENDING_GRAMMAR_DAILY_GOAL)
        preferences.remove(PreferencesKeys.PENDING_GOAL_SET_DATE)
    }

    private suspend fun editLearningPreferencesAndSync(
        block: (MutablePreferences, Long) -> Unit
    ) {
        val modifiedTime = DateTimeUtils.getCurrentCompensatedMillis()
        var snapshot: LearningPreferencesSnapshot? = null
        dataStore.edit { preferences ->
            block(preferences, modifiedTime)
            preferences[PreferencesKeys.LEARNING_PREFS_LAST_MODIFIED_TIME] = modifiedTime
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
            snapshot = buildLearningPreferencesSnapshot(preferences, modifiedTime)
        }
        snapshot?.let { snap ->
            runCatching {
                syncEngineProvider.get().enqueueLearningPreferences(snap)
            }.onFailure { e ->
                Log.w(TAG, "学习偏好同步入队失败: ${e.message}")
            }
        }
    }

    private fun buildLearningPreferencesSnapshot(
        preferences: Preferences,
        modifiedTime: Long
    ): LearningPreferencesSnapshot {
        return LearningPreferencesSnapshot(
            dailyGoal = preferences[PreferencesKeys.DAILY_GOAL] ?: LearningPreferencesDefaults.DAILY_GOAL,
            grammarDailyGoal = preferences[PreferencesKeys.GRAMMAR_DAILY_GOAL] ?: LearningPreferencesDefaults.GRAMMAR_DAILY_GOAL,
            learningDayResetHour = preferences[PreferencesKeys.LEARNING_DAY_RESET_HOUR] ?: LearningPreferencesDefaults.RESET_HOUR,
            isRandomNewContentEnabled = preferences[PreferencesKeys.IS_RANDOM_NEW_CONTENT_ENABLED] ?: LearningPreferencesDefaults.RANDOM_NEW_CONTENT,
            targetRetention = preferences[PreferencesKeys.TARGET_RETENTION] ?: LearningPreferencesDefaults.TARGET_RETENTION,
            learningSteps = preferences[PreferencesKeys.LEARNING_STEPS] ?: LearningPreferencesDefaults.STEPS,
            relearningSteps = preferences[PreferencesKeys.RELEARNING_STEPS] ?: LearningPreferencesDefaults.STEPS,
            sessionBatchSize = preferences[PreferencesKeys.SESSION_BATCH_SIZE] ?: LearningPreferencesDefaults.SESSION_BATCH_SIZE,
            maxDailyReviews = preferences[PreferencesKeys.MAX_DAILY_REVIEWS] ?: LearningPreferencesDefaults.MAX_DAILY_REVIEWS,
            backlogNewItemStrategy = preferences[PreferencesKeys.BACKLOG_NEW_ITEM_STRATEGY] ?: LearningPreferencesDefaults.BACKLOG_STRATEGY,
            leechThreshold = preferences[PreferencesKeys.LEECH_THRESHOLD] ?: LearningPreferencesDefaults.LEECH_THRESHOLD,
            leechAction = preferences[PreferencesKeys.LEECH_ACTION] ?: LearningPreferencesDefaults.LEECH_ACTION,
            learnAheadLimit = preferences[PreferencesKeys.LEARN_AHEAD_LIMIT] ?: LearningPreferencesDefaults.LEARN_AHEAD_LIMIT,
            lastModifiedTime = modifiedTime
        ).normalized()
    }

    /** 开关控件风格 Flow (默认 LIQUID_GLASS) */
    override val toggleStyleFlow: Flow<ToggleStyle> = dataStore.data.map { preferences ->
        val styleStr = preferences[PreferencesKeys.TOGGLE_STYLE]
        try {
            if (styleStr != null) ToggleStyle.valueOf(styleStr) else ToggleStyle.LIQUID_GLASS
        } catch (e: Exception) {
            ToggleStyle.LIQUID_GLASS
        }
    }

    /** 设置开关控件风格 */
    override suspend fun setToggleStyle(style: ToggleStyle) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.TOGGLE_STYLE] = style.name
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    /** 设置项图标视觉风格 Flow (默认 VIBRANT_SOLID) */
    override val settingIconStyleFlow: Flow<SettingIconStyle> = dataStore.data.map { preferences ->
        val styleStr = preferences[PreferencesKeys.SETTING_ICON_STYLE]
        when (styleStr) {
            SettingIconStyle.SOFT_TRANSLUCENT.name -> SettingIconStyle.SOFT_TRANSLUCENT
            else -> SettingIconStyle.VIBRANT_SOLID
        }
    }.distinctUntilChanged()

    /** 设置图标视觉风格 */
    override suspend fun setSettingIconStyle(style: SettingIconStyle) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.SETTING_ICON_STYLE] = style.name
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    /** 桌面启动图标风格 Flow (默认 DEFAULT) */
    override val appIconStyleFlow: Flow<AppIconStyle> = dataStore.data.map { preferences ->
        val styleStr = preferences[PreferencesKeys.APP_ICON_STYLE]
        try {
            if (styleStr != null) AppIconStyle.valueOf(styleStr) else AppIconStyle.DEFAULT
        } catch (e: Exception) {
            AppIconStyle.DEFAULT
        }
    }

    /** 设置桌面启动图标风格 */
    override suspend fun setAppIconStyle(style: AppIconStyle) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.APP_ICON_STYLE] = style.name
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override val learningDisplaySettingsFlow: Flow<LearningDisplaySettings> = dataStore.data
        .map { preferences ->
            LearningDisplaySettings(
                globalFontScale = preferences[PreferencesKeys.LEARNING_FONT_GLOBAL_SCALE]
                    ?: LearningDisplaySettings.DEFAULT_SCALE,
                wordTitleScale = preferences[PreferencesKeys.LEARNING_FONT_TITLE_SCALE]
                    ?: LearningDisplaySettings.DEFAULT_SCALE,
                readingScale = preferences[PreferencesKeys.LEARNING_FONT_READING_SCALE]
                    ?: LearningDisplaySettings.DEFAULT_SCALE,
                meaningScale = preferences[PreferencesKeys.LEARNING_FONT_MEANING_SCALE]
                    ?: LearningDisplaySettings.DEFAULT_SCALE,
                exampleScale = preferences[PreferencesKeys.LEARNING_FONT_EXAMPLE_SCALE]
                    ?: LearningDisplaySettings.DEFAULT_SCALE,
                furiganaScale = preferences[PreferencesKeys.LEARNING_FONT_FURIGANA_SCALE]
                    ?: LearningDisplaySettings.DEFAULT_SCALE,
                lineSpacingScale = preferences[PreferencesKeys.LEARNING_LINE_SPACING_SCALE]
                    ?: LearningDisplaySettings.DEFAULT_SCALE,
                titleWeight = parseEnumOrDefault(
                    preferences[PreferencesKeys.LEARNING_TITLE_WEIGHT],
                    LearningFontWeightOption.BOLD
                ),
                readingWeight = parseEnumOrDefault(
                    preferences[PreferencesKeys.LEARNING_READING_WEIGHT],
                    LearningFontWeightOption.MEDIUM
                ),
                meaningWeight = parseEnumOrDefault(
                    preferences[PreferencesKeys.LEARNING_MEANING_WEIGHT],
                    LearningBodyWeight.STANDARD
                ),
                exampleWeight = parseEnumOrDefault(
                    preferences[PreferencesKeys.LEARNING_EXAMPLE_WEIGHT],
                    LearningFontWeightOption.REGULAR
                ),
                japaneseFontStyle = parseEnumOrDefault(
                    preferences[PreferencesKeys.LEARNING_JAPANESE_FONT_STYLE],
                    LearningJapaneseFontStyle.SERIF
                ),
                letterSpacing = parseEnumOrDefault(
                    preferences[PreferencesKeys.LEARNING_LETTER_SPACING],
                    LearningLetterSpacing.STANDARD
                )
            ).sanitized()
        }
        .distinctUntilChanged()

    override suspend fun updateLearningDisplaySettings(settings: LearningDisplaySettings) {
        val sanitized = settings.sanitized()
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LEARNING_FONT_GLOBAL_SCALE] = sanitized.globalFontScale
            preferences[PreferencesKeys.LEARNING_FONT_TITLE_SCALE] = sanitized.wordTitleScale
            preferences[PreferencesKeys.LEARNING_FONT_READING_SCALE] = sanitized.readingScale
            preferences[PreferencesKeys.LEARNING_FONT_MEANING_SCALE] = sanitized.meaningScale
            preferences[PreferencesKeys.LEARNING_FONT_EXAMPLE_SCALE] = sanitized.exampleScale
            preferences[PreferencesKeys.LEARNING_FONT_FURIGANA_SCALE] = sanitized.furiganaScale
            preferences[PreferencesKeys.LEARNING_LINE_SPACING_SCALE] = sanitized.lineSpacingScale
            preferences[PreferencesKeys.LEARNING_TITLE_WEIGHT] = sanitized.titleWeight.name
            preferences[PreferencesKeys.LEARNING_READING_WEIGHT] = sanitized.readingWeight.name
            preferences[PreferencesKeys.LEARNING_MEANING_WEIGHT] = sanitized.meaningWeight.name
            preferences[PreferencesKeys.LEARNING_EXAMPLE_WEIGHT] = sanitized.exampleWeight.name
            preferences[PreferencesKeys.LEARNING_JAPANESE_FONT_STYLE] = sanitized.japaneseFontStyle.name
            preferences[PreferencesKeys.LEARNING_LETTER_SPACING] = sanitized.letterSpacing.name
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    override suspend fun resetLearningDisplaySettings() {
        dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.LEARNING_FONT_GLOBAL_SCALE)
            preferences.remove(PreferencesKeys.LEARNING_FONT_TITLE_SCALE)
            preferences.remove(PreferencesKeys.LEARNING_FONT_READING_SCALE)
            preferences.remove(PreferencesKeys.LEARNING_FONT_MEANING_SCALE)
            preferences.remove(PreferencesKeys.LEARNING_FONT_EXAMPLE_SCALE)
            preferences.remove(PreferencesKeys.LEARNING_FONT_FURIGANA_SCALE)
            preferences.remove(PreferencesKeys.LEARNING_LINE_SPACING_SCALE)
            preferences.remove(PreferencesKeys.LEARNING_TITLE_WEIGHT)
            preferences.remove(PreferencesKeys.LEARNING_READING_WEIGHT)
            preferences.remove(PreferencesKeys.LEARNING_MEANING_WEIGHT)
            preferences.remove(PreferencesKeys.LEARNING_EXAMPLE_WEIGHT)
            preferences.remove(PreferencesKeys.LEARNING_JAPANESE_FONT_STYLE)
            preferences.remove(PreferencesKeys.LEARNING_LETTER_SPACING)
            preferences[PreferencesKeys.LAST_SETTINGS_MODIFIED_TIME] = System.currentTimeMillis()
        }
    }

    private inline fun <reified T : Enum<T>> parseEnumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    companion object {
        private const val TAG = "SettingsRepository"
    }
}
