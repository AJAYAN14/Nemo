package com.jian.nemo.core.domain.repository

import com.jian.nemo.core.domain.model.LearningDisplaySettings
import com.jian.nemo.core.domain.model.TestPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.Serializable

/**
 * 设置Repository接口
 *


 */
interface SettingsRepository {

    // ========== 测试配置 (原子化 Flow) ==========
    val testPreferencesFlow: Flow<TestPreferences>

    companion object {
        const val DEFAULT_LAST_SYNC_TIME = 0L
    }

    // ========== 用户设置 ==========

    /**
     * 是否在启动时检测更新Flow
     * 默认值: true
     */
    val checkUpdateOnStartupFlow: Flow<Boolean>

    /**
     * 设置是否在启动时检测更新
     */
    suspend fun setCheckUpdateOnStartup(enabled: Boolean)

    /**
     * 用户头像路径Flow
     */
    val userAvatarPathFlow: Flow<String>

    /**
     * 设置用户头像路径
     */
    suspend fun setUserAvatarPath(path: String)

    /**
     * 清除用户头像
     */
    suspend fun clearUserAvatar()

    /**
     * 获取待后台同步到云端的头像路径或预设标识
     */
    suspend fun getPendingAvatarSyncPath(): String?

    /**
     * 设置或清除待后台同步到云端的头像路径或预设标识
     */
    suspend fun setPendingAvatarSyncPath(path: String?)

    /**
     * 每日学习目标Flow
     * 默认值: 50
     */
    val dailyGoalFlow: Flow<Int>

    /**
     * 设置每日学习目标
     */
    suspend fun setDailyGoal(goal: Int)

    /**
     * 每日语法学习目标Flow
     * 默认值: 10
     */
    val grammarDailyGoalFlow: Flow<Int>

    /**
     * 设置每日语法学习目标
     */
    suspend fun setGrammarDailyGoal(goal: Int)

    /**
     * 默认加餐单组数量Flow
     * 默认值: 10
     */
    val defaultBonusBatchSizeFlow: Flow<Int>

    /**
     * 设置默认加餐单组数量
     */
    suspend fun setDefaultBonusBatchSize(size: Int)

    /**
     * 单组微会话容量 Flow
     * 默认值: 20 (范围 10..30)
     */
    val sessionBatchSizeFlow: Flow<Int>

    /**
     * 设置单组微会话容量
     */
    suspend fun setSessionBatchSize(size: Int)

    /**
     * 每日复习上限 Flow
     * 默认值: 0 (0 表示不限制)
     */
    val maxDailyReviewsFlow: Flow<Int>

    /**
     * 设置每日复习上限
     */
    suspend fun setMaxDailyReviews(limit: Int)

    /**
     * 积压期间新词策略 Flow
     * 默认值: "taste" (微量尝鲜), 可选 "review_only" (纯复习优先)
     */
    val backlogNewItemStrategyFlow: Flow<String>

    /**
     * 设置积压期间新词策略
     */
    suspend fun setBacklogNewItemStrategy(strategy: String)

    /**
     * 主题色 Flow (ARGB Long, null = 默认品牌蓝)
     */
    val themeColorFlow: Flow<Long?>

    /**
     * 设置主题色
     * @param colorArgb ARGB Long 值，null 表示恢复默认
     */
    suspend fun setThemeColor(colorArgb: Long?)

    /**
     * 深色模式Flow
     * null = 跟随系统, true = 深色, false = 浅色
     */
    val isDarkModeFlow: Flow<Boolean?>

    /**
     * 设置深色模式
     */
    suspend fun setDarkMode(enabled: Boolean?)

    /**
     * 深色模式策略Flow
     * "system" = 跟随系统, "scheduled" = 定时切换
     */
    val darkModeStrategyFlow: Flow<String>

    /**
     * 设置深色模式策略
     */
    suspend fun setDarkModeStrategy(strategy: String)

    /**
     * 浅色模式开始时间Flow (HH:mm)
     */
    val darkModeStartTimeFlow: Flow<String>

    /**
     * 设置浅色模式开始时间
     */
    suspend fun setDarkModeStartTime(time: String)

    /**
     * 深色模式开始时间Flow (HH:mm)
     */
    val darkModeEndTimeFlow: Flow<String>

