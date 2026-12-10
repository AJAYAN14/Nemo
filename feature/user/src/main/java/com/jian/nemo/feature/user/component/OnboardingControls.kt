package com.jian.nemo.feature.user.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.MPlusRounded1c
import com.jian.nemo.core.designsystem.theme.Nunito
import com.jian.nemo.core.designsystem.theme.OnboardingPalette
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.feature.user.R

data class TierDockOption(
    val label: String,
    val subLabel: String? = null,
    val badgeLabel: String? = null
)

@Composable
fun RollingNumberText(
    text: String,
    isIncreasing: Boolean,
    textColor: Color,
    fontSize: TextUnit = 88.sp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        text.forEachIndexed { index, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    val enter = if (isIncreasing) {
                        slideInVertically(
                            animationSpec = tween(340, easing = SpringStampEasing)
                        ) { (it * 0.58f).toInt() } + fadeIn(
                            tween(340, easing = VinylEaseOutEasing)
                        ) + scaleIn(
                            initialScale = 0.86f,
                            animationSpec = tween(340, easing = SpringStampEasing)
                        )
                    } else {
                        slideInVertically(
                            animationSpec = tween(340, easing = SpringStampEasing)
                        ) { -(it * 0.58f).toInt() } + fadeIn(
                            tween(340, easing = VinylEaseOutEasing)
                        ) + scaleIn(
                            initialScale = 0.86f,
                            animationSpec = tween(340, easing = SpringStampEasing)
                        )
                    }
                    val exit = if (isIncreasing) {
                        slideOutVertically(
                            tween(240, easing = VinylEaseOutEasing)
                        ) { -(it * 0.58f).toInt() } + fadeOut(
                            tween(240, easing = VinylEaseOutEasing)
                        ) + scaleOut(
                            targetScale = 0.86f,
                            animationSpec = tween(240, easing = VinylEaseOutEasing)
                        )
                    } else {
                        slideOutVertically(
                            tween(240, easing = VinylEaseOutEasing)
                        ) { (it * 0.58f).toInt() } + fadeOut(
                            tween(240, easing = VinylEaseOutEasing)
                        ) + scaleOut(
                            targetScale = 0.86f,
                            animationSpec = tween(240, easing = VinylEaseOutEasing)
                        )
                    }
                    (enter togetherWith exit).using(SizeTransform(clip = false))
                },
                label = "RollingDigit_$index"
            ) { targetChar ->
                val blurRadius by transition.animateDp(
                    transitionSpec = {
                        if (targetState == EnterExitState.Visible) {
                            tween(340, easing = VinylEaseOutEasing)
                        } else {
                            tween(240, easing = VinylEaseOutEasing)
                        }
                    },
                    label = "RollingDigitBlur_$index"
                ) { state ->
                    if (state == EnterExitState.Visible) 0.dp else 4.dp
                }
                Text(
                    text = targetChar.toString(),
                    fontSize = fontSize,
                    fontWeight = FontWeight.Black,
                    fontFamily = Nunito,
                    color = textColor,
                    letterSpacing = (-2).sp,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                    modifier = if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier
                )
            }
        }
    }
}

