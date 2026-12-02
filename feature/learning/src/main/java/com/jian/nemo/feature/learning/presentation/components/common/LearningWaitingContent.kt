package com.jian.nemo.feature.learning.presentation.components.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.LearningPalette
import com.jian.nemo.core.ui.component.liquid.ColoredLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.InteractiveHighlight
import com.jian.nemo.feature.learning.R
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.delay

/**
 * 等待界面的全屏流光粒子特效背景层
 * 可挂载在不受安全内边距限制的最外层容器，铺满至手机物理边缘和状态栏
 */
@Composable
fun WaitingBackground(
    backdrop: LayerBackdrop,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.primaryContainer,
    onControllerReady: ((triggerCenterBlast: () -> Unit) -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
    ) {
        PixelBlastBackground(
            isDark = isDark,
            isActive = isActive,
            primaryColor = primaryColor,
            accentColor = accentColor,
            modifier = Modifier.fillMaxSize(),
            onControllerReady = onControllerReady
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = if (isDark) 0.35f else 0.25f),
                            accentColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                            accentColor.copy(alpha = 0f)
                        ),
                        radius = 1200f
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (isDark) listOf(
                            LearningPalette.AuroraMaskDark1,
                            LearningPalette.AuroraMaskDark2,
                            LearningPalette.AuroraMaskDark1,
                            LearningPalette.AuroraMaskDark3
                        ) else listOf(
                            LearningPalette.AuroraMaskLight1,
                            LearningPalette.AuroraMaskLight2,
                            LearningPalette.AuroraMaskLight3,
                            LearningPalette.AuroraMaskLight4
                        )
                    )
                )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WaitingContent(
    until: Long,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    onRest: (() -> Unit)? = null,
    completedCount: Int = 0,
    queueCount: Int = 0,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    backdrop: LayerBackdrop? = null,
    onTriggerCenterBlast: (() -> Unit)? = null,
    showBackground: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val localBackdrop = rememberLayerBackdrop()
    val chamberBackdrop = backdrop ?: localBackdrop
    val interactiveHighlight = remember(coroutineScope) {
        InteractiveHighlight(animationScope = coroutineScope)
    }

    var localTriggerCenterBlast by remember { mutableStateOf<(() -> Unit)?>(null) }
    val triggerCenterBlast = onTriggerCenterBlast ?: localTriggerCenterBlast
    val initialRemainingSeconds = remember(until) {
        val diff = (until - System.currentTimeMillis()) / 1000
        diff.coerceAtLeast(0L)
    }
    var remainingSeconds by remember(until) { mutableStateOf(initialRemainingSeconds) }

    LaunchedEffect(until) {
        while (true) {
            val now = System.currentTimeMillis()
            val diff = (until - now) / 1000
            if (diff <= 0) {
                remainingSeconds = 0L
                onContinue()
                break
            }
            remainingSeconds = diff
            delay(1000L)
        }
    }

    val hours = (remainingSeconds / 3600).coerceAtLeast(0L)
    val minutes = ((remainingSeconds % 3600) / 60).coerceAtLeast(0L)
    val seconds = (remainingSeconds % 60).coerceAtLeast(0L)
    val timeFormatted = if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
    val timeFontSize = if (hours > 0) 36.sp else 52.sp

    val learnAheadIcon = remember {
        ImageVector.Builder(
            name = "LearnAheadIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 4f)
                lineTo(15f, 12f)
                lineTo(5f, 20f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(19f, 5f)
                lineTo(19f, 19f)
            }
        }.build()
    }

    val coffeeRestIcon = remember(isDark) {
        val strokeColor = if (isDark) LearningPalette.Slate300 else LearningPalette.Slate600
        ImageVector.Builder(
            name = "CoffeeRestIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(strokeColor),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 8f)
                horizontalLineTo(19f)
                arcTo(4f, 4f, 0f, false, true, 19f, 16f)
                horizontalLineTo(18f)
                moveTo(2f, 8f)
                horizontalLineTo(18f)
                verticalLineTo(17f)
                arcTo(4f, 4f, 0f, false, true, 14f, 21f)
                horizontalLineTo(6f)
                arcTo(4f, 4f, 0f, false, true, 2f, 17f)
                verticalLineTo(8f)
                close()
                moveTo(6f, 2f)
                lineTo(6f, 5f)
                moveTo(10f, 2f)
                lineTo(10f, 5f)
                moveTo(14f, 2f)
                lineTo(14f, 5f)
            }
        }.build()
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        if (showBackground) {
            WaitingBackground(
                backdrop = chamberBackdrop,
                isDark = isDark,
                onControllerReady = { trigger ->
                    localTriggerCenterBlast = trigger
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (showBackground) 24.dp else 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(256.dp)
                        .drawBackdrop(
                            backdrop = chamberBackdrop,
                            shape = { CircleShape },
                            effects = {
                                val minDimension = size.minDimension
                                vibrancy()
                                blur(2.5f.dp.toPx())
                                lens(
                                    refractionHeight = 0.1f * minDimension,
                                    refractionAmount = 0.2f * minDimension,
                                    depthEffect = true,
                                    chromaticAberration = true
                                )
                            },
                            highlight = { Highlight.Default.copy(alpha = 0.85f, width = 1.2.dp) },
                            layerBlock = {
                                val width = size.width
                                val height = size.height

                                val progress = interactiveHighlight.pressProgress
                                val scale = lerp(1f, 1f + 4f.dp.toPx() / size.height, progress)

                                val maxOffset = size.minDimension
                                val initialDerivative = 0.05f
                                val offset = interactiveHighlight.offset
                                translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset)
                                translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset)

                                val maxDragScale = 4f.dp.toPx() / size.height
                                val offsetAngle = atan2(offset.y, offset.x)
                                scaleX =
                                    scale +
                                            maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) *
                                            (width / height).fastCoerceAtMost(1f)
                                scaleY =
                                    scale +
                                            maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) *
                                            (height / width).fastCoerceAtMost(1f)
                            }
                        )
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                triggerCenterBlast?.invoke()
                            }
                        )
                        .then(interactiveHighlight.modifier)
                        .then(interactiveHighlight.gestureModifier),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.learn_cooldown_cooling_title),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.5.sp,
                            color = if (isDark) LearningPalette.AiBorderLight else LearningPalette.Slate600
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = timeFormatted,
                            fontSize = timeFontSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) Color.White else LearningPalette.CooldownIndigoDark
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.learn_cooldown_no_expired_cards),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White else LearningPalette.AiSlateText
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.learn_cooldown_desc),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    color = if (isDark) LearningPalette.CooldownMutedDark else LearningPalette.AiMutedText,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val displayCompleted = completedCount
                val displayQueue = queueCount

                Card(
                    shape = RoundedRectangle(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) LearningPalette.CooldownCardBgDark else LearningPalette.CooldownCardBgLight
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isDark) LearningPalette.CooldownCardBorderDark else LearningPalette.CooldownCardBorderLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccessTime,
                                    contentDescription = null,
                                    tint = if (isDark) LearningPalette.CooldownPurpleTextDark else LearningPalette.CooldownPurpleTextLight,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.learn_cooldown_round_audit),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) LearningPalette.CooldownPurpleTextDark else LearningPalette.AiSlateText
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedRectangle(6.dp))
                                    .background(LearningPalette.CooldownBadgeBg)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.learn_cooldown_cooling_count, displayQueue),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LearningPalette.CooldownBadgeText
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedRectangle(12.dp))
                                    .background(if (isDark) LearningPalette.CooldownStatBgDark else LearningPalette.CooldownStatBgLight)
                                    .padding(horizontal = 11.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.learn_cooldown_learned_this_round),
                                    fontSize = 11.sp,
                                    color = if (isDark) LearningPalette.CooldownMutedDark else LearningPalette.AiMutedText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.learn_cooldown_word_count, displayCompleted),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) LearningPalette.AiTrackBgLight else LearningPalette.AiSlateText
                                    )
                                    Text(
                                        text = stringResource(R.string.learn_cooldown_advanced),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = LearningPalette.ReadingAccentGreen
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedRectangle(12.dp))
                                    .background(if (isDark) LearningPalette.CooldownStatBgDark else LearningPalette.CooldownStatBgLight)
                                    .padding(horizontal = 11.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.learn_cooldown_to_consolidate),
                                    fontSize = 11.sp,
                                    color = if (isDark) LearningPalette.CooldownMutedDark else LearningPalette.AiMutedText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.learn_cooldown_word_count, displayQueue),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) LearningPalette.AiTrackBgLight else LearningPalette.AiSlateText
                                    )
                                    Text(
                                        text = stringResource(R.string.learn_cooldown_cooling_status),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = LearningPalette.AccentOrange
                                    )
                                }
                            }
                        }
                    }
                }

                ColoredLiquidGlassButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onContinue()
                    },
                    backdrop = chamberBackdrop,
                    shape = RoundedRectangle(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                    tintAlpha = 0.38f,
                    chromaticAberration = true,
                    border = null,
                    isInteractive = true,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .height(54.dp)
                ) {
                    Icon(
                        imageVector = learnAheadIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.learn_cooldown_btn_review_ahead),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                if (onRest != null) {
                    FrostedLiquidGlassButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRest()
                        },
                        backdrop = chamberBackdrop,
                        shape = RoundedRectangle(16.dp),
                        chromaticAberration = true,
                        surfaceColor = if (isDark) LearningPalette.RestButtonSurfaceDark.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.55f),
                        border = null,
                        isInteractive = true,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .height(54.dp)
                    ) {
                        Icon(
                            imageVector = coffeeRestIcon,
                            contentDescription = null,
                            tint = if (isDark) LearningPalette.Slate300 else LearningPalette.Slate600,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.learn_cooldown_btn_take_rest),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) LearningPalette.Slate300 else LearningPalette.Slate600
                        )
                    }
                }
            }
        }
    }
}
