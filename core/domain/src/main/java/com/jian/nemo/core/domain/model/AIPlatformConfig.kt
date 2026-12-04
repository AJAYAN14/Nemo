package com.jian.nemo.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * AI 服务商云端配置模型
 */
@Serializable
data class AIPlatformConfig(
    @SerialName("platform_id") val platformId: String,
    @SerialName("default_url") val defaultUrl: String = "",
    @SerialName("models") val models: List<String> = emptyList()
)
