package com.jian.nemo.core.domain.repository

interface AudioRepository {
    /**
     * TTS 状态事件流
     */
    val ttsEvents: kotlinx.coroutines.flow.Flow<TtsEvent>

    /**
     * 播放 TTS 音频
     * @param text 要朗读的文本
     * @param language 语言代码 (默认为日语)
     * @param id 唯一标识符 (可选)
     * @param speechRate 单次朗读临时语速覆盖，为空时使用全局设置语速
     */
    fun playTts(
        text: String,
        language: String = "ja-JP",
        id: String? = null,
        speechRate: Float? = null
    )

    /**
     * 播放例句 TTS (日语 + 中文连读)
     * @param japanese 日语文本
     * @param chinese 中文文本
     * @param id 唯一标识符
     */
    fun playExampleTts(japanese: String, chinese: String, id: String? = null)

    /**
     * 预热音效资源
     */
    fun preloadSoundEffects()

    /**
     * 播放音效
     */
    fun playSoundEffect(type: AudioEffectType)

    /**
     * 停止播放
     */
    fun stop()

    /**
     * 释放资源
     */
    fun release()

    /**
     * 获取可用语音列表 (日语)
     */
    suspend fun getAvailableVoices(): List<com.jian.nemo.core.domain.model.TtsVoice>

    /**
     * 获取可用语音列表 (中文)
     */
    suspend fun getAvailableChineseVoices(): List<com.jian.nemo.core.domain.model.TtsVoice>

    /**
     * 预览指定语音（不保存设置，仅临时切换并播放）
     */
    suspend fun previewVoice(
        voiceName: String,
        text: String,
        language: java.util.Locale = java.util.Locale.JAPAN,
        id: String? = null
    )
}

sealed interface TtsEvent {
    data class OnStart(val id: String) : TtsEvent
    data class OnDone(val id: String) : TtsEvent
    data class OnStop(val id: String, val isInterrupted: Boolean = true) : TtsEvent
    data class OnError(val id: String, val error: String? = null) : TtsEvent
    object GoogleTtsMissing : TtsEvent
}

enum class AudioEffectType {
    CORRECT,
    ERROR,
    FLIP,
    COMPLETE,
    GOOD,
    HARD,
    EASY,
    OTHER
}
