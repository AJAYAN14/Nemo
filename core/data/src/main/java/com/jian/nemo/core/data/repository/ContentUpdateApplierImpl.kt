package com.jian.nemo.core.data.repository

import android.util.Log
import androidx.room.withTransaction
import com.jian.nemo.core.data.local.NemoDatabase
import com.jian.nemo.core.data.local.dao.GrammarExampleDao
import com.jian.nemo.core.data.local.dao.GrammarUsageDao
import com.jian.nemo.core.data.local.dao.WordDao
import com.jian.nemo.core.data.util.toEntity
import com.jian.nemo.core.data.util.toGrammarEntity
import com.jian.nemo.core.data.util.toUsageEntities
import com.jian.nemo.core.data.util.toExampleEntities
import com.jian.nemo.core.data.local.dao.GrammarDao
import com.jian.nemo.core.data.local.dao.GrammarTestQuestionDao
import com.jian.nemo.core.data.local.entity.GrammarTestQuestionEntity
import com.jian.nemo.core.data.local.dto.WordDto as LocalWordDto
import com.jian.nemo.core.data.local.dto.GrammarDto as LocalGrammarDto
import com.jian.nemo.core.domain.model.WordDto as NetworkWordDto
import com.jian.nemo.core.domain.model.GrammarDto as NetworkGrammarDto
import com.jian.nemo.core.domain.model.RemoteGrammarTestQuestionDto
import com.jian.nemo.core.domain.repository.ContentUpdateApplier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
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
    private val database: NemoDatabase,
    private val wordDao: WordDao,
    private val grammarDao: GrammarDao,
    private val grammarUsageDao: GrammarUsageDao,
    private val grammarExampleDao: GrammarExampleDao,
    private val wordRelationDao: com.jian.nemo.core.data.local.dao.WordRelationDao,
    private val grammarTestQuestionDao: GrammarTestQuestionDao,
    private val json: Json
) : ContentUpdateApplier {

    override suspend fun applyWordsFromJson(level: String, jsonString: String): Int? =
        withContext(Dispatchers.IO) {
            try {
                val dtos = json.decodeFromString<List<LocalWordDto>>(jsonString)
                val remoteRawIdSet = dtos.mapTo(HashSet(dtos.size)) { it.rawId }
                var updated = 0
                var delistedCount = 0
                database.withTransaction {
                    val existingByRawId = wordDao.getAllWordsSync().associateBy { it.rawId }
                    dtos.forEach { dto ->
                        val existing = existingByRawId[dto.rawId]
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

                    val missingIds = wordDao.getActiveIdAndRawIdsByLevel(level)
                        .filter { it.rawId !in remoteRawIdSet }
                        .map { it.id }
                    delistedCount = delistWordsInChunks(missingIds)
                }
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
                val jsonIdSet = HashSet<Int>(dtos.size)
                var delistedCount = 0
                database.withTransaction {
                    dtos.forEach { dto ->
                        val grammarEntity = dto.toGrammarEntity()
                        grammarDao.upsertAll(listOf(grammarEntity))
                        val grammarId = grammarEntity.id
                        jsonIdSet.add(grammarId)

                        grammarUsageDao.deleteByGrammarId(grammarId)
                        val usageEntities = dto.toUsageEntities()
                        val usageIds = grammarUsageDao.insertAll(usageEntities)
                        val exampleEntities = dto.toExampleEntities(usageIds)
                        grammarExampleDao.insertAll(exampleEntities)
                        count++
                    }

                    val missingIds = grammarDao.getActiveGrammarIdsByLevel(level)
                        .filter { it !in jsonIdSet }
                    delistedCount = delistGrammarsInChunks(missingIds)
                }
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
                var delistedCount = 0
                database.withTransaction {
                    words.chunked(BATCH_WRITE_SIZE).forEach { batch ->
                        val entities = batch.map { it.toEntity() }
                        wordDao.upsertAll(entities)
                    }

                    if (isFullSync) {
                        val remoteIdSet = words.mapTo(HashSet(words.size)) { it.id }
                        val missingIds = wordDao.getActiveWordIds().filter { it !in remoteIdSet }
                        delistedCount = delistWordsInChunks(missingIds)
                    }
                }
                if (isFullSync) {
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
                var delistedCount = 0
                database.withTransaction {
                    grammars.chunked(BATCH_WRITE_SIZE).forEach { batch ->
                        grammarDao.upsertAll(batch.map { it.toGrammarEntity() })
                    }
                    grammars.forEach { dto ->
                        val grammarEntity = dto.toGrammarEntity()
                        val grammarId = grammarEntity.id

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
                    if (isFullSync) {
                        val remoteIdSet = grammars.mapTo(HashSet(grammars.size)) { it.id }
                        val missingIds = grammarDao.getActiveGrammarIds().filter { it !in remoteIdSet }
                        delistedCount = delistGrammarsInChunks(missingIds)
                    }
                }
                if (isFullSync) {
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
                database.withTransaction {
                    if (isFullSync) {
                        wordRelationDao.deleteAll()
                        Log.i(TAG, "applyAllWordRelations (FullSync): Deleted all local word_relations.")
                    }

                    if (relations.isNotEmpty()) {
                        relations.chunked(BATCH_WRITE_SIZE).forEach { chunk ->
                            wordRelationDao.insertAll(chunk.map { it.toEntity() })
                        }
                        Log.i(TAG, "applyAllWordRelations: Inserted/Replaced ${relations.size} items.")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "applyAllWordRelations failed", e)
                throw e
            }
        }
    }

    override suspend fun applyAllGrammarTestQuestions(questions: List<RemoteGrammarTestQuestionDto>, isFullSync: Boolean) {
        withContext(Dispatchers.IO) {
            try {
                Log.i(TAG, "applyAllGrammarTestQuestions: processing ${questions.size} questions")
                var delistedCount = 0
                database.withTransaction {
                    questions.chunked(BATCH_WRITE_SIZE).forEach { batch ->
                        val entities = batch.map { dto ->
                            GrammarTestQuestionEntity(
                                id = dto.id,
                                level = dto.level,
                                targetGrammarId = dto.targetGrammarId,
                                targetUsageIndex = dto.targetUsageIndex,
                                type = dto.type,
                                question = dto.question,
                                optionsJson = json.encodeToString(dto.options),
                                correctIndex = dto.correctIndex,
                                explanation = dto.explanation,
                                isDelisted = dto.isDelisted
                            )
                        }
                        grammarTestQuestionDao.upsertAll(entities)
                    }

                    if (isFullSync) {
                        val remoteIdSet = questions.mapTo(HashSet(questions.size)) { it.id }
                        val missingIds = grammarTestQuestionDao.getActiveIds().filter { it !in remoteIdSet }
                        delistedCount = delistGrammarQuestionsInChunks(missingIds)
                    }
                }
                if (isFullSync) {
                    Log.i(TAG, "applyAllGrammarTestQuestions (FullSync): $delistedCount items marked as delisted.")
                } else {
                    Log.i(TAG, "applyAllGrammarTestQuestions (Incremental): ${questions.size} items updated.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "applyAllGrammarTestQuestions failed", e)
                throw e
            }
        }
    }

    private suspend fun delistWordsInChunks(ids: List<Int>): Int {
        if (ids.isEmpty()) return 0
        var total = 0
        ids.chunked(SQLITE_IN_CHUNK_SIZE).forEach { chunk ->
            total += wordDao.markAsDelisted(chunk)
        }
        return total
    }

    private suspend fun delistGrammarsInChunks(ids: List<Int>): Int {
        if (ids.isEmpty()) return 0
        var total = 0
        ids.chunked(SQLITE_IN_CHUNK_SIZE).forEach { chunk ->
            total += grammarDao.markAsDelisted(chunk)
        }
        return total
    }

    private suspend fun delistGrammarQuestionsInChunks(ids: List<String>): Int {
        if (ids.isEmpty()) return 0
        var total = 0
        ids.chunked(SQLITE_IN_CHUNK_SIZE).forEach { chunk ->
            total += grammarTestQuestionDao.markAsDelisted(chunk)
        }
        return total
    }

    companion object {
        private const val TAG = "ContentUpdateApplier"
        private const val BATCH_WRITE_SIZE = 500
        private const val SQLITE_IN_CHUNK_SIZE = 500
    }
}