@Composable
fun RollingModeTitle(
    title: String,
    isIncreasing: Boolean,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.height(72.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = title,
            transitionSpec = {
                val enter = if (isIncreasing) {
                    slideInVertically(
                        animationSpec = tween(340, easing = SpringStampEasing)
                    ) { (it * 0.58f).toInt() } + fadeIn(
                        tween(340, easing = VinylEaseOutEasing)
                    ) + scaleIn(
                        initialScale = 0.86f,
                        animationSpec = tween(340, easing = SpringStampEasing)
                    )
                } else {
                    slideInVertically(
                        animationSpec = tween(340, easing = SpringStampEasing)
                    ) { -(it * 0.58f).toInt() } + fadeIn(
                        tween(340, easing = VinylEaseOutEasing)
                    ) + scaleIn(
                        initialScale = 0.86f,
                        animationSpec = tween(340, easing = SpringStampEasing)
                    )
                }
                val exit = if (isIncreasing) {
                    slideOutVertically(
                        tween(240, easing = VinylEaseOutEasing)
                    ) { -(it * 0.58f).toInt() } + fadeOut(
                        tween(240, easing = VinylEaseOutEasing)
                    ) + scaleOut(
                        targetScale = 0.86f,
                        animationSpec = tween(240, easing = VinylEaseOutEasing)
                    )
                } else {
                    slideOutVertically(
                        tween(240, easing = VinylEaseOutEasing)
                    ) { (it * 0.58f).toInt() } + fadeOut(
                        tween(240, easing = VinylEaseOutEasing)
                    ) + scaleOut(
                        targetScale = 0.86f,
                        animationSpec = tween(240, easing = VinylEaseOutEasing)
                    )
                }
                (enter togetherWith exit).using(SizeTransform(clip = false))
            },
            label = "RollingModeTitle"
        ) { target ->
            val blurRadius by transition.animateDp(
                transitionSpec = {
                    if (targetState == EnterExitState.Visible) {
                        tween(340, easing = VinylEaseOutEasing)
                    } else {
                        tween(240, easing = VinylEaseOutEasing)
                    }
                },
                label = "RollingModeTitleBlur"
            ) { state ->
                if (state == EnterExitState.Visible) 0.dp else 4.dp
            }
            Text(
                text = target,
                fontSize = 48.sp,
                fontWeight = FontWeight.Black,
                fontFamily = MPlusRounded1c,
                color = textColor,
                letterSpacing = (-1).sp,
                modifier = if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier
            )
        }
    }
}

@Composable
fun ScrubTierDock(
    options: List<TierDockOption>,
    selectedIndex: Int,
    accentColor: Color,
    isDark: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dockBg = if (isDark) OnboardingPalette.DockBgDark else OnboardingPalette.DockBgLight
    val thumbBg = if (isDark) OnboardingPalette.DockThumbDark else OnboardingPalette.DockThumbLight
    val inactiveText = if (isDark) OnboardingPalette.InkSecondaryDark else OnboardingPalette.InkSecondaryLight

    val hasAnyBadge = options.any { !it.badgeLabel.isNullOrBlank() }

    Column(modifier = modifier.fillMaxWidth()) {
        if (hasAnyBadge) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp)
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                options.forEachIndexed { index, option ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (!option.badgeLabel.isNullOrBlank()) {
                            DockRecommendBubble(
                                text = option.badgeLabel,
                                accentColor = accentColor,
                                isSelected = index == selectedIndex
                            )
                        }
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedRectangle(22.dp))
                .background(dockBg)
                .padding(5.dp)
                .pointerInput(options.size) {
                    detectTapGestures { offset ->
                        val width = size.width.coerceAtLeast(1)
                        val ratio = (offset.x / width).coerceIn(0f, 0.9999f)
                        onSelect((ratio * options.size).toInt())
                    }
                }
                .pointerInput(options.size) {
                    detectHorizontalDragGestures { change, _ ->
                        val width = size.width.coerceAtLeast(1)
                        val ratio = (change.position.x / width).coerceIn(0f, 0.9999f)
                        onSelect((ratio * options.size).toInt())
                    }
                }
        ) {
            val itemWidth = maxWidth / options.size
            val thumbOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = tween(durationMillis = 320, easing = SpringStampEasing),
                label = "DockThumbOffset"
            )

            Surface(
                shape = RoundedRectangle(17.dp),
                color = thumbBg,
                border = BorderStroke(2.dp, accentColor),
                shadowElevation = if (isDark) 2.dp else 6.dp,
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(itemWidth)
                    .fillMaxHeight()
            ) {}

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { index, option ->
                    val isSelected = index == selectedIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = option.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = Nunito,
                            color = if (isSelected) accentColor else inactiveText
                        )
                        if (!option.subLabel.isNullOrBlank()) {
                            Text(
                                text = option.subLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = MPlusRounded1c,
                                color = (if (isSelected) accentColor else inactiveText).copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockRecommendBubble(
    text: String,
    accentColor: Color,
    isSelected: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 0.96f,
        animationSpec = tween(durationMillis = 280, easing = SpringStampEasing),
        label = "DockBubbleScale"
    )
    val bubbleAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.86f,
        animationSpec = tween(durationMillis = 200),
        label = "DockBubbleAlpha"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = bubbleAlpha
        }
    ) {
        Surface(
            shape = Capsule(),
            color = accentColor,
            border = BorderStroke(1.5.dp, OnboardingPalette.StickerWhite),
            shadowElevation = 3.dp
        ) {
            Text(
                text = text,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MPlusRounded1c,
                color = OnboardingPalette.StickerWhite,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Canvas(modifier = Modifier.size(width = 8.dp, height = 4.dp)) {
            val triangle = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(path = triangle, color = accentColor)
        }
    }
}

@Composable
fun ShuffleSegmentDock(
    options: List<String>,
    selectedIndex: Int,
    accentColor: Color,
    isDark: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dockBg = if (isDark) OnboardingPalette.DockBgDark else OnboardingPalette.DockBgLight
    val thumbBg = if (isDark) OnboardingPalette.DockThumbDark else OnboardingPalette.DockThumbLight
    val inactiveText = if (isDark) OnboardingPalette.InkSecondaryDark else OnboardingPalette.InkSecondaryLight

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(RoundedRectangle(22.dp))
            .background(dockBg)
            .padding(5.dp)
            .pointerInput(options.size) {
                detectTapGestures { offset ->
                    val width = size.width.coerceAtLeast(1)
                    val ratio = (offset.x / width).coerceIn(0f, 0.9999f)
                    onSelect((ratio * options.size).toInt())
                }
            }
            .pointerInput(options.size) {
                detectHorizontalDragGestures { change, _ ->
                    val width = size.width.coerceAtLeast(1)
                    val ratio = (change.position.x / width).coerceIn(0f, 0.9999f)
                    onSelect((ratio * options.size).toInt())
                }
            }
    ) {
        val itemWidth = maxWidth / options.size
        val thumbOffset by animateDpAsState(
            targetValue = itemWidth * selectedIndex,
            animationSpec = tween(durationMillis = 320, easing = SpringStampEasing),
            label = "ShuffleThumbOffset"
        )

        Surface(
            shape = RoundedRectangle(17.dp),
            color = thumbBg,
            border = BorderStroke(2.dp, accentColor),
            shadowElevation = if (isDark) 2.dp else 6.dp,
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(itemWidth)
                .fillMaxHeight()
        ) {}

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = MPlusRounded1c,
                        color = if (isSelected) accentColor else inactiveText
                    )
                }
            }
        }
    }
}

