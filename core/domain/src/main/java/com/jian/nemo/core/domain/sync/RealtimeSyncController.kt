package com.jian.nemo.core.domain.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class InitialSyncStatus {
    Idle,
    Syncing,
    Ready,
    Failed
}

enum class ForegroundSyncStatus {
    Idle,
    Syncing,
    Ready,
    Failed
}

enum class FullReconcilePhase {
    PREPARING,
    RECONCILING,
    UPLOADING,
    COMPLETED,
    FAILED
}

data class FullReconcileProgress(
    val phase: FullReconcilePhase,
    val completedItems: Int = 0,
    val totalItems: Int = 0,
    val errorMessage: String? = null
)

data class FullReconcileOutcome(
    val success: Boolean,
    val uploadedItems: Int = 0,
    val totalItems: Int = 0,
    val errorMessage: String? = null
)

sealed interface PreLogoutSyncResult {
    data object Ready : PreLogoutSyncResult
    data class PendingFailed(val pendingCount: Int) : PreLogoutSyncResult
}

interface RealtimeSyncController {
    val initialSyncStatusFlow: StateFlow<InitialSyncStatus>
    val foregroundSyncStatusFlow: StateFlow<ForegroundSyncStatus>
        get() = MutableStateFlow(ForegroundSyncStatus.Idle)
    suspend fun isInitialSyncCompletedForCurrentUser(): Boolean
    fun retryInitialSync()
    fun retryForegroundSync() {}
    suspend fun onAuthenticatedSession(userId: String, forceFullReconcile: Boolean = false)
    suspend fun onForeground()
    fun onBackground()
    suspend fun enqueueFullReconcile(forceOverwriteShards: Boolean = false)
    suspend fun enqueueFullReconcileWithProgress(
        forceOverwriteShards: Boolean = false,
        onProgress: (FullReconcileProgress) -> Unit = {}
    ): FullReconcileOutcome {
        enqueueFullReconcile(forceOverwriteShards)
        return FullReconcileOutcome(success = true)
    }
    suspend fun enqueueResetProgress()
    suspend fun stopAndClearOnLogout()
    suspend fun stopForLogoutPreservingLocalData() {}
    suspend fun flushPendingBeforeLogout(timeoutMs: Long = 5_000L): PreLogoutSyncResult = PreLogoutSyncResult.Ready
}
