package com.jian.nemo.core.data.repository

import com.jian.nemo.core.common.Result
import com.jian.nemo.core.data.local.dao.GrammarTestQuestionDao
import com.jian.nemo.core.data.local.entity.GrammarTestQuestionEntity
import com.jian.nemo.core.domain.model.GrammarQuestionType
import com.jian.nemo.core.domain.model.GrammarTestQuestion
import com.jian.nemo.core.domain.repository.GrammarTestRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject

class GrammarTestRepositoryImpl @Inject constructor(
    private val grammarTestQuestionDao: GrammarTestQuestionDao,
    private val json: Json
) : GrammarTestRepository {

    override suspend fun loadQuestionsByLevel(level: String): Result<List<GrammarTestQuestion>> {
        return withContext(Dispatchers.IO) {
            try {
                val entities = grammarTestQuestionDao.getActiveByLevel(level)
                val questions = entities.map { it.toDomainModel() }
                Result.Success(questions)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    private fun GrammarTestQuestionEntity.toDomainModel(): GrammarTestQuestion {
        val parsedOptions = runCatching {
            json.decodeFromString<List<String>>(optionsJson)
        }.getOrDefault(emptyList())
        val parsedType = runCatching {
            GrammarQuestionType.valueOf(type)
        }.getOrDefault(GrammarQuestionType.CHOICE)

        return GrammarTestQuestion(
            id = id,
            targetGrammarId = targetGrammarId,
            targetUsageIndex = targetUsageIndex,
            type = parsedType,
            question = question,
            options = parsedOptions,
            correctIndex = correctIndex,
            explanation = explanation
        )
    }
}
