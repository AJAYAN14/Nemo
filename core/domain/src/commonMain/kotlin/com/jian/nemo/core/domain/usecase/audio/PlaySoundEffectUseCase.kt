package com.jian.nemo.core.domain.usecase.audio

import com.jian.nemo.core.domain.repository.AudioEffectType
import com.jian.nemo.core.domain.repository.AudioRepository
import com.jian.nemo.core.common.di.Inject

class PlaySoundEffectUseCase @Inject constructor(
    private val audioRepository: AudioRepository
) {
    operator fun invoke(type: AudioEffectType) {
        audioRepository.playSoundEffect(type)
    }
}
