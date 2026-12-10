package com.jian.nemo.core.ui.component.liquid

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.designsystem.theme.NemoPrimaryDark
import com.jian.nemo.core.designsystem.theme.UiPalette
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * ============================================================================
 * 通用液态玻璃按钮架构规范与避坑指南 (Liquid Glass Design & Pitfall Handbook)
 * ============================================================================
 *
 * 核心设计对标官方 Demo 项目 `AndroidLiquidGlass`，封装 3 种开箱即用的标准液态玻璃按钮：
 * 1. [ClearLiquidGlassButton]   : 全透明液态玻璃按钮（纯透镜折射 + 高斯模糊 + 物理弹簧高光，无染色）
 * 2. [FrostedLiquidGlassButton] : 带底色磨砂液态玻璃按钮（默认叠加 30% 纯白轻磨砂底，文字与图标对比度极佳）
 * 3. [ColoredLiquidGlassButton] : 彩色液态玻璃按钮（BlendMode.Hue 色相注入，晶莹宝石质感，严禁加白底）
 *
 * ----------------------------------------------------------------------------
 * 🌟【真液态玻璃物理折射生效的四大必备法则】（想要真正看到玻璃折射必须这样做）
 * ----------------------------------------------------------------------------
 *
 * 为什么有时候感觉“没有玻璃效果”？因为液态玻璃的物理透镜折射（lens）、高斯模糊（blur）和色彩活力（vibrancy）
 * 依赖于 GPU 从真实的底层像素进行光学抓取与折射。要想看到惊艳的玻璃折射，必须满足以下 4 个条件：
 *
 * 1. 【必须显式传入非空采样源 (backdrop != null)】:
 *    若按钮的 `backdrop` 传入 `null`，底层渲染管道不会进行任何光学图层混合，按钮只会以安全独立模式运行，
 *    无法看到底层内容的透镜变形与折射！
 *    想要透镜折射，必须在父容器实例化 `val backdrop = rememberLayerBackdrop()` 并传给按钮 `backdrop = backdrop`。
 *
 * 2. 【被采样的底层内容必须挂载录制图层 (Modifier.layerBackdrop)】:
 *    底层卡片、滚动列表、富文本或图片容器，必须添加 `Modifier.layerBackdrop(backdrop)`。
 *    只有挂载了该修饰符，GPU 才会将底层视图渲染到离屏缓冲区供上层按钮采样。
 *
 * 3. 【必须遵守同级兄弟节点结构 (Sibling Architecture)】:
 *    底层被采样的容器与上层悬浮的按钮必须处于同一父容器（如同一个 Box）下的【兄弟节点】关系！
 *    ⚠️ 严禁父子自包含递归采样（例如给 Scaffold 挂 layerBackdrop，其内部 topBar 按钮又去采样它），
 *    这会在小米设备 (MIUI/HyperOS) 或 Android 14+ 的 Skia 渲染流水线中引发 RenderThread 死锁闪退 (SIGSEGV 11)！
 *
 * 4. 【严禁使用不透明像素盖死光学折射】:
 *    - 阻断层 1：底层与按钮之间【严禁放置 100% 不透明的渐变蒙层或纯色遮罩】，
 *      否则会直接把底层的折射像素完全遮死。
 *    - 阻断层 2：按钮自身的 `surfaceColor` 【必须具备半透明度】（如 `containerColor.copy(alpha = 0.65f)` 或 `0.3f`）。
 *      若 `surfaceColor` 为完全不透明色（alpha = 1.0f），按钮表层直接被涂满，底层的折射渲染将被 100% 遮挡！
 *
 * ----------------------------------------------------------------------------
 * 📋【标准接入代码范本】（以学习卡片与底部悬浮评分按钮为例）
 * ----------------------------------------------------------------------------
 * ```kotlin
 * val cardBackdrop = rememberLayerBackdrop()
 *
 * Box(modifier = Modifier.fillMaxSize()) {
 *     // 1. 底层被采样的卡片/列表容器（挂载 layerBackdrop，不要有任何纯色遮罩盖住它）
 *     Box(
 *         modifier = Modifier
 *             .fillMaxSize()
 *             .layerBackdrop(cardBackdrop)
 *     ) {
 *         LearningCardContent(...)
 *     }
 *
 *     // 2. 悬浮在同级上层的液态玻璃按钮（传入同一个 cardBackdrop，底色带半透明）
 *     FrostedLiquidGlassButton(
 *         onClick = { ... },
 *         backdrop = cardBackdrop,
 *         surfaceColor = containerColor.copy(alpha = 0.65f), // 必须半透明！
 *         border = null,                                     // 磨砂玻璃推荐无描边
 *         modifier = Modifier.align(Alignment.BottomCenter)
 *     ) {
 *         Text("Button")
 *     }
 * }
 * ```
 *
 * ----------------------------------------------------------------------------
 * 💡【何时保持 backdrop = null？】
 * ----------------------------------------------------------------------------
 * - **顶栏返回键/刷新键等独立按钮**：顶栏通常是纯白/单色背景，纯色像素无论怎样折射依然是纯色。
 *   顶栏按钮请【始终保持 backdrop = null】，直接使用 [FrostedLiquidGlassButton]，
 *   借助默认 30% 纯白磨砂底色（Color.White.copy(0.3f)）与漫反射高光凝聚出高级悬浮质感，安全且轻快。
 * ============================================================================
 */

