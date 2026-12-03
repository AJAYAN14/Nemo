package com.jian.nemo

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.jian.nemo.core.data.sync.RealtimeSyncEngine
import com.jian.nemo.core.data.sync.SyncLifecycleObserver
import com.jian.nemo.feature.settings.util.AppIconManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Nemo 2.0 的应用程序类
 * 负责在整个应用中启用 Hilt 依赖注入
 */
@HiltAndroidApp
class NemoApplication : Application() {

    @Inject
    lateinit var realtimeSyncEngine: RealtimeSyncEngine

    @Inject
    lateinit var syncLifecycleObserver: SyncLifecycleObserver

    override fun onCreate() {
        super.onCreate()
        AppIconManager.ensureValidIconEnabled(this)
        realtimeSyncEngine.startObservingSession()
        ProcessLifecycleOwner.get().lifecycle.addObserver(syncLifecycleObserver)
    }
}
