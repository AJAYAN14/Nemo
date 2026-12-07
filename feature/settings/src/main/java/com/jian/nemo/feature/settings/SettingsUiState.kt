package com.jian.nemo.feature.settings
import com.jian.nemo.core.data.manager.BackupInfo
import com.jian.nemo.core.data.manager.ImportStrategy
import com.jian.nemo.core.domain.model.LearningDisplaySettings

/**
 * 试听音频通道类型
 */
enum class PreviewAudioType {
    NONE,
    JAPANESE,
    CHINESE
}

/**
 * 设置界面UI状态
 */
data class SettingsUiState(
    // 外观设置
    val darkMode: DarkModeOption = DarkModeOption.AUTO,
    val themeColor: Long? = null,  // null = 默认品牌蓝
    val darkModeStrategy: DarkModeStrategy = DarkModeStrategy.FOLLOW_SYSTEM,
    val darkModeStartTime: String = "22:00",
    val darkModeEndTime: String = "07:00",
    val isDynamicColorEnabled: Boolean = false,
    val toggleStyle: com.jian.nemo.core.domain.repository.ToggleStyle = com.jian.nemo.core.domain.repository.ToggleStyle.LIQUID_GLASS, // 开关控件风格
    val settingIconStyle: com.jian.nemo.core.domain.repository.SettingIconStyle = com.jian.nemo.core.domain.repository.SettingIconStyle.SOFT_TRANSLUCENT, // 设置图标风格 (默认 MD3)
    val appIconStyle: com.jian.nemo.core.domain.repository.AppIconStyle = com.jian.nemo.core.domain.repository.AppIconStyle.DEFAULT, // 桌面图标风格 (默认 DEFAULT)

    // 学习设置
    val dailyGoal: Int = 20,
    val grammarDailyGoal: Int = 10,
    val defaultBonusBatchSize: Int = 10,
    val testStreak: Int = 0,
    val maxTestStreak: Int = 0,
    val toastMessage: String? = null,
    val learningDayResetHour: Int = 4, // 学习日重置时间 (0-23)
    val isRandomNewContentEnabled: Boolean = true, // 默认开启随机抽取
    val learningSteps: String = "1 10", // 学习步进
    val relearningSteps: String = "1 10", // 重学步进
    val learnAheadLimit: Int = 20, // 提前学习限制 (分钟)
    val leechThreshold: Int = 5, // Leech 判定阈值（累计失败次数）
    val leechAction: String = "skip", // Leech 行为: skip | bury_today
    val targetRetention: Float = 0.9f, // FSRS 目标保留率
    val sessionBatchSize: Int = 20, // 单组微会话容量 (10..30)
    val maxDailyReviews: Int = 0, // 每日复习上限 (0 表示不限制)
    val backlogNewItemStrategy: String = "taste", // 积压期新词策略: taste | review_only
    val learningDisplaySettings: LearningDisplaySettings = LearningDisplaySettings(),

    // 弹窗状态
    val showDailyGoalDialog: Boolean = false,
    val showGrammarDailyGoalDialog: Boolean = false,
    val showBonusBatchSizeDialog: Boolean = false,
    val showLearningDayResetHourDialog: Boolean = false,
    val showExportOptionsDialog: Boolean = false,
    val pendingExportUri: android.net.Uri? = null,



    // 应用信息
    val appVersion: String = "1.1",


    // TTS 设置 (日语)
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val ttsVoiceName: String? = null,
    val availableVoices: List<com.jian.nemo.core.domain.model.TtsVoice> = emptyList(),
    val showVoiceSelectionDialog: Boolean = false,
    val isLoadingVoices: Boolean = false,       // 语音列表加载中
    val previewingVoiceName: String? = null,    // 当前正在试听的语音名称

    // TTS 设置 (中文)
    val ttsChineseVoiceName: String? = null,
    val availableChineseVoices: List<com.jian.nemo.core.domain.model.TtsVoice> = emptyList(),
    val showChineseVoiceSelectionDialog: Boolean = false,
    val previewingChineseVoiceName: String? = null,
    val previewAudioType: PreviewAudioType = PreviewAudioType.NONE,

    // 加载状态
    val isLoading: Boolean = false,

    // 用户状态 (从 AuthRepository 观察)

    val isLoggedIn: Boolean = false,
    val user: com.jian.nemo.core.domain.model.User? = null,
    val avatarPath: String? = null,

    // 云端备份
    val isCloudSyncing: Boolean = false,
    val cloudBackupList: List<BackupInfo> = emptyList(),
    val showRestoreStrategyDialog: Boolean = false,
    val pendingRestoreFileName: String? = null,
    val pendingRestoreContent: String? = null,
    val restorePreview: com.jian.nemo.core.data.manager.ImportPreview? = null,
    val restoreSuccessMessage: String? = null,
    val importProgress: com.jian.nemo.core.domain.repository.DataImportProgress? = null,
    val isDictionaryReady: Boolean = false,
    val isDictionarySyncing: Boolean = false,
    val isInitialSyncReady: Boolean = false
)

/**
 * 深色模式选项
 */
