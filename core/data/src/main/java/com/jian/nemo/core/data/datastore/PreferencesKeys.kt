package com.jian.nemo.core.data.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

/**
 * DataStore 配置键定义
 *
 * 集中管理所有配置项，确保键名唯一性
 */
object PreferencesKeys {



    // ========== 用户设置 ==========

    /** 是否在启动时检测更新 默认: true */
    val CHECK_UPDATE_ON_STARTUP = booleanPreferencesKey("check_update_on_startup")

    /** 用户头像路径 */
    val USER_AVATAR_PATH = stringPreferencesKey("user_avatar_path")

    /** 待后台上传至云端的本地头像路径或预设标识 */
    val PENDING_AVATAR_SYNC_PATH = stringPreferencesKey("pending_avatar_sync_path")

    /** 每日学习目标（单词数）默认: 20 */
    val DAILY_GOAL = intPreferencesKey("daily_goal")

    /** 每日学习目标（语法条数）默认: 10 */
    val GRAMMAR_DAILY_GOAL = intPreferencesKey("grammar_daily_goal")

    /** 默认加餐单组数量 默认: 10 */
    val DEFAULT_BONUS_BATCH_SIZE = intPreferencesKey("default_bonus_batch_size")

    /** 单组微会话容量 默认: 20 (范围 10..30) */
    val SESSION_BATCH_SIZE = intPreferencesKey("session_batch_size")

    /** 每日复习上限 默认: 0 (0 表示不限制) */
    val MAX_DAILY_REVIEWS = intPreferencesKey("max_daily_reviews")

    /** 积压期间新词策略 默认: "taste" (微量尝鲜), 可选 "review_only" (纯复习优先) */
    val BACKLOG_NEW_ITEM_STRATEGY = stringPreferencesKey("backlog_new_item_strategy")

    /** 待定每日学习目标（单词数）- 次日生效 */
    val PENDING_DAILY_GOAL = intPreferencesKey("pending_daily_goal")

    /** 待定每日学习目标（语法条数）- 次日生效 */
    val PENDING_GRAMMAR_DAILY_GOAL = intPreferencesKey("pending_grammar_daily_goal")

    /** 待定目标设置时的逻辑学习日 - 用于确保仅在“下一个”重置点后生效 */
    val PENDING_GOAL_SET_DATE = longPreferencesKey("pending_goal_set_date")

    /** 主题色 (存储为 ARGB Long 值) 默认: null (使用品牌蓝 0xFF0E68FF) */
    val THEME_COLOR = longPreferencesKey("theme_color")

    /** 深色模式（null=跟随系统） */
    val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")

    /** 深色模式策略 (system, scheduled) 默认: system */
    val DARK_MODE_STRATEGY = stringPreferencesKey("dark_mode_strategy")

    /** 浅色模式开始时间 (HH:mm) 默认: 07:00 */
    val DARK_MODE_START_TIME = stringPreferencesKey("dark_mode_start_time")

    /** 深色模式开始时间 (HH:mm) 默认: 19:00 */
    val DARK_MODE_END_TIME = stringPreferencesKey("dark_mode_end_time")

    /** 动态颜色（Android 12+）默认: true */
    val IS_DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("is_dynamic_color_enabled")

    /** 学习日重置时间（小时,0-23）默认: 4 (凌晨4:00) */
    val LEARNING_DAY_RESET_HOUR = intPreferencesKey("learning_day_reset_hour")

    /** 开关控件视觉风格 (LIQUID_GLASS, GOOEY) 默认: LIQUID_GLASS */
    val TOGGLE_STYLE = stringPreferencesKey("toggle_style")

    /** 设置项图标视觉风格 (SOFT_TRANSLUCENT, VIBRANT_SOLID) 默认: SOFT_TRANSLUCENT */
    val SETTING_ICON_STYLE = stringPreferencesKey("setting_icon_style")

    /** 桌面启动图标风格 (DEFAULT, MONOCHROME) 默认: DEFAULT */
    val APP_ICON_STYLE = stringPreferencesKey("app_icon_style")

    // ========== 学习界面字体与排版 ==========

