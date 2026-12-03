package com.jian.nemo.core.domain.sync

import com.jian.nemo.core.domain.model.Grammar
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.core.domain.model.Word
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed interface RemoteStudyStateChange {
    data class WordStateChanged(
        val wordId: Int,
        val isCompletedOrUnavailable: Boolean,
        val updatedWord: Word
    ) : RemoteStudyStateChange

    data class GrammarStateChanged(
        val grammarId: Int,
        val isCompletedOrUnavailable: Boolean,
        val updatedGrammar: Grammar
    ) : RemoteStudyStateChange

    data class SessionUpdated(
        val mode: LearningMode,
        val isCleared: Boolean
    ) : RemoteStudyStateChange

    data object ProgressReset : RemoteStudyStateChange
}

@Singleton
class SyncEventBus @Inject constructor() {
    private val _events = MutableSharedFlow<RemoteStudyStateChange>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<RemoteStudyStateChange> = _events.asSharedFlow()

    fun emit(event: RemoteStudyStateChange) {
        _events.tryEmit(event)
    }
}
