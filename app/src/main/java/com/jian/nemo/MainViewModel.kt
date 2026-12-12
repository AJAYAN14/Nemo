package com.jian.nemo

import android.content.Context
import android.content.Intent
import android.util.Log
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jian.nemo.core.common.util.DownloadState
import com.jian.nemo.core.common.util.Downloader
import com.jian.nemo.core.domain.model.AppNotification
import com.jian.nemo.core.domain.model.AppUpdateConfig
import com.jian.nemo.core.domain.model.AppVersionInfo
import com.jian.nemo.core.domain.repository.ConfigRepository
import com.jian.nemo.core.domain.repository.NotificationRepository
import com.jian.nemo.core.domain.repository.AudioRepository
import com.jian.nemo.core.domain.repository.AuthRepository
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.model.User
import com.jian.nemo.core.domain.repository.TtsEvent
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.domain.sync.RealtimeSyncController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val configRepository: ConfigRepository,
    private val notificationRepository: NotificationRepository,
    private val authRepository: AuthRepository,
    private val dictionarySyncManager: DictionarySyncManager,
    private val realtimeSyncController: RealtimeSyncController,
    private val downloader: Downloader,
    private val audioRepository: AudioRepository,
    private val settingsRepository: SettingsRepository,
    private val appVersionInfo: AppVersionInfo,
    @ApplicationContext private val context: Context
) : ViewModel() {

    companion object {
        private const val TAG = "MainViewModel"
    }

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val isSessionResolved: StateFlow<Boolean> = authRepository.isSessionResolved

    val themeState: StateFlow<ThemeState> = combine(
        settingsRepository.isDarkModeFlow,
        settingsRepository.darkModeStrategyFlow,
        settingsRepository.darkModeStartTimeFlow,
        settingsRepository.darkModeEndTimeFlow,
        settingsRepository.themeColorFlow,
        settingsRepository.settingIconStyleFlow
    ) { args: Array<Any?> ->
        ThemeState(
            isDarkMode = args[0] as? Boolean,
            strategy = (args[1] as? String) ?: "system",
            startTime = (args[2] as? String) ?: "22:00",
            endTime = (args[3] as? String) ?: "07:00",
            themeColor = args[4] as? Long,
            settingIconStyle = (args[5] as? SettingIconStyle) ?: SettingIconStyle.VIBRANT_SOLID
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ThemeState()
    )

    private val _updateCheckEvents = kotlinx.coroutines.channels.Channel<UpdateCheckEvent>(kotlinx.coroutines.channels.Channel.BUFFERED)
    val updateCheckEvents = _updateCheckEvents.receiveAsFlow()

    init {
        audioRepository.preloadSoundEffects()

        viewModelScope.launch {
            authRepository.getUserFlow().collect { user ->
                _uiState.update { it.copy(currentUser = user) }
            }
        }

        viewModelScope.launch {
            audioRepository.ttsEvents.collect { event ->
                if (event is TtsEvent.GoogleTtsMissing) {
                    _uiState.update { it.copy(showGoogleTtsDialog = true) }
                }
            }
        }

        viewModelScope.launch {
            try {
                configRepository.getAIPlatformConfigs(forceRefresh = false)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to preload AI platform configs", e)
            }
        }

        viewModelScope.launch {
            var hasUpdate = false
            try {
                val checkOnStartup = settingsRepository.checkUpdateOnStartupFlow.first()
                if (checkOnStartup) {
                    val config = configRepository.getUpdateConfig(forceRefresh = false)
                    if (config != null && config.versionCode > appVersionInfo.versionCode) {
                        hasUpdate = true
                        _uiState.update { it.copy(updateConfig = config) }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read startup update check setting", e)
            }
            if (!hasUpdate) {
                loadActiveNotification()
            }
        }
    }

    fun checkUpdate(currentVersionCode: Int = appVersionInfo.versionCode, isManual: Boolean = false) {
        viewModelScope.launch {
            try {
                val config = configRepository.getUpdateConfig(forceRefresh = isManual)
                if (config != null && config.versionCode > currentVersionCode) {
                    _uiState.update { it.copy(updateConfig = config) }
                } else if (isManual) {
                    _updateCheckEvents.send(UpdateCheckEvent.NoUpdateAvailable)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (isManual) {
                    _updateCheckEvents.send(UpdateCheckEvent.Error(e.message ?: context.getString(R.string.app_update_error_check_failed)))
                }
            }
        }
    }

    fun startDownload(context: Context) {
        val config = _uiState.value.updateConfig ?: return
        if (_uiState.value.isDownloading) return

        val targetFile = File(context.cacheDir, "nemo2_update_${config.versionCode}.apk")

        if (targetFile.exists() && _uiState.value.isDownloaded) {
            installApk(context, targetFile)
            return
        }

        // 立即切换为下载中状态，消除界面响应延迟与假死感
        _uiState.update {
            it.copy(
                isDownloading = true,
                isDownloaded = false,
                downloadProgress = 0f
            )
        }

        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                // Show initial notification
                com.jian.nemo.util.NotificationHelper.showProgress(appContext, 0)

                var lastNotifyTime = 0L
                var lastNotifyProgress = 0

                downloader.download(config.downloadUrl, targetFile).collect { state ->
                    when (state) {
                        is DownloadState.Downloading -> {
                            val progress = (state.progress * 100).toInt()
                            val now = System.currentTimeMillis()

                            // 通知栏节流保护：避免高频跨进程 IPC 阻塞主线程引发 UI 丢帧
                            if (progress - lastNotifyProgress >= 5 || (now - lastNotifyTime >= 500L && progress > lastNotifyProgress)) {
                                lastNotifyProgress = progress
                                lastNotifyTime = now
                                com.jian.nemo.util.NotificationHelper.showProgress(appContext, progress)
                            }

                            _uiState.update {
                                it.copy(
                                    isDownloading = true,
                                    downloadProgress = state.progress
                                )
                            }
                        }
                        is DownloadState.Success -> {
                            com.jian.nemo.util.NotificationHelper.showSuccess(appContext, state.file)

                            _uiState.update {
                                it.copy(
                                    isDownloading = false,
                                    isDownloaded = true,
                                    downloadProgress = 1f,
                                    apkFile = state.file
                                )
                            }
                            installApk(appContext, state.file)
                        }
                        is DownloadState.Failed -> {
                            com.jian.nemo.util.NotificationHelper.cancel(appContext)
                            _uiState.update {
                                it.copy(
                                    isDownloading = false,
                                    downloadProgress = 0f
                                )
                            }
                            val errorMessage = state.error?.message ?: context.getString(R.string.app_update_error_unknown)
                            _updateCheckEvents.send(UpdateCheckEvent.Error(context.getString(R.string.app_update_error_download_failed, errorMessage)))
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("MainViewModel", "下载更新异常", e)
                com.jian.nemo.util.NotificationHelper.cancel(appContext)
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 0f
                    )
                }
                _updateCheckEvents.send(UpdateCheckEvent.Error(context.getString(R.string.app_update_error_download_exception, e.message ?: "")))
            }
        }
    }

    fun downloadGoogleTts(context: Context) {
        val url = "http://lc-1fRZPgwY.cn-n1.lcfile.com/YEnJ98iak3w41gVUgxaiGEWXVkrVTHCa/Google%E8%AF%AD%E9%9F%B3%E8%AF%86%E5%88%AB%E5%92%8C%E8%AF%AD%E9%9F%B3%E5%90%88%E6%88%90.apk"
        val targetFile = File(context.cacheDir, "google_tts.apk")

        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                // Show initial notification
                com.jian.nemo.util.NotificationHelper.showProgress(appContext, 0, context.getString(R.string.app_update_notification_tts_downloading))

                downloader.download(url, targetFile).collect { state ->
                    when (state) {
                        is DownloadState.Downloading -> {
                            val progress = (state.progress * 100).toInt()
                            com.jian.nemo.util.NotificationHelper.showProgress(appContext, progress, context.getString(R.string.app_update_notification_tts_downloading))

                            _uiState.update {
                                it.copy(
                                    isDownloadingGoogleTts = true,
                                    googleTtsDownloadProgress = state.progress
                                )
                            }
                        }
                        is DownloadState.Success -> {
                            com.jian.nemo.util.NotificationHelper.showSuccess(
                                appContext,
                                state.file,
                                context.getString(R.string.app_update_notification_tts_success_title),
                                context.getString(R.string.app_notification_click_to_install)
                            )

                            _uiState.update {
                                it.copy(
                                    isDownloadingGoogleTts = false,
                                    googleTtsDownloadProgress = 1f
                                )
                            }
                            installApk(appContext, state.file)
                            dismissGoogleTtsDialog()
                        }
                        is DownloadState.Failed -> {
                            com.jian.nemo.util.NotificationHelper.cancel(appContext)
                            _uiState.update { it.copy(isDownloadingGoogleTts = false) }
                            val errorMessage = state.error?.message ?: context.getString(R.string.app_update_error_unknown)
                            _updateCheckEvents.send(UpdateCheckEvent.Error(context.getString(R.string.app_update_error_download_failed, errorMessage)))
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("MainViewModel", "下载 Google TTS 异常", e)
                com.jian.nemo.util.NotificationHelper.cancel(appContext)
                _uiState.update { it.copy(isDownloadingGoogleTts = false) }
                _updateCheckEvents.send(UpdateCheckEvent.Error(context.getString(R.string.app_update_error_download_exception, e.message ?: "")))
            }
        }
    }

    fun installApk(context: Context, file: File? = _uiState.value.apkFile) {
        if (file == null || !file.exists()) {
            viewModelScope.launch {
                _updateCheckEvents.send(UpdateCheckEvent.Error(context.getString(R.string.app_update_error_file_not_found)))
            }
            return
        }

        val appContext = context.applicationContext
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                val uri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
                } else {
                    Uri.fromFile(file)
                }
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        } catch (e: Exception) {
            Log.e("MainViewModel", "安装过程捕获到异常", e)
            viewModelScope.launch {
                _updateCheckEvents.send(UpdateCheckEvent.Error(context.getString(R.string.app_update_error_install_failed, e.message ?: "")))
            }
        }
    }

    fun dismissUpdate() {
        _uiState.update { it.copy(updateConfig = null) }
    }

    fun dismissGoogleTtsDialog() {
        _uiState.update { it.copy(showGoogleTtsDialog = false) }
    }

    private suspend fun loadActiveNotification() {
        try {
            val notification = notificationRepository.getActiveNotification()
            _uiState.update { it.copy(activeNotification = notification) }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch active notification", e)
        }
    }

    fun dismissNotification(id: String) {
        viewModelScope.launch {
            notificationRepository.dismiss(id)
            _uiState.update { it.copy(activeNotification = null) }
        }
    }

    suspend fun shouldRequireInitialSync(): Boolean {
        if (!dictionarySyncManager.isDictionaryReady()) return true
        return !realtimeSyncController.isInitialSyncCompletedForCurrentUser()
    }
}

data class ThemeState(
    val isDarkMode: Boolean? = null,
    val strategy: String = "system",
    val startTime: String = "22:00",
    val endTime: String = "07:00",
    val themeColor: Long? = null,
    val settingIconStyle: SettingIconStyle = SettingIconStyle.VIBRANT_SOLID
)

data class MainUiState(
    val updateConfig: AppUpdateConfig? = null,
    val isDownloading: Boolean = false,
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0f,
    val apkFile: File? = null,
    val showGoogleTtsDialog: Boolean = false,
    val isDownloadingGoogleTts: Boolean = false,
    val googleTtsDownloadProgress: Float = 0f,
    val currentUser: User? = null,
    val activeNotification: AppNotification? = null
)

sealed interface UpdateCheckEvent {
    data object NoUpdateAvailable : UpdateCheckEvent
    data class Error(val message: String) : UpdateCheckEvent
}