    val LEARNING_FONT_GLOBAL_SCALE = floatPreferencesKey("learning_font_global_scale")
    val LEARNING_FONT_TITLE_SCALE = floatPreferencesKey("learning_font_title_scale")
    val LEARNING_FONT_READING_SCALE = floatPreferencesKey("learning_font_reading_scale")
    val LEARNING_FONT_MEANING_SCALE = floatPreferencesKey("learning_font_meaning_scale")
    val LEARNING_FONT_EXAMPLE_SCALE = floatPreferencesKey("learning_font_example_scale")
    val LEARNING_FONT_FURIGANA_SCALE = floatPreferencesKey("learning_font_furigana_scale")
    val LEARNING_LINE_SPACING_SCALE = floatPreferencesKey("learning_line_spacing_scale")
    val LEARNING_TITLE_WEIGHT = stringPreferencesKey("learning_title_weight")
    val LEARNING_READING_WEIGHT = stringPreferencesKey("learning_reading_weight")
    val LEARNING_MEANING_WEIGHT = stringPreferencesKey("learning_meaning_weight")
    val LEARNING_EXAMPLE_WEIGHT = stringPreferencesKey("learning_example_weight")
    val LEARNING_JAPANESE_FONT_STYLE = stringPreferencesKey("learning_japanese_font_style")
    val LEARNING_LETTER_SPACING = stringPreferencesKey("learning_letter_spacing")


    /** 通知开关 默认: true */
    val IS_NOTIFICATION_ENABLED = booleanPreferencesKey("is_notification_enabled")

    /** 复习提醒时间 默认: "20:00" */
    val REVIEW_REMINDER_TIME = stringPreferencesKey("review_reminder_time")

    // ========== 学习统计 ==========

    /** 连续学习天数 */
    val DAILY_STREAK = intPreferencesKey("daily_streak")

    /** 最后学习日期（Epoch Day） */
    val LAST_STUDY_DATE = longPreferencesKey("last_study_date")

    /** 累计学习天数 */
    val TOTAL_STUDY_DAYS = intPreferencesKey("total_study_days")

    /** 连续测试天数 */
    val TEST_STREAK = intPreferencesKey("test_streak")

    /** 最高连续测试天数 */
    val MAX_TEST_STREAK = intPreferencesKey("max_test_streak")

    /** 上次测试日期（Epoch Day） */
    val LAST_TEST_DATE = longPreferencesKey("last_test_date")

    /** 今日复习过的单词IDs */
    val TODAY_TESTED_WORD_IDS = stringSetPreferencesKey("today_tested_word_ids")

    /** 今日复习错误的单词IDs */
    val TODAY_WRONG_WORD_IDS = stringSetPreferencesKey("today_wrong_word_ids")

    /** 今日复习过的语法IDs */
    val TODAY_TESTED_GRAMMAR_IDS = stringSetPreferencesKey("today_tested_grammar_ids")

    /** 今日复习错误的语法IDs */
    val TODAY_WRONG_GRAMMAR_IDS = stringSetPreferencesKey("today_wrong_grammar_ids")

    /** 各单词等级达成日期 (JSON: Level -> Epoch Day) */
    val WORD_LEVEL_COMPLETION_DATES = stringPreferencesKey("word_level_completion_dates")

    /** 各语法等级达成日期 (JSON: Level -> Epoch Day) */
    val GRAMMAR_LEVEL_COMPLETION_DATES = stringPreferencesKey("grammar_level_completion_dates")

    // ========== 学习会话 ==========

    /** 当前会话单词ID列表（JSON字符串） */
    val SESSION_WORD_IDS = stringPreferencesKey("session_word_ids")

    /** 当前学习位置 */
    val SESSION_CURRENT_INDEX = intPreferencesKey("session_current_index")

    /** 当前学习等级 */
    val SESSION_LEVEL = stringPreferencesKey("session_level")

    /** 会话开始日期（Epoch Day） */
    val SESSION_START_DATE = longPreferencesKey("session_start_date")

    /** 当前会话语法ID列表（JSON字符串） */
    val SESSION_GRAMMAR_IDS = stringPreferencesKey("session_grammar_ids")

    /** 当前语法学习位置 */
    val SESSION_GRAMMAR_CURRENT_INDEX = intPreferencesKey("session_grammar_current_index")

    /** 当前语法学习等级 */
    val SESSION_GRAMMAR_LEVEL = stringPreferencesKey("session_grammar_level")

    /** 语法会话开始日期（Epoch Day） */
    val SESSION_GRAMMAR_START_DATE = longPreferencesKey("session_grammar_start_date")

