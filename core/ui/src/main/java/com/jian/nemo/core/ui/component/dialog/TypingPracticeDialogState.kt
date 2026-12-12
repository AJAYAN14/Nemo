package com.jian.nemo.core.ui.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.jian.nemo.core.domain.model.Word
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class FeedbackState {
    HIDDEN,
    CORRECT,
    INCORRECT
}

@Stable
class TypingPracticeDialogState(
    private val scope: CoroutineScope,
    private val onDismiss: () -> Unit
) {
    var kanaInput by mutableStateOf("")
        private set

    var kanjiInput by mutableStateOf("")
        private set

    var feedbackState by mutableStateOf(FeedbackState.HIDDEN)
        private set

    fun updateKanaInput(value: String) {
        kanaInput = value
        if (feedbackState == FeedbackState.INCORRECT) {
            feedbackState = FeedbackState.HIDDEN
        }
    }

    fun updateKanjiInput(value: String) {
        kanjiInput = value
        if (feedbackState == FeedbackState.INCORRECT) {
            feedbackState = FeedbackState.HIDDEN
        }
    }

    fun clear() {
        kanaInput = ""
        kanjiInput = ""
        feedbackState = FeedbackState.HIDDEN
    }

    fun validate(word: Word) {
        if (kanaInput.trim() == word.hiragana && kanjiInput.trim() == word.japanese) {
            feedbackState = FeedbackState.CORRECT
            scope.launch {
                delay(1500)
                onDismiss()
            }
        } else {
            feedbackState = FeedbackState.INCORRECT
        }
    }
}

@Composable
fun rememberTypingPracticeDialogState(
    onDismiss: () -> Unit,
    scope: CoroutineScope = rememberCoroutineScope()
): TypingPracticeDialogState {
    return remember(scope, onDismiss) {
        TypingPracticeDialogState(scope, onDismiss)
    }
}
