package com.jian.nemo.core.ui.component

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import com.jian.nemo.core.designsystem.shape.Capsule
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import com.jian.nemo.core.domain.model.User
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalView
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeChild
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.jian.nemo.core.ui.component.liquid.stylusButtonEnhancement
import com.jian.nemo.core.ui.component.liquid.stylusHoverOverlay
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.jian.nemo.core.ui.R
import com.jian.nemo.core.designsystem.theme.NemoBottomBarContainerDark
import com.jian.nemo.core.designsystem.theme.NemoBottomBarContainerLight

import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.ui.component.liquid.LiquidBottomTabs
import com.jian.nemo.core.ui.component.liquid.LiquidBottomTab
import androidx.compose.ui.tooling.preview.Preview
import io.github.neoruaa.glasmio.glass.render.Backdrop as GlasmioBackdrop
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.ui.CompactBottomControlSize
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBar
import io.github.neoruaa.glasmio.ui.GlasmioTabItem

/**
 * Nemo应用底部导航栏 (液态玻璃版 / 悬浮胶囊版)
 *
 * 包含4个主要Tab：学习、进度、测试、个人
 * 采用悬浮胶囊布局设计，支持透镜折射、彩虹色散与阻尼弹性动效。
 */
@Composable
fun NemoBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    hazeState: HazeState? = null,
    backdrop: Backdrop? = null,
    glasmioBackdrop: GlasmioBackdrop? = null,
    enableBackdrop: Boolean = true,
    onInteractionChanged: ((Boolean) -> Unit)? = null,
    user: User? = null
) {
    // 根据主题判断深色/浅色模式
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5

    // 避免 pointerInput 闭包中捕获到旧的值
    val currentRouteState by androidx.compose.runtime.rememberUpdatedState(currentRoute)
    val currentOnNavigateState by androidx.compose.runtime.rememberUpdatedState(onNavigate)

    val tabsCount = BottomNavItem.entries.size
    var lastValidIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedIndex = remember(currentRoute) {
        val matchedIndex = BottomNavItem.entries.indexOfFirst { it.route == currentRoute }
        if (matchedIndex >= 0) {
            lastValidIndex = matchedIndex
            matchedIndex
        } else {
            lastValidIndex
        }
    }

    var activeTabIndex by rememberSaveable { mutableIntStateOf(selectedIndex) }

    LaunchedEffect(selectedIndex) {
        activeTabIndex = selectedIndex
    }

    val tabAnimScope = rememberCoroutineScope()
    val tabAnimProgresses = remember(tabsCount) { List(tabsCount) { Animatable(1f) } }
    var lastAnimatedTabIndex by remember { mutableIntStateOf(selectedIndex) }

    LaunchedEffect(activeTabIndex) {
        if (activeTabIndex != lastAnimatedTabIndex) {
            lastAnimatedTabIndex = activeTabIndex
            val targetAnim = tabAnimProgresses[activeTabIndex]
            tabAnimScope.launch {
                targetAnim.snapTo(0f)
                targetAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 600, easing = LinearEasing)
                )
            }
        }
    }

    // 主题色
    val themePrimary = MaterialTheme.colorScheme.primary

    var hasEverBeenVisible by remember { mutableStateOf(visible) }
    if (visible && !hasEverBeenVisible) {
        hasEverBeenVisible = true
    }
    if (!hasEverBeenVisible) return

    val visibilityProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "nemoBottomBarVisibility"
    )
    val isHidden = !visible && visibilityProgress <= 0.001f

    Box(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    if (isHidden) {
                        placeable.place(0, placeable.height + 500)
                    } else {
                        placeable.place(0, 0)
                    }
                }
            }
            .graphicsLayer {
                translationY = size.height * (1f - visibilityProgress)
                alpha = visibilityProgress
            }
    ) {
        if (glasmioBackdrop != null && enableBackdrop) {
            val compactProgress = remember { mutableFloatStateOf(0f) }
            val tabItems = BottomNavItem.entries.mapIndexed { index, item ->
                val tabTitle = stringResource(item.titleRes)
                val symbol = when (item) {
                    BottomNavItem.LEARNING -> SfSymbol.Home
                    BottomNavItem.PROGRESS -> SfSymbol.BarChart
                    BottomNavItem.TEST -> SfSymbol.Interests
                    BottomNavItem.SETTINGS -> SfSymbol.Account
                }
                val isAvatarTab = item == BottomNavItem.SETTINGS && user != null
                GlasmioTabItem(
                    key = item,
                    label = tabTitle,
                    symbol = symbol,
                    contentDescription = tabTitle,
                    tintIconWithSelectionFilter = !isAvatarTab,
                    iconContent = { isSelected, tint, iconSize, iconModifier ->
                        val iconAnimProgress = tabAnimProgresses[index].value
                        if (item == BottomNavItem.SETTINGS && user != null) {
                            val avatarScale = avatarBounceScale(iconAnimProgress)
                            Box(
                                modifier = iconModifier.size(iconSize),
                                contentAlignment = Alignment.Center
                            ) {
                                AvatarImage(
                                    username = user.username,
                                    avatarPath = user.avatarUrl,
                                    size = 28.dp,
                                    borderWidth = if (isSelected) 1.5.dp else 0.dp,
                                    borderColor = if (isSelected) themePrimary else Color.Transparent,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = avatarScale
                                        scaleY = avatarScale
                                    }
                                )
                            }
                        } else {
                            Box(
                                modifier = iconModifier.size(iconSize),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedBottomNavIcon(
                                    item = item,
                                    progress = iconAnimProgress,
                                    contentDescription = tabTitle,
                                    tint = tint,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                )
            }

            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlasmioNavigationBar(
                    items = tabItems,
                    selectedKey = BottomNavItem.entries[activeTabIndex],
                    onSelected = { item ->
                        val targetIndex = BottomNavItem.entries.indexOf(item).coerceAtLeast(0)
                        activeTabIndex = targetIndex
                        if (item.route != currentRouteState) {
                            currentOnNavigateState(item.route)
                        }
                    },
                    onExpand = {},
                    compactProgress = compactProgress,
                    compactSize = CompactBottomControlSize,
                    backdrop = glasmioBackdrop,
                    surfaceHeight = 64.dp,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                )
            }
        } else if (backdrop != null) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidBottomTabs(
                    selectedTabIndex = { activeTabIndex },
                    onTabSelected = { index ->
                        activeTabIndex = index
                        val targetRoute = BottomNavItem.entries[index].route
                        if (targetRoute != currentRouteState) {
                            currentOnNavigateState(targetRoute)
                        }
                    },
                    backdrop = backdrop,
                    tabsCount = tabsCount,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth(),
                    enableBackdrop = enableBackdrop,
                    accentColor = themePrimary,
                    isDarkTheme = isDarkTheme,
                    onInteractionChanged = onInteractionChanged
                ) {
                    BottomNavItem.entries.forEachIndexed { index, item ->
                        val isSelected = activeTabIndex == index
                        val tabTitle = stringResource(item.titleRes)

                        LiquidBottomTab(
                            onClick = {
                                activeTabIndex = index
                            }
                        ) {
                            val iconAnimProgress = tabAnimProgresses[index].value
                            if (item == BottomNavItem.SETTINGS && user != null) {
                                val avatarScale = avatarBounceScale(iconAnimProgress)
                                AvatarImage(
                                    username = user.username,
                                    avatarPath = user.avatarUrl,
                                    size = 28.dp,
                                    borderWidth = if (isSelected) 1.5.dp else 0.dp,
                                    borderColor = if (isSelected) themePrimary else Color.Transparent,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = avatarScale
                                        scaleY = avatarScale
                                    }
                                )
                            } else {
                                AnimatedBottomNavIcon(
                                    item = item,
                                    progress = iconAnimProgress,
                                    contentDescription = tabTitle,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Text(
                                text = tabTitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        } else {
            val containerColor = if (isDarkTheme)
                NemoBottomBarContainerDark.copy(alpha = 0.85f)
            else
                NemoBottomBarContainerLight.copy(alpha = 0.85f)

            val borderColor = if (isDarkTheme)
                Color.White.copy(alpha = 0.10f)
            else
                Color.White.copy(alpha = 0.45f)

            val offsetIndex = remember { Animatable(selectedIndex.toFloat()) }
            val pressProgress = remember { Animatable(0f) }
            val smoothedVelocity = remember { Animatable(0f) }
            val scaleXAnim = remember { Animatable(1f) }
            val scaleYAnim = remember { Animatable(1f) }

            val coroutineScope = rememberCoroutineScope()
            val density = LocalDensity.current
            val view = LocalView.current
            val velocityTracker = remember { VelocityTracker() }

            val offsetAnimation = remember { Animatable(0f) }
            val touchX = remember { Animatable(0f) }

            var innerWidth by remember { mutableFloatStateOf(0f) }

            @Suppress("NewApi")
            val vibrancyEffect = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val cm = android.graphics.ColorMatrix()
                    cm.setSaturation(1.5f)
                    android.graphics.RenderEffect.createColorFilterEffect(
                        android.graphics.ColorMatrixColorFilter(cm)
                    ).asComposeRenderEffect()
                } else null
            }

            var isDragging by remember { mutableStateOf(false) }
            var hoveredTabIndex by remember { mutableIntStateOf(-1) }
            val hoverAlpha by animateFloatAsState(
                targetValue = if (hoveredTabIndex in 0 until tabsCount && hoveredTabIndex != selectedIndex) 1f else 0f,
                animationSpec = tween(durationMillis = 120),
                label = "fallbackBottomBarStylusHover"
            )

            val panelOffset = remember(density, innerWidth) {
                derivedStateOf<Float> {
                    if (innerWidth <= 0f) 0f else {
                        val saturationWidth = (innerWidth * 0.55f).coerceAtLeast(1f)
                        val fraction = (offsetAnimation.value / saturationWidth).coerceIn(-1f, 1f)
                        with(density) {
                            val directionSign = if (fraction > 0f) 1f else if (fraction < 0f) -1f else 0f
                            11.dp.toPx() * directionSign * EaseOut.transform(abs(fraction))
                        }
                    }
                }
            }

            LaunchedEffect(selectedIndex) {
                if (!offsetIndex.isRunning || offsetIndex.targetValue != selectedIndex.toFloat()) {
                    offsetIndex.animateTo(
                        targetValue = selectedIndex.toFloat(),
                        animationSpec = spring(
                            dampingRatio = 0.88f,
                            stiffness = 420f
                        )
                    )
                    offsetIndex.snapTo(selectedIndex.toFloat())
                    if (offsetAnimation.value != 0f) {
                        offsetAnimation.animateTo(
                            0f,
                            spring(dampingRatio = 0.82f, stiffness = 240f, visibilityThreshold = 0.5f)
                        )
                    }
                    if (innerWidth > 0f) {
                        val tabWidth = innerWidth / tabsCount
                        val targetCenter = (selectedIndex + 0.5f) * tabWidth
                        coroutineScope.launch {
                            touchX.animateTo(
                                targetCenter,
                                spring(dampingRatio = 0.5f, stiffness = 300f)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
            // 外壳层：提供阴影和整体变换，不裁剪内容
            Box(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = Capsule(),
                        clip = false,
                        spotColor = Color.Black.copy(alpha = 0.12f),
                        ambientColor = Color.Black.copy(alpha = 0.08f)
                    )
                    .graphicsLayer {
                        // 胶囊外壳阻尼弹性位移 + 按压微缩放
                        translationX = panelOffset.value
                        val containerScale = lerp(1f, 1f + 16.dp.toPx() / size.width, pressProgress.value)
                        scaleX = containerScale
                        scaleY = containerScale
                    }
                    .fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                // 背景层：haze + vibrancy + containerColor + border（裁剪到胶囊形状）
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            // 动态饱和度滤镜 (API 31+)
                            renderEffect = vibrancyEffect
                        }
                        .then(
                            if (hazeState != null) Modifier.hazeChild(state = hazeState, shape = Capsule()) else Modifier
                        )
                        .background(containerColor, Capsule())
                        .border(
                            width = 1.dp,
                            color = borderColor,
                            shape = Capsule()
                        )
                )

                // 内容层：指示器 + Tab项（不受裁剪，指示器可超出容器）
                Box(
                    modifier = Modifier
                        .height(64.dp)
                        .fillMaxWidth()
                        .padding(4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    // 计算滑块尺寸与位移
                    if (innerWidth > 0f) {
                        val tabWidth = innerWidth / tabsCount
                        val tabWidthDp = with(density) { tabWidth.toDp() }
                        val indicatorWidth = tabWidthDp

                        Box(
                            modifier = Modifier
                                .width(indicatorWidth)
                                .height(56.dp)
                                .graphicsLayer {
                                    // 核心性能优化：位移完全移入 graphicsLayer
                                    translationX = (offsetIndex.value * tabWidth)
                                    
                                    // 阻尼动态挤压形变
                                    val rawSpeed = if (isDragging) {
                                        smoothedVelocity.value
                                    } else {
                                        tanh((abs(offsetIndex.velocity) / (tabsCount - 1).toFloat()) * 0.24f)
                                    }
                                    val strain = rawSpeed.coerceIn(-0.45f, 1.0f)
                                    scaleX = scaleXAnim.value * (1f + strain * 0.26f)
                                    scaleY = scaleYAnim.value * (1f - strain * 0.16f)
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin.Center
                                }
                                .clip(Capsule())
                                .drawBehind {
                                    drawRect(
                                        if (isDarkTheme) {
                                            Color.White.copy(alpha = 0.14f)
                                        } else {
                                            Color.Black.copy(alpha = 0.06f)
                                        }
                                    )
                                }
                        )
                        if (hoverAlpha > 0f && hoveredTabIndex in 0 until tabsCount) {
                            Box(
                                modifier = Modifier
                                    .width(indicatorWidth)
                                    .height(56.dp)
                                    .graphicsLayer {
                                        translationX = hoveredTabIndex * tabWidth
                                    }
                                    .clip(Capsule())
                                    .background(
                                        (if (isDarkTheme) Color.White else Color.Black)
                                            .copy(alpha = (if (isDarkTheme) 0.08f else 0.05f) * hoverAlpha)
                                    )
                            )
                        }
                    }

                    // 2. 选项列表 Row，统一在该 Row 上拦截所有触摸手势，避免子项 clickable 冲突
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .onGloballyPositioned { coordinates ->
                                innerWidth = coordinates.size.width.toFloat()
                            }
                            .pointerInput(tabsCount) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val hoverStylus = event.changes.firstOrNull {
                                            !it.pressed && (it.type == PointerType.Stylus || it.type == PointerType.Eraser)
                                        }
                                        when (event.type) {
                                            PointerEventType.Enter, PointerEventType.Move -> {
                                                if (hoverStylus != null && innerWidth > 0f) {
                                                    val tabWidth = innerWidth / tabsCount
                                                    hoveredTabIndex = (hoverStylus.position.x / tabWidth)
                                                        .toInt()
                                                        .coerceIn(0, tabsCount - 1)
                                                } else if (event.changes.any { it.pressed }) {
                                                    hoveredTabIndex = -1
                                                }
                                            }
                                            PointerEventType.Exit -> {
                                                hoveredTabIndex = -1
                                            }
                                        }
                                    }
                                }
                            }
                            .pointerInput(Unit) {
                                coroutineScope {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            hoveredTabIndex = -1
                                            val isStylus = down.type == PointerType.Stylus || down.type == PointerType.Eraser
                                            val dragSlopPx = if (isStylus) 12.dp.toPx() else 15f
                                            val startX = down.position.x
                                            isDragging = false
                                            velocityTracker.resetTracking()

                                            // 按下时立刻膨胀
                                            launch {
                                                pressProgress.animateTo(1f, spring(dampingRatio = 0.90f, stiffness = 1200f))
                                            }
                                            launch {
                                                scaleXAnim.animateTo(78f / 56f, spring(dampingRatio = 0.58f, stiffness = 440f))
                                            }
                                            launch {
                                                scaleYAnim.animateTo(78f / 56f, spring(dampingRatio = 0.68f, stiffness = 680f))
                                            }
                                            launch {
                                                touchX.snapTo(startX)
                                            }

                                            var pointerId = down.id
                                            var lastX = down.position.x

                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.find { it.id == pointerId }
                                                if (change == null || change.pressed == false) {
                                                    // 手指抬起（释放手势）
                                                    isDragging = false
                                                    launch {
                                                        // 手势平滑速度阻尼归 0（低阻尼果冻收敛）
                                                        smoothedVelocity.animateTo(0f, spring(dampingRatio = 0.30f, stiffness = 160f))
                                                    }
                                                    // 整体容器阻尼复位
                                                    launch {
                                                        offsetAnimation.animateTo(
                                                            0f,
                                                            spring(dampingRatio = 0.82f, stiffness = 240f, visibilityThreshold = 0.5f)
                                                        )
                                                    }

                                                    val dragVelocity = velocityTracker.calculateVelocity().x
                                                    val totalDragX = lastX - startX

                                                    val targetIndex: Int
                                                    if (abs(totalDragX) > dragSlopPx) {
                                                        // 滑动对齐
                                                        targetIndex = snapToNearestTab(offsetIndex.value, dragVelocity, tabsCount)
                                                        if (BottomNavItem.entries[targetIndex].route != currentRouteState) {
                                                            currentOnNavigateState(BottomNavItem.entries[targetIndex].route)
                                                        }
                                                        launch {
                                                            offsetIndex.animateTo(
                                                                targetIndex.toFloat(),
                                                                spring(dampingRatio = 0.88f, stiffness = 420f)
                                                            )
                                                        }
                                                        // 高光流光向选中的 Tab 中心平滑流淌
                                                        if (innerWidth > 0f) {
                                                            val tabWidth = innerWidth / tabsCount
                                                            val targetCenter = (targetIndex + 0.5f) * tabWidth
                                                            launch {
                                                                touchX.animateTo(
                                                                    targetCenter,
                                                                    spring(dampingRatio = 0.5f, stiffness = 300f)
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        // 点击逻辑
                                                        if (innerWidth > 0f) {
                                                            val tabWidth = innerWidth / tabsCount
                                                            val clickedIndex = (startX / tabWidth).toInt().coerceIn(0, tabsCount - 1)
                                                            targetIndex = clickedIndex
                                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                            if (BottomNavItem.entries[clickedIndex].route != currentRouteState) {
                                                                currentOnNavigateState(BottomNavItem.entries[clickedIndex].route)
                                                            }
                                                            launch {
                                                                offsetIndex.animateTo(
                                                                    clickedIndex.toFloat(),
                                                                    spring(dampingRatio = 0.88f, stiffness = 420f)
                                                                )
                                                            }
                                                            // 点击处高光流淌
                                                            val targetCenter = (clickedIndex + 0.5f) * tabWidth
                                                            launch {
                                                                touchX.animateTo(
                                                                    targetCenter,
                                                                    spring(dampingRatio = 0.5f, stiffness = 300f)
                                                                )
                                                            }
                                                        } else {
                                                            targetIndex = selectedIndex
                                                        }
                                                    }

                                                    // 延迟释放 press/scale，滑块接近目标位置后消退按压形变
                                                    launch {
                                                        val threshold = (tabsCount - 1).toFloat() * 0.025f
                                                        if (offsetIndex.value != offsetIndex.targetValue) {
                                                            snapshotFlow { offsetIndex.value }
                                                                .filter { abs(it - offsetIndex.targetValue) < threshold }
                                                                .first()
                                                        }
                                                        launch { pressProgress.animateTo(0f, spring(dampingRatio = 0.95f, stiffness = 480f)) }
                                                        launch { scaleXAnim.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 440f)) }
                                                        launch { scaleYAnim.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 680f)) }
                                                    }
                                                    break
                                                }

                                                // 移动中
                                                val currentX = change.position.x
                                                val dragAmountX = currentX - lastX
                                                val totalDragX = currentX - startX

                                                if (!isDragging && abs(totalDragX) > dragSlopPx) {
                                                    isDragging = true
                                                }

                                                // 实时更新流光位置
                                                launch {
                                                    touchX.snapTo(currentX)
                                                }

                                                // 实时更新容器弹性位移
                                                if (innerWidth > 0f) {
                                                    val saturationWidth = (innerWidth * 0.55f).coerceAtLeast(1f)
                                                    launch {
                                                        offsetAnimation.snapTo(
                                                            (offsetAnimation.value + dragAmountX).coerceIn(-saturationWidth, saturationWidth)
                                                        )
                                                    }
                                                }

                                                if (isDragging && innerWidth > 0f) {
                                                    change.consume()
                                                    val tabWidth = innerWidth / tabsCount
                                                    val deltaIndex = dragAmountX / tabWidth
                                                    val newTarget = (offsetIndex.value + deltaIndex).coerceIn(0f, (tabsCount - 1).toFloat())
                                                    launch {
                                                        offsetIndex.snapTo(newTarget)
                                                    }

                                                    // 在 index 空间追踪速度并归一化
                                                    velocityTracker.addPosition(change.uptimeMillis, Offset(offsetIndex.value, 0f))
                                                    val rawVelocity = abs(velocityTracker.calculateVelocity().x) / (tabsCount - 1).toFloat()
                                                    val targetStrain = tanh(rawVelocity * 0.24f)
                                                    launch {
                                                        smoothedVelocity.animateTo(targetStrain, spring(dampingRatio = 0.30f, stiffness = 160f))
                                                    }
                                                }
                                                lastX = currentX
                                            }
                                        }
                                    }
                                }
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomNavItem.entries.forEachIndexed { index, item ->
                            val distance = abs(offsetIndex.value - index)
                            val activeFraction = (1f - distance).coerceIn(0f, 1f)

                            CapsuleNavItem(
                                item = item,
                                activeFraction = activeFraction,
                                animationProgress = tabAnimProgresses[index].value,
                                isDarkTheme = isDarkTheme,
                                user = user,
                                modifier = Modifier.weight(1f) // 平分 Row 宽度
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/**
 * 根据滑动速度和当前位置，对齐至最近的 Tab
 */
private fun snapToNearestTab(currentValue: Float, dragVelocity: Float, tabsCount: Int): Int {
    val target = if (abs(dragVelocity) > 400f) {
        val direction = if (dragVelocity > 0) 1 else -1
        (currentValue + direction * 0.4f).roundToInt()
    } else {
        currentValue.roundToInt()
    }
    return target.coerceIn(0, tabsCount - 1)
}

/**
 * 单个导航项，常驻文本，支持与滑块接近程度的颜色平滑过渡
 */
@Composable
private fun CapsuleNavItem(
    item: BottomNavItem,
    activeFraction: Float,
    animationProgress: Float,
    isDarkTheme: Boolean,
    user: User? = null,
    modifier: Modifier = Modifier
) {
    val activeContentColor = MaterialTheme.colorScheme.primary
    val inactiveContentColor = if (isDarkTheme) Color.White else Color.Black

    val contentColor = remember(activeFraction, isDarkTheme, activeContentColor) {
        androidx.compose.ui.graphics.lerp(inactiveContentColor, activeContentColor, activeFraction)
    }

    Column(
        modifier = modifier
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        val tabTitle = stringResource(item.titleRes)
        if (item == BottomNavItem.SETTINGS && user != null) {
            val avatarScale = avatarBounceScale(animationProgress)
            AvatarImage(
                username = user.username,
                avatarPath = user.avatarUrl,
                size = 24.dp,
                borderWidth = 1.5.dp * activeFraction,
                borderColor = activeContentColor.copy(alpha = 0.8f * activeFraction),
                modifier = Modifier.graphicsLayer {
                    scaleX = avatarScale
                    scaleY = avatarScale
                }
            )
        } else {
            AnimatedBottomNavIcon(
                item = item,
                progress = animationProgress,
                contentDescription = tabTitle,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
        }
        

        Text(
            text = tabTitle,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (activeFraction > 0.5f) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp
            ),
            maxLines = 1
        )
    }
}

private val HomeRoundedFilledIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Rounded.Home.Filled",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).addPath(
        pathData = PathParser().parsePathString(
            "M160,760L160,400Q160,381 168.5,364Q177,347 192,336L432,156Q453,140 480,140Q507,140 528,156L768,336Q783,347 791.5,364Q800,381 800,400L800,760Q800,793 776.5,816.5Q753,840 720,840L600,840Q583,840 571.5,828.5Q560,817 560,800L560,600Q560,583 548.5,571.5Q537,560 520,560L440,560Q423,560 411.5,571.5Q400,583 400,600L400,800Q400,817 388.5,828.5Q377,840 360,840L240,840Q207,840 183.5,816.5Q160,793 160,760Z"
        ).toNodes(),
        fill = SolidColor(Color.White)
    ).build()
}

/**
 * 底部导航栏 Tab 项
 */
enum class BottomNavItem(
    val route: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector
) {
    LEARNING(
        route = "learning",
        titleRes = R.string.core_bottombar_tab_learning,
        icon = HomeRoundedFilledIcon
    ),
    PROGRESS(
        route = "progress",
        titleRes = R.string.core_bottombar_tab_progress,
        icon = Icons.Rounded.BarChart
    ),
    TEST(
        route = "test",
        titleRes = R.string.core_bottombar_tab_test,
        icon = Icons.Rounded.Interests
    ),
    SETTINGS(
        route = "settings",
        titleRes = R.string.core_bottombar_tab_settings,
        icon = Icons.Rounded.AccountCircle
    )
}

/**
 * 平板横屏左侧垂直悬浮液态玻璃胶囊导航栏
 */
@Composable
fun NemoNavigationRail(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    user: User? = null
) {
    if (!visible) return

    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5
    val themePrimary = MaterialTheme.colorScheme.primary
    val view = LocalView.current

    val containerColor = if (isDarkTheme)
        NemoBottomBarContainerDark.copy(alpha = 0.72f)
    else
        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)

    val borderColor = if (isDarkTheme)
        Color.White.copy(alpha = 0.14f)
    else
        Color.Black.copy(alpha = 0.08f)

    val selectedIndex = remember(currentRoute) {
        BottomNavItem.entries.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    }

    val offsetIndex = remember { Animatable(selectedIndex.toFloat()) }
    val railAnimScope = rememberCoroutineScope()
    val railTabAnimProgresses = remember { List(BottomNavItem.entries.size) { Animatable(1f) } }
    var lastRailAnimatedIndex by remember { mutableIntStateOf(selectedIndex) }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex != lastRailAnimatedIndex) {
            lastRailAnimatedIndex = selectedIndex
            val targetAnim = railTabAnimProgresses[selectedIndex]
            railAnimScope.launch {
                targetAnim.snapTo(0f)
                targetAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 600, easing = LinearEasing)
                )
            }
        }
        offsetIndex.animateTo(
            targetValue = selectedIndex.toFloat(),
            animationSpec = spring(dampingRatio = 0.75f, stiffness = 380f)
        )
    }

    @Suppress("NewApi")
    val vibrancyEffect = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cm = android.graphics.ColorMatrix()
            cm.setSaturation(1.6f)
            android.graphics.RenderEffect.createColorFilterEffect(
                android.graphics.ColorMatrixColorFilter(cm)
            ).asComposeRenderEffect()
        } else null
    }

    val tabItemHeight = 56.dp
    val railVerticalPadding = 10.dp
    val railHorizontalPadding = 5.dp
    val railWidth = 68.dp
    val pillWidth = 58.dp

    Box(
        modifier = modifier.fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .shadow(
                    elevation = 20.dp,
                    shape = Capsule(),
                    clip = false,
                    spotColor = Color.Black.copy(alpha = 0.16f),
                    ambientColor = Color.Black.copy(alpha = 0.08f)
                )
                .width(railWidth)
                .wrapContentHeight()
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { renderEffect = vibrancyEffect }
                    .background(containerColor, Capsule())
                    .border(1.dp, borderColor, Capsule())
            )

            Box(
                modifier = Modifier
                    .padding(
                        top = railVerticalPadding,
                        start = railHorizontalPadding,
                        end = railHorizontalPadding
                    )
                    .width(pillWidth)
                    .height(tabItemHeight)
                    .graphicsLayer {
                        translationY = offsetIndex.value * tabItemHeight.toPx()
                    }
                    .clip(Capsule())
                    .background(themePrimary)
            )

            Column(
                modifier = Modifier
                    .padding(vertical = railVerticalPadding, horizontal = railHorizontalPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                BottomNavItem.entries.forEachIndexed { index, item ->
                    val distance = abs(offsetIndex.value - index)
                    val activeFraction = (1f - distance).coerceIn(0f, 1f)
                    val tabTitle = stringResource(item.titleRes)

                    val inactiveColor = if (isDarkTheme)
                        Color.White.copy(alpha = 0.70f)
                    else
                        Color.Black.copy(alpha = 0.65f)

                    val contentColor = androidx.compose.ui.graphics.lerp(
                        inactiveColor,
                        MaterialTheme.colorScheme.onPrimary,
                        activeFraction
                    )

                    var isRailItemHovered by remember { mutableStateOf(false) }
                    val railHoverProgress by animateFloatAsState(
                        targetValue = if (isRailItemHovered) 1f else 0f,
                        animationSpec = tween(durationMillis = 120),
                        label = "navigationRailItemStylusHover"
                    )
                    val performRailNavigate = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onNavigate(item.route)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(tabItemHeight)
                            .clip(Capsule())
                            .stylusHoverOverlay(
                                shape = Capsule(),
                                hoverProgress = railHoverProgress,
                                isDarkTheme = isDarkTheme
                            )
                            .stylusButtonEnhancement(
                                enabled = true,
                                onHoverChange = { isRailItemHovered = it },
                                onStylusTap = performRailNavigate,
                                marginDp = 12.dp
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = performRailNavigate
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val railAnimProgress = railTabAnimProgresses[index].value
                            if (item == BottomNavItem.SETTINGS && user != null) {
                                val avatarScale = avatarBounceScale(railAnimProgress)
                                AvatarImage(
                                    username = user.username,
                                    avatarPath = user.avatarUrl,
                                    size = 22.dp,
                                    borderWidth = 1.5.dp * activeFraction,
                                    borderColor = Color.White.copy(alpha = 0.9f * activeFraction),
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = avatarScale
                                        scaleY = avatarScale
                                    }
                                )
                            } else {
                                AnimatedBottomNavIcon(
                                    item = item,
                                    progress = railAnimProgress,
                                    contentDescription = tabTitle,
                                    tint = contentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = tabTitle,
                                color = contentColor,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (activeFraction > 0.5f) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedBottomNavIcon(
    item: BottomNavItem,
    progress: Float,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val homePath = remember { buildHomeBodyPath() }
    val trianglePath = remember { buildInterestsTrianglePath() }
    val heartPath = remember { buildInterestsHeartPath() }
    val shoulderPath = remember { buildProfileShoulderPath() }

    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = semanticsModifier) {
        val unit = size.minDimension / 24f
        val dx = (size.width - unit * 24f) / 2f
        val dy = (size.height - unit * 24f) / 2f

        withTransform({
            translate(left = dx, top = dy)
            scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero)
        }) {
            when (item) {
                BottomNavItem.LEARNING -> drawAnimatedHomeIcon(progress, tint, homePath)
                BottomNavItem.PROGRESS -> drawAnimatedProgressIcon(progress, tint)
                BottomNavItem.TEST -> drawAnimatedTestIcon(progress, tint, trianglePath, heartPath)
                BottomNavItem.SETTINGS -> drawAnimatedProfileIcon(progress, tint, shoulderPath)
            }
        }
    }
}

private fun DrawScope.drawAnimatedHomeIcon(
    progress: Float,
    tint: Color,
    homePath: Path
) {
    val t = progress.coerceIn(0f, 1f)
    val bodyScaleX = sampleKeyframes(t, 0f to 1f, 0.18f to 1.10f, 0.46f to 0.95f, 0.72f to 1.03f, 1f to 1f)
    val bodyScaleY = sampleKeyframes(t, 0f to 1f, 0.18f to 0.88f, 0.46f to 1.09f, 0.72f to 0.97f, 1f to 1f)
    val bodyShiftY = sampleKeyframes(t, 0f to 0f, 0.18f to 1.3f, 0.46f to -2.4f, 0.72f to 0.6f, 1f to 0f)
    val bodyRotation = sampleKeyframes(t, 0f to 0f, 0.18f to -3f, 0.46f to 4f, 0.72f to -1.5f, 1f to 0f)

    withTransform({
        translate(left = 0f, top = bodyShiftY)
        rotate(degrees = bodyRotation, pivot = Offset(12f, 21f))
        scale(scaleX = bodyScaleX, scaleY = bodyScaleY, pivot = Offset(12f, 21f))
    }) {
        drawPath(path = homePath, color = tint)
    }
}

private fun DrawScope.drawAnimatedProgressIcon(
    progress: Float,
    tint: Color
) {
    val t = progress.coerceIn(0f, 1f)
    val bars = arrayOf(
        Triple(4.0f, 10.0f, 0.00f),
        Triple(9.9f, 4.0f, 0.11f),
        Triple(15.8f, 13.0f, 0.22f)
    )
    for ((left, top, delay) in bars) {
        val localT = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
        val barScaleY = sampleKeyframes(
            localT,
            0f to 1f,
            0.20f to 0.34f,
            0.56f to 1.22f,
            0.78f to 0.93f,
            1f to 1f
        )
        val height = 20f - top
        withTransform({
            scale(scaleX = 1f, scaleY = barScaleY, pivot = Offset(left + 2.1f, 20f))
        }) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(left, top),
                size = Size(4.2f, height),
                cornerRadius = CornerRadius(2.1f, 2.1f)
            )
        }
    }
}

private fun DrawScope.drawAnimatedTestIcon(
    progress: Float,
    tint: Color,
    trianglePath: Path,
    heartPath: Path
) {
    val t = progress.coerceIn(0f, 1f)

    val t0 = t
    val s0 = sampleKeyframes(t0, 0f to 1f, 0.25f to 0.84f, 0.62f to 1.14f, 1f to 1f)
    val d0 = sampleKeyframes(t0, 0f to 0f, 0.25f to -1.4f, 0.62f to 0.5f, 1f to 0f)
    withTransform({
        translate(left = d0, top = d0)
        scale(scaleX = s0, scaleY = s0, pivot = Offset(7.2f, 7.2f))
    }) {
        drawCircle(color = tint, radius = 3.7f, center = Offset(7.2f, 7.2f))
    }

    val t1 = ((t - 0.08f) / 0.92f).coerceIn(0f, 1f)
    val s1 = sampleKeyframes(t1, 0f to 1f, 0.25f to 0.82f, 0.62f to 1.15f, 1f to 1f)
    val dx1 = sampleKeyframes(t1, 0f to 0f, 0.25f to 1.5f, 0.62f to -0.4f, 1f to 0f)
    val dy1 = sampleKeyframes(t1, 0f to 0f, 0.25f to -1.4f, 0.62f to 0.4f, 1f to 0f)
    val r1 = sampleKeyframes(t1, 0f to 0f, 0.25f to 24f, 0.62f to -10f, 1f to 0f)
    withTransform({
        translate(left = dx1, top = dy1)
        rotate(degrees = r1, pivot = Offset(16.8f, 8.2f))
        scale(scaleX = s1, scaleY = s1, pivot = Offset(16.8f, 8.2f))
    }) {
        drawPath(path = trianglePath, color = tint)
    }

    val t2 = ((t - 0.14f) / 0.86f).coerceIn(0f, 1f)
    val s2 = sampleKeyframes(t2, 0f to 1f, 0.25f to 0.82f, 0.62f to 1.14f, 1f to 1f)
    val dx2 = sampleKeyframes(t2, 0f to 0f, 0.25f to -1.4f, 0.62f to 0.4f, 1f to 0f)
    val dy2 = sampleKeyframes(t2, 0f to 0f, 0.25f to 1.4f, 0.62f to -0.4f, 1f to 0f)
    val r2 = sampleKeyframes(t2, 0f to 0f, 0.25f to -26f, 0.62f to 10f, 1f to 0f)
    withTransform({
        translate(left = dx2, top = dy2)
        rotate(degrees = r2, pivot = Offset(7.2f, 16.7f))
        scale(scaleX = s2, scaleY = s2, pivot = Offset(7.2f, 16.7f))
    }) {
        drawRoundRect(
            color = tint,
            topLeft = Offset(3.7f, 13.2f),
            size = Size(7f, 7f),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }

    val t3 = ((t - 0.20f) / 0.80f).coerceIn(0f, 1f)
    val s3 = sampleKeyframes(t3, 0f to 1f, 0.25f to 0.80f, 0.62f to 1.18f, 1f to 1f)
    val d3 = sampleKeyframes(t3, 0f to 0f, 0.25f to 1.4f, 0.62f to -0.4f, 1f to 0f)
    val r3 = sampleKeyframes(t3, 0f to 0f, 0.25f to 20f, 0.62f to -8f, 1f to 0f)
    withTransform({
        translate(left = d3, top = d3)
        rotate(degrees = r3, pivot = Offset(16.8f, 17.2f))
        scale(scaleX = s3, scaleY = s3, pivot = Offset(16.8f, 17.2f))
    }) {
        drawPath(path = heartPath, color = tint)
    }
}

private fun DrawScope.drawAnimatedProfileIcon(
    progress: Float,
    tint: Color,
    shoulderPath: Path
) {
    val t = progress.coerceIn(0f, 1f)
    val ringScale = sampleKeyframes(t, 0f to 1f, 0.22f to 0.92f, 0.55f to 1.07f, 0.80f to 0.98f, 1f to 1f)
    val headScale = sampleKeyframes(t, 0f to 1f, 0.22f to 0.92f, 0.52f to 1.14f, 0.76f to 0.97f, 1f to 1f)
    val headShiftY = sampleKeyframes(t, 0f to 0f, 0.22f to 1.2f, 0.52f to -2.1f, 0.76f to 0.5f, 1f to 0f)
    val shoulderScale = sampleKeyframes(t, 0f to 1f, 0.25f to 0.96f, 0.58f to 1.06f, 1f to 1f)
    val shoulderShiftY = sampleKeyframes(t, 0f to 0f, 0.25f to 1.1f, 0.58f to -1.1f, 1f to 0f)

    withTransform({
        scale(scaleX = ringScale, scaleY = ringScale, pivot = Offset(12f, 12f))
    }) {
        drawCircle(
            color = tint,
            radius = 9.2f,
            center = Offset(12f, 12f),
            style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    withTransform({
        translate(left = 0f, top = headShiftY)
        scale(scaleX = headScale, scaleY = headScale, pivot = Offset(12f, 9.2f))
    }) {
        drawCircle(color = tint, radius = 3.1f, center = Offset(12f, 9.2f))
    }

    withTransform({
        translate(left = 0f, top = shoulderShiftY)
        scale(scaleX = shoulderScale, scaleY = shoulderScale, pivot = Offset(12f, 20.7f))
    }) {
        drawPath(path = shoulderPath, color = tint)
    }
}

private fun avatarBounceScale(progress: Float): Float {
    val t = progress.coerceIn(0f, 1f)
    return sampleKeyframes(t, 0f to 1f, 0.22f to 0.90f, 0.54f to 1.10f, 0.80f to 0.98f, 1f to 1f)
}

private fun sampleKeyframes(t: Float, vararg frames: Pair<Float, Float>): Float {
    if (frames.isEmpty()) return 0f
    if (t <= frames.first().first) return frames.first().second
    if (t >= frames.last().first) return frames.last().second
    for (i in 0 until frames.lastIndex) {
        val (t0, v0) = frames[i]
        val (t1, v1) = frames[i + 1]
        if (t in t0..t1) {
            val rawFraction = if (t1 > t0) (t - t0) / (t1 - t0) else 1f
            val eased = FastOutSlowInEasing.transform(rawFraction)
            return lerp(v0, v1, eased)
        }
    }
    return frames.last().second
}

private fun buildHomeBodyPath(): Path = Path().apply {
    moveTo(4f, 19f)
    lineTo(4f, 10f)
    cubicTo(4f, 9.52f, 4.21f, 9.08f, 4.56f, 8.78f)
    lineTo(10.8f, 3.9f)
    cubicTo(11.51f, 3.35f, 12.49f, 3.35f, 13.2f, 3.9f)
    lineTo(19.44f, 8.78f)
    cubicTo(19.79f, 9.08f, 20f, 9.52f, 20f, 10f)
    lineTo(20f, 19f)
    cubicTo(20f, 20.1f, 19.1f, 21f, 18f, 21f)
    lineTo(15f, 21f)
    cubicTo(14.45f, 21f, 14f, 20.55f, 14f, 20f)
    lineTo(14f, 15.2f)
    cubicTo(14f, 14.54f, 13.46f, 14f, 12.8f, 14f)
    lineTo(11.2f, 14f)
    cubicTo(10.54f, 14f, 10f, 14.54f, 10f, 15.2f)
    lineTo(10f, 20f)
    cubicTo(10f, 20.55f, 9.55f, 21f, 9f, 21f)
    lineTo(6f, 21f)
    cubicTo(4.9f, 21f, 4f, 20.1f, 4f, 19f)
    close()
}

private fun buildInterestsTrianglePath(): Path = Path().apply {
    moveTo(16.8f, 3.8f)
    lineTo(20.3f, 9.8f)
    cubicTo(20.7f, 10.45f, 20.23f, 11.25f, 19.48f, 11.25f)
    lineTo(14.12f, 11.25f)
    cubicTo(13.37f, 11.25f, 12.9f, 10.45f, 13.3f, 9.8f)
    lineTo(16.8f, 3.8f)
    close()
}

private fun buildInterestsHeartPath(): Path = Path().apply {
    moveTo(16.8f, 20.3f)
    cubicTo(16.55f, 20.3f, 16.32f, 20.2f, 16.14f, 20.04f)
    lineTo(14.08f, 18.14f)
    cubicTo(13.18f, 17.32f, 13.18f, 15.92f, 14.08f, 15.1f)
    cubicTo(14.88f, 14.36f, 16.09f, 14.44f, 16.8f, 15.22f)
    cubicTo(17.51f, 14.44f, 18.72f, 14.36f, 19.52f, 15.1f)
    cubicTo(20.42f, 15.92f, 20.42f, 17.32f, 19.52f, 18.14f)
    lineTo(17.46f, 20.04f)
    cubicTo(17.28f, 20.2f, 17.05f, 20.3f, 16.8f, 20.3f)
    close()
}

private fun buildProfileShoulderPath(): Path = Path().apply {
    moveTo(6.6f, 18.3f)
    cubicTo(7.6f, 15.8f, 9.6f, 14.5f, 12f, 14.5f)
    cubicTo(14.4f, 14.5f, 16.4f, 15.8f, 17.4f, 18.3f)
    cubicTo(15.9f, 19.8f, 14.05f, 20.7f, 12f, 20.7f)
    cubicTo(9.95f, 20.7f, 8.1f, 19.8f, 6.6f, 18.3f)
    close()
}

@Preview(name = "NemoBottomBar - 浅色模式", showBackground = true, widthDp = 412, heightDp = 220)
@Composable
private fun NemoBottomBarLightPreview() {
    NemoTheme(darkTheme = false) {
        NemoBottomBarPreviewContent()
    }
}

@Preview(name = "NemoBottomBar - 深色模式", showBackground = true, widthDp = 412, heightDp = 220)
@Composable
private fun NemoBottomBarDarkPreview() {
    NemoTheme(darkTheme = true) {
        NemoBottomBarPreviewContent()
    }
}

@Composable
private fun NemoBottomBarPreviewContent() {
    val backdrop = rememberLayerBackdrop()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(110.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedRectangle(18.dp))
                    .padding(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedRectangle(10.dp))
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(110.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedRectangle(18.dp))
                    .padding(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f), RoundedRectangle(4.dp))
                )
            }
        }

        NemoBottomBar(
            currentRoute = BottomNavItem.LEARNING.route,
            onNavigate = {},
            backdrop = backdrop,
            enableBackdrop = true,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
