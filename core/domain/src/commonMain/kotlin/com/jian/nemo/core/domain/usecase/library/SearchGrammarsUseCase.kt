package com.jian.nemo.core.domain.usecase.library

import com.jian.nemo.core.domain.model.Grammar
import com.jian.nemo.core.domain.repository.GrammarRepository
import kotlinx.coroutines.flow.Flow
import com.jian.nemo.core.common.di.Inject

class SearchGrammarsUseCase @Inject constructor(
    private val grammarRepository: GrammarRepository
) {
    operator fun invoke(query: String): Flow<List<Grammar>> {
        return grammarRepository.searchGrammars(query)
    }
}