/**
 * 通用液态玻璃按钮基础组件 (Core Liquid Glass Button)
 *
 * 原生液态玻璃核心渲染引擎：
 * 1. 物理透镜折射 [lens] + 色彩活力 [vibrancy] + 柔化高斯模糊 [blur]；
 * 2. 触摸跟随弹簧形变与拖拽拉伸物理效果；
 * 3. 动态 [tint] 色相注入 (BlendMode.Hue) 与 [surfaceColor] 半透底色混合。
 *
 * @param onClick 点击事件回调
 * @param modifier 修饰符
 * @param backdrop 背景采样源 (可选，若为 null 则自动使用空采样并优雅呈现自适应微光质感)
 * @param tint 彩色液态玻璃着色 (如 Nemo 品牌蓝 #0E68FF、活力橙等)
 * @param surfaceColor 玻璃表面半透底色
 * @param shape 按钮轮廓形状，默认为药丸胶囊 [Capsule]
 * @param border 可选外边框
 * @param isInteractive 是否开启物理弹簧拖拽形变与触摸高光反馈
 * @param contentPadding 内容内边距
 * @param content 按钮内容
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    tint: Color = Color.Unspecified,
    tintAlpha: Float = 0.75f,
    surfaceColor: Color = Color.Unspecified,
    shape: Shape = Capsule(),
    border: BorderStroke? = null,
    hasLens: Boolean = true,
    chromaticAberration: Boolean = false,
    isInteractive: Boolean = true,
    enableStylusEnhancement: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val debouncedOnClick = rememberDebouncedOnClick(onClick = onClick)
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(isInteractive, animationScope) {
        if (isInteractive) InteractiveHighlight(animationScope = animationScope) else null
    }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var isStylusHovered by remember(enableStylusEnhancement) { mutableStateOf(false) }
    val hoverProgress by animateFloatAsState(
        targetValue = if (enableStylusEnhancement && isStylusHovered) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "liquidGlassButtonStylusHover"
    )

    val glassRenderModifier = if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                if (!hasLens) vibrancy()
                blur(2f.dp.toPx())
                if (hasLens) {
                    lens(
                        12f.dp.toPx(),
                        24f.dp.toPx(),
                        chromaticAberration = chromaticAberration,
                        saturation = 1.5f
                    )
                }
            },
            layerBlock = if (interactiveHighlight != null) {
                {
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
            } else {
                null
            },
            onDrawSurface = {
                if (tint.isSpecified) {
                    drawRect(tint, blendMode = BlendMode.Hue)
                    drawRect(tint.copy(alpha = tintAlpha))
                }
                if (surfaceColor.isSpecified) {
                    drawRect(surfaceColor)
                }
            }
        )
    } else {
        val fallbackBg = when {
            tint.isSpecified -> tint.copy(alpha = tintAlpha)
            surfaceColor.isSpecified -> surfaceColor
            else -> Color.White.copy(alpha = if (isDark) 0.12f else 0.35f)
        }
        Modifier
            .then(
                if (interactiveHighlight != null) {
                    Modifier.graphicsLayer {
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
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(fallbackBg, shape)
    }

    Row(
        modifier = modifier
            .then(
                if (border != null) Modifier.border(border, shape) else Modifier
            )
            .then(glassRenderModifier)
            .then(
                if (hoverProgress > 0f) {
                    Modifier.stylusHoverOverlay(shape = shape, hoverProgress = hoverProgress, isDarkTheme = isDark)
                } else {
                    Modifier
                }
            )
            .then(
                if (interactiveHighlight != null) {
                    Modifier
                        .then(interactiveHighlight.modifier)
                        .then(interactiveHighlight.gestureModifier)
                } else {
                    Modifier
                }
            )
            .stylusButtonEnhancement(
                enabled = enableStylusEnhancement,
                onHoverChange = { isStylusHovered = it },
                onStylusTap = debouncedOnClick
            )
            .clickable(
                interactionSource = null,
                indication = if (isInteractive) null else LocalIndication.current,
                role = Role.Button,
                onClick = debouncedOnClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * 1. 全透明液态玻璃按钮 (Clear Liquid Glass Button)
 *
 * 极致通透，纯粹基于背景透镜折射与高光，不添加色相与染色覆层。
 * 极简空气感，最适合悬浮于图片、动态壁纸或复杂卡片之上。
 */