@Composable
fun OnboardingBottomCtaBar(
    showBack: Boolean,
    primaryText: String,
    primaryEnabled: Boolean,
    primaryTint: Color,
    isLoading: Boolean,
    isDark: Boolean,
    onBackClick: () -> Unit,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backBg = if (isDark) OnboardingPalette.BackBtnBgDark else OnboardingPalette.BackBtnBgLight
    val backInk = if (isDark) OnboardingPalette.InkPrimaryDark else OnboardingPalette.InkPrimaryLight
    val primaryInk = OnboardingPalette.StickerWhite
    val ctaAlpha by animateFloatAsState(
        targetValue = if (primaryEnabled) 1f else 0.38f,
        animationSpec = tween(180),
        label = "PrimaryCtaAlpha"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = showBack,
            enter = expandHorizontally(
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                expandFrom = Alignment.Start
            ) + fadeIn(tween(200)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220)),
            exit = shrinkHorizontally(
                animationSpec = tween(220),
                shrinkTowards = Alignment.Start
            ) + fadeOut(tween(150)) + scaleOut(targetScale = 0.88f, animationSpec = tween(180))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiquidButton(
                    onClick = onBackClick,
                    backgroundColor = backBg,
                    shape = Capsule(),
                    elevation = 4.dp,
                    enabled = !isLoading,
                    isInteractive = !isLoading,
                    modifier = Modifier
                        .width(96.dp)
                        .height(54.dp)
                ) {
                    Text(
                        text = stringResource(R.string.user_onboarding_btn_back),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = MPlusRounded1c,
                        color = backInk
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
        }

        LiquidButton(
            onClick = onPrimaryClick,
            backgroundColor = primaryTint,
            shape = Capsule(),
            elevation = 6.dp,
            enabled = primaryEnabled && !isLoading,
            isInteractive = primaryEnabled && !isLoading,
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .graphicsLayer { alpha = ctaAlpha }
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = primaryInk,
                    strokeWidth = 2.4.dp
                )
            } else {
                Text(
                    text = primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = MPlusRounded1c,
                    color = primaryInk,
                    letterSpacing = 0.3.sp
                )
            }
        }
    }
}
