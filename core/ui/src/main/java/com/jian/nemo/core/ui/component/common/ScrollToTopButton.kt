package com.jian.nemo.core.ui.component.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.designsystem.theme.NemoElevationLevel
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.ui.R
import com.jian.nemo.core.ui.component.surface.NemoColoredSolidButton
import com.jian.nemo.core.ui.component.surface.NemoTonalButton
import kotlinx.coroutines.launch

/**
 * 智能分段回顶悬浮按钮（实色风格）
 */
@Composable
fun TwoStageScrollToTopButton(
    listState: LazyListState,
    intermediateTargetIndex: Int = 3,
    wordTargetIndex: Int = 1,
    topTargetIndex: Int = 0,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isVisible by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > topTargetIndex || listState.firstVisibleItemScrollOffset > 50
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
        modifier = modifier,
    ) {
        NemoColoredSolidButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                    val currentIndex = listState.firstVisibleItemIndex
                    val currentOffset = listState.firstVisibleItemScrollOffset
                    val isBelowGrammar = currentIndex > intermediateTargetIndex ||
                        (currentIndex == intermediateTargetIndex && currentOffset > 30)
                    val isBelowWord = currentIndex > wordTargetIndex ||
                        (currentIndex == wordTargetIndex && currentOffset > 30)

                    when {
                        isBelowGrammar -> listState.animateScrollToItem(intermediateTargetIndex)
                        isBelowWord -> listState.animateScrollToItem(wordTargetIndex)
                        else -> listState.animateScrollToItem(topTargetIndex)
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = CircleShape,
            elevationLevel = NemoElevationLevel.E2,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(54.dp),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_scroll_to_top),
                contentDescription = stringResource(R.string.core_ui_scroll_to_top_cd_btn),
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/**
 * 常规单段式回顶悬浮按钮（实色风格）
 */
@Composable
fun ScrollToTopButton(
    listState: LazyListState,
    targetIndex: Int = 0,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isVisible by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > targetIndex || listState.firstVisibleItemScrollOffset > 50
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
        modifier = modifier,
    ) {
        NemoColoredSolidButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                    listState.animateScrollToItem(targetIndex)
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = CircleShape,
            elevationLevel = NemoElevationLevel.E2,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(54.dp),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_scroll_to_top),
                contentDescription = stringResource(R.string.core_ui_scroll_to_top_cd_btn),
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/**
 * 实色轻拟态圆形回顶按钮
 */
@Composable
fun BoxScope.LiquidScrollToTopButton(
    listState: LazyListState,
    backdrop: Any? = null,
    bottomPadding: Dp = 20.dp,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 54.dp,
    onClick: (() -> Unit)? = null,
) {
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val showScrollToTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 200
        }
    }

    AnimatedVisibility(
        visible = showScrollToTop,
        enter = fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = 400f)),
        exit = fadeOut(tween(150)) + scaleOut(tween(150)),
        modifier = modifier
            .align(Alignment.BottomEnd)
            .padding(end = 20.dp, bottom = bottomPadding),
    ) {
        NemoTonalButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (onClick != null) {
                    onClick()
                } else {
                    coroutineScope.launch {
                        listState.animateScrollToItem(0)
                    }
                }
            },
            modifier = Modifier.size(buttonSize),
            shape = CircleShape,
            elevationLevel = NemoElevationLevel.E2,
            contentPadding = PaddingValues(0.dp),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_scroll_to_top),
                contentDescription = stringResource(R.string.core_ui_scroll_to_top_cd_back),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(buttonSize * 0.56f),
            )
        }
    }
}

@Preview(name = "ScrollToTopButton - 浅色模式", showBackground = true)
@Composable
private fun ScrollToTopButtonLightPreview() {
    NemoTheme(darkTheme = false) {
        Box(modifier = Modifier.size(88.dp).padding(16.dp), contentAlignment = Alignment.Center) {
            NemoTonalButton(
                onClick = {},
                modifier = Modifier.size(54.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_scroll_to_top),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}