@Composable
fun ClearLiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    shape: Shape = Capsule(),
    border: BorderStroke? = null,
    hasLens: Boolean = true,
    chromaticAberration: Boolean = false,
    isInteractive: Boolean = true,
    enableStylusEnhancement: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    LiquidGlassButton(
        onClick = onClick,
        modifier = modifier,
        backdrop = backdrop,
        tint = Color.Unspecified,
        surfaceColor = Color.Unspecified,
        shape = shape,
        border = border,
        hasLens = hasLens,
        chromaticAberration = chromaticAberration,
        isInteractive = isInteractive,
        enableStylusEnhancement = enableStylusEnhancement,
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * 2. 带底色磨砂液态玻璃按钮 (Frosted Surface Liquid Glass Button)
 *
 * 在透镜折射的基础上，叠加一层轻柔半透明底色 (默认随主题自适应：浅色 30% 纯白磨砂，深色 15% 纯白微光)。
 * 无论背景多复杂都能保证极佳的文字可读性与温润触感。
 */
@Composable
fun FrostedLiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    surfaceColor: Color = Color.Unspecified,
    shape: Shape = Capsule(),
    border: BorderStroke? = null,
    hasLens: Boolean = true,
    chromaticAberration: Boolean = false,
    isInteractive: Boolean = true,
    enableStylusEnhancement: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val effectiveSurfaceColor = if (surfaceColor.isSpecified) {
        surfaceColor
    } else {
        Color.White.copy(alpha = if (isDark) 0.15f else 0.3f)
    }

    LiquidGlassButton(
        onClick = onClick,
        modifier = modifier,
        backdrop = backdrop,
        tint = Color.Unspecified,
        surfaceColor = effectiveSurfaceColor,
        shape = shape,
        border = border,
        hasLens = hasLens,
        chromaticAberration = chromaticAberration,
        isInteractive = isInteractive,
        enableStylusEnhancement = enableStylusEnhancement,
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * 3. 彩色液态玻璃按钮 (Colored / Tinted Liquid Glass Button)
 *
 * 采用 BlendMode.Hue 色相图层注入，呈现通透彩色流体质感。
 */
@Composable
fun ColoredLiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = UiPalette.LiquidBrandBlue,
    tintAlpha: Float = 0.75f,
    surfaceColor: Color = Color.Unspecified,
    backdrop: Backdrop? = null,
    shape: Shape = Capsule(),
    border: BorderStroke? = null,
    hasLens: Boolean = true,
    chromaticAberration: Boolean = false,
    isInteractive: Boolean = true,
    enableStylusEnhancement: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    LiquidGlassButton(
        onClick = onClick,
        modifier = modifier,
        backdrop = backdrop,
        tint = tint,
        tintAlpha = tintAlpha,
        surfaceColor = surfaceColor,
        shape = shape,
        border = border,
        hasLens = hasLens,
        chromaticAberration = chromaticAberration,
        isInteractive = isInteractive,
        enableStylusEnhancement = enableStylusEnhancement,
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * iOS 27 液态玻璃按钮样式预设
 */
enum class Ios27GlassButtonStyle {
    /** 标准磨砂折射玻璃，适配常规操作按钮 */
    Filled,

    /** 高厚实主色强调玻璃，适配主行动按钮 */
    Prominent
}

/**
 * iOS 27 风格液态玻璃按钮
 *
 * 复用当前项目标准的透镜折射与模糊参数，叠加 iOS 27 边缘光学特征——
 * 垂直衰减极细外缘暗线（rimShade）、上下双瓣边缘内高光（rimLight）、
 * 浅色柔和下垂投影及按压环境提亮反馈；无采样源时自动降级为静态玻璃绘制。
 *
 * @param onClick 点击事件回调
 * @param modifier 外部布局修饰符
 * @param backdrop 背景采样源
 * @param style 按钮视觉样式（标准玻璃 / 主色强调玻璃）
 * @param tint 强调着色（[Ios27GlassButtonStyle.Prominent] 未指定时默认跟随主题主色）
 * @param shape 按钮轮廓几何形状，默认为药丸胶囊 [Capsule]
 * @param isInteractive 是否启用物理弹簧按压缩放与手势交互
 * @param enableStylusEnhancement 是否启用电容笔悬停高亮与防滑移点击增强
 * @param contentPadding 内容内边距
 * @param content 按钮内容插槽
 */
@Composable
fun Ios27LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    style: Ios27GlassButtonStyle = Ios27GlassButtonStyle.Filled,
    tint: Color = Color.Unspecified,
    shape: Shape = Capsule(),
    isInteractive: Boolean = true,
    enableStylusEnhancement: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val debouncedOnClick = rememberDebouncedOnClick(onClick = onClick)
    val animationScope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isProminent = style == Ios27GlassButtonStyle.Prominent
    val interactiveHighlight = remember(isInteractive, animationScope) {
        if (isInteractive) InteractiveHighlight(animationScope = animationScope) else null
    }
    var isStylusHovered by remember(enableStylusEnhancement) { mutableStateOf(false) }
    val hoverProgress by animateFloatAsState(
        targetValue = if (enableStylusEnhancement && isStylusHovered) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "ios27ButtonStylusHover"
    )

    val pressTarget = if ((interactiveHighlight?.pressProgress ?: 0f) > 0.01f) 1f else 0f
    val ambientLiftProgress by animateFloatAsState(
        targetValue = pressTarget,
        animationSpec = tween(durationMillis = if (pressTarget > 0f) 150 else 60),
        label = "ios27ButtonAmbientLift"
    )

    val resolvedTint = when {
        tint.isSpecified -> tint
        isProminent -> if (isDark) NemoPrimaryDark else NemoPrimary
        else -> Color.Unspecified
    }
    val tintAlpha = if (isProminent) 0.75f else 0.24f

    val glassSurfaceModifier = if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                blur(2f.dp.toPx())
                lens(
                    12f.dp.toPx(),
                    24f.dp.toPx(),
                    chromaticAberration = false,
                    saturation = 1.5f
                )
            },
            highlight = { null },
            shadow = {
                if (isDark) {
                    null
                } else {
                    Shadow(
                        radius = 10f.dp,
                        offset = DpOffset(0.dp, 7.dp),
                        color = UiPalette.Ios27GlassShadowLight
                    )
                }
            },
            layerBlock = if (interactiveHighlight != null) {
                { applyIos27PressTransform(interactiveHighlight) }
            } else {
                null
            },
            onDrawSurface = {
                if (resolvedTint.isSpecified) {
                    drawRect(resolvedTint, blendMode = BlendMode.Hue)
                    drawRect(resolvedTint.copy(alpha = tintAlpha))
                } else if (isDark) {
                    drawRect(UiPalette.Ios27GlassSurfaceDark)
                } else {
                    drawRect(UiPalette.Ios27GlassFaceLiftLight.copy(alpha = 0.14f))
                }
                if (ambientLiftProgress > 0f) {
                    val liftAlpha = (if (isDark) 0.14f else 0.30f) * ambientLiftProgress
                    drawRect(UiPalette.Ios27GlassPressLift.copy(alpha = liftAlpha))
                }
            }
        )
    } else {
        Modifier
            .then(
                if (interactiveHighlight != null) {
                    Modifier.graphicsLayer { applyIos27PressTransform(interactiveHighlight) }
                } else {
                    Modifier
                }
            )
            .then(
                if (!isDark) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = shape,
                        ambientColor = UiPalette.Ios27GlassShadowLight,
                        spotColor = UiPalette.Ios27GlassShadowLight
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .drawWithCache {
                val baseBrush = if (resolvedTint.isSpecified) {
                    Brush.verticalGradient(
                        colors = listOf(
                            resolvedTint.copy(alpha = (tintAlpha + 0.05f).coerceAtMost(1f)),
                            resolvedTint.copy(alpha = tintAlpha)
                        )
                    )
                } else if (isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            UiPalette.Ios27GlassFallbackBgDark,
                            UiPalette.Ios27GlassBodyShadeDark
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            UiPalette.Ios27GlassFallbackBgLight,
                            UiPalette.Ios27GlassSurfaceLight
                        )
                    )
                }
                onDrawBehind {
                    drawRect(brush = baseBrush)
                    if (ambientLiftProgress > 0f) {
                        val liftAlpha = (if (isDark) 0.14f else 0.30f) * ambientLiftProgress
                        drawRect(UiPalette.Ios27GlassPressLift.copy(alpha = liftAlpha))
                    }
                }
            }
    }

    Row(
        modifier = modifier
            .then(glassSurfaceModifier)
            .ios27RimOptics(
                shape = shape,
                isDark = isDark,
                isProminent = isProminent
            )
            .then(
                if (hoverProgress > 0f) {
                    Modifier.stylusHoverOverlay(
                        shape = shape,
                        hoverProgress = hoverProgress,
                        isDarkTheme = isDark
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (interactiveHighlight != null) {
                    Modifier
                        .then(interactiveHighlight.modifier)
                        .then(interactiveHighlight.gestureModifier)
                } else {
                    Modifier
                }
            )
            .stylusButtonEnhancement(
                enabled = enableStylusEnhancement,
                onHoverChange = { isStylusHovered = it },
                onStylusTap = debouncedOnClick
            )
            .clickable(
                interactionSource = null,
                indication = if (isInteractive) null else LocalIndication.current,
                role = Role.Button,
                onClick = debouncedOnClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

private fun GraphicsLayerScope.applyIos27PressTransform(
    interactiveHighlight: InteractiveHighlight
) {
    val width = size.width
    val height = size.height
    if (width <= 0f || height <= 0f) return

    val progress = interactiveHighlight.pressProgress
    val scale = lerp(1f, 1f + 4f.dp.toPx() / height, progress)

    val maxOffset = size.minDimension
    val initialDerivative = 0.05f
    val offset = interactiveHighlight.offset
    translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset)
    translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset)

    val maxDragScale = 4f.dp.toPx() / height
    val offsetAngle = atan2(offset.y, offset.x)
    scaleX = scale +
        maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) *
        (width / height).fastCoerceAtMost(1f)
    scaleY = scale +
        maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) *
        (height / width).fastCoerceAtMost(1f)
}