    /** 当前会话单词学习步长 (JSON Map: id -> step) */
    val SESSION_WORD_STEPS = stringPreferencesKey("session_word_steps")

    /** 当前会话语法学习步长 (JSON Map: id -> step) */
    val SESSION_GRAMMAR_STEPS = stringPreferencesKey("session_grammar_steps")

    /** 当前会话等待结束时间 (Epoch Millis) */
    val SESSION_WAITING_UNTIL = longPreferencesKey("session_waiting_until")

    /** 当前会话是否已显示答案 (单词) */
    val SESSION_WORD_ANSWER_SHOWN = booleanPreferencesKey("session_word_answer_shown")

    /** 当前会话是否已显示答案 (语法) */
    val SESSION_GRAMMAR_ANSWER_SHOWN = booleanPreferencesKey("session_grammar_answer_shown")

    /** 当前会话单词冷却到期时间映射 (id:epochMillis|...) */
    val SESSION_WORD_DUE_TIMES = stringPreferencesKey("session_word_due_times")

    /** 当前会话语法冷却到期时间映射 (id:epochMillis|...) */
    val SESSION_GRAMMAR_DUE_TIMES = stringPreferencesKey("session_grammar_due_times")



    // ========== 应用配置 ==========

    /** 是否首次启动 默认: true */
    val IS_FIRST_LAUNCH = booleanPreferencesKey("is_first_launch")

    /** 上次启动的版本号 */
    val APP_VERSION_CODE = intPreferencesKey("app_version_code")

    /** 词库 JSON 云更新：上次已应用的内容版本号 */
    val LAST_CONTENT_VERSION = intPreferencesKey("last_content_version")

    /** 词库全量拉取完成标记 */
    val IS_FULL_DICTIONARY_SYNCED = booleanPreferencesKey("is_full_dictionary_synced")

    /** 标记是否已应用 v23 同形异义词修复（强制执行一次本地 Smart Sync） */
    val HAS_APPLIED_V23_FIX = booleanPreferencesKey("has_applied_v23_fix")

    /** 词库云更新：上次同步成功时的最大时间戳（用于增量同步） */
    val LAST_DICTIONARY_SYNC_TIMESTAMP = longPreferencesKey("last_dictionary_sync_timestamp")

    /** 词库云更新：单词上次同步时间戳 */
    val LAST_WORD_SYNC_TIMESTAMP = longPreferencesKey("last_word_sync_timestamp")

    /** 词库云更新：语法上次同步时间戳 */
    val LAST_GRAMMAR_SYNC_TIMESTAMP = longPreferencesKey("last_grammar_sync_timestamp")
    
    /** 词库云更新：相关词上次同步时间戳 */
    val LAST_WORD_RELATION_SYNC_TIMESTAMP = longPreferencesKey("last_word_relation_sync_timestamp")

    /** 题库云更新：上次已应用的通用题库版本号 */
    val LAST_QUESTION_BANK_VERSION = intPreferencesKey("last_question_bank_version")

    /** 题库云更新：语法测试题上次同步时间戳 */
    val LAST_GRAMMAR_QUESTION_SYNC_TIMESTAMP = longPreferencesKey("last_grammar_question_sync_timestamp")

    /** 已关闭的通知 ID 集合 */
    val DISMISSED_NOTIFICATION_IDS = stringSetPreferencesKey("dismissed_notification_ids")

    /** 默认学习等级 默认: "n5" */
    val PREFERRED_WORD_LEVEL = stringPreferencesKey("preferred_word_level")

    /** 默认语法等级 默认: "n5" */
    val PREFERRED_GRAMMAR_LEVEL = stringPreferencesKey("preferred_grammar_level")

    /** 配置最后修改时间 (用于同步) */
    val LAST_SETTINGS_MODIFIED_TIME = longPreferencesKey("last_settings_modified_time")

    /** 本机当前个人数据的归属用户 ID */
    val LAST_LOCAL_DATA_OWNER_USER_ID = stringPreferencesKey("last_local_data_owner_user_id")

