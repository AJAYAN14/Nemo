package com.jian.nemo.feature.learning.presentation.delegate

import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.core.domain.sync.RemoteStudyStateChange
import com.jian.nemo.core.domain.sync.SyncEventBus
import com.jian.nemo.feature.learning.domain.SrsIntervalPreview
import com.jian.nemo.feature.learning.presentation.LearningItem
import com.jian.nemo.feature.learning.presentation.LearningStatus
import com.jian.nemo.feature.learning.presentation.LearningUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class QueueRemovalResult<T>(
    val updatedList: List<T>,
    val updatedIndex: Int,
    val updatedCurrentItem: T?
)

object RemoteQueueReducer {
    fun <T> removeNonCurrentItem(
        list: List<T>,
        currentIndex: Int,
        removeIndex: Int
    ): QueueRemovalResult<T> {
        if (removeIndex !in list.indices || removeIndex == currentIndex) {
            return QueueRemovalResult(list, currentIndex, list.getOrNull(currentIndex))
        }
        val newList = list.toMutableList().apply { removeAt(removeIndex) }
        val newIndex = if (removeIndex < currentIndex) {
            (currentIndex - 1).coerceAtLeast(0)
        } else {
            currentIndex.coerceAtMost((newList.size - 1).coerceAtLeast(0))
        }
        return QueueRemovalResult(
            updatedList = newList,
            updatedIndex = newIndex,
            updatedCurrentItem = newList.getOrNull(newIndex)
        )
    }

    fun <T> replaceItemAt(
        list: List<T>,
        replaceIndex: Int,
        newItem: T
    ): List<T> {
        if (replaceIndex !in list.indices) return list
        return list.toMutableList().apply { set(replaceIndex, newItem) }
    }
}