private fun Modifier.ios27RimOptics(
    shape: Shape,
    isDark: Boolean,
    isProminent: Boolean
): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val outlinePath = Path().apply { addOutline(outline) }

    val lightStrength = if (isProminent) 1.25f else if (isDark) 1.15f else 1.0f
    val topCoreAlpha = ((if (isDark) 0.36f else 0.48f) * lightStrength).coerceAtMost(0.85f)
    val topTailAlpha = ((if (isDark) 0.14f else 0.20f) * lightStrength).coerceAtMost(0.45f)
    val bottomCoreAlpha = topCoreAlpha * (if (isDark) 0.85f else 0.65f)
    val bottomTailAlpha = topTailAlpha * (if (isDark) 0.85f else 0.65f)

    val rimCoreBrush = Brush.verticalGradient(
        0.00f to UiPalette.Ios27GlassRimLight.copy(alpha = topCoreAlpha),
        0.24f to Color.Transparent,
        0.76f to Color.Transparent,
        1.00f to UiPalette.Ios27GlassRimLight.copy(alpha = bottomCoreAlpha)
    )
    val rimTailBrush = Brush.verticalGradient(
        0.00f to UiPalette.Ios27GlassRimLight.copy(alpha = topTailAlpha),
        0.34f to Color.Transparent,
        0.66f to Color.Transparent,
        1.00f to UiPalette.Ios27GlassRimLight.copy(alpha = bottomTailAlpha)
    )

    val sideShadeAlpha = when {
        isProminent -> 0.14f
        isDark -> 0.22f
        else -> 0.24f
    }
    val endShadeAlpha = when {
        isDark -> 0.0f
        isProminent -> 0.05f
        else -> 0.08f
    }
    val rimShadeBrush = Brush.verticalGradient(
        0.00f to UiPalette.Ios27GlassRimShade.copy(alpha = endShadeAlpha),
        0.50f to UiPalette.Ios27GlassRimShade.copy(alpha = sideShadeAlpha),
        1.00f to UiPalette.Ios27GlassRimShade.copy(alpha = endShadeAlpha)
    )

    val hairlineStroke = Stroke(width = 0.75.dp.toPx())
    val coreStroke = Stroke(width = 1.4.dp.toPx())
    val tailStroke = Stroke(width = 3.2.dp.toPx())

    onDrawWithContent {
        drawContent()
        clipPath(outlinePath) {
            drawPath(path = outlinePath, brush = rimTailBrush, style = tailStroke)
            drawPath(path = outlinePath, brush = rimCoreBrush, style = coreStroke)
            drawPath(path = outlinePath, brush = rimShadeBrush, style = hairlineStroke)
        }
    }
}

@Composable
internal fun rememberDebouncedOnClick(
    intervalMs: Long = 350L,
    onClick: () -> Unit
): () -> Unit {
    val currentOnClick by rememberUpdatedState(onClick)
    var lastClickTime by remember { mutableLongStateOf(0L) }
    return remember(intervalMs) {
        {
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastClickTime >= intervalMs) {
                lastClickTime = now
                currentOnClick()
            }
        }
    }
}