    /**
     * 设置深色模式开始时间
     */
    suspend fun setDarkModeEndTime(time: String)

    /**
     * 动态颜色开关Flow (设计规范红线：彻底禁用，恒为 false)
     */
    val isDynamicColorEnabledFlow: Flow<Boolean>

    /**
     * 设置动态颜色
     */
    suspend fun setDynamicColorEnabled(enabled: Boolean)

    // ========== 学习日重置时间 ==========

    /**
     * 学习日重置时间 (小时, 0-23)
     * 默认值: 4 (凌晨4:00)
     *
     * 用于零点跨天处理：学习日在此时间刷新，而非凌晨0:00
     */
    val learningDayResetHourFlow: Flow<Int>

    /**
     * 设置学习日重置时间
     */
    suspend fun setLearningDayResetHour(hour: Int)

    // ========== 学习统计 ==========

    /**
     * 连续学习天数Flow
     * 默认值: 0
     */
    val dailyStreakFlow: Flow<Int>

    /**
     * 最后学习日期Flow（Epoch Day）
     * 默认值: 0
     */
    val lastStudyDateFlow: Flow<Long>

    /**
     * 累计学习天数Flow
     * 默认值: 0
     */
    val totalStudyDaysFlow: Flow<Int>

    /**
     * 更新连续学习天数
     *
     * 逻辑:
     * 1. 如果今天已经更新过，不重复更新
     * 2. 如果昨天有学习，streak +1
     * 3. 如果超过1天没学习，streak重置为1
     */
    suspend fun updateDailyStreak()

    /**
     * 按指定逻辑学习日更新连续学习天数（用于跨重置整点锁定的学习会话）
     */
    suspend fun updateDailyStreakForDate(date: Long) {
        updateDailyStreak()
    }

    /**
     * 连续测试天数Flow
     * 默认值: 0
     */
    val testStreakFlow: Flow<Int>

    /**
     * 最高连续测试天数Flow
     * 默认值: 0
     */
    val maxTestStreakFlow: Flow<Int>

    /**
     * 更新连续测试天数
     */
    suspend fun updateTestStreak()

    /**
     * 检查日期是否变化
     *
     * @return true表示日期已变化，需要清空今日进度
     */
    suspend fun isDateChanged(): Boolean

    /**
     * 恢复学习统计数据 (用于同步恢复)
     */
    suspend fun restoreStudyStats(totalStudyDays: Int, dailyStreak: Int, lastStudyDate: Long, maxTestStreak: Int, testStreak: Int)

    /**
     * 单词各等级达成日期Flow (Level -> Epoch Day)
     */
    val wordLevelCompletionDatesFlow: Flow<Map<String, Long>>

    /**
     * 记录单词等级达成日期
     */
    suspend fun setWordLevelCompletionDate(level: String, epochDay: Long)

    /**
     * 语法各等级达成日期Flow (Level -> Epoch Day)
     */
    val grammarLevelCompletionDatesFlow: Flow<Map<String, Long>>

    /**
     * 记录语法等级达成日期
     */
    suspend fun setGrammarLevelCompletionDate(level: String, epochDay: Long)

    // ========== 应用配置 ==========

    /**
     * 是否首次启动Flow
     * 默认值: true
     */
    val isFirstLaunchFlow: Flow<Boolean>

    /**
     * 标记首次启动完成
     */
    /**
     * 标记首次启动完成
     */
    suspend fun setFirstLaunchCompleted()

    // ========== 今日复习记录 (临时统计) ==========

    suspend fun addTodayTestedWordId(id: Int)
    suspend fun addTodayWrongWordId(id: Int)
    suspend fun addTodayTestedGrammarId(id: Int)
    suspend fun addTodayWrongGrammarId(id: Int)

    // P3修复: 获取今日测试的单词或语法ID
    suspend fun getTodayTestedWordIds(): Set<Int>
    suspend fun getTodayTestedGrammarIds(): Set<Int>
    suspend fun clearTodayTestedIds()

    // ========== 测试配置 ==========

    /** 测试题目数量Flow 默认: 20 */
    val testQuestionCountFlow: Flow<Int>
    suspend fun setTestQuestionCount(count: Int)

