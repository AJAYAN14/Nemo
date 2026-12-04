package com.jian.nemo.core.domain.repository

enum class DataImportStage {
    PARSING,
    WRITING_LOCAL,
    SYNCING_CLOUD,
    SUCCESS,
    LOCAL_FAILED,
    CLOUD_SYNC_FAILED
}

data class DataImportProgress(
    val stage: DataImportStage,
    val completedItems: Int = 0,
    val totalItems: Int = 0,
    val summaryMessage: String? = null,
    val errorReason: String? = null
)

interface DataExportRepository {
    /**
     * 导出数据到指定 URI (String format)
     * @return 是否成功
     */
    suspend fun exportDataToUri(uriString: String, isCompressed: Boolean = true): Boolean

    /**
     * 从指定 URI (String format) 导入数据
     * @return 导入结果描述 (Result message)
     */
    suspend fun importDataFromUri(uriString: String): String

    /**
     * 从指定 URI 导入数据并实时回报本地写库与云端同步进度
     */
    suspend fun importDataFromUriWithProgress(
        uriString: String,
        onProgress: (DataImportProgress) -> Unit
    ): DataImportProgress
}
