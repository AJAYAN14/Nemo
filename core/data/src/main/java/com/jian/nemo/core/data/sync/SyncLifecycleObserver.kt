package com.jian.nemo.core.data.sync

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.jian.nemo.core.common.di.ApplicationScope
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncLifecycleObserver @Inject constructor(
    private val syncEngine: RealtimeSyncEngine,
    private val dictionarySyncManager: DictionarySyncManager,
    @ApplicationScope private val externalScope: CoroutineScope
) : DefaultLifecycleObserver {

    override fun onStart(owner: LifecycleOwner) {
        externalScope.launch(Dispatchers.IO) {
            if (!dictionarySyncManager.isDictionaryReady()) {
                dictionarySyncManager.performDictionarySync(forceIncremental = true)
            }
            syncEngine.onForeground()
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        syncEngine.onBackground()
    }
}