    // ========== 实时同步元数据 ==========
    val SYNC_DEVICE_ID = stringPreferencesKey("sync_device_id")
    val SYNC_LAST_WORD_CURSOR = stringPreferencesKey("sync_last_word_cursor")
    val SYNC_LAST_GRAMMAR_CURSOR = stringPreferencesKey("sync_last_grammar_cursor")
    val SYNC_LAST_SHARD_CURSOR = stringPreferencesKey("sync_last_shard_cursor")
    val SYNC_LAST_SESSION_CURSOR = stringPreferencesKey("sync_last_session_cursor")
    val SYNC_RESET_EPOCH = longPreferencesKey("sync_reset_epoch")
    val SYNC_INITIAL_MIGRATED_USER_ID = stringPreferencesKey("sync_initial_migrated_user_id")
    val SESSION_WORD_LAST_MODIFIED = longPreferencesKey("session_word_last_modified")
    val SESSION_GRAMMAR_LAST_MODIFIED = longPreferencesKey("session_grammar_last_modified")

    /** 学习偏好（每日目标、重置时间、新内容乱序、记忆算法 13 项）专属修改时间戳，未修改过为 0 */
    val LEARNING_PREFS_LAST_MODIFIED_TIME = longPreferencesKey("learning_prefs_last_modified_time")

    // ========== 测试配置 ==========

    /** 测试题目数量 */
    val TEST_QUESTION_COUNT = intPreferencesKey("test_question_count")

    /** 测试时间限制(分钟) 0=无限制 */
    val TEST_TIME_LIMIT_MINUTES = intPreferencesKey("test_time_limit_minutes")

    /** 题目乱序 */
    val TEST_SHUFFLE_QUESTIONS = booleanPreferencesKey("test_shuffle_questions")

    /** 选项乱序 */
    val TEST_SHUFFLE_OPTIONS = booleanPreferencesKey("test_shuffle_options")

    /** 答對自动跳转 */
    val TEST_AUTO_ADVANCE = booleanPreferencesKey("test_auto_advance")

    /** 答对/提交后自动朗读 */
    val TEST_AUTO_PLAY_AUDIO = booleanPreferencesKey("test_auto_play_audio")

    /** 错题优先 */
    val TEST_PRIORITIZE_WRONG = booleanPreferencesKey("test_prioritize_wrong")

    /** 未学优先 */
    val TEST_PRIORITIZE_NEW = booleanPreferencesKey("test_prioritize_new")

    /** 题目来源 (all, favorites, wrong, today) */
    val TEST_QUESTION_SOURCE = stringPreferencesKey("test_question_source")

    /** 错题移除阈值 */
    val TEST_WRONG_ANSWER_REMOVAL_THRESHOLD = intPreferencesKey("test_wrong_answer_removal_threshold")

    /** 测试内容类型 (words, grammar, mixed) */
    val TEST_CONTENT_TYPE = stringPreferencesKey("test_content_type")

    /** 选中的单词等级列表 (JSON or comma-separated) - 这里使用 StringSet存储 */
    val TEST_SELECTED_WORD_LEVELS = stringSetPreferencesKey("test_selected_word_levels")

    /** 选中的语法等级列表 (JSON or comma-separated) - 这里使用 StringSet存储 */
    val TEST_SELECTED_GRAMMAR_LEVELS = stringSetPreferencesKey("test_selected_grammar_levels")



    // ========== 学习状态持久化 ==========

    /** 上次选择的学习模式 (word, grammar) */
    val LAST_LEARNING_MODE = stringPreferencesKey("last_learning_mode")
    // Leech/Lapse Counts (Store as JSON String: Map<Int, Int>)
    val KEY_WORD_LAPSES = stringPreferencesKey("word_lapses")
    val KEY_GRAMMAR_LAPSES = stringPreferencesKey("grammar_lapses")

    /** 新内容随机抽取开关 默认: true */
    val IS_RANDOM_NEW_CONTENT_ENABLED = booleanPreferencesKey("is_random_new_content_enabled")

    // ========== 学习高级设置 ==========

    /** 学习步进 (例如 "1 10") 默认: "1 10" */
    val LEARNING_STEPS = stringPreferencesKey("learning_steps")
    val RELEARNING_STEPS = stringPreferencesKey("relearning_steps")

    /** 提前学习限制 (分钟) 默认: 20 */
    val LEARN_AHEAD_LIMIT = intPreferencesKey("learn_ahead_limit")

    /** FSRS 目标保留率 默认: 0.9f */
    val TARGET_RETENTION = androidx.datastore.preferences.core.floatPreferencesKey("target_retention")

    /** Leech 阈值 (累计 lapse) 默认: 5 */
    val LEECH_THRESHOLD = intPreferencesKey("leech_threshold")

    /** Leech 行为 默认: skip (skip | bury_today) */
    val LEECH_ACTION = stringPreferencesKey("leech_action")

