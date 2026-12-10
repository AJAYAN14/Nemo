package com.jian.nemo.core.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.jian.nemo.core.common.Result
import com.jian.nemo.core.common.di.ApplicationScope
import com.jian.nemo.core.domain.repository.AuthRepository
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncLifecycleObserver @Inject constructor(
    @ApplicationContext private val context: Context,
    private val syncEngine: RealtimeSyncEngine,
    private val dictionarySyncManager: DictionarySyncManager,
    private val authRepository: dagger.Lazy<AuthRepository>,
    private val settingsRepository: SettingsRepository,
    @ApplicationScope private val externalScope: CoroutineScope
) : DefaultLifecycleObserver {

    @Volatile
    private var pendingAvatarNetworkCallback: ConnectivityManager.NetworkCallback? = null

    @Volatile
    private var pendingAccountVerifyNetworkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onStart(owner: LifecycleOwner) {
        externalScope.launch(Dispatchers.IO) {
            attemptOrScheduleAccountVerification()
            if (!dictionarySyncManager.isDictionaryReady()) {
                dictionarySyncManager.performDictionarySync(forceIncremental = true)
            }
            syncEngine.onForeground()
            attemptOrSchedulePendingAvatarSync()
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        unregisterPendingAvatarCallback()
        unregisterPendingAccountVerifyCallback()
        syncEngine.onBackground()
    }

    private suspend fun attemptOrScheduleAccountVerification() {
        if (isNetworkValidated()) {
            unregisterPendingAccountVerifyCallback()
            authRepository.get().verifyAccountStillExists()
            return
        }
        registerPendingAccountVerifyCallback()
    }

    private fun registerPendingAccountVerifyCallback() {
        if (pendingAccountVerifyNetworkCallback != null) return
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val validated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                if (!validated) return
                unregisterPendingAccountVerifyCallback()
                externalScope.launch(Dispatchers.IO) {
                    authRepository.get().verifyAccountStillExists()
                }
            }
        }
        if (runCatching { cm.registerDefaultNetworkCallback(callback) }.isSuccess) {
            pendingAccountVerifyNetworkCallback = callback
        }
    }

    private fun unregisterPendingAccountVerifyCallback() {
        val callback = pendingAccountVerifyNetworkCallback ?: return
        pendingAccountVerifyNetworkCallback = null
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching { cm.unregisterNetworkCallback(callback) }
    }

    private suspend fun attemptOrSchedulePendingAvatarSync() {
        val pending = settingsRepository.getPendingAvatarSyncPath()
        if (pending.isNullOrBlank()) {
            unregisterPendingAvatarCallback()
            return
        }
        if (isNetworkValidated()) {
            val result = authRepository.get().syncPendingAvatarIfNeeded()
            if (result is Result.Success) {
                unregisterPendingAvatarCallback()
                return
            }
        }
        registerPendingAvatarCallback()
    }

    private fun isNetworkValidated(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun registerPendingAvatarCallback() {
        if (pendingAvatarNetworkCallback != null) return
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val validated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                if (!validated) return
                externalScope.launch(Dispatchers.IO) {
                    val result = authRepository.get().syncPendingAvatarIfNeeded()
                    if (result is Result.Success && settingsRepository.getPendingAvatarSyncPath().isNullOrBlank()) {
                        unregisterPendingAvatarCallback()
                    }
                }
            }
        }
        if (runCatching { cm.registerDefaultNetworkCallback(callback) }.isSuccess) {
            pendingAvatarNetworkCallback = callback
        }
    }

    private fun unregisterPendingAvatarCallback() {
        val callback = pendingAvatarNetworkCallback ?: return
        pendingAvatarNetworkCallback = null
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching { cm.unregisterNetworkCallback(callback) }
    }
}
