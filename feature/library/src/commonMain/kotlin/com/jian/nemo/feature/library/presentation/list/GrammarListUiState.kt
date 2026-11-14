package com.jian.nemo.feature.library.presentation.list

import com.jian.nemo.core.domain.repository.GrammarPreloadItem

data class GrammarListUiState(
    val grammarsByLevel: Map<String, List<GrammarPreloadItem>> = emptyMap(),
    val allGrammars: List<GrammarPreloadItem> = emptyList(),
    val countsByLevel: Map<String, Int> = emptyMap(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val searchQuery: String = "",
    val filterState: StudyFilter = StudyFilter.ALL,
    val isRefreshing: Boolean = false,
    val syncMessage: String? = null
)