    /** 测试时间限制(分钟)Flow 默认: 0 */
    val testTimeLimitMinutesFlow: Flow<Int>
    suspend fun setTestTimeLimitMinutes(minutes: Int)

    /** 题目乱序Flow 默认: true */
    val testShuffleQuestionsFlow: Flow<Boolean>
    suspend fun setTestShuffleQuestions(enabled: Boolean)

    /** 选项乱序Flow 默认: true */
    val testShuffleOptionsFlow: Flow<Boolean>
    suspend fun setTestShuffleOptions(enabled: Boolean)

    /** 自动跳转Flow 默认: true */
    val testAutoAdvanceFlow: Flow<Boolean>
    suspend fun setTestAutoAdvance(enabled: Boolean)

    /** 错题优先Flow 默认: false */
    val testPrioritizeWrongFlow: Flow<Boolean>
    suspend fun setTestPrioritizeWrong(enabled: Boolean)

    /** 未学优先Flow 默认: false */
    val testPrioritizeNewFlow: Flow<Boolean>
    suspend fun setTestPrioritizeNew(enabled: Boolean)

    /** 题目来源Flow 默认: "all" */
    val testQuestionSourceFlow: Flow<String>
    suspend fun setTestQuestionSource(source: String)

    /** 错题移除阈值Flow 默认: 1 */
    val testWrongAnswerRemovalThresholdFlow: Flow<Int>
    suspend fun setTestWrongAnswerRemovalThreshold(threshold: Int)

    /** 测试内容类型Flow 默认: "words" */
    val testContentTypeFlow: Flow<String>
    suspend fun setTestContentType(type: String)

    /** 选中的单词等级Flow 默认: setOf("N5", "N4", "N3", "N2", "N1") */
    val testSelectedWordLevelsFlow: Flow<Set<String>>
    suspend fun setTestSelectedWordLevels(levels: Set<String>)

    /** 选中的语法等级Flow 默认: setOf("N5", "N4", "N3", "N2", "N1") */
    val testSelectedGrammarLevelsFlow: Flow<Set<String>>
    suspend fun setTestSelectedGrammarLevels(levels: Set<String>)

    /**
     * 设置当前测试模式上下文
     *
     * 调用此方法后，所有 test...Flow 将自动切换为对应模式的配置数据流
     * @param mode 测试模式ID (null 表示默认/通用模式)
     */
    fun setContextTestMode(mode: String?)

    /** 保存完整的测试配置（含综合题型计数，单次原子写入） */
    suspend fun saveTestConfig(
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
    )

    // ========== 新内容策略 ==========

    /**
     * 新内容随机抽取开关Flow
     * 默认值: true
     */
    val isRandomNewContentEnabledFlow: Flow<Boolean>

    /**
     * 设置新内容随机抽取开关
     */
    suspend fun setRandomNewContentEnabled(enabled: Boolean)



    // ========== 学习状态持久化 ==========

    /**
     * 上次选择的学习模式Flow
     * 默认: "word" (对应 LearningMode.Word)
     */
    val lastLearningModeFlow: Flow<String>

    /**
     * 保存上次选择的学习模式
     */
    suspend fun setLastLearningMode(mode: String)

    /**
     * 偏好单词等级Flow
     * 默认: "N5"
     */
    val preferredWordLevelFlow: Flow<String>

    /**
     * 设置偏好单词等级
     */
    suspend fun setPreferredWordLevel(level: String)

    /**
     * 偏好语法等级Flow
     * 默认: "N5"
     */
    val preferredGrammarLevelFlow: Flow<String>

    /**
     * 设置偏好语法等级
     */
    suspend fun setPreferredGrammarLevel(level: String)

    // ========== 学习会话持久化 (单词) ==========

    /**
     * 保存单词学习会话
     * @param ids 单词ID列表
     * @param currentIndex 当前索引
     * @param level 当前等级
     * @param steps 学习步长状态 (WordId -> Step)
     * @param waitingUntil 等待结束时间 (Epoch Millis)
     */
    suspend fun saveWordSession(ids: List<Int>, currentIndex: Int, level: String, steps: Map<Int, Int>, waitingUntil: Long = 0L, isAnswerShown: Boolean = false)

