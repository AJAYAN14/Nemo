package com.jian.nemo.core.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import com.jian.nemo.core.ui.R
import com.jian.nemo.core.designsystem.theme.UiPalette

/**
 * 可复用的头像组件
 * 支持图片头像和基于用户名的文字头像
 *
 * @param username 用户名，用于生成文字头像
 * @param avatarPath 头像图片路径，如果为空则显示文字头像
 * @param size 头像大小
 * @param borderWidth 边框宽度，默认为0
 * @param borderColor 边框颜色
 * @param padding 头像与边框之间的内边距
 * @param useGradientBorder 是否使用渐变色边框
 * @param shape 头像形状，默认为圆形
 * @param modifier 修饰符
 */
@Composable
fun AvatarImage(
    username: String,
    avatarPath: String? = null,
    size: Dp = 48.dp,
    borderWidth: Dp = 0.dp,
    borderColor: Color = Color.Transparent,
    padding: Dp = 0.dp,
    useGradientBorder: Boolean = false,
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val fallbackPreset = remember(username) {
        com.jian.nemo.core.ui.util.PresetAvatars.getRecommendedForUser(username)
    }

    val presetAvatar = remember(avatarPath) {
        com.jian.nemo.core.ui.util.PresetAvatars.getPresetId(avatarPath)?.let {
            com.jian.nemo.core.ui.util.PresetAvatars.getById(it)
        }
    }

    val isImageAvatar = !avatarPath.isNullOrEmpty() && !com.jian.nemo.core.ui.util.PresetAvatars.isPreset(avatarPath)

    val gradientColors = remember {
        UiPalette.AvatarGlowGradient
    }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (useGradientBorder && borderWidth > 0.dp) {
                    Modifier.drawBehind {
                        val borderWidthPx = borderWidth.toPx()
                        val radius = size.toPx() / 2f
                        val center = Offset(radius, radius)

                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = gradientColors,
                                center = center
                            ),
                            radius = radius - borderWidthPx / 2f,
                            style = Stroke(width = borderWidthPx)
                        )
                    }
                } else if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val safeSize: Dp = size - (borderWidth * 2) - (padding * 2)
        val innerSize = safeSize * 0.4f

        Box(
            modifier = Modifier
                .size(width = safeSize, height = safeSize)
                .clip(shape),
            contentAlignment = Alignment.Center
        ) {
            when {
                presetAvatar != null -> {
                    PresetAvatarContent(
                        preset = presetAvatar,
                        shape = shape,
                        targetSize = safeSize
                    )
                }
                isImageAvatar -> {
                    val resolvedAvatarPath = remember(avatarPath) {
                        upgradeGoogleAvatarUrl(avatarPath)
                    }
                    val request = remember(resolvedAvatarPath, context) {
                        coil.request.ImageRequest.Builder(context)
                            .data(resolvedAvatarPath)
                            .crossfade(200)
                            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                            .build()
                    }

                    var isError by remember(resolvedAvatarPath) { mutableStateOf(false) }

                    if (isError) {
                        PresetAvatarContent(
                            preset = fallbackPreset,
                            shape = shape,
                            targetSize = safeSize
                        )
                    } else {
                        AsyncImage(
                            model = request,
                            contentDescription = context.getString(R.string.core_ui_avatar_cd_image, username),
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(shape),
                            contentScale = ContentScale.Crop,
                            filterQuality = FilterQuality.High,
                            onState = { state ->
                                if (state is coil.compose.AsyncImagePainter.State.Error) {
                                    isError = true
                                }
                            }
                        )
                    }
                }
                else -> {
                    PresetAvatarContent(
                        preset = fallbackPreset,
                        shape = shape,
                        targetSize = safeSize
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetAvatarContent(
    preset: com.jian.nemo.core.ui.util.PresetAvatars.PresetAvatar,
    shape: Shape,
    targetSize: Dp
) {
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(id = preset.drawableRes),
            contentDescription = stringResource(id = preset.nameRes),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
        )
        return
    }

    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { targetSize.roundToPx().coerceAtLeast(64) }
    val request = remember(preset.drawableRes, targetPx, context) {
        coil.request.ImageRequest.Builder(context)
            .data(preset.drawableRes)
            .size(targetPx, targetPx)
            .precision(coil.size.Precision.EXACT)
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .build()
    }

    AsyncImage(
        model = request,
        contentDescription = stringResource(id = preset.nameRes),
        contentScale = ContentScale.Crop,
        filterQuality = FilterQuality.High,
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
    )
}

private val GOOGLE_AVATAR_EQUALS_SIZE_REGEX = Regex("=s(\\d+)(-[^&/?#]+)?")
private val GOOGLE_AVATAR_QUERY_SIZE_REGEX = Regex("([?&]sz=)(\\d+)")
private val GOOGLE_AVATAR_PATH_SIZE_REGEX = Regex("/s(\\d+)(-c)?/")
private const val GOOGLE_AVATAR_MIN_SIZE_PX = 512

private fun upgradeGoogleAvatarUrl(url: String?): String? {
    if (url.isNullOrBlank()) return url
    if (!url.contains("googleusercontent.com", ignoreCase = true)) return url

    var upgraded = GOOGLE_AVATAR_EQUALS_SIZE_REGEX.replace(url) { match ->
        val currentSize = match.groupValues[1].toIntOrNull() ?: 0
        if (currentSize >= GOOGLE_AVATAR_MIN_SIZE_PX) {
            match.value
        } else {
            "=s$GOOGLE_AVATAR_MIN_SIZE_PX${match.groupValues[2]}"
        }
    }
    if (upgraded != url) return upgraded

    upgraded = GOOGLE_AVATAR_QUERY_SIZE_REGEX.replace(url) { match ->
        val currentSize = match.groupValues[2].toIntOrNull() ?: 0
        if (currentSize >= GOOGLE_AVATAR_MIN_SIZE_PX) {
            match.value
        } else {
            "${match.groupValues[1]}$GOOGLE_AVATAR_MIN_SIZE_PX"
        }
    }
    if (upgraded != url) return upgraded

    return GOOGLE_AVATAR_PATH_SIZE_REGEX.replace(url) { match ->
        val currentSize = match.groupValues[1].toIntOrNull() ?: 0
        if (currentSize >= GOOGLE_AVATAR_MIN_SIZE_PX) {
            match.value
        } else {
            "/s$GOOGLE_AVATAR_MIN_SIZE_PX${match.groupValues[2]}/"
        }
    }
}
