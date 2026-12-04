package com.jian.nemo.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jian.nemo.core.domain.model.AppVersionInfo
import com.jian.nemo.core.domain.model.LearningDisplaySettings
import com.jian.nemo.core.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Log
import javax.inject.Inject
import com.jian.nemo.feature.settings.R
import com.jian.nemo.core.data.manager.CloudBackupManager
import com.jian.nemo.core.domain.repository.DataImportProgress
import com.jian.nemo.core.domain.repository.DataImportStage
import com.jian.nemo.core.domain.sync.FullReconcilePhase
import com.jian.nemo.core.domain.sync.InitialSyncStatus
import com.jian.nemo.core.domain.sync.RealtimeSyncController

/**
 * 设置界面ViewModel
 *
 * 职责:
 * - 从SettingsRepository读取配置
 * - 处理用户设置变更
 * - 更新DataStore
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val authRepository: com.jian.nemo.core.domain.repository.AuthRepository,
    private val exportDataUseCase: com.jian.nemo.core.domain.usecase.settings.ExportDataUseCase,
    private val importDataUseCase: com.jian.nemo.core.domain.usecase.settings.ImportDataUseCase,
    private val resetProgressUseCase: com.jian.nemo.core.domain.usecase.settings.ResetProgressUseCase,
    private val repairDataUseCase: com.jian.nemo.core.domain.usecase.settings.RepairDataUseCase,
    private val playTtsUseCase: com.jian.nemo.core.domain.usecase.audio.PlayTtsUseCase,
    private val audioRepository: com.jian.nemo.core.domain.repository.AudioRepository,
    private val cloudBackupManager: CloudBackupManager,
    private val dictionarySyncManager: com.jian.nemo.core.domain.repository.DictionarySyncManager,
    private val realtimeSyncController: RealtimeSyncController,
    private val appVersionInfo: AppVersionInfo,
    private val application: android.app.Application
) : ViewModel() {

    // UI状态
    private val _uiState = MutableStateFlow(SettingsUiState(appVersion = appVersionInfo.versionName))
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var loadVoicesJob: Job? = null
    private var previewJob: Job? = null
    private var switchIconJob: Job? = null
    private var speechRateSaveJob: Job? = null
    private var pitchSaveJob: Job? = null
    @Volatile
    private var pendingSpeechRate: Float? = null
    @Volatile
    private var pendingPitch: Float? = null
    private var activePreviewUtteranceId: String? = null
    private var previewSeq = 0L

    init {
        loadSettings()
        observeUser()
        observeTtsEvents()
        observeDictionarySync()
        loadAvailableVoices()
    }

    private fun observeDictionarySync() {
        viewModelScope.launch {
            dictionarySyncManager.isDictionaryReadyFlow.collect { isReady ->
                _uiState.update { it.copy(isDictionaryReady = isReady) }
            }
        }
        viewModelScope.launch {
            dictionarySyncManager.isSyncingFlow.collect { isSyncing ->
                _uiState.update { it.copy(isDictionarySyncing = isSyncing) }
            }
        }
        viewModelScope.launch {
            realtimeSyncController.initialSyncStatusFlow.collect { status ->
                val ready = !uiState.value.isLoggedIn || status == InitialSyncStatus.Ready
                _uiState.update { it.copy(isInitialSyncReady = ready) }
            }
        }
    }

    private fun observeTtsEvents() {
        viewModelScope.launch {
            audioRepository.ttsEvents.collect { event ->
                val id = when (event) {
                    is com.jian.nemo.core.domain.repository.TtsEvent.OnStart -> event.id
                    is com.jian.nemo.core.domain.repository.TtsEvent.OnDone -> event.id
                    is com.jian.nemo.core.domain.repository.TtsEvent.OnStop -> event.id
                    is com.jian.nemo.core.domain.repository.TtsEvent.OnError -> event.id
                    com.jian.nemo.core.domain.repository.TtsEvent.GoogleTtsMissing -> null
                }

                val isActivePreview = id != null && id == activePreviewUtteranceId
                if (isActivePreview || event is com.jian.nemo.core.domain.repository.TtsEvent.GoogleTtsMissing) {
                    when (event) {
                        is com.jian.nemo.core.domain.repository.TtsEvent.OnStart -> {
                            // 开始播放时，状态已由 onEvent 提前设置
                        }
                        is com.jian.nemo.core.domain.repository.TtsEvent.OnDone,
                        is com.jian.nemo.core.domain.repository.TtsEvent.OnStop,
                        is com.jian.nemo.core.domain.repository.TtsEvent.OnError,
                        com.jian.nemo.core.domain.repository.TtsEvent.GoogleTtsMissing -> {
                            activePreviewUtteranceId = null
                            // 结束或错误时清除预览状态
                            _uiState.update {
                                it.copy(
                                    previewingVoiceName = null,
                                    previewingChineseVoiceName = null,
                                    previewAudioType = PreviewAudioType.NONE
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun observeUser() {
        viewModelScope.launch {
            authRepository.getUserFlow().collect { user ->
                 _uiState.update {
                     it.copy(
                         isLoggedIn = user != null,
                         user = user
                     )
                 }
                 if (user?.avatarUrl != null) {
                     _uiState.update { it.copy(avatarPath = user.avatarUrl) }
                 }
            }
        }

         viewModelScope.launch {
            settingsRepository.userAvatarPathFlow.collect { path ->
                _uiState.update { it.copy(avatarPath = path) }
            }
        }

        viewModelScope.launch {
            settingsRepository.toggleStyleFlow.collect { style ->
                _uiState.update { it.copy(toggleStyle = style) }
            }
        }

        viewModelScope.launch {
            settingsRepository.settingIconStyleFlow.collect { style ->
                _uiState.update { it.copy(settingIconStyle = style) }
            }
        }

        viewModelScope.launch {
            settingsRepository.appIconStyleFlow.collect { style ->
                _uiState.update { it.copy(appIconStyle = style) }
            }
        }

        viewModelScope.launch {
            settingsRepository.learningDisplaySettingsFlow.collect { displaySettings ->
                _uiState.update { it.copy(learningDisplaySettings = displaySettings) }
            }
        }
    }

    private fun loadAvailableVoices(forceRefresh: Boolean = false) {
        val currentState = _uiState.value
        if (!forceRefresh &&
            currentState.availableVoices.isNotEmpty() &&
            currentState.availableChineseVoices.isNotEmpty()
        ) {
            return
        }
        if (loadVoicesJob?.isActive == true) {
            return
        }
        loadVoicesJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingVoices = true) }
            try {
                val voices = audioRepository.getAvailableVoices()
                val chineseVoices = audioRepository.getAvailableChineseVoices()
                _uiState.update {
                    it.copy(
                        availableVoices = voices,
                        availableChineseVoices = chineseVoices
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Failed to load available voices", e)
            } finally {
                _uiState.update { it.copy(isLoadingVoices = false) }
            }
        }
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val appearanceFlow = combine(
                settingsRepository.isDarkModeFlow,
                settingsRepository.isDynamicColorEnabledFlow,
                settingsRepository.darkModeStrategyFlow,
                settingsRepository.darkModeStartTimeFlow,
                settingsRepository.darkModeEndTimeFlow
            ) { darkMode, dynamicColor, strategy, startTime, endTime ->
                ThemeSettings(darkMode, dynamicColor, strategy, startTime, endTime)
            }.combine(settingsRepository.themeColorFlow) { theme, themeColor ->
                theme.copy(themeColor = themeColor)
            }

            val goalsFlow = combine(
                settingsRepository.dailyGoalFlow,
                settingsRepository.grammarDailyGoalFlow,
                settingsRepository.defaultBonusBatchSizeFlow,
                settingsRepository.learningDayResetHourFlow,
                settingsRepository.isRandomNewContentEnabledFlow
            ) { dailyGoal, grammarDailyGoal, defaultBonusBatchSize, resetHour, isRandom ->
                GoalSettings(dailyGoal, grammarDailyGoal, defaultBonusBatchSize, resetHour, isRandom)
            }


            val advancedFlow = combine(
                 settingsRepository.learningStepsFlow,
                 settingsRepository.relearningStepsFlow,
                 settingsRepository.learnAheadLimitFlow,
                 settingsRepository.leechThresholdFlow,
                 settingsRepository.leechActionFlow,
                 settingsRepository.targetRetentionFlow,
                 settingsRepository.sessionBatchSizeFlow,
                 settingsRepository.maxDailyReviewsFlow,
                 settingsRepository.backlogNewItemStrategyFlow
            ) { args ->
                AdvancedSettings(
                    learningSteps = args[0] as String,
                    relearningSteps = args[1] as String,
                    learnAheadLimit = args[2] as Int,
                    leechThreshold = args[3] as Int,
                    leechAction = args[4] as String,
                    targetRetention = args[5] as Float,
                    sessionBatchSize = args[6] as Int,
                    maxDailyReviews = args[7] as Int,
                    backlogNewItemStrategy = args[8] as String
                )
            }

            val ttsFlow = combine(
                settingsRepository.ttsSpeechRateFlow,
                settingsRepository.ttsPitchFlow,
                settingsRepository.ttsVoiceNameFlow,
                settingsRepository.ttsChineseVoiceNameFlow
            ) { rate, pitch, voiceName, chineseVoiceName ->
                data class TtsSettingsSnapshot(val rate: Float, val pitch: Float, val voiceName: String?, val chineseVoiceName: String?)
                TtsSettingsSnapshot(rate, pitch, voiceName, chineseVoiceName)
            }

            combine(
                appearanceFlow,
                goalsFlow,
                advancedFlow,
                ttsFlow
            ) { theme, goals, advanced, tts ->
                val (dailyGoal, grammarDailyGoal, defaultBonusBatchSize, resetHour, isRandom) = goals
                _uiState.update { state ->
                    val resolvedSpeechRate = pendingSpeechRate?.let { pending ->
                        if (kotlin.math.abs(tts.rate - pending) < 0.001f) {
                            pendingSpeechRate = null
                            tts.rate
                        } else {
                            state.ttsSpeechRate
                        }
                    } ?: tts.rate
                    val resolvedPitch = pendingPitch?.let { pending ->
                        if (kotlin.math.abs(tts.pitch - pending) < 0.001f) {
                            pendingPitch = null
                            tts.pitch
                        } else {
                            state.ttsPitch
                        }
                    } ?: tts.pitch
                    state.copy(
                        darkMode = when (theme.darkMode) {
                            null -> DarkModeOption.AUTO
                            true -> DarkModeOption.DARK
                            false -> DarkModeOption.LIGHT
                        },
                        darkModeStrategy = when (theme.strategy) {
                            "scheduled" -> DarkModeStrategy.SCHEDULED
                            else -> DarkModeStrategy.FOLLOW_SYSTEM
                        },
                        darkModeStartTime = theme.startTime,
                        darkModeEndTime = theme.endTime,
                        isDynamicColorEnabled = theme.dynamicColor,
                        themeColor = theme.themeColor,
                        dailyGoal = dailyGoal,
                        grammarDailyGoal = grammarDailyGoal,
                        defaultBonusBatchSize = defaultBonusBatchSize,
                        learningDayResetHour = resetHour,
                        isRandomNewContentEnabled = isRandom,
                        learningSteps = advanced.learningSteps,
                        relearningSteps = advanced.relearningSteps,
                        learnAheadLimit = advanced.learnAheadLimit,
                        leechThreshold = advanced.leechThreshold,
                        leechAction = advanced.leechAction,
                        targetRetention = advanced.targetRetention,
                        sessionBatchSize = advanced.sessionBatchSize,
                        maxDailyReviews = advanced.maxDailyReviews,
                        backlogNewItemStrategy = advanced.backlogNewItemStrategy,
                        ttsSpeechRate = resolvedSpeechRate,
                        ttsPitch = resolvedPitch,
                        ttsVoiceName = tts.voiceName,
                        ttsChineseVoiceName = tts.chineseVoiceName,
                        isLoading = false
                    )
                }
            }.collect()
        }
    }

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SetDarkMode -> setDarkMode(event.option)
            is SettingsEvent.SetDarkModeStrategy -> setDarkModeStrategy(event.strategy)
            is SettingsEvent.SetDarkModeStartTime -> setDarkModeStartTime(event.time)
            is SettingsEvent.SetDarkModeEndTime -> setDarkModeEndTime(event.time)
            is SettingsEvent.SetDynamicColor -> setDynamicColor(event.enabled)
            is SettingsEvent.SetThemeColor -> setThemeColor(event.colorArgb)
            is SettingsEvent.SetToggleStyle -> setToggleStyle(event.style)
            is SettingsEvent.SetSettingIconStyle -> setSettingIconStyle(event.style)
            is SettingsEvent.SetAppIconStyle -> setAppIconStyle(event.style)
            is SettingsEvent.SetDailyGoal -> setDailyGoal(event.goal)
            is SettingsEvent.SetGrammarDailyGoal -> setGrammarDailyGoal(event.goal)
            is SettingsEvent.SetDefaultBonusBatchSize -> setDefaultBonusBatchSize(event.size)
            is SettingsEvent.SetLearningDayResetHour -> setLearningDayResetHour(event.hour)
            is SettingsEvent.SetRandomNewContentEnabled -> setRandomNewContentEnabled(event.enabled)
            is SettingsEvent.ShowDailyGoalDialog -> _uiState.update { it.copy(showDailyGoalDialog = event.show) }
            is SettingsEvent.ShowGrammarDailyGoalDialog -> _uiState.update { it.copy(showGrammarDailyGoalDialog = event.show) }
            is SettingsEvent.ShowBonusBatchSizeDialog -> _uiState.update { it.copy(showBonusBatchSizeDialog = event.show) }
            is SettingsEvent.ShowLearningDayResetHourDialog -> _uiState.update { it.copy(showLearningDayResetHourDialog = event.show) }
            is SettingsEvent.SetLearningSteps -> setLearningSteps(event.steps)
            is SettingsEvent.SetRelearningSteps -> setRelearningSteps(event.steps)
            is SettingsEvent.SetLearnAheadLimit -> setLearnAheadLimit(event.limit)
            is SettingsEvent.SetLeechThreshold -> setLeechThreshold(event.threshold)
            is SettingsEvent.SetLeechAction -> setLeechAction(event.action)
            is SettingsEvent.UpdateLearningDisplaySettings -> updateLearningDisplaySettings(event.settings)
            is SettingsEvent.ResetLearningDisplaySettings -> resetLearningDisplaySettings()
            is SettingsEvent.SaveAdvancedLearningSettings -> saveAdvancedLearningSettings(
                event.learningSteps,
                event.relearningSteps,
                event.learnAheadLimit,
                event.leechThreshold,
                event.leechAction,
                event.targetRetention,
                event.sessionBatchSize,
                event.maxDailyReviews,
                event.backlogNewItemStrategy
            )

            is SettingsEvent.SetTtsSpeechRate -> setTtsSpeechRate(event.rate)
            is SettingsEvent.SetTtsPitch -> setTtsPitch(event.pitch)
            is SettingsEvent.SetTtsVoiceName -> setTtsVoiceName(event.voiceName)
            is SettingsEvent.ShowVoiceSelectionDialog -> {
                _uiState.update { it.copy(showVoiceSelectionDialog = event.show) }
                if (event.show) {
                    if (_uiState.value.availableVoices.isEmpty()) {
                        loadAvailableVoices(forceRefresh = true)
                    }
                } else {
                    stopPreviewTts()
                }
            }
            is SettingsEvent.SetTtsChineseVoiceName -> setTtsChineseVoiceName(event.voiceName)
            is SettingsEvent.ShowChineseVoiceSelectionDialog -> {
                _uiState.update { it.copy(showChineseVoiceSelectionDialog = event.show) }
                if (event.show) {
                    if (_uiState.value.availableChineseVoices.isEmpty()) {
                        loadAvailableVoices(forceRefresh = true)
                    }
                } else {
                    stopPreviewTts()
                }
            }
            is SettingsEvent.PreviewTts -> previewTts(event.text)
            is SettingsEvent.PreviewVoice -> previewVoiceWithName(event.voiceName, event.text, java.util.Locale.JAPAN)
            is SettingsEvent.PreviewChineseVoice -> previewVoiceWithName(event.voiceName, event.text, java.util.Locale.CHINA)
            is SettingsEvent.StopPreviewTts -> stopPreviewTts()


            is SettingsEvent.RequestExport -> requestExport()
            is SettingsEvent.ConfirmExport -> confirmExport(event.uri, event.isCompressed)
            is SettingsEvent.CancelExport -> cancelExport()
            is SettingsEvent.ImportData -> importData(event.uri)
            is SettingsEvent.ResetProgress -> resetProgress()
            is SettingsEvent.RepairLocalData -> repairData()
            is SettingsEvent.ClearToast -> _uiState.update { it.copy(toastMessage = null) }
            
            // 云端备份事件
            is SettingsEvent.BackupToCloud -> backupToCloud()
            is SettingsEvent.ShowCloudBackupList -> loadCloudBackups(showRefreshToast = event.showRefreshToast)
            is SettingsEvent.SelectRestoreFile -> {
                if (!_uiState.value.isDictionaryReady) {
                    _uiState.update { it.copy(toastMessage = application.getString(R.string.settings_toast_dictionary_preparing)) }
                } else {
                    _uiState.update { it.copy(showRestoreStrategyDialog = true, pendingRestoreFileName = event.fileName) }
                }
            }
            is SettingsEvent.CancelRestore -> _uiState.update { it.copy(showRestoreStrategyDialog = false, pendingRestoreFileName = null) }
            is SettingsEvent.RestoreFromCloud -> restoreFromCloud(event.fileName, event.strategy)
            is SettingsEvent.ConfirmRestore -> confirmRestore()
            is SettingsEvent.CancelRestorePreview -> cancelRestorePreview()
            is SettingsEvent.ClearRestoreSuccess -> _uiState.update { it.copy(restoreSuccessMessage = null) }
            is SettingsEvent.DismissImportProgress -> dismissImportProgress()
            is SettingsEvent.RetryImportCloudSync -> retryImportCloudSync()

        }
    }


    private fun requestExport() {
        _uiState.update { it.copy(showExportOptionsDialog = true) }
    }

    private fun cancelExport() {
        _uiState.update { it.copy(showExportOptionsDialog = false) }
    }

    private fun confirmExport(uri: android.net.Uri, isCompressed: Boolean) {
        cancelExport() // 关闭弹窗并清理临时变量
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val success = exportDataUseCase(uri.toString(), isCompressed)
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Export failed", e)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun importData(uri: android.net.Uri) {
         if (!_uiState.value.isDictionaryReady) {
            _uiState.update { it.copy(toastMessage = application.getString(R.string.settings_toast_dictionary_preparing)) }
            return
         }
         viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    importProgress = DataImportProgress(stage = DataImportStage.PARSING)
                )
            }
            try {
                val finalProgress = importDataUseCase.importWithProgress(uri.toString()) { progress ->
                    _uiState.update { it.copy(importProgress = progress) }
                }
                _uiState.update { it.copy(importProgress = finalProgress) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Import failed", e)
                _uiState.update {
                    it.copy(
                        importProgress = DataImportProgress(
                            stage = DataImportStage.LOCAL_FAILED,
                            errorReason = e.message ?: e::class.java.simpleName
                        )
                    )
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private var lastSuccessfulBackupTime = 0L
    private val BACKUP_DEBOUNCE_INTERVAL = 60_000L

    private fun backupToCloud() {
        if (!_uiState.value.isDictionaryReady) {
            _uiState.update { it.copy(toastMessage = application.getString(R.string.settings_toast_dictionary_preparing)) }
            return
        }
        viewModelScope.launch {
            if (!realtimeSyncController.isInitialSyncCompletedForCurrentUser()) {
                _uiState.update { it.copy(toastMessage = application.getString(R.string.settings_toast_syncing_before_backup)) }
                return@launch
            }
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastSuccessfulBackupTime < BACKUP_DEBOUNCE_INTERVAL) {
                _uiState.update { it.copy(toastMessage = application.getString(R.string.settings_toast_backup_too_frequent)) }
                return@launch
            }
            _uiState.update { it.copy(isCloudSyncing = true) }
            try {
                cloudBackupManager.uploadBackup()
                lastSuccessfulBackupTime = System.currentTimeMillis()
                _uiState.update { it.copy(toastMessage = application.getString(R.string.settings_toast_backup_cloud_success)) }
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Backup to cloud failed", e)
                _uiState.update { it.copy(toastMessage = application.getString(R.string.settings_format_toast_backup_failed, e.message ?: "")) }
            } finally {
                _uiState.update { it.copy(isCloudSyncing = false) }
                // 备份后刷新列表
                loadCloudBackups(showRefreshToast = false)
            }
        }
    }

    private fun loadCloudBackups(showRefreshToast: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCloudSyncing = true) }
            try {
                val backups = cloudBackupManager.listBackups()
                _uiState.update {
                    it.copy(
                        cloudBackupList = backups,
                        toastMessage = if (showRefreshToast) {
                            application.getString(R.string.settings_toast_backup_list_refreshed)
                        } else {
                            it.toastMessage
                        }
                    )
                }
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Load cloud backups failed", e)
                _uiState.update { it.copy(toastMessage = application.getString(R.string.settings_format_toast_backup_list_failed, e.message ?: "")) }
            } finally {
                _uiState.update { it.copy(isCloudSyncing = false) }
            }
        }
    }

    private fun restoreFromCloud(fileName: String, strategy: com.jian.nemo.core.data.manager.ImportStrategy) {
        viewModelScope.launch {
            _uiState.update { it.copy(showRestoreStrategyDialog = false, isCloudSyncing = true) }
            try {
                // 下载并预览
                val preview = cloudBackupManager.previewRestore(fileName, strategy)
                val content = cloudBackupManager.downloadBackup(fileName)
                _uiState.update { 
                    it.copy(
                        restorePreview = preview,
                        pendingRestoreContent = content
                    ) 
                }
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Preview restore failed", e)
                _uiState.update { it.copy(toastMessage = application.getString(R.string.settings_format_toast_restore_preview_failed, e.message ?: ""), pendingRestoreFileName = null) }
            } finally {
                _uiState.update { it.copy(isCloudSyncing = false) }
            }
        }
    }

    private fun confirmRestore() {
        val content = _uiState.value.pendingRestoreContent
        val preview = _uiState.value.restorePreview
        if (content == null || preview == null) return

        if (!_uiState.value.isDictionaryReady) {
            _uiState.update { it.copy(toastMessage = application.getString(R.string.settings_toast_dictionary_preparing)) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    restorePreview = null,
                    isCloudSyncing = true,
                    importProgress = DataImportProgress(stage = DataImportStage.PARSING)
                )
            }
            try {
                val finalProgress = cloudBackupManager.executeRestoreWithProgress(content, preview.strategy) { progress ->
                    _uiState.update { it.copy(importProgress = progress) }
                }
                _uiState.update {
                    it.copy(
                        importProgress = finalProgress,
                        restoreSuccessMessage = null
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Confirm restore failed", e)
                _uiState.update {
                    it.copy(
                        importProgress = DataImportProgress(
                            stage = DataImportStage.LOCAL_FAILED,
                            errorReason = e.message ?: e::class.java.simpleName
                        ),
                        restoreSuccessMessage = null
                    )
                }
            } finally {
                _uiState.update { 
                    it.copy(
                        isCloudSyncing = false,
                        pendingRestoreFileName = null,
                        pendingRestoreContent = null
                    ) 
                }
            }
        }
    }

    private fun retryImportCloudSync() {
        val current = _uiState.value.importProgress ?: return
        if (current.stage != DataImportStage.CLOUD_SYNC_FAILED) return
        val summary = current.summaryMessage
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    importProgress = DataImportProgress(
                        stage = DataImportStage.SYNCING_CLOUD,
                        summaryMessage = summary
                    )
                )
            }
            val outcome = realtimeSyncController.enqueueFullReconcileWithProgress(forceOverwriteShards = true) { syncProgress ->
                if (syncProgress.phase == FullReconcilePhase.UPLOADING || syncProgress.phase == FullReconcilePhase.RECONCILING) {
                    _uiState.update {
                        it.copy(
                            importProgress = DataImportProgress(
                                stage = DataImportStage.SYNCING_CLOUD,
                                completedItems = syncProgress.completedItems,
                                totalItems = syncProgress.totalItems,
                                summaryMessage = summary
                            )
                        )
                    }
                }
            }
            _uiState.update {
                it.copy(
                    importProgress = if (outcome.success) {
                        DataImportProgress(
                            stage = DataImportStage.SUCCESS,
                            completedItems = outcome.uploadedItems,
                            totalItems = outcome.totalItems,
                            summaryMessage = summary
                        )
                    } else {
                        DataImportProgress(
                            stage = DataImportStage.CLOUD_SYNC_FAILED,
                            completedItems = outcome.uploadedItems,
                            totalItems = outcome.totalItems,
                            summaryMessage = summary,
                            errorReason = outcome.errorMessage
                        )
                    }
                )
            }
        }
    }

    private fun dismissImportProgress() {
        val stage = _uiState.value.importProgress?.stage ?: return
        val isInProgress = stage == DataImportStage.PARSING ||
            stage == DataImportStage.WRITING_LOCAL ||
            stage == DataImportStage.SYNCING_CLOUD
        if (!isInProgress) {
            _uiState.update { it.copy(importProgress = null) }
        }
    }

    private fun cancelRestorePreview() {
        _uiState.update { 
            it.copy(
                restorePreview = null,
                pendingRestoreContent = null,
                pendingRestoreFileName = null
            ) 
        }
    }


    /**
     * 设置深色模式
     */
    private fun setDarkMode(option: DarkModeOption) {
        viewModelScope.launch {
            val value = when (option) {
                DarkModeOption.AUTO -> null
                DarkModeOption.LIGHT -> false
                DarkModeOption.DARK -> true
            }
            settingsRepository.setDarkMode(value)
        }
    }

    private fun setDarkModeStrategy(strategy: DarkModeStrategy) {
        viewModelScope.launch {
            val value = when (strategy) {
                DarkModeStrategy.FOLLOW_SYSTEM -> "system"
                DarkModeStrategy.SCHEDULED -> "scheduled"
            }
            settingsRepository.setDarkModeStrategy(value)
        }
    }

    private fun setDarkModeStartTime(time: String) {
        viewModelScope.launch {
            settingsRepository.setDarkModeStartTime(time)
        }
    }

    private fun setDarkModeEndTime(time: String) {
        viewModelScope.launch {
            settingsRepository.setDarkModeEndTime(time)
        }
    }

    /**
     * 设置动态颜色
     */
    private fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDynamicColorEnabled(enabled)
        }
    }

    /**
     * 设置主题色
     */
    private fun setThemeColor(colorArgb: Long?) {
        viewModelScope.launch {
            settingsRepository.setThemeColor(colorArgb)
        }
    }

    /**
     * 设置每日目标
     */
    private fun setDailyGoal(goal: Int) {
        viewModelScope.launch {
            settingsRepository.setDailyGoal(goal)
            _uiState.update { 
                it.copy(
                    showDailyGoalDialog = false,
                    toastMessage = application.getString(R.string.settings_toast_daily_goal_updated)
                ) 
            }
        }
    }

    /**
     * 设置每日语法目标
     */
    private fun setGrammarDailyGoal(goal: Int) {
        viewModelScope.launch {
            settingsRepository.setGrammarDailyGoal(goal)
            _uiState.update { 
                it.copy(
                    showGrammarDailyGoalDialog = false,
                    toastMessage = application.getString(R.string.settings_toast_daily_grammar_goal_updated)
                ) 
            }
        }
    }

    /**
     * 设置默认加餐单组数量
     */
    private fun setDefaultBonusBatchSize(size: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultBonusBatchSize(size)
            _uiState.update { it.copy(showBonusBatchSizeDialog = false) }
        }
    }

    /**
     * 设置开关控件风格
     */
    private fun setToggleStyle(style: com.jian.nemo.core.domain.repository.ToggleStyle) {
        viewModelScope.launch {
            settingsRepository.setToggleStyle(style)
        }
    }

    /**
     * 设置图标视觉风格
     */
    private fun setSettingIconStyle(style: com.jian.nemo.core.domain.repository.SettingIconStyle) {
        viewModelScope.launch {
            settingsRepository.setSettingIconStyle(style)
        }
    }

    /**
     * 设置桌面启动图标风格
     */
    private fun setAppIconStyle(style: com.jian.nemo.core.domain.repository.AppIconStyle) {
        switchIconJob?.cancel()
        switchIconJob = viewModelScope.launch {
            settingsRepository.setAppIconStyle(style)
            withContext(Dispatchers.IO) {
                com.jian.nemo.feature.settings.util.AppIconManager.switchIcon(application, style)
            }
        }
    }


    /**
     * 设置学习日重置时间
     */
    private fun setLearningDayResetHour(hour: Int) {
        viewModelScope.launch {
            settingsRepository.setLearningDayResetHour(hour)
            _uiState.update { it.copy(showLearningDayResetHourDialog = false) }
        }
    }

    /**
     * 设置是否开启新内容随机抽取
     */
    private fun setRandomNewContentEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRandomNewContentEnabled(enabled)
        }
    }

    private fun setLearningSteps(steps: String) {
        // Validate? For now simple
        viewModelScope.launch {
            settingsRepository.setLearningSteps(steps)
        }
    }

    private fun setRelearningSteps(steps: String) {
        viewModelScope.launch {
            settingsRepository.setRelearningSteps(steps)
        }
    }

    private fun setLearnAheadLimit(limit: Int) {
        viewModelScope.launch {
            settingsRepository.setLearnAheadLimit(limit)
        }
    }

    private fun setLeechThreshold(threshold: Int) {
        viewModelScope.launch {
            settingsRepository.setLeechThreshold(threshold.coerceAtLeast(1))
        }
    }

    private fun setLeechAction(action: String) {
        viewModelScope.launch {
            val normalized = if (action == "bury_today") "bury_today" else "skip"
            settingsRepository.setLeechAction(normalized)
        }
    }

    private fun updateLearningDisplaySettings(settings: LearningDisplaySettings) {
        val sanitized = settings.sanitized()
        _uiState.update { it.copy(learningDisplaySettings = sanitized) }
        viewModelScope.launch {
            settingsRepository.updateLearningDisplaySettings(sanitized)
        }
    }

    private fun resetLearningDisplaySettings() {
        val defaults = LearningDisplaySettings()
        _uiState.update { it.copy(learningDisplaySettings = defaults) }
        viewModelScope.launch {
            settingsRepository.resetLearningDisplaySettings()
        }
    }

    private fun saveAdvancedLearningSettings(
        learningSteps: String,
        relearningSteps: String,
        learnAheadLimit: Int,
        leechThreshold: Int,
        leechAction: String,
        targetRetention: Float,
        sessionBatchSize: Int = 20,
        maxDailyReviews: Int = 0,
        backlogNewItemStrategy: String = "taste"
    ) {
        viewModelScope.launch {
            settingsRepository.saveAdvancedLearningSettings(
                learningSteps,
                relearningSteps,
                learnAheadLimit,
                leechThreshold,
                leechAction,
                targetRetention,
                sessionBatchSize,
                maxDailyReviews,
                backlogNewItemStrategy
            )
            // 可选：在保存成功后给出一个小提示
            // updateStatusMessage("高级学习设置已保存", 3000)
        }
    }

    private fun setTtsSpeechRate(rate: Float) {
        pendingSpeechRate = rate
        _uiState.update { it.copy(ttsSpeechRate = rate) }
        speechRateSaveJob?.cancel()
        speechRateSaveJob = viewModelScope.launch {
            withContext(NonCancellable) {
                settingsRepository.setTtsSpeechRate(rate)
            }
        }
    }

    private fun setTtsPitch(pitch: Float) {
        pendingPitch = pitch
        _uiState.update { it.copy(ttsPitch = pitch) }
        pitchSaveJob?.cancel()
        pitchSaveJob = viewModelScope.launch {
            withContext(NonCancellable) {
                settingsRepository.setTtsPitch(pitch)
            }
        }
    }

    private fun setTtsVoiceName(voiceName: String) {
        _uiState.update {
            it.copy(
                ttsVoiceName = voiceName,
                showVoiceSelectionDialog = false
            )
        }
        viewModelScope.launch {
            settingsRepository.setTtsVoiceName(voiceName)
        }
    }

    private fun setTtsChineseVoiceName(voiceName: String) {
        _uiState.update {
            it.copy(
                ttsChineseVoiceName = voiceName,
                showChineseVoiceSelectionDialog = false
            )
        }
        viewModelScope.launch {
            settingsRepository.setTtsChineseVoiceName(voiceName)
        }
    }

    private fun previewTts(text: String) {
        previewJob?.cancel()
        val id = "preview-tts-jp-${++previewSeq}"
        activePreviewUtteranceId = id
        audioRepository.stop()
        _uiState.update {
            it.copy(
                previewAudioType = PreviewAudioType.JAPANESE,
                previewingVoiceName = null,
                previewingChineseVoiceName = null
            )
        }
        val selectedVoice = _uiState.value.ttsVoiceName
        if (!selectedVoice.isNullOrBlank()) {
            previewJob = viewModelScope.launch {
                audioRepository.previewVoice(selectedVoice, text, java.util.Locale.JAPAN, id = id)
            }
        } else {
            previewJob = null
            playTtsUseCase(text, "ja-JP", id)
        }
    }

    /**
     * 预览指定语音（不保存设置）
     */
    private fun previewVoiceWithName(voiceName: String, text: String, language: java.util.Locale = java.util.Locale.JAPAN) {
        previewJob?.cancel()
        val id = "preview-voice-${++previewSeq}"
        activePreviewUtteranceId = id
        audioRepository.stop()
        previewJob = viewModelScope.launch {
            if (language == java.util.Locale.CHINA) {
                _uiState.update {
                    it.copy(
                        previewingChineseVoiceName = voiceName,
                        previewingVoiceName = null,
                        previewAudioType = PreviewAudioType.CHINESE
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        previewingVoiceName = voiceName,
                        previewingChineseVoiceName = null,
                        previewAudioType = PreviewAudioType.JAPANESE
                    )
                }
            }
            audioRepository.previewVoice(voiceName, text, language, id = id)
        }
    }

    /**
     * 停止试听 TTS 播放
     */
    private fun stopPreviewTts() {
        previewJob?.cancel()
        previewJob = null
        activePreviewUtteranceId = null
        audioRepository.stop()
        _uiState.update {
            it.copy(
                previewingVoiceName = null,
                previewingChineseVoiceName = null,
                previewAudioType = PreviewAudioType.NONE
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (previewJob?.isActive == true || _uiState.value.previewAudioType != PreviewAudioType.NONE) {
            previewJob?.cancel()
            previewJob = null
            audioRepository.stop()
        }
    }

    /**
     * 重置所有学习进度
     */
    private fun resetProgress() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            when (val result = resetProgressUseCase()) {
                is com.jian.nemo.core.common.Result.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            toastMessage = application.getString(R.string.settings_toast_reset_progress_success)
                        )
                    }
                }
                is com.jian.nemo.core.common.Result.Error -> {
                    val errorMsg = result.exception.message?.takeIf { it.isNotBlank() }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            toastMessage = if (errorMsg != null) {
                                application.getString(R.string.settings_format_toast_reset_progress_failed, errorMsg)
                            } else {
                                application.getString(R.string.settings_toast_reset_progress_failed_unknown)
                            }
                        )
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            toastMessage = application.getString(R.string.settings_toast_reset_progress_failed_unknown)
                        )
                    }
                }
            }
        }
    }

    private fun repairData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            when (val result = repairDataUseCase()) {
                is com.jian.nemo.core.common.Result.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
                else -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }


}

private data class ThemeSettings(
    val darkMode: Boolean?,
    val dynamicColor: Boolean,
    val strategy: String,
    val startTime: String,
    val endTime: String,
    val themeColor: Long? = null
)

private data class GoalSettings(
    val dailyGoal: Int,
    val grammarDailyGoal: Int,
    val defaultBonusBatchSize: Int,
    val resetHour: Int,
    val isRandom: Boolean
)

data class Quintuple<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

private data class AdvancedSettings(
    val learningSteps: String,
    val relearningSteps: String,
    val learnAheadLimit: Int,
    val leechThreshold: Int,
    val leechAction: String,
    val targetRetention: Float,
    val sessionBatchSize: Int = 20,
    val maxDailyReviews: Int = 0,
    val backlogNewItemStrategy: String = "taste"
)