    suspend fun saveWordSession(
        ids: List<Int>,
        currentIndex: Int,
        level: String,
        steps: Map<Int, Int>,
        waitingUntil: Long,
        isAnswerShown: Boolean,
        dueTimes: Map<Int, Long>
    ) {
        saveWordSession(ids, currentIndex, level, steps, waitingUntil, isAnswerShown)
    }

    /**
     * 获取单词学习会话
     * @return Triple(IDs, CurrentIndex, Level, Steps) or null if invalid/empty
     * Note: Returning Data Class would be better but keeping signature simple for now.
     * Actually, let's use a Quadruple or return a Helper Class.
     * Since Kotlin doesn't have Quadruple, let's return a data class `WordSession`.
     * Or just Map as 4th element.
     * `Flow<SessionState?>` where SessionState holds all.
     * To minimize changes, let's use `Flow<SessionData?>`.
     */
    // For now, let's keep it simple and just return the Steps map in a wrapper or just change return type.
    // Flow<SessionData?> is cleaner. Let's define SessionData in this file.
    suspend fun getWordSession(): Flow<SessionData?>

    /**
     * 清除单词学习会话
     */
    suspend fun clearWordSession()

    // ========== 学习会话持久化 (语法) ==========

    /**
     * 保存语法学习会话
     * @param ids 语法ID列表
     * @param currentIndex 当前索引
     * @param level 当前等级
     * @param steps 学习步长状态 (GrammarId -> Step)
     * @param waitingUntil 等待结束时间 (Epoch Millis)
     */
    suspend fun saveGrammarSession(ids: List<Int>, currentIndex: Int, level: String, steps: Map<Int, Int>, waitingUntil: Long = 0L, isAnswerShown: Boolean = false)

    suspend fun saveGrammarSession(
        ids: List<Int>,
        currentIndex: Int,
        level: String,
        steps: Map<Int, Int>,
        waitingUntil: Long,
        isAnswerShown: Boolean,
        dueTimes: Map<Int, Long>
    ) {
        saveGrammarSession(ids, currentIndex, level, steps, waitingUntil, isAnswerShown)
    }

    /**
     * 获取语法学习会话
     */
    suspend fun getGrammarSession(): Flow<SessionData?>

    /**
     * 清除语法学习会话
     */
    suspend fun clearGrammarSession()

    /** 记忆算法参数 (Lapse) */
    val wordLapsesFlow: Flow<Map<Int, Int>>
    val grammarLapsesFlow: Flow<Map<Int, Int>>

    suspend fun incrementWordLapse(wordId: Int)
    suspend fun incrementGrammarLapse(grammarId: Int)

    suspend fun resetWordLapse(wordId: Int)
    suspend fun resetGrammarLapse(grammarId: Int)




    /** 词库 JSON 云更新：上次已应用的内容版本号（0 = 未更新过） */
    val lastContentVersionFlow: Flow<Int>
    suspend fun getLastContentVersion(): Int
    suspend fun setLastContentVersion(version: Int)

    /** 词库是否已完成完整全量拉取 */
    val isFullDictionarySyncedFlow: Flow<Boolean>
    suspend fun getIsFullDictionarySynced(): Boolean
    suspend fun setIsFullDictionarySynced(synced: Boolean)

    /** v23 数据库同形异义词 Bug 修复标记 */
    suspend fun getHasAppliedV23Fix(): Boolean
    suspend fun setHasAppliedV23Fix(applied: Boolean)

    /** 词库云更新：上次同步成功时的最大时间戳（用于增量同步，0 = 未同步过） */
    val lastDictionarySyncTimestampFlow: Flow<Long>
    suspend fun getLastDictionarySyncTimestamp(): Long
    suspend fun setLastDictionarySyncTimestamp(timestamp: Long)

    /** 词库云更新：单词上次同步时间戳 */
    val lastWordSyncTimestampFlow: Flow<Long>
    suspend fun getLastWordSyncTimestamp(): Long
    suspend fun setLastWordSyncTimestamp(timestamp: Long)

    /** 词库云更新：语法上次同步时间戳 */
    val lastGrammarSyncTimestampFlow: Flow<Long>
    suspend fun getLastGrammarSyncTimestamp(): Long
    suspend fun setLastGrammarSyncTimestamp(timestamp: Long)
    
