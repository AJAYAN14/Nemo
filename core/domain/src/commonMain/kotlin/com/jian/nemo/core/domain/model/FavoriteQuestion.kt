package com.jian.nemo.core.domain.model

import com.jian.nemo.core.common.util.DateTimeUtils

/**
 * 收藏题目领域模型
 */
data class FavoriteQuestion(
    val id: Int = 0,
    val grammarId: Int? = null,
    val jsonId: String? = null,
    val questionType: String,
    val questionText: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String? = null,
    val timestamp: Long = DateTimeUtils.getCurrentCompensatedMillis()
)
