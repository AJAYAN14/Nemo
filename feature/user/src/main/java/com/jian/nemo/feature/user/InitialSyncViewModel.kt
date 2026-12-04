package com.jian.nemo.feature.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.DictionarySyncStatus
import com.jian.nemo.core.domain.sync.InitialSyncStatus
import com.jian.nemo.core.domain.sync.RealtimeSyncController
import com.jian.nemo.core.domain.usecase.auth.GetUserFlowUseCase
import com.jian.nemo.core.domain.usecase.auth.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class InitialSyncStage {
    PREPARING_DICTIONARY,
    SYNCING_USER_DATA,
    FAILED_DICTIONARY,
    FAILED_USER_DATA,
    READY
}

data class InitialSyncUiState(
    val stage: InitialSyncStage = InitialSyncStage.PREPARING_DICTIONARY,
    val isLoggingOut: Boolean = false
)

@HiltViewModel
class InitialSyncViewModel @Inject constructor(
    private val dictionarySyncManager: DictionarySyncManager,
    private val realtimeSyncController: RealtimeSyncController,
    private val getUserFlowUseCase: GetUserFlowUseCase,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(InitialSyncUiState())
    val uiState: StateFlow<InitialSyncUiState> = _uiState.asStateFlow()

    init {
        ensurePipelineStarted()
        observeSyncStages()
    }

    private fun ensurePipelineStarted() {
        viewModelScope.launch {
            val dictReady = dictionarySyncManager.isDictionaryReady()
            val dictSyncing = dictionarySyncManager.isSyncingFlow.value
            val initialCompleted = realtimeSyncController.isInitialSyncCompletedForCurrentUser()
            val initialIdle = realtimeSyncController.initialSyncStatusFlow.value == InitialSyncStatus.Idle
            if ((!dictReady && !dictSyncing) || (!initialCompleted && initialIdle)) {
                realtimeSyncController.retryInitialSync()
            }
        }
    }

    private fun observeSyncStages() {
        viewModelScope.launch {
            combine(
                dictionarySyncManager.isDictionaryReadyFlow,
                dictionarySyncManager.syncStatusFlow,
                realtimeSyncController.initialSyncStatusFlow,
                getUserFlowUseCase()
            ) { isDictReady, dictStatus, initialStatus, user ->
                when {
                    !isDictReady && dictStatus == DictionarySyncStatus.Failed ->
                        InitialSyncStage.FAILED_DICTIONARY
                    !isDictReady ->
                        InitialSyncStage.PREPARING_DICTIONARY
                    user != null && initialStatus == InitialSyncStatus.Failed ->
                        InitialSyncStage.FAILED_USER_DATA
                    user != null -> {
                        val isCompleted = initialStatus == InitialSyncStatus.Ready ||
                            (initialStatus == InitialSyncStatus.Idle &&
                                realtimeSyncController.isInitialSyncCompletedForCurrentUser())
                        if (isCompleted) {
                            InitialSyncStage.READY
                        } else {
                            InitialSyncStage.SYNCING_USER_DATA
                        }
                    }
                    else ->
                        InitialSyncStage.PREPARING_DICTIONARY
                }
            }.collect { stage ->
                _uiState.update { it.copy(stage = stage) }
            }
        }
    }

    fun retry() {
        if (_uiState.value.isLoggingOut) return
        realtimeSyncController.retryInitialSync()
    }

    fun logout(onLoggedOut: () -> Unit) {
        if (_uiState.value.isLoggingOut) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true) }
            try {
                logoutUseCase()
                onLoggedOut()
            } finally {
                _uiState.update { it.copy(isLoggingOut = false) }
            }
        }
    }
}