    /** 词库云更新：相关词上次同步时间戳 */
    val lastWordRelationSyncTimestampFlow: Flow<Long>
    suspend fun getLastWordRelationSyncTimestamp(): Long
    suspend fun setLastWordRelationSyncTimestamp(timestamp: Long)

    /** 题库云更新：上次已应用的通用题库版本号（0 = 未更新过） */
    val lastQuestionBankVersionFlow: Flow<Int>
    suspend fun getLastQuestionBankVersion(): Int
    suspend fun setLastQuestionBankVersion(version: Int)

    /** 题库云更新：语法测试题上次同步时间戳（0 = 未同步过） */
    val lastGrammarQuestionSyncTimestampFlow: Flow<Long>
    suspend fun getLastGrammarQuestionSyncTimestamp(): Long
    suspend fun setLastGrammarQuestionSyncTimestamp(timestamp: Long)



    // ========== 学习高级设置 ==========

    /** 学习步进Flow (由于是UI输入，使用String) @see PreferencesKeys.LEARNING_STEPS */
    val learningStepsFlow: Flow<String>
    suspend fun setLearningSteps(steps: String)

    /** 提前学习限制Flow (分钟) @see PreferencesKeys.LEARN_AHEAD_LIMIT */
    val learnAheadLimitFlow: Flow<Int>
    suspend fun setLearnAheadLimit(minutes: Int)

    /** Leech 阈值Flow (累计 lapse 次数) 默认: 5 */
    val leechThresholdFlow: Flow<Int>
    suspend fun setLeechThreshold(threshold: Int)

    /** Leech 行为Flow 默认: "skip" (skip | bury_today) */
    val leechActionFlow: Flow<String>
    suspend fun setLeechAction(action: String)

    /** 重学步进Flow (例如 "1 10") @see PreferencesKeys.RELEARNING_STEPS */
    val relearningStepsFlow: Flow<String>
    suspend fun setRelearningSteps(steps: String)

    /** FSRS 目标保留率 Flow @see PreferencesKeys.TARGET_RETENTION */
    val targetRetentionFlow: Flow<Float>
    suspend fun setTargetRetention(retention: Float)

    /** 原子化保存所有高级学习设置，更新修改时间戳 */
    suspend fun saveAdvancedLearningSettings(
        learningSteps: String,
        relearningSteps: String,
        learnAheadLimit: Int,
        leechThreshold: Int,
        leechAction: String,
        targetRetention: Float,
        sessionBatchSize: Int = 20,
        maxDailyReviews: Int = 0,
        backlogNewItemStrategy: String = "taste"
    )

    // ========== TTS 设置 ==========

    /** 朗读语速Flow 默认: 1.0f */
    val ttsSpeechRateFlow: Flow<Float>
    suspend fun setTtsSpeechRate(rate: Float)

    /** 朗读音调Flow 默认: 1.0f */
    val ttsPitchFlow: Flow<Float>
    suspend fun setTtsPitch(pitch: Float)

    /** 朗读语音名称 (日语) 默认: null */
    val ttsVoiceNameFlow: Flow<String?>
    suspend fun setTtsVoiceName(voiceName: String?)

    /** 朗读语音名称 (中文) 默认: null */
    val ttsChineseVoiceNameFlow: Flow<String?>
    suspend fun setTtsChineseVoiceName(voiceName: String?)

    /** 翻面自动朗读开关Flow 默认: false */
    val isAutoPlayAudioEnabledFlow: Flow<Boolean>
    suspend fun setAutoPlayAudioEnabled(enabled: Boolean)

    /** 测试答题自动朗读Flow 默认: true */
    val testAutoPlayAudioFlow: Flow<Boolean>
    suspend fun setTestAutoPlayAudio(enabled: Boolean)

    /** 自动翻面开关 (Word) */
    val isAutoRevealAnswerEnabledFlow: Flow<Boolean>
    suspend fun setAutoRevealAnswerEnabled(enabled: Boolean)

    /** 自动翻面时长 (Word) */
    val autoRevealAnswerMsFlow: Flow<Long>
    suspend fun setAutoRevealAnswerMs(ms: Long)

