package com.jian.nemo.core.domain.sync

import kotlinx.coroutines.flow.StateFlow

enum class InitialSyncStatus {
    Idle,
    Syncing,
    Ready,
    Failed
}

interface RealtimeSyncController {
    val initialSyncStatusFlow: StateFlow<InitialSyncStatus>
    suspend fun isInitialSyncCompletedForCurrentUser(): Boolean
    fun retryInitialSync()
    suspend fun onAuthenticatedSession(userId: String, forceFullReconcile: Boolean = false)
    suspend fun onForeground()
    fun onBackground()
    suspend fun enqueueFullReconcile(forceOverwriteShards: Boolean = false)
    suspend fun enqueueResetProgress()
    suspend fun stopAndClearOnLogout()
}