    // ========== TTS 设置 ==========

    /** 朗读语速 默认: 1.0f */
    val TTS_SPEECH_RATE = androidx.datastore.preferences.core.floatPreferencesKey("tts_speech_rate")

    /** 朗读音调 默认: 1.0f */
    val TTS_PITCH = androidx.datastore.preferences.core.floatPreferencesKey("tts_pitch")

    /** 朗读语音名称 (日语 Locale + Name) 默认: null (system default) */
    val TTS_VOICE_NAME = stringPreferencesKey("tts_voice_name")

    /** 朗读语音名称 (中文 Locale + Name) 默认: null (system default) */
    val TTS_CHINESE_VOICE_NAME = stringPreferencesKey("tts_chinese_voice_name")

    /** 翻面自动朗读开关 默认: true */
    val IS_AUTO_PLAY_AUDIO_ENABLED = booleanPreferencesKey("is_auto_play_audio_enabled")

    /** 平板学习白板开关 默认: true */
    val IS_WHITEBOARD_ENABLED = booleanPreferencesKey("is_whiteboard_enabled")

    /** 平板学习白板笔色槽位索引 默认: 0 */
    val WHITEBOARD_PEN_COLOR_INDEX = intPreferencesKey("whiteboard_pen_color_index")

    /** 自动翻面开关 (Word) */
    val IS_AUTO_REVEAL_ANSWER_ENABLED = booleanPreferencesKey("is_auto_reveal_answer_enabled")

    /** 自动翻面时长 (Word) 默认: 5000L */
    val AUTO_REVEAL_ANSWER_MS = longPreferencesKey("auto_reveal_answer_ms")

    /** 自动翻面开关 (Grammar) */
    val IS_GRAMMAR_AUTO_REVEAL_ANSWER_ENABLED = booleanPreferencesKey("is_grammar_auto_reveal_answer_enabled")

    /** 自动翻面时长 (Grammar) 默认: 10000L */
    val GRAMMAR_AUTO_REVEAL_ANSWER_MS = longPreferencesKey("grammar_auto_reveal_answer_ms")

    /** 显示答案等待开关 (Word) 默认: false */
    val IS_SHOW_ANSWER_DELAY_ENABLED = booleanPreferencesKey("is_show_answer_delay_enabled")

    /** 显示答案等待时长 (Word, 毫秒) 默认: 5000 */
    val SHOW_ANSWER_DELAY_MS = longPreferencesKey("show_answer_delay_ms")

    /** 显示答案等待开关 (Grammar) 默认: false */
    val IS_GRAMMAR_SHOW_ANSWER_DELAY_ENABLED = booleanPreferencesKey("is_grammar_show_answer_delay_enabled")

    /** 显示答案等待时长 (Grammar, 毫秒) 默认: 5000 */
    val GRAMMAR_SHOW_ANSWER_DELAY_MS = longPreferencesKey("grammar_show_answer_delay_ms")

    // ========== AI 工坊配置 ==========
    /** AI 平台 (openai, gemini, claude, deepseek, doubao, mimo) */
    val AI_PLATFORM = stringPreferencesKey("ai_platform")
    /** AI API 密钥 */
    val AI_API_KEY = stringPreferencesKey("ai_api_key")
    /** AI API 基础路径 (兼容 OpenAI 格式的第三方) */
    val AI_BASE_URL = stringPreferencesKey("ai_base_url")
    /** AI 模型名称 */
    val AI_MODEL = stringPreferencesKey("ai_model")
    /** AI 配置列表 JSON (List<AIConfig>) */
    val AI_CONFIG_LIST = stringPreferencesKey("ai_config_list")
    /** 当前激活的 AI 配置 ID */
    val AI_ACTIVE_CONFIG_ID = stringPreferencesKey("ai_active_config_id")
    /** AI 工坊练习难度 (N5, N4, N3, N2, N1) */
    val AI_WORKSHOP_DIFFICULTY = stringPreferencesKey("ai_workshop_difficulty")
    /** AI 工坊当前生成的题目 (JSON 格式) */
    val AI_CURRENT_EXERCISE = stringPreferencesKey("ai_current_exercise")
    /** AI 工坊当前用户输入的答案 */
    val AI_CURRENT_ANSWER = stringPreferencesKey("ai_current_answer")
    /** AI 工坊当前选择的模式 (FREE, GRAMMAR) */
    val AI_WORKSHOP_MODE = stringPreferencesKey("ai_workshop_mode")
    /** AI 工坊当前评分结果 (JSON 格式) */
    val AI_CURRENT_GRADE_RESULT = stringPreferencesKey("ai_current_grade_result")
    /** AI 工坊当前题目绑定的语法状态 (JSON 格式) */
    val AI_CURRENT_GRAMMAR_STATE = stringPreferencesKey("ai_current_grammar_state")
    /** AI 工坊最近抽取过的语法点 ID 列表 (JSON 数组) */
    val AI_RECENT_GRAMMAR_IDS = stringPreferencesKey("ai_recent_grammar_ids")
    