    /** 自动翻面开关 (Grammar) */
    val isGrammarAutoRevealAnswerEnabledFlow: Flow<Boolean>
    suspend fun setGrammarAutoRevealAnswerEnabled(enabled: Boolean)

    /** 自动翻面时长 (Grammar) */
    val grammarAutoRevealAnswerMsFlow: Flow<Long>
    suspend fun setGrammarAutoRevealAnswerMs(ms: Long)

    /** 显示答案等待开关 (Word) Flow 默认: false */
    val isShowAnswerDelayEnabledFlow: Flow<Boolean>
    /** 显示答案等待开关 (Grammar) Flow 默认: false */
    val isGrammarShowAnswerDelayEnabledFlow: Flow<Boolean>
    suspend fun setShowAnswerDelayEnabled(enabled: Boolean, isGrammar: Boolean = false)

    /** 显示答案等待时长 (Word, ms) Flow 默认: 5000 */
    val showAnswerDelayMsFlow: Flow<Long>
    /** 显示答案等待时长 (Grammar, ms) Flow 默认: 5000 */
    val grammarShowAnswerDelayMsFlow: Flow<Long>
    suspend fun setShowAnswerDelayMs(ms: Long, isGrammar: Boolean = false)

    /**
     * 清除用户相关数据 (保留设备配置与词库同步锚点)
     * 用于账号切换或注销清理
     */
    suspend fun clearUserData()

    suspend fun getLastLocalDataOwnerUserId(): String? = null
    suspend fun setLastLocalDataOwnerUserId(userId: String?) {}

    /**
     * 重置学习统计数据 (用于重置学习进度)
     * 包含:
     * - 连续/累计学习天数
     * - 连续/最高测试连胜
     * - 记忆算法参数 (Lapse)
     * - 今日临时数据
     */
    suspend fun resetLearningStats()

    // ========== 数据修复 ==========

    /**
     * 修复本地数据 (清理重复数据)
     * @return 清理的记录数量
     */
    suspend fun repairLocalData(): Int


    // ========== App Settings Sync ==========

    /**
     * Get a snapshot of current app settings for sync
     */
    suspend fun getAppSettingsSnapshot(): com.jian.nemo.core.domain.model.AppSettings

    /**
     * Apply app settings from sync
     */
    suspend fun applyAppSettingsSnapshot(settings: com.jian.nemo.core.domain.model.AppSettings)

    /**
     * Get the time when settings were last modified (for sync check)
     */
    val lastSettingsModifiedTimeFlow: Flow<Long>
    suspend fun updateLastSettingsModifiedTime()

    // ========== 通知管理 ==========

    /** 已关闭的通知 ID 集合 Flow */
    val dismissedNotificationIdsFlow: Flow<Set<String>>

    /** 添加已关闭的通知 ID */
    suspend fun addDismissedNotificationId(id: String)


    // ========== AI 工坊配置 ==========

    /** AI 平台 Flow */
    val aiPlatformFlow: Flow<String>
    suspend fun setAiPlatform(platform: String)

    /** AI API 密钥 Flow */
    val aiApiKeyFlow: Flow<String>
    fun getAiApiKeyFlow(platform: String): Flow<String>
    suspend fun setAiApiKey(platform: String, key: String)

    /** AI API 基础路径 Flow */
    val aiBaseUrlFlow: Flow<String>
    fun getAiBaseUrlFlow(platform: String): Flow<String>
    suspend fun setAiBaseUrl(platform: String, url: String)

    /** AI 模型名称 Flow */
    val aiModelFlow: Flow<String>
    fun getAiModelFlow(platform: String): Flow<String>
    suspend fun setAiModel(platform: String, model: String)

    /** AI 工坊练习难度 Flow */
    val aiWorkshopDifficultyFlow: Flow<String>
    suspend fun setAiWorkshopDifficulty(difficulty: String)

    /** AI 工坊当前生成的题目 (JSON 格式) Flow */
    val aiCurrentExerciseFlow: Flow<String>
    suspend fun setAiCurrentExercise(json: String)

    /** AI 工坊当前用户输入的答案 Flow */
    val aiCurrentAnswerFlow: Flow<String>
    suspend fun setAiCurrentAnswer(answer: String)

