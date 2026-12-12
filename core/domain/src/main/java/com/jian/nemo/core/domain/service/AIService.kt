package com.jian.nemo.core.domain.service

import com.jian.nemo.core.domain.model.AIExercise
import com.jian.nemo.core.domain.model.AIGradeResult
import com.jian.nemo.core.domain.model.AIReadingArticle
import com.jian.nemo.core.domain.model.AIWordTranslation

/**
 * 语法专项出题与评分上下文
 */
data class AIGrammarContext(
    val name: String,
    val connection: String,
    val explanation: String,
    val subtype: String?,
    val notes: String?
)

/**
 * AI 内容生成与评测领域服务接口
 */
interface AIService {

    suspend fun generateExercise(
        platform: String,
        apiKey: String,
        baseUrl: String?,
        model: String,
        difficulty: String,
        grammarInfo: AIGrammarContext? = null,
        exerciseType: String = if (kotlin.random.Random.nextBoolean()) "CN_TO_JP" else "JP_TO_CN"
    ): Result<AIExercise>

    suspend fun gradeAnswer(
        platform: String,
        apiKey: String,
        baseUrl: String?,
        model: String,
        exercise: AIExercise,
        userAnswer: String,
        grammarInfo: AIGrammarContext? = null
    ): Result<AIGradeResult>

    suspend fun generateReadingArticle(
        platform: String,
        apiKey: String,
        baseUrl: String?,
        model: String,
        difficulty: String,
        theme: String
    ): Result<AIReadingArticle>

    suspend fun translateWordOrPhrase(
        platform: String,
        apiKey: String,
        baseUrl: String?,
        model: String,
        text: String,
        contextSentence: String
    ): Result<AIWordTranslation>
}
