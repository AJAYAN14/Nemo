package com.jian.nemo.core.data.repository

import android.util.Log
import com.jian.nemo.core.data.local.dao.GrammarExampleDao
import com.jian.nemo.core.data.local.dao.GrammarUsageDao
import com.jian.nemo.core.data.local.dao.WordDao
import com.jian.nemo.core.data.util.toEntity
import com.jian.nemo.core.data.util.toGrammarEntity
import com.jian.nemo.core.data.util.toUsageEntities
import com.jian.nemo.core.data.util.toExampleEntities
import com.jian.nemo.core.data.local.dao.GrammarDao
import com.jian.nemo.core.data.local.dto.WordDto as LocalWordDto
import com.jian.nemo.core.data.local.dto.GrammarDto as LocalGrammarDto
import com.jian.nemo.core.domain.model.WordDto as NetworkWordDto
import com.jian.nemo.core.domain.model.GrammarDto as NetworkGrammarDto
import com.jian.nemo.core.domain.repository.ContentUpdateApplier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 将云端词库 JSON 合并到本地 DB
 *
 * 单词：按 (level, japanese) 匹配则 UPDATE 内容，否则 INSERT。
 * 语法：按 id REPLACE 主表，并重写该 grammar 的 usages/examples。
 */
@Singleton
class ContentUpdateApplierImpl @Inject constructor(
    private val wordDao: WordDao,
    private val grammarDao: GrammarDao,
    private val grammarUsageDao: GrammarUsageDao,
    private val grammarExampleDao: GrammarExampleDao,
    private val wordRelationDao: com.jian.nemo.core.data.local.dao.WordRelationDao,
    private val json: Json
) : ContentUpdateApplier {

    override suspend fun applyWordsFromJson(level: String, jsonString: String): Int? =
        withContext(Dispatchers.IO) {
            try {
                val dtos = json.decodeFromString<List<LocalWordDto>>(jsonString)
                var updated = 0
                val jsonRawIds = dtos.map { it.rawId } // 使用 rawId 作为唯一标识
                dtos.forEach { dto ->
                    val existing = wordDao.getWordByRawId(dto.rawId)
                    if (existing != null) {
                        val merged = existing.copy(
                            chinese = dto.chinese,
                            hiragana = dto.hiragana,
                            pos = dto.pos,
                            example1 = dto.examples.getOrNull(0)?.japanese,
                            gloss1 = dto.examples.getOrNull(0)?.chinese,
                            example2 = dto.examples.getOrNull(1)?.japanese,
                            gloss2 = dto.examples.getOrNull(1)?.chinese,
                            example3 = dto.examples.getOrNull(2)?.japanese,
                            gloss3 = dto.examples.getOrNull(2)?.chinese,
                            isDelisted = dto.delisted
                        )
                        wordDao.update(merged)
                        updated++
                    } else {
                        wordDao.insert(dto.toEntity())
                        updated++
                    }
                }

                // 【核心修复】标记在本等级下，但不在本次 JSON 中的词条为已下架 (Ghost Delisting)
                val delistedCount = wordDao.markMissingAsDelistedByRawId(level, jsonRawIds)
                Log.d(TAG, "applyWordsFromJson($level): $updated updated/inserted, $delistedCount ghost-delisted")
                updated
            } catch (e: Exception) {
                Log.e(TAG, "applyWordsFromJson($level) failed", e)
                null
            }
        }

    override suspend fun applyGrammarsFromJson(level: String, jsonString: String): Int? =
        withContext(Dispatchers.IO) {
            try {
                val dtos = json.decodeFromString<List<LocalGrammarDto>>(jsonString)
                var count = 0
                val jsonIntIds = mutableListOf<Int>()
                dtos.forEach { dto ->
                    val grammarEntity = dto.toGrammarEntity()
                    grammarDao.upsertAll(listOf(grammarEntity))
                    val grammarId = grammarEntity.id
                    jsonIntIds.add(grammarId)

                    grammarUsageDao.deleteByGrammarId(grammarId)
                    val usageEntities = dto.toUsageEntities()
                    val usageIds = grammarUsageDao.insertAll(usageEntities)
                    val exampleEntities = dto.toExampleEntities(usageIds)
                    grammarExampleDao.insertAll(exampleEntities)
                    count++
                }

                // 【核心修复】标记在本等级下，但不在本次 JSON 中的语法为已下架
                val delistedCount = grammarDao.markMissingAsDelisted(level, jsonIntIds)
                Log.d(TAG, "applyGrammarsFromJson($level): $count items, $delistedCount ghost-delisted")
                count
            } catch (e: Exception) {
                Log.e(TAG, "applyGrammarsFromJson($level) failed", e)
                null
            }
        }

    override suspend fun applyAllWords(words: List<NetworkWordDto>, isFullSync: Boolean) {
        withContext(Dispatchers.IO) {
            try {
                Log.i(TAG, "applyAllWords: processing ${words.size} words")
                // 采用分批插入策略
                words.chunked(500).forEach { batch ->
                    val entities = batch.map { it.toEntity() }
                    wordDao.upsertAll(entities)
                }
                
                // [MOD] 仅在全量更新后，标记本地存在但云端已消失的词条为已下架，防止遗留脏数据
                // 增量同步绝不能执行此操作，否则会导致未包含在本次增量包中的词条被误隐藏
                if (isFullSync) {
                    val remoteIds = words.map { it.id }
                    val delistedCount = wordDao.markAllMissingAsDelisted(remoteIds)
                    Log.i(TAG, "applyAllWords (FullSync): $delistedCount items marked as delisted.")
                } else {
                    Log.i(TAG, "applyAllWords (Incremental): ${words.size} items updated.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "applyAllWords failed", e)
                throw e
            }
        }
    }

    override suspend fun applyAllGrammars(grammars: List<NetworkGrammarDto>, isFullSync: Boolean) {
        withContext(Dispatchers.IO) {
            try {
                Log.i(TAG, "applyAllGrammars: processing ${grammars.size} grammars")
                grammars.forEach { dto ->
                    // 1. 插入主表 (Upsert)
                    val grammarEntity = dto.toGrammarEntity()
                    grammarDao.upsertAll(listOf(grammarEntity))
                    val grammarId = grammarEntity.id

                    // 2. 重写用法和例句 (先删后增，保证数据最新且不重复)
                    grammarUsageDao.deleteByGrammarId(grammarId)
                    val usageEntities = dto.toUsageEntities()
                    if (usageEntities.isNotEmpty()) {
                        val usageIds = grammarUsageDao.insertAll(usageEntities)
                        val exampleEntities = dto.toExampleEntities(usageIds)
                        if (exampleEntities.isNotEmpty()) {
                            grammarExampleDao.insertAll(exampleEntities)
                        }
                    }
                }
                // [MOD] 仅在全量更新后，标记本地存在但云端已消失的语法为已下架
                if (isFullSync) {
                    val remoteIds = grammars.map { it.id }
                    val delistedCount = grammarDao.markAllMissingAsDelisted(remoteIds)
                    Log.i(TAG, "applyAllGrammars (FullSync): $delistedCount items marked as delisted.")
                } else {
                    Log.i(TAG, "applyAllGrammars (Incremental): ${grammars.size} items updated.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "applyAllGrammars failed", e)
                throw e
            }
        }
    }
    
    override suspend fun applyAllWordRelations(relations: List<com.jian.nemo.core.domain.model.WordRelationDto>, isFullSync: Boolean) {
        withContext(Dispatchers.IO) {
            try {
                if (isFullSync) {
                    // 全量更新前先清空旧数据
                    wordRelationDao.deleteAll()
                    Log.i(TAG, "applyAllWordRelations (FullSync): Deleted all local word_relations.")
                }
                
                if (relations.isNotEmpty()) {
                    val entities = relations.map { it.toEntity() }
                    wordRelationDao.insertAll(entities)
                    Log.i(TAG, "applyAllWordRelations: Inserted/Replaced ${entities.size} items.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "applyAllWordRelations failed", e)
                throw e
            }
        }
    }
    companion object {
        private const val TAG = "ContentUpdateApplier"
    }
}
