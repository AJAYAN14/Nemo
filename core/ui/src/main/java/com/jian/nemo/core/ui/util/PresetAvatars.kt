package com.jian.nemo.core.ui.util

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jian.nemo.core.ui.R

object PresetAvatars {

    data class PresetAvatar(
        val id: String,
        @StringRes val nameRes: Int,
        @DrawableRes val drawableRes: Int
    )

    val presets = listOf(
        PresetAvatar("avatar_01", R.string.core_ui_preset_avatar_01, R.drawable.preset_avatar_01),
        PresetAvatar("avatar_02", R.string.core_ui_preset_avatar_02, R.drawable.preset_avatar_02),
        PresetAvatar("avatar_03", R.string.core_ui_preset_avatar_03, R.drawable.preset_avatar_03),
        PresetAvatar("avatar_04", R.string.core_ui_preset_avatar_04, R.drawable.preset_avatar_04),
        PresetAvatar("avatar_05", R.string.core_ui_preset_avatar_05, R.drawable.preset_avatar_05),
        PresetAvatar("avatar_06", R.string.core_ui_preset_avatar_06, R.drawable.preset_avatar_06),
        PresetAvatar("avatar_07", R.string.core_ui_preset_avatar_07, R.drawable.preset_avatar_07),
        PresetAvatar("avatar_08", R.string.core_ui_preset_avatar_08, R.drawable.preset_avatar_08),
        PresetAvatar("avatar_09", R.string.core_ui_preset_avatar_09, R.drawable.preset_avatar_09),
        PresetAvatar("avatar_10", R.string.core_ui_preset_avatar_10, R.drawable.preset_avatar_10),
        PresetAvatar("avatar_11", R.string.core_ui_preset_avatar_11, R.drawable.preset_avatar_11),
        PresetAvatar("avatar_12", R.string.core_ui_preset_avatar_12, R.drawable.preset_avatar_12)
    )

    fun getById(id: String): PresetAvatar? {
        return presets.find { it.id == id }
    }

    fun getRandom(): PresetAvatar {
        return presets.random()
    }

    fun getRecommendedForUser(username: String): PresetAvatar {
        val hash = username.hashCode()
        val index = kotlin.math.abs(hash) % presets.size
        return presets[index]
    }

    const val PRESET_PREFIX = "preset:"

    fun isPreset(path: String?): Boolean = path?.startsWith(PRESET_PREFIX) == true

    fun getPresetId(path: String?): String? {
        if (!isPreset(path)) return null
        return path?.removePrefix(PRESET_PREFIX)
    }

    fun createPresetPath(id: String): String = "$PRESET_PREFIX$id"
}

val PresetAvatars.PresetAvatar.name: String
    @Composable
    get() = stringResource(nameRes)

fun PresetAvatars.PresetAvatar.getName(context: Context): String = context.getString(nameRes)
