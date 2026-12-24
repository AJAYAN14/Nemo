package com.jian.nemo.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "grammar_test_questions",
    indices = [
        Index(value = ["level"]),
        Index(value = ["target_grammar_id"])
    ]
)
data class GrammarTestQuestionEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "level")
    val level: String,
    @ColumnInfo(name = "target_grammar_id")
    val targetGrammarId: String,
    @ColumnInfo(name = "target_usage_index")
    val targetUsageIndex: Int = 0,
    @ColumnInfo(name = "type")
    val type: String = "CHOICE",
    @ColumnInfo(name = "question")
    val question: String,
    @ColumnInfo(name = "options_json")
    val optionsJson: String,
    @ColumnInfo(name = "correct_index")
    val correctIndex: Int,
    @ColumnInfo(name = "explanation")
    val explanation: String = "",
    @ColumnInfo(name = "is_delisted", defaultValue = "0")
    val isDelisted: Boolean = false
)