    /** AI 日语阅读主题 */
    val AI_READING_THEME = stringPreferencesKey("ai_reading_theme")

    /** AI 日语阅读难度 (N5, N4, N3, N2, N1) */
    val AI_READING_DIFFICULTY = stringPreferencesKey("ai_reading_difficulty")
    
    fun getAiApiKeyKey(platform: String) = stringPreferencesKey("ai_${platform}_api_key")
    fun getAiBaseUrlKey(platform: String) = stringPreferencesKey("ai_${platform}_base_url")
    fun getAiModelKey(platform: String) = stringPreferencesKey("ai_${platform}_model")


    // ========== 动态 Key 生成辅助方法 ==========

    fun getTestQuestionCountKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Int> {
        return if (mode.isNullOrEmpty()) TEST_QUESTION_COUNT else intPreferencesKey("${mode}_test_question_count")
    }

    fun getTestTimeLimitKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Int> {
        return if (mode.isNullOrEmpty()) TEST_TIME_LIMIT_MINUTES else intPreferencesKey("${mode}_test_time_limit_minutes")
    }

    fun getTestShuffleQuestionsKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Boolean> {
        return if (mode.isNullOrEmpty()) TEST_SHUFFLE_QUESTIONS else booleanPreferencesKey("${mode}_test_shuffle_questions")
    }

    fun getTestShuffleOptionsKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Boolean> {
        return if (mode.isNullOrEmpty()) TEST_SHUFFLE_OPTIONS else booleanPreferencesKey("${mode}_test_shuffle_options")
    }

    fun getTestAutoAdvanceKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Boolean> {
        return if (mode.isNullOrEmpty()) TEST_AUTO_ADVANCE else booleanPreferencesKey("${mode}_test_auto_advance")
    }

    fun getTestAutoPlayAudioKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Boolean> {
        return if (mode.isNullOrEmpty()) TEST_AUTO_PLAY_AUDIO else booleanPreferencesKey("${mode}_test_auto_play_audio")
    }

    fun getTestPrioritizeWrongKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Boolean> {
        return if (mode.isNullOrEmpty()) TEST_PRIORITIZE_WRONG else booleanPreferencesKey("${mode}_test_prioritize_wrong")
    }

    fun getTestPrioritizeNewKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Boolean> {
        return if (mode.isNullOrEmpty()) TEST_PRIORITIZE_NEW else booleanPreferencesKey("${mode}_test_prioritize_new")
    }

    fun getTestQuestionSourceKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<String> {
        return if (mode.isNullOrEmpty()) TEST_QUESTION_SOURCE else stringPreferencesKey("${mode}_test_question_source")
    }

    fun getTestWrongAnswerRemovalThresholdKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Int> {
        return if (mode.isNullOrEmpty()) TEST_WRONG_ANSWER_REMOVAL_THRESHOLD else intPreferencesKey("${mode}_test_wrong_answer_removal_threshold")
    }

    fun getTestContentTypeKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<String> {
        return if (mode.isNullOrEmpty()) TEST_CONTENT_TYPE else stringPreferencesKey("${mode}_test_content_type")
    }

    fun getTestSelectedWordLevelsKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Set<String>> {
        return if (mode.isNullOrEmpty()) TEST_SELECTED_WORD_LEVELS else stringSetPreferencesKey("${mode}_test_selected_word_levels")
    }

    fun getTestSelectedGrammarLevelsKey(mode: String?): androidx.datastore.preferences.core.Preferences.Key<Set<String>> {
        return if (mode.isNullOrEmpty()) TEST_SELECTED_GRAMMAR_LEVELS else stringSetPreferencesKey("${mode}_test_selected_grammar_levels")
    }
}