class RemoteSyncDelegate(
    private val syncEventBus: SyncEventBus,
    private val uiStateFlow: StateFlow<LearningUiState>,
    private val sessionState: LearningSessionState,
    private val stateUpdater: StateUpdater,
    private val scope: CoroutineScope,
    private val undoDelegate: UndoDelegate,
    private val statsTimerDelegate: StatsTimerDelegate,
    private val queueNavigationDelegate: QueueNavigationDelegate,
    private val sessionLifecycleDelegate: SessionLifecycleDelegate,
    private val srsIntervalPreview: SrsIntervalPreview
) {
    fun start() {
        scope.launch {
            syncEventBus.events.collect { event ->
                if (stateUpdater.currentState.status == LearningStatus.Processing ||
                    stateUpdater.currentState.isNavigating
                ) {
                    uiStateFlow.first {
                        it.status != LearningStatus.Processing && !it.isNavigating
                    }
                }
                applyEvent(event)
            }
        }
    }

    private fun applyEvent(event: RemoteStudyStateChange) {
        val state = stateUpdater.currentState
        when (event) {
            is RemoteStudyStateChange.WordStateChanged -> {
                if (state.learningMode == LearningMode.Word &&
                    (state.status == LearningStatus.Learning || state.status == LearningStatus.Waiting)
                ) {
                    val idx = state.wordList.indexOfFirst { it.id == event.wordId }
                    if (idx >= 0) {
                        if (event.isCompletedOrUnavailable) {
                            sessionState.learningSteps.remove(event.wordId)
                            sessionState.learningDueTimes.remove(event.wordId)
                            undoDelegate.clearIfMatches(event.wordId)

                            if (idx == state.currentIndex) {
                                queueNavigationDelegate.removeCurrentAndMoveNext()
                            } else {
                                val reduced = RemoteQueueReducer.removeNonCurrentItem(
                                    list = state.wordList,
                                    currentIndex = state.currentIndex,
                                    removeIndex = idx
                                )
                                stateUpdater.update {
                                    it.copy(
                                        wordList = reduced.updatedList,
                                        currentIndex = reduced.updatedIndex,
                                        currentWord = reduced.updatedCurrentItem
                                    )
                                }
                                queueNavigationDelegate.updateQueueBadgeCounts()
                                queueNavigationDelegate.saveCurrentSessionState()
                            }
                        } else {
                            val updatedList = RemoteQueueReducer.replaceItemAt(
                                list = state.wordList,
                                replaceIndex = idx,
                                newItem = event.updatedWord
                            )
                            val isCurrent = idx == state.currentIndex
                            stateUpdater.update {
                                val nextWord = if (isCurrent) event.updatedWord else it.currentWord
                                val nextIntervals = if (isCurrent) {
                                    calculateRatingIntervals(
                                        LearningItem.WordItem(
                                            word = event.updatedWord,
                                            step = sessionState.learningSteps[event.wordId] ?: 0,
                                            dueTime = sessionState.learningDueTimes[event.wordId] ?: 0L
                                        ),
                                        srsIntervalPreview,
                                        sessionState
                                    )
                                } else {
                                    it.ratingIntervals
                                }
                                it.copy(
                                    wordList = updatedList,
                                    currentWord = nextWord,
                                    ratingIntervals = nextIntervals
                                )
                            }
                        }
                    }
                }
                statsTimerDelegate.syncTodayCounts()
            }

            is RemoteStudyStateChange.GrammarStateChanged -> {
                if (state.learningMode == LearningMode.Grammar &&
                    (state.status == LearningStatus.Learning || state.status == LearningStatus.Waiting)
                ) {
                    val idx = state.grammarList.indexOfFirst { it.id == event.grammarId }
                    if (idx >= 0) {
                        if (event.isCompletedOrUnavailable) {
                            sessionState.learningSteps.remove(event.grammarId)
                            sessionState.learningDueTimes.remove(event.grammarId)
                            undoDelegate.clearIfMatches(event.grammarId)

                            if (idx == state.currentGrammarIndex) {
                                queueNavigationDelegate.removeCurrentAndMoveNext()
                            } else {
                                val reduced = RemoteQueueReducer.removeNonCurrentItem(
                                    list = state.grammarList,
                                    currentIndex = state.currentGrammarIndex,
                                    removeIndex = idx
                                )
                                stateUpdater.update {
                                    it.copy(
                                        grammarList = reduced.updatedList,
                                        currentGrammarIndex = reduced.updatedIndex,
                                        currentGrammar = reduced.updatedCurrentItem
                                    )
                                }
                                queueNavigationDelegate.updateQueueBadgeCounts()
                                queueNavigationDelegate.saveCurrentSessionState()
                            }
                        } else {
                            val updatedList = RemoteQueueReducer.replaceItemAt(
                                list = state.grammarList,
                                replaceIndex = idx,
                                newItem = event.updatedGrammar
                            )
                            val isCurrent = idx == state.currentGrammarIndex
                            stateUpdater.update {
                                val nextGrammar = if (isCurrent) event.updatedGrammar else it.currentGrammar
                                val nextIntervals = if (isCurrent) {
                                    calculateRatingIntervals(
                                        LearningItem.GrammarItem(
                                            grammar = event.updatedGrammar,
                                            step = sessionState.learningSteps[event.grammarId] ?: 0,
                                            dueTime = sessionState.learningDueTimes[event.grammarId] ?: 0L
                                        ),
                                        srsIntervalPreview,
                                        sessionState
                                    )
                                } else {
                                    it.ratingIntervals
                                }
                                it.copy(
                                    grammarList = updatedList,
                                    currentGrammar = nextGrammar,
                                    ratingIntervals = nextIntervals
                                )
                            }
                        }
                    }
                }
                statsTimerDelegate.syncTodayCounts()
            }

            is RemoteStudyStateChange.SessionUpdated -> {
                if (state.learningMode == event.mode &&
                    (state.status == LearningStatus.Learning ||
                        state.status == LearningStatus.Waiting ||
                        state.status == LearningStatus.SessionCompleted)
                ) {
                    undoDelegate.clearSnapshots()
                    scope.launch {
                        sessionLifecycleDelegate.reloadFromRemoteSession(event.isCleared)
                    }
                }
                statsTimerDelegate.syncTodayCounts()
            }

            RemoteStudyStateChange.ProgressReset -> {
                undoDelegate.clearSnapshots()
                queueNavigationDelegate.clearSession()
                sessionState.learningSteps.clear()
                sessionState.learningDueTimes.clear()
                sessionState.requeuedItems.clear()
                if (state.status == LearningStatus.Learning ||
                    state.status == LearningStatus.Waiting ||
                    state.status == LearningStatus.SessionCompleted
                ) {
                    sessionLifecycleDelegate.handleStart()
                }
            }
        }
    }
}
