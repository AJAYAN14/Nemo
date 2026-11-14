package com.jian.nemo.core.domain.repository

import java.util.Locale

suspend fun AudioRepository.previewVoice(voiceName: String, text: String, language: Locale) {
    val tag = if (language == Locale.CHINA || language == Locale.CHINESE || language.language == "zh") "zh-CN" else "ja-JP"
    previewVoice(voiceName, text, tag)
}
