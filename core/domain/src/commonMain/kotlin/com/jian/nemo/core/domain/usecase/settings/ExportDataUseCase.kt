package com.jian.nemo.core.domain.usecase.settings

import com.jian.nemo.core.domain.repository.DataExportRepository
import com.jian.nemo.core.common.di.Inject

/**
 * 导出数据 UseCase
 */
class ExportDataUseCase @Inject constructor(
    private val repository: DataExportRepository
) {
    suspend operator fun invoke(uri: String, isCompressed: Boolean = true): Boolean {
        return repository.exportDataToUri(uri, isCompressed)
    }
}
