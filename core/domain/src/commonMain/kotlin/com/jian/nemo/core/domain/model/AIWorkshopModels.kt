package com.jian.nemo.core.domain.model

import com.jian.nemo.core.common.util.DateTimeUtils

import kotlinx.serialization.Serializable

@Serializable
data class AIExercise(
    val id: Int = 0,
    val question: String,
    val type: String, // CN_TO_JP, JP_TO_CN
    val difficulty: String,
    val answer: String,
    val hints: List<String> = emptyList(),
    val createdAt: Long = DateTimeUtils.getCurrentCompensatedMillis()
)

@Serializable
data class AIGradeResult(
    val score: Int,
    val feedback: String,
    val is_correct: Boolean,
    val standard_answer: String? = null
)

data class AIExerciseHistory(
    val id: Int,
    val question: String,
    val type: String,
    val difficulty: String,
    val standardAnswer: String,
    val userAnswer: String,
    val score: Int,
    val feedback: String,
    val createdAt: Long,
    val grammarPoint: String? = null
)

@Serializable
data class AIReadingArticle(
    val title: String,
    val level: String,
    val contentRaw: String,
    val contentHtml: String = "",
    val translation: String,
    val vocabulary: List<ReadingVocabulary> = emptyList(),
    val questions: List<ReadingQuestion> = emptyList()
)

@Serializable
data class ReadingVocabulary(
    val word: String,
    val kana: String,
    val pos: String,
    val meaning: String
)

@Serializable
data class ReadingQuestion(
    val question: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String
)

@Serializable
data class AIWordTranslation(
    val word: String = "",
    val kana: String = "",
    val pos: String = "",
    val meaning: String = "",
    val note: String = ""
)
