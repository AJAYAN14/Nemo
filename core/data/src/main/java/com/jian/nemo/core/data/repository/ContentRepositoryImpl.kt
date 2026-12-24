package com.jian.nemo.core.data.repository

import android.util.Log
import com.jian.nemo.core.domain.repository.ContentRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import com.jian.nemo.core.domain.model.WordDto
import com.jian.nemo.core.domain.model.GrammarDto
import com.jian.nemo.core.domain.model.WordRelationDto
import com.jian.nemo.core.domain.model.RemoteGrammarTestQuestionDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 词库云更新：从 Supabase Storage 拉取 content_version 与 word/grammar JSON
 */
@Singleton
class ContentRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
    private val json: Json
) : ContentRepository {

    override suspend fun getRemoteContentVersion(): Int? = withContext(Dispatchers.IO) {
        try {
            // 从 sync_meta 表获取内容版本
            val meta = supabase.postgrest["sync_meta"]
                .select()
                .decodeSingleOrNull<ContentMetaDto>()
            meta?.contentVersion
        } catch (e: Exception) {
            Log.w(TAG, "getRemoteContentVersion failed: ${e.message}")
            null
        }
    }

    override suspend fun getRemoteQuestionBankVersion(): Int? = withContext(Dispatchers.IO) {
        try {
            val meta = supabase.postgrest["sync_meta"]
                .select()
                .decodeSingleOrNull<ContentMetaDto>()
            meta?.questionBankVersion
        } catch (e: Exception) {
            Log.w(TAG, "getRemoteQuestionBankVersion failed: ${e.message}")
            null
        }
    }

    override suspend fun downloadWordJson(level: String): String? = withContext(Dispatchers.IO) {
        try {
            val path = "word/$level.json"
            val url = supabase.storage.from(CONTENT_BUCKET).publicUrl(path)
            URL(url).openStream().use { it.readBytes().decodeToString() }
        } catch (e: Exception) {
            Log.w(TAG, "downloadWordJson($level) failed: ${e.message}")
            null
        }
    }

    override suspend fun downloadGrammarJson(level: String): String? = withContext(Dispatchers.IO) {
        try {
            val path = "grammar/$level.json"
            val url = supabase.storage.from(CONTENT_BUCKET).publicUrl(path)
            URL(url).openStream().use { it.readBytes().decodeToString() }
        } catch (e: Exception) {
            Log.w(TAG, "downloadGrammarJson($level) failed: ${e.message}")
            null
        }
    }

    override suspend fun fetchAllRemoteWords(): List<WordDto> = withContext(Dispatchers.IO) {
        val allWords = mutableListOf<WordDto>()
        var offset = 0L
        val pageSize = 1000L
        try {
            while (true) {
                val batch = supabase.postgrest["dictionary_words"]
                    .select(columns = Columns.ALL) {
                        order("id", Order.ASCENDING)
                        range(offset, offset + pageSize - 1)
                    }.decodeList<WordDto>()

                if (batch.isEmpty()) break

                allWords.addAll(batch)
                Log.d(TAG, "已拉取单词批次: ${batch.size} 条 (总计: ${allWords.size})")
                if (batch.size < pageSize) break
                offset += pageSize
            }
            allWords
        } catch (e: Exception) {
            Log.e(TAG, "fetchAllRemoteWords failed: ${e.message}", e)
            throw e
        }
    }

    override suspend fun fetchAllRemoteGrammars(): List<GrammarDto> = withContext(Dispatchers.IO) {
        val allGrammars = mutableListOf<GrammarDto>()
        var offset = 0L
        val pageSize = 1000L
        try {
            while (true) {
                val batch = supabase.postgrest["dictionary_grammars"]
                    .select(columns = Columns.ALL) {
                        order("id", Order.ASCENDING)
                        range(offset, offset + pageSize - 1)
                    }.decodeList<GrammarDto>()

                if (batch.isEmpty()) break
                allGrammars.addAll(batch)
                Log.d(TAG, "已拉取语法批次: ${batch.size} 条 (总计: ${allGrammars.size})")
                if (batch.size < pageSize) break
                offset += pageSize
            }
            allGrammars
        } catch (e: Exception) {
            Log.e(TAG, "fetchAllRemoteGrammars failed: ${e.message}", e)
            throw e
        }
    }

    override suspend fun fetchWordsModifiedSince(timestamp: String): List<WordDto> = withContext(Dispatchers.IO) {
        val allWords = mutableListOf<WordDto>()
        var offset = 0L
        val pageSize = 1000L
        try {
            while (true) {
                val batch = supabase.postgrest["dictionary_words"]
                    .select(columns = Columns.ALL) {
                        filter {
                            gt("updated_at", timestamp)
                        }
                        order("updated_at", Order.ASCENDING)
                        range(offset, offset + pageSize - 1)
                    }.decodeList<WordDto>()

                if (batch.isEmpty()) break
                allWords.addAll(batch)
                if (batch.size < pageSize) break
                offset += pageSize
            }
            allWords
        } catch (e: Exception) {
            Log.e(TAG, "fetchWordsModifiedSince failed: ${e.message}", e)
            throw e
        }
    }

    override suspend fun fetchGrammarsModifiedSince(timestamp: String): List<GrammarDto> = withContext(Dispatchers.IO) {
        val allGrammars = mutableListOf<GrammarDto>()
        var offset = 0L
        val pageSize = 1000L
        try {
            while (true) {
                val batch = supabase.postgrest["dictionary_grammars"]
                    .select(columns = Columns.ALL) {
                        filter {
                            gt("updated_at", timestamp)
                        }
                        order("updated_at", Order.ASCENDING)
                        range(offset, offset + pageSize - 1)
                    }.decodeList<GrammarDto>()

                if (batch.isEmpty()) break
                allGrammars.addAll(batch)
                if (batch.size < pageSize) break
                offset += pageSize
            }
            allGrammars
        } catch (e: Exception) {
            Log.e(TAG, "fetchGrammarsModifiedSince failed: ${e.message}", e)
            throw e
        }
    }
    override suspend fun fetchAllRemoteWordRelations(): List<WordRelationDto> = withContext(Dispatchers.IO) {
        try {
            var offset = 0
            val pageSize = 1000
            val allRelations = mutableListOf<WordRelationDto>()

            while (true) {
                val batch = supabase.postgrest["word_relations"]
                    .select {
                        range(offset.toLong(), (offset + pageSize - 1).toLong())
                    }.decodeList<WordRelationDto>()

                if (batch.isEmpty()) break
                allRelations.addAll(batch)
                if (batch.size < pageSize) break
                offset += pageSize
            }
            allRelations
        } catch (e: Exception) {
            Log.e(TAG, "fetchAllRemoteWordRelations failed: ${e.message}", e)
            throw e
        }
    }

    override suspend fun fetchWordRelationsModifiedSince(timestamp: String): List<WordRelationDto> = withContext(Dispatchers.IO) {
        try {
            var offset = 0
            val pageSize = 1000
            val allRelations = mutableListOf<WordRelationDto>()

            while (true) {
                val batch = supabase.postgrest["word_relations"]
                    .select {
                        filter { gt("created_at", timestamp) }
                        range(offset.toLong(), (offset + pageSize - 1).toLong())
                    }.decodeList<WordRelationDto>()

                if (batch.isEmpty()) break
                allRelations.addAll(batch)
                if (batch.size < pageSize) break
                offset += pageSize
            }
            allRelations
        } catch (e: Exception) {
            Log.e(TAG, "fetchWordRelationsModifiedSince failed: ${e.message}", e)
            throw e
        }
    }

    override suspend fun fetchAllRemoteGrammarTestQuestions(): List<RemoteGrammarTestQuestionDto> = withContext(Dispatchers.IO) {
        val allQuestions = mutableListOf<RemoteGrammarTestQuestionDto>()
        var offset = 0L
        val pageSize = 1000L
        try {
            while (true) {
                val batch = supabase.postgrest["grammar_test_questions"]
                    .select(columns = Columns.ALL) {
                        order("id", Order.ASCENDING)
                        range(offset, offset + pageSize - 1)
                    }.decodeList<RemoteGrammarTestQuestionDto>()

                if (batch.isEmpty()) break
                allQuestions.addAll(batch)
                Log.d(TAG, "已拉取语法测试题批次: ${batch.size} 条 (总计: ${allQuestions.size})")
                if (batch.size < pageSize) break
                offset += pageSize
            }
            allQuestions
        } catch (e: Exception) {
            Log.e(TAG, "fetchAllRemoteGrammarTestQuestions failed: ${e.message}", e)
            throw e
        }
    }

    override suspend fun fetchGrammarTestQuestionsModifiedSince(timestamp: String): List<RemoteGrammarTestQuestionDto> = withContext(Dispatchers.IO) {
        val allQuestions = mutableListOf<RemoteGrammarTestQuestionDto>()
        var offset = 0L
        val pageSize = 1000L
        try {
            while (true) {
                val batch = supabase.postgrest["grammar_test_questions"]
                    .select(columns = Columns.ALL) {
                        filter {
                            gt("updated_at", timestamp)
                        }
                        order("updated_at", Order.ASCENDING)
                        range(offset, offset + pageSize - 1)
                    }.decodeList<RemoteGrammarTestQuestionDto>()

                if (batch.isEmpty()) break
                allQuestions.addAll(batch)
                if (batch.size < pageSize) break
                offset += pageSize
            }
            allQuestions
        } catch (e: Exception) {
            Log.e(TAG, "fetchGrammarTestQuestionsModifiedSince failed: ${e.message}", e)
            throw e
        }
    }
    

    companion object {
        private const val TAG = "ContentRepository"
        const val CONTENT_BUCKET = "content"
        const val CONTENT_VERSION_FILE = "content_version.json"
    }
}

@Serializable
private data class ContentMetaDto(
    @SerialName("content_version") val contentVersion: Int,
    @SerialName("question_bank_version") val questionBankVersion: Int = 1
)