    /** AI 工坊当前评分结果 (JSON 格式) Flow */
    val aiCurrentGradeResultFlow: Flow<String>
    suspend fun setAiCurrentGradeResult(json: String)

    /** AI 工坊当前题目绑定的语法状态 (JSON 格式) Flow */
    val aiCurrentGrammarStateFlow: Flow<String>
    suspend fun setAiCurrentGrammarState(json: String)

    /** AI 工坊当前选择的模式 Flow */
    val aiWorkshopModeFlow: Flow<String>
    suspend fun setAiWorkshopMode(mode: String)

    /** AI 配置列表 Flow */
    val aiConfigListFlow: Flow<String>
    suspend fun setAiConfigList(json: String)

    /** 当前激活的 AI 配置 ID Flow */
    val aiActiveConfigIdFlow: Flow<String>
    suspend fun setAiActiveConfigId(id: String)

    /** AI 日语阅读主题 Flow */
    val aiReadingThemeFlow: Flow<String>
    suspend fun setAiReadingTheme(theme: String)

    /** AI 日语阅读难度 Flow */
    val aiReadingDifficultyFlow: Flow<String>
    suspend fun setAiReadingDifficulty(difficulty: String)

    /** AI 工坊最近已抽取语法点 ID 列表 Flow */
    val aiRecentGrammarIdsFlow: Flow<String>
    suspend fun setAiRecentGrammarIds(json: String)

    /** 开关控件风格 Flow (默认 LIQUID_GLASS) */
    val toggleStyleFlow: Flow<ToggleStyle>
    suspend fun setToggleStyle(style: ToggleStyle)

    /** 设置项图标风格 Flow (默认 MD3) */
    val settingIconStyleFlow: Flow<SettingIconStyle>
    suspend fun setSettingIconStyle(style: SettingIconStyle)

    /** 桌面启动图标风格 Flow (默认 DEFAULT) */
    val appIconStyleFlow: Flow<AppIconStyle>
    suspend fun setAppIconStyle(style: AppIconStyle)

    // ========== 学习界面显示与字体排版 ==========

    val learningDisplaySettingsFlow: Flow<LearningDisplaySettings>
        get() = flowOf(LearningDisplaySettings())

    suspend fun updateLearningDisplaySettings(settings: LearningDisplaySettings) {}

    suspend fun resetLearningDisplaySettings() {}

    // ========== 学习手写白板 ==========

    /** 平板横屏手写板开关 Flow (默认 true) */
    val isWhiteboardEnabledFlow: Flow<Boolean>
        get() = flowOf(true)

    /** 设置平板横屏手写板开关 */
    suspend fun setWhiteboardEnabled(enabled: Boolean) {}

    /** 平板横屏手写板笔色索引 Flow (默认 0) */
    val whiteboardPenColorIndexFlow: Flow<Int>
        get() = flowOf(0)

    /** 设置平板横屏手写板笔色索引 */
    suspend fun setWhiteboardPenColorIndex(index: Int) {}
}

/**
 * 开关控件视觉风格
 */
enum class ToggleStyle {
    LIQUID_GLASS, // 液态玻璃效果
    GOOEY         // 液态拉伸果冻效果
}

/**
 * 设置项图标视觉风格
 */
enum class SettingIconStyle {
    VIBRANT_SOLID,    // 活力纯色风格（100% 实心底框与纯白反白图标）
    SOFT_TRANSLUCENT  // 柔和微透风格（带 15% 半透明圆角底框）
}

/**
 * 桌面启动图标风格
 */
enum class AppIconStyle {
    DEFAULT,     // 默认白色
    BLUE,        // 蓝色
    RED,         // 红色
    SKY,         // 浅蓝色
    PURPLE       // 紫粉色
}

/**
 * 学习会话数据封装
 */
data class SessionData(
    val ids: List<Int>,
    val currentIndex: Int,
    val level: String,
    val steps: Map<Int, Int>, // ID -> Step Index
    val waitingUntil: Long = 0L,
    val isAnswerShown: Boolean = false,
    val dueTimes: Map<Int, Long> = emptyMap()
)

/**
 * AI 配置实体定义
 */
@Serializable
data class AIConfig(
    val id: String,
    val name: String,
    val platform: String,
    val model: String,
    val apiKey: String,
    val baseUrl: String
)
