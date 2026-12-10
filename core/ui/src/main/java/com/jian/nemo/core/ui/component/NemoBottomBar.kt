package com.jian.nemo.core.ui.component

import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.jian.nemo.core.ui.component.liquid.LiquidBottomTabs
import com.jian.nemo.core.ui.component.liquid.LiquidBottomTab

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

    // 主题色
    val themePrimary = MaterialTheme.colorScheme.primary

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
        ) { it } + fadeIn(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)),
        exit = slideOutVertically(
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
        ) { it } + fadeOut(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing))
    ) {
        if (backdrop != null) {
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
                            if (item == BottomNavItem.SETTINGS && user != null) {
                                AvatarImage(
                                    username = user.username,
                                    avatarPath = user.avatarUrl,
                                    size = 28.dp,
                                    borderWidth = if (isSelected) 1.5.dp else 0.dp,
                                    borderColor = if (isSelected) themePrimary else Color.Transparent
                                )
                            } else {
                                Icon(
                                    imageVector = item.icon,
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
                NemoBottomBarContainerDark.copy(alpha = 0.4f)
            else
                NemoBottomBarContainerLight.copy(alpha = 0.4f)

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
                                    // 纯主题色背景
                                    drawRect(themePrimary)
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
    isDarkTheme: Boolean,
    user: User? = null,
    modifier: Modifier = Modifier
) {
    val activeContentColor = MaterialTheme.colorScheme.onPrimary
    val inactiveContentColor = if (isDarkTheme) Color.White else Color.Black

    val contentColor = remember(activeFraction, isDarkTheme) {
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
            // 已登录且是“个人”Tab，显示头像
            AvatarImage(
                username = user.username,
                avatarPath = user.avatarUrl,
                size = 24.dp,
                borderWidth = 1.5.dp * activeFraction,
                borderColor = Color.White.copy(alpha = 0.8f * activeFraction)
            )
        } else {
            // 默认显示 Icon
            Icon(
                imageVector = item.icon,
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

    LaunchedEffect(selectedIndex) {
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
                            if (item == BottomNavItem.SETTINGS && user != null) {
                                AvatarImage(
                                    username = user.username,
                                    avatarPath = user.avatarUrl,
                                    size = 22.dp,
                                    borderWidth = 1.5.dp * activeFraction,
                                    borderColor = Color.White.copy(alpha = 0.9f * activeFraction)
                                )
                            } else {
                                Icon(
                                    imageVector = item.icon,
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
