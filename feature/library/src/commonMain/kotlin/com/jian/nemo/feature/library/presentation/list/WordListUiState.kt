package com.jian.nemo.feature.library.presentation.list

import com.jian.nemo.core.domain.model.Word

enum class StudyFilter {
    ALL,      // 全部
    LEARNED,  // 已学
    UNLEARNED // 未学
}

data class WordListUiState(
    val isLoading: Boolean = true,
    val wordsByLevel: Map<String, List<Word>> = emptyMap(),
    val allWords: List<Word> = emptyList(),
    val countsByLevel: Map<String, Int> = emptyMap(),
    val error: String? = null,
    val searchQuery: String = "",
    val filterState: StudyFilter = StudyFilter.ALL,
    val isRefreshing: Boolean = false,
    val syncMessage: String? = null
)