enum class DarkModeOption {
    AUTO,           // 自动
    LIGHT,          // 浅色
    DARK            // 深色
}

/**
 * 自动模式下的策略
 */
enum class DarkModeStrategy {
    FOLLOW_SYSTEM,  // 跟随系统
    SCHEDULED       // 定时切换
}


/**
 * 设置界面事件
 */
sealed interface SettingsEvent {
    data class SetDarkMode(
        val option: DarkModeOption,
        val triggerX: Float = 0f,
        val triggerY: Float = 0f
    ) : SettingsEvent
    data class SetDarkModeStrategy(val strategy: DarkModeStrategy) : SettingsEvent
    data class SetDarkModeStartTime(val time: String) : SettingsEvent
    data class SetDarkModeEndTime(val time: String) : SettingsEvent
    data class SetDynamicColor(val enabled: Boolean) : SettingsEvent
    data class SetThemeColor(val colorArgb: Long?) : SettingsEvent
    data class SetToggleStyle(val style: com.jian.nemo.core.domain.repository.ToggleStyle) : SettingsEvent
    data class SetSettingIconStyle(val style: com.jian.nemo.core.domain.repository.SettingIconStyle) : SettingsEvent
    data class SetAppIconStyle(val style: com.jian.nemo.core.domain.repository.AppIconStyle) : SettingsEvent

    // 学习设置
    data class SetDailyGoal(val goal: Int) : SettingsEvent
    data class SetGrammarDailyGoal(val goal: Int) : SettingsEvent
    data class SetDefaultBonusBatchSize(val size: Int) : SettingsEvent
    data class SetLearningDayResetHour(val hour: Int) : SettingsEvent
    data class SetRandomNewContentEnabled(val enabled: Boolean) : SettingsEvent
    data class SetLearningSteps(val steps: String) : SettingsEvent
    data class SetRelearningSteps(val steps: String) : SettingsEvent
    data class SetLearnAheadLimit(val limit: Int) : SettingsEvent
    data class SetLeechThreshold(val threshold: Int) : SettingsEvent
    data class SetLeechAction(val action: String) : SettingsEvent
    data class UpdateLearningDisplaySettings(val settings: LearningDisplaySettings) : SettingsEvent
    data object ResetLearningDisplaySettings : SettingsEvent

    /**
     * 原子保存高级学习设置
     */
    data class SaveAdvancedLearningSettings(
        val learningSteps: String,
        val relearningSteps: String,
        val learnAheadLimit: Int,
        val leechThreshold: Int,
        val leechAction: String,
        val targetRetention: Float,
        val sessionBatchSize: Int = 20,
        val maxDailyReviews: Int = 0,
        val backlogNewItemStrategy: String = "taste"
    ) : SettingsEvent

    // TTS 设置
    data class SetTtsSpeechRate(val rate: Float) : SettingsEvent
    data class SetTtsPitch(val pitch: Float) : SettingsEvent
    data class SetTtsVoiceName(val voiceName: String) : SettingsEvent
    data class ShowVoiceSelectionDialog(val show: Boolean) : SettingsEvent
    data class SetTtsChineseVoiceName(val voiceName: String) : SettingsEvent
    data class ShowChineseVoiceSelectionDialog(val show: Boolean) : SettingsEvent
    data class PreviewTts(val text: String) : SettingsEvent
    data class PreviewVoice(val voiceName: String, val text: String) : SettingsEvent
    data class PreviewChineseVoice(val voiceName: String, val text: String) : SettingsEvent
    data object StopPreviewTts : SettingsEvent

    // 弹窗控制
    data class ShowDailyGoalDialog(val show: Boolean) : SettingsEvent
    data class ShowGrammarDailyGoalDialog(val show: Boolean) : SettingsEvent
    data class ShowBonusBatchSizeDialog(val show: Boolean) : SettingsEvent
    data class ShowLearningDayResetHourDialog(val show: Boolean) : SettingsEvent


    // 文件导出导入
    data object RequestExport : SettingsEvent
    data class ConfirmExport(val uri: android.net.Uri, val isCompressed: Boolean) : SettingsEvent
    data object CancelExport : SettingsEvent
    data class ImportData(val uri: android.net.Uri) : SettingsEvent

    // 重置进度
    data object ResetProgress : SettingsEvent

    // 修复数据 (清理重复)
    data object RepairLocalData : SettingsEvent

    // 清除 Toast
    data object ClearToast : SettingsEvent

    // 云端备份事件
    data object BackupToCloud : SettingsEvent
    data class ShowCloudBackupList(val showRefreshToast: Boolean = true) : SettingsEvent
    data class SelectRestoreFile(val fileName: String) : SettingsEvent
    data object CancelRestore : SettingsEvent
    data class RestoreFromCloud(val fileName: String, val strategy: ImportStrategy) : SettingsEvent
    data object ConfirmRestore : SettingsEvent
    data object CancelRestorePreview : SettingsEvent
    data object ClearRestoreSuccess : SettingsEvent
    data object DismissImportProgress : SettingsEvent
    data object RetryImportCloudSync : SettingsEvent
}
