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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.jian.nemo.core.ui.R
import com.jian.nemo.core.designsystem.theme.UiPalette
import com.jian.nemo.core.ui.util.AvatarCache
import com.jian.nemo.core.ui.util.AvatarLoadState
import com.jian.nemo.core.ui.util.PresetAvatars

/**
 * 可复用的头像组件
 *
 * @param username 用户名，用于生成默认兜底预设头像
 * @param avatarPath 头像图片路径（预设标识、本地文件路径或远程 URL）
 * @param size 头像大小
 * @param borderWidth 边框宽度，默认为 0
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
        PresetAvatars.getRecommendedForUser(username)
    }

    val presetAvatar = remember(avatarPath) {
        PresetAvatars.getPresetId(avatarPath)?.let {
            PresetAvatars.getById(it)
        }
    }

    val isImageAvatar = !avatarPath.isNullOrEmpty() && !PresetAvatars.isPreset(avatarPath)

    val gradientColors = remember {
        UiPalette.AvatarGlowGradient
    }

    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant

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
                        shape = shape
                    )
                }
                isImageAvatar && AvatarCache.isRemoteUrl(avatarPath) -> {
                    val resolvedUrl = remember(avatarPath) {
                        AvatarCache.normalizeAvatarUrl(avatarPath) ?: avatarPath!!
                    }
                    val loadStateFlow = remember(resolvedUrl, context) {
                        AvatarCache.observeRemoteAvatar(context, resolvedUrl)
                    }
                    val loadState by loadStateFlow.collectAsState()

                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner, resolvedUrl, context) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                AvatarCache.retryIfFailed(context, resolvedUrl)
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    when (val state = loadState) {
                        AvatarLoadState.Loading -> {
                            AvatarLoadingPlaceholder(
                                color = placeholderColor,
                                shape = shape
                            )
                        }
                        is AvatarLoadState.Ready -> {
                            val localFile = state.localFile
                            val cacheKey = remember(localFile.absolutePath, localFile.lastModified()) {
                                "avatar_mirror_${localFile.name}_${localFile.lastModified()}"
                            }
                            val request = remember(localFile.absolutePath, cacheKey, context) {
                                ImageRequest.Builder(context)
                                    .data(localFile)
                                    .memoryCacheKey(cacheKey)
                                    .diskCachePolicy(CachePolicy.DISABLED)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .build()
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(placeholderColor, shape)
                            ) {
                                AsyncImage(
                                    model = request,
                                    contentDescription = context.getString(R.string.core_ui_avatar_cd_image, username),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(shape),
                                    contentScale = ContentScale.Crop,
                                    filterQuality = FilterQuality.High,
                                    onState = { painterState ->
                                        if (painterState is AsyncImagePainter.State.Error) {
                                            AvatarCache.markMirrorCorrupted(context, resolvedUrl)
                                        }
                                    }
                                )
                            }
                        }
                        AvatarLoadState.Failed -> {
                            PresetAvatarContent(
                                preset = fallbackPreset,
                                shape = shape
                            )
                        }
                    }
                }
                isImageAvatar -> {
                    val localPath = avatarPath!!
                    val request = remember(localPath, context) {
                        ImageRequest.Builder(context)
                            .data(localPath)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .build()
                    }

                    var isError by remember(localPath) { mutableStateOf(false) }

                    if (isError) {
                        PresetAvatarContent(
                            preset = fallbackPreset,
                            shape = shape
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(placeholderColor, shape)
                        ) {
                            AsyncImage(
                                model = request,
                                contentDescription = context.getString(R.string.core_ui_avatar_cd_image, username),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(shape),
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.High,
                                onState = { painterState ->
                                    if (painterState is AsyncImagePainter.State.Error) {
                                        isError = true
                                    }
                                }
                            )
                        }
                    }
                }
                else -> {
                    PresetAvatarContent(
                        preset = fallbackPreset,
                        shape = shape
                    )
                }
            }
        }
    }
}

@Composable
private fun AvatarLoadingPlaceholder(
    color: Color,
    shape: Shape
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(color)
    )
}

@Composable
private fun PresetAvatarContent(
    preset: PresetAvatars.PresetAvatar,
    shape: Shape
) {
    Image(
        painter = painterResource(id = preset.drawableRes),
        contentDescription = stringResource(id = preset.nameRes),
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
    )
}
