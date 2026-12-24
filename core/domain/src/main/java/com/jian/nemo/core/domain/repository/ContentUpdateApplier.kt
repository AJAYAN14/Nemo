package com.jian.nemo.core.domain.repository

import com.jian.nemo.core.domain.model.WordDto
import com.jian.nemo.core.domain.model.GrammarDto
import com.jian.nemo.core.domain.model.RemoteGrammarTestQuestionDto

/**
 * 将云端词库 JSON 合并到本地 DB（按等级）
 *
 * 单词：按 (level, japanese) 匹配则 UPDATE，否则 INSERT。
 * 语法：按 id REPLACE 主表并重写 usages/examples。
 */
interface ContentUpdateApplier {

    /**
     * 将指定等级的单词 JSON 合并到本地
     * @return 本等级更新/插入的条数，失败返回 null
     */
    suspend fun applyWordsFromJson(level: String, jsonString: String): Int?

    /**
     * 将指定等级的语法 JSON 合并到本地
     * @return 本等级更新/插入的条数，失败返回 null
     */
    suspend fun applyGrammarsFromJson(level: String, jsonString: String): Int?
    
    /**
     * [New] 批量应用从 Supabase 获取的单词 DTO
     * @param isFullSync 是否为全量同步。全量同步时会下架不在列表中的词条。
     */
    suspend fun applyAllWords(words: List<WordDto>, isFullSync: Boolean = false)

    /**
     * [New] 批量应用从 Supabase 获取的语法 DTO
     * @param isFullSync 是否为全量同步
     */
    suspend fun applyAllGrammars(grammars: List<GrammarDto>, isFullSync: Boolean = false)
    
    /**
     * [New] 批量应用从 Supabase 获取的相关词 DTO
     * @param isFullSync 是否为全量同步。全量同步时会先清空本地关联表。
     */
    suspend fun applyAllWordRelations(relations: List<com.jian.nemo.core.domain.model.WordRelationDto>, isFullSync: Boolean = false)

    /**
     * 批量应用从 Supabase 获取的语法测试题 DTO
     * @param isFullSync 是否为全量同步。全量同步时会下架不在列表中的题目。
     */
    suspend fun applyAllGrammarTestQuestions(questions: List<RemoteGrammarTestQuestionDto>, isFullSync: Boolean = false)
}
