package com.jian.nemo.core.ui.component.common

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.theme.NemoElevationLevel
import com.jian.nemo.core.designsystem.theme.nemoElasticPress
import com.jian.nemo.core.ui.R
import com.jian.nemo.core.ui.animation.LocalNavAnimatedVisibilityScope
import com.jian.nemo.core.ui.component.popup.NemoPopupMenuAnchor
import com.jian.nemo.core.ui.component.surface.NemoMenuItemRecord
import com.jian.nemo.core.ui.component.surface.NemoTonalButton
import com.jian.nemo.core.ui.component.surface.NemoToolbarActionStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class SharedHeaderPhase {
    Idle,
    Tracking,
    Settling,
    Canceling,
}

data class SharedHeaderMenuSpec(
    val items: List<NemoMenuItemRecord>,
    val onSelect: (item: NemoMenuItemRecord, index: Int) -> Unit,
    val onOpenChange: (Boolean) -> Unit = {},
    val onAnchorCenterChanged: ((Offset) -> Unit)? = null,
)

data class SharedHeaderAction(
    val key: Any,
    val visualKey: Any = key,
    val contentDescription: String = "",
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val onLongClick: (() -> Unit)? = null,
    val menu: SharedHeaderMenuSpec? = null,
    val content: @Composable () -> Unit,
)

data class SharedHeaderGroup(
    val key: Any,
    val actions: List<SharedHeaderAction>,
    val style: NemoToolbarActionStyle = NemoToolbarActionStyle.Merged,
    val hidden: Boolean = false,
) {
    init {
        require(actions.map { it.key }.distinct().size == actions.size) {
            "Duplicate shared header action keys"
        }
    }
}

internal data class SharedHeaderTransitionFrame(
    val fromEntryId: Any?,
    val toEntryId: Any?,
    val phase: SharedHeaderPhase = SharedHeaderPhase.Idle,
    val gestureProgress: Float = 0f,
)

internal data class SharedHeaderEntry(
    val id: Any,
    val isActive: Boolean,
    val isExiting: Boolean,
    val showBackButton: Boolean,
    val onBack: () -> Unit,
    val backButtonSize: Dp,
    val leadingGroups: List<SharedHeaderGroup>,
    val trailingGroups: List<SharedHeaderGroup>,
    val hasLegacyActions: Boolean,
    val legacyActionsContent: (@Composable RowScope.() -> Unit)?,
)

@Stable
class SharedHeaderController {
    private val entries = mutableStateListOf<SharedHeaderEntry>()
    private val entryTrailingWidthsPx = mutableStateMapOf<Any, Int>()
    private var trackingSourceId by mutableStateOf<Any?>(null)
    private var trackingTargetId by mutableStateOf<Any?>(null)
    private var trackingProgress by mutableFloatStateOf(0f)
    private var trackingPhase by mutableStateOf(SharedHeaderPhase.Idle)
    private var lastCommittedId by mutableStateOf<Any?>(null)

    internal val activeEntry: SharedHeaderEntry? by derivedStateOf {
        entries.lastOrNull { it.isActive }
    }

    internal val frame: SharedHeaderTransitionFrame by derivedStateOf {
        val currentActive = entries.lastOrNull { it.isActive }
        val exiting = entries.lastOrNull { it.isExiting && it.id !== currentActive?.id }
        when (trackingPhase) {
            SharedHeaderPhase.Tracking -> {
                val fromId = trackingSourceId ?: exiting?.id ?: lastCommittedId
                val toId = trackingTargetId ?: currentActive?.id
                SharedHeaderTransitionFrame(
                    fromEntryId = fromId,
                    toEntryId = toId,
                    phase = SharedHeaderPhase.Tracking,
                    gestureProgress = trackingProgress.coerceIn(0f, 1f),
                )
            }
            SharedHeaderPhase.Canceling -> {
                val fromId = trackingSourceId ?: currentActive?.id
                val toId = trackingTargetId ?: currentActive?.id
                SharedHeaderTransitionFrame(
                    fromEntryId = fromId,
                    toEntryId = toId,
                    phase = SharedHeaderPhase.Canceling,
                    gestureProgress = 0f,
                )
            }
            else -> {
                val toId = currentActive?.id
                val fromId = exiting?.id ?: lastCommittedId ?: toId
                val phase = if (fromId !== toId && (fromId != null || toId != null)) {
                    SharedHeaderPhase.Settling
                } else {
                    SharedHeaderPhase.Idle
                }
                SharedHeaderTransitionFrame(
                    fromEntryId = fromId,
                    toEntryId = toId,
                    phase = phase,
                    gestureProgress = if (phase == SharedHeaderPhase.Settling) 1f else 0f,
                )
            }
        }
    }

    var activeActionsWidthPx by mutableIntStateOf(0)
        private set

    fun trailingWidthPxFor(entryId: Any): Int = entryTrailingWidthsPx[entryId] ?: 0

    internal fun entryById(id: Any?): SharedHeaderEntry? =
        if (id == null) null else entries.lastOrNull { it.id === id }

    internal fun updateTrailingWidth(entryId: Any, widthPx: Int) {
        if (entryTrailingWidthsPx[entryId] != widthPx) {
            entryTrailingWidthsPx[entryId] = widthPx
        }
        if (activeEntry?.id === entryId && activeActionsWidthPx != widthPx) {
            activeActionsWidthPx = widthPx
        }
    }

    internal fun commitActive(entryId: Any?) {
        lastCommittedId = entryId
        if (trackingPhase != SharedHeaderPhase.Tracking) {
            trackingPhase = SharedHeaderPhase.Idle
            trackingSourceId = null
            trackingTargetId = null
            trackingProgress = 0f
        }
    }

    fun reportSwipeBackProgress(progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped <= 0.001f) {
            if (trackingPhase == SharedHeaderPhase.Tracking) {
                trackingPhase = SharedHeaderPhase.Canceling
                trackingProgress = 0f
            }
            return
        }
        val currentActive = entries.lastOrNull { it.isActive }
        val exiting = entries.lastOrNull { it.isExiting && it.id !== currentActive?.id }
        if (trackingPhase != SharedHeaderPhase.Tracking) {
            trackingSourceId = exiting?.id ?: lastCommittedId ?: currentActive?.id
            trackingTargetId = currentActive?.id
        } else if (trackingTargetId == null && currentActive != null && currentActive.id !== trackingSourceId) {
            trackingTargetId = currentActive.id
        }
        trackingProgress = clamped
        trackingPhase = SharedHeaderPhase.Tracking
    }

    fun endSwipeBack(committed: Boolean) {
        if (trackingPhase == SharedHeaderPhase.Idle) return
        if (committed) {
            trackingPhase = SharedHeaderPhase.Settling
            trackingProgress = 1f
        } else {
            trackingPhase = SharedHeaderPhase.Canceling
            trackingProgress = 0f
        }
    }

    internal fun clearSwipeTracking() {
        trackingPhase = SharedHeaderPhase.Idle
        trackingSourceId = null
        trackingTargetId = null
        trackingProgress = 0f
    }

    internal fun upsert(entry: SharedHeaderEntry) {
        val index = entries.indexOfFirst { it.id === entry.id }
        if (index >= 0) {
            entries[index] = entry
        } else {
            entries.add(entry)
        }
    }

    internal fun remove(id: Any) {
        entries.removeAll { it.id === id }
        entryTrailingWidthsPx.remove(id)
        if (lastCommittedId === id) {
            lastCommittedId = entries.lastOrNull { it.isActive }?.id
        }
        if (trackingSourceId === id || trackingTargetId === id) {
            clearSwipeTracking()
        }
    }
}

val LocalSharedHeaderController = staticCompositionLocalOf<SharedHeaderController?> { null }

@Composable
fun rememberSharedHeaderController(): SharedHeaderController = remember { SharedHeaderController() }

@Composable
fun rememberRegisterSharedHeader(
    showBackButton: Boolean,
    onBack: () -> Unit,
    backdrop: Any? = null,
    backButtonSize: Dp = 48.dp,
    chromaticAberration: Boolean = false,
    leadingGroups: List<SharedHeaderGroup> = emptyList(),
    trailingGroups: List<SharedHeaderGroup> = emptyList(),
    hasActions: Boolean = false,
    actionsContent: (@Composable RowScope.() -> Unit)? = null,
): Boolean = rememberRegisterSharedHeaderEntry(
    showBackButton = showBackButton,
    onBack = onBack,
    backdrop = backdrop,
    backButtonSize = backButtonSize,
    chromaticAberration = chromaticAberration,
    leadingGroups = leadingGroups,
    trailingGroups = trailingGroups,
    hasActions = hasActions,
    actionsContent = actionsContent,
) != null

@Composable
fun rememberRegisterSharedHeaderEntry(
    showBackButton: Boolean,
    onBack: () -> Unit,
    backdrop: Any? = null,
    backButtonSize: Dp = 48.dp,
    chromaticAberration: Boolean = false,
    leadingGroups: List<SharedHeaderGroup> = emptyList(),
    trailingGroups: List<SharedHeaderGroup> = emptyList(),
    hasActions: Boolean = false,
    actionsContent: (@Composable RowScope.() -> Unit)? = null,
): Any? {
    val controller = LocalSharedHeaderController.current
    val navAnimatedScope = LocalNavAnimatedVisibilityScope.current
    val hasLeading = showBackButton || leadingGroups.any { it.actions.isNotEmpty() }
    val hasStructuredTrailing = trailingGroups.any { it.actions.isNotEmpty() }
    val hasLegacyTrailing = !hasStructuredTrailing && hasActions && actionsContent != null
    val isHosted = controller != null && navAnimatedScope != null && (hasLeading || hasStructuredTrailing || hasLegacyTrailing)

    if (!isHosted) return null

    val entryId = remember { Any() }
    val backLabel = stringResource(R.string.core_common_btn_back)
    val resolvedLeadingGroups = if (leadingGroups.isNotEmpty()) {
        leadingGroups
    } else if (showBackButton) {
        listOf(
            SharedHeaderGroup(
                key = "navigation",
                actions = listOf(
                    SharedHeaderAction(
                        key = "back",
                        visualKey = backButtonSize,
                        contentDescription = backLabel,
                        onClick = onBack,
                    ) {
                        Icon(
                            painter = painterResource(
                                id = com.jian.nemo.core.designsystem.R.drawable.ic_arrow_back_rounded_wght700,
                            ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(backButtonSize * (26f / 48f)),
                        )
                    },
                ),
                style = NemoToolbarActionStyle.Separated,
            ),
        )
    } else {
        emptyList()
    }

    val targetState = navAnimatedScope!!.transition.targetState
    val isActive = targetState == EnterExitState.Visible
    val isExiting = targetState == EnterExitState.PostExit

    SideEffect {
        controller!!.upsert(
            SharedHeaderEntry(
                id = entryId,
                isActive = isActive,
                isExiting = isExiting,
                showBackButton = showBackButton,
                onBack = onBack,
                backButtonSize = backButtonSize,
                leadingGroups = resolvedLeadingGroups,
                trailingGroups = trailingGroups,
                hasLegacyActions = hasLegacyTrailing,
                legacyActionsContent = actionsContent,
            ),
        )
    }

    DisposableEffect(controller, entryId) {
        onDispose {
            controller?.remove(entryId)
        }
    }

    return entryId
}

/**
 * 顶栏单槽位视觉规格，用于判定跨页面切换时是否可复用同一按钮底框。
 */
internal sealed interface HeaderSlotSpec {
    val buttonSize: Dp
    val hidden: Boolean get() = false

    data class SingleButton(
        val action: SharedHeaderAction,
        override val buttonSize: Dp,
        override val hidden: Boolean = false,
    ) : HeaderSlotSpec

    data class MergedGroup(
        val groupKey: Any,
        val actions: List<SharedHeaderAction>,
        override val buttonSize: Dp,
        override val hidden: Boolean = false,
    ) : HeaderSlotSpec

    data class LegacyActions(
        val entryId: Any,
        val content: @Composable RowScope.() -> Unit,
        override val buttonSize: Dp,
    ) : HeaderSlotSpec
}

internal fun flattenHeaderSlots(
    groups: List<SharedHeaderGroup>,
    buttonSize: Dp,
    reverseForTrailing: Boolean,
    legacyEntryId: Any? = null,
    legacyContent: (@Composable RowScope.() -> Unit)? = null,
): List<HeaderSlotSpec> {
    val visible = groups.filterNot { it.actions.isEmpty() }
    val visualLeftToRight = buildList {
        if (visible.isNotEmpty()) {
            visible.forEach { group ->
                if (group.style == NemoToolbarActionStyle.Merged && group.actions.size > 1) {
                    add(
                        HeaderSlotSpec.MergedGroup(
                            groupKey = group.key,
                            actions = group.actions,
                            buttonSize = buttonSize,
                            hidden = group.hidden,
                        ),
                    )
                } else {
                    group.actions.forEach { action ->
                        add(
                            HeaderSlotSpec.SingleButton(
                                action = action,
                                buttonSize = buttonSize,
                                hidden = group.hidden,
                            ),
                        )
                    }
                }
            }
        } else if (legacyEntryId != null && legacyContent != null) {
            add(
                HeaderSlotSpec.LegacyActions(
                    entryId = legacyEntryId,
                    content = legacyContent,
                    buttonSize = buttonSize,
                ),
            )
        }
    }
    return if (reverseForTrailing) visualLeftToRight.asReversed() else visualLeftToRight
}

internal fun canSlotTakeOver(previous: HeaderSlotSpec, next: HeaderSlotSpec): Boolean {
    if (previous.buttonSize != next.buttonSize) return false
    return when {
        previous is HeaderSlotSpec.SingleButton && next is HeaderSlotSpec.SingleButton -> true
        previous is HeaderSlotSpec.MergedGroup && next is HeaderSlotSpec.MergedGroup ->
            previous.actions.size == next.actions.size
        previous is HeaderSlotSpec.LegacyActions && next is HeaderSlotSpec.LegacyActions ->
            previous.entryId === next.entryId
        else -> false
    }
}

internal fun isSlotVisualSame(previous: HeaderSlotSpec, next: HeaderSlotSpec): Boolean {
    return when {
        previous is HeaderSlotSpec.SingleButton && next is HeaderSlotSpec.SingleButton ->
            previous.action.key == next.action.key &&
                previous.action.visualKey == next.action.visualKey
        previous is HeaderSlotSpec.MergedGroup && next is HeaderSlotSpec.MergedGroup ->
            previous.actions.size == next.actions.size &&
                previous.actions.indices.all { idx ->
                    previous.actions[idx].key == next.actions[idx].key &&
                        previous.actions[idx].visualKey == next.actions[idx].visualKey
                }
        previous is HeaderSlotSpec.LegacyActions && next is HeaderSlotSpec.LegacyActions ->
            previous.entryId === next.entryId
        else -> false
    }
}

@Stable
private class SlotGlyphSwapState {
    var outgoingContent by mutableStateOf<(@Composable () -> Unit)?>(null)
    val swap = Animatable(1f)
    private var swapJob: Job? = null

    fun triggerSwap(
        scope: CoroutineScope,
        leavingContent: @Composable () -> Unit,
    ) {
        val startFrom = if (swap.isRunning) (1f - swap.value).coerceIn(0f, 1f) else 0f
        outgoingContent = leavingContent
        swapJob?.cancel()
        swapJob = scope.launch {
            swap.snapTo(startFrom)
            swap.animateTo(
                targetValue = 1f,
                animationSpec = HeaderSprings.presence.toSpringSpec(),
            )
            outgoingContent = null
        }
    }

    fun cancel() {
        swapJob?.cancel()
        outgoingContent = null
    }
}

@Stable
private class SlotRenderState(
    val instanceId: Long,
    initialSpec: HeaderSlotSpec,
) {
    var spec by mutableStateOf(initialSpec)
    val presence = Animatable(0f)
    val pulse = Animatable(0f)
    val glyphSwaps = mutableStateMapOf<Int, SlotGlyphSwapState>()
    var startOffsetPx by mutableIntStateOf(0)
    var endOffsetPx by mutableIntStateOf(0)
    var hasMeasuredOffset by mutableStateOf(false)
    var isExiting by mutableStateOf(false)

    private var presenceJob: Job? = null
    private var pulseJob: Job? = null

    fun animateIn(scope: CoroutineScope) {
        isExiting = false
        presenceJob?.cancel()
        presenceJob = scope.launch {
            presence.animateTo(
                targetValue = 1f,
                animationSpec = HeaderSprings.presence.toSpringSpec(),
            )
        }
    }

    fun takeOver(scope: CoroutineScope, next: HeaderSlotSpec) {
        val previous = spec
        spec = next
        isExiting = false
        if (isSlotVisualSame(previous, next)) return

        if (presence.value < 0.999f || presence.isRunning) {
            presenceJob?.cancel()
            presenceJob = scope.launch {
                presence.snapTo(1f)
            }
        }

        var hasGlyphChanged = false
        when {
            previous is HeaderSlotSpec.SingleButton && next is HeaderSlotSpec.SingleButton -> {
                hasGlyphChanged = true
                glyphSwaps.getOrPut(0) { SlotGlyphSwapState() }
                    .triggerSwap(scope, previous.action.content)
            }
            previous is HeaderSlotSpec.MergedGroup && next is HeaderSlotSpec.MergedGroup -> {
                next.actions.indices.forEach { idx ->
                    val prevAction = previous.actions[idx]
                    val nextAction = next.actions[idx]
                    if (prevAction.key != nextAction.key || prevAction.visualKey != nextAction.visualKey) {
                        hasGlyphChanged = true
                        glyphSwaps.getOrPut(idx) { SlotGlyphSwapState() }
                            .triggerSwap(scope, prevAction.content)
                    }
                }
            }
        }

        if (hasGlyphChanged) {
            val startFrom = if (pulse.isRunning) pulse.value.coerceIn(0f, 0.95f) else 0f
            pulseJob?.cancel()
            pulseJob = scope.launch {
                pulse.snapTo(startFrom)
                val remainingMs = ((1f - startFrom) * HeaderMotionTokens.PULSE_DURATION_MS)
                    .roundToInt()
                    .coerceAtLeast(16)
                pulse.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing),
                )
                pulse.snapTo(0f)
            }
        }
    }

    fun animateOut(scope: CoroutineScope, onFinished: () -> Unit) {
        if (isExiting) return
        isExiting = true
        pulseJob?.cancel()
        glyphSwaps.values.forEach { it.cancel() }
        presenceJob?.cancel()
        presenceJob = scope.launch {
            presence.animateTo(
                targetValue = 0f,
                animationSpec = HeaderSprings.presence.toSpringSpec(),
            )
            onFinished()
        }
    }
}

/**
 * 共享顶栏悬浮层：
 * - 每个按钮/合并胶囊在自身几何中心独立做 1.2 ↔ 1.0 欠阻尼弹簧进退场（416ms / bounce 0.25）；
 * - 跨页面同槽位且容器形态一致时，底框留驻不消失，仅内部图标做 0.2 ↔ 1.0 原地缩放交叉替换，并叠加 900ms 非对称容器膨胀脉冲；
 * - 消失或形态变更的按钮锚定在原坐标层离场淡出，不挤压活跃按钮布局。
 */
@Composable
fun SharedHeaderOverlay(
    controller: SharedHeaderController,
    modifier: Modifier = Modifier,
) {
    val activeEntry = controller.activeEntry
    val frame = controller.frame

    LaunchedEffect(frame.toEntryId, frame.phase) {
        if (frame.phase == SharedHeaderPhase.Settling || frame.phase == SharedHeaderPhase.Idle) {
            controller.commitActive(frame.toEntryId)
        } else if (frame.phase == SharedHeaderPhase.Canceling) {
            controller.clearSwipeTracking()
        }
    }

    val leadingSpecs = remember(activeEntry) {
        if (activeEntry == null) {
            emptyList()
        } else {
            flattenHeaderSlots(
                groups = activeEntry.leadingGroups,
                buttonSize = activeEntry.backButtonSize,
                reverseForTrailing = false,
            )
        }
    }

    val trailingSpecs = remember(activeEntry) {
        if (activeEntry == null) {
            emptyList()
        } else {
            flattenHeaderSlots(
                groups = activeEntry.trailingGroups,
                buttonSize = activeEntry.backButtonSize,
                reverseForTrailing = true,
                legacyEntryId = if (activeEntry.hasLegacyActions) activeEntry.id else null,
                legacyContent = if (activeEntry.hasLegacyActions) activeEntry.legacyActionsContent else null,
            )
        }
    }

    val minRowHeight = (activeEntry?.backButtonSize ?: 48.dp) + 12.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minRowHeight)
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            HeaderSideSlotMotionHost(
                targetSpecs = leadingSpecs,
                isTrailing = false,
            )

            HeaderSideSlotMotionHost(
                targetSpecs = trailingSpecs,
                isTrailing = true,
                onActiveWidthChanged = { widthPx ->
                    activeEntry?.let { controller.updateTrailingWidth(it.id, widthPx) }
                },
            )
        }
    }
}

@Composable
private fun HeaderSideSlotMotionHost(
    targetSpecs: List<HeaderSlotSpec>,
    isTrailing: Boolean,
    onActiveWidthChanged: ((Int) -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val nextId = remember { mutableIntStateOf(1) }
    val activeStates = remember { mutableStateListOf<SlotRenderState>() }
    val exitingStates = remember { mutableStateListOf<SlotRenderState>() }
    var hostCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    LaunchedEffect(targetSpecs) {
        val previous = activeStates.toList()
        val nextActive = mutableListOf<SlotRenderState>()

        for (index in targetSpecs.indices) {
            val targetSpec = targetSpecs[index]
            val prevState = previous.getOrNull(index)
            if (prevState != null && canSlotTakeOver(prevState.spec, targetSpec)) {
                prevState.takeOver(scope, targetSpec)
                nextActive.add(prevState)
            } else {
                if (prevState != null) {
                    exitingStates.add(prevState)
                    prevState.animateOut(scope) {
                        exitingStates.remove(prevState)
                    }
                }
                val created = SlotRenderState(
                    instanceId = nextId.intValue++.toLong(),
                    initialSpec = targetSpec,
                )
                created.animateIn(scope)
                nextActive.add(created)
            }
        }

        if (previous.size > targetSpecs.size) {
            for (index in targetSpecs.size until previous.size) {
                val leaving = previous[index]
                exitingStates.add(leaving)
                leaving.animateOut(scope) {
                    exitingStates.remove(leaving)
                }
            }
        }

        activeStates.clear()
        activeStates.addAll(nextActive)
    }

    if (activeStates.isEmpty() && exitingStates.isEmpty()) return

    val orderedActive = if (isTrailing) activeStates.asReversed() else activeStates

    Box(
        modifier = Modifier.onGloballyPositioned { coords ->
            hostCoordinates = coords
        },
        contentAlignment = if (isTrailing) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        exitingStates.forEach { state ->
            key(state.instanceId) {
                Box(
                    modifier = Modifier.then(
                        if (state.hasMeasuredOffset) {
                            Modifier.offset {
                                IntOffset(
                                    x = if (isTrailing) -state.endOffsetPx else state.startOffsetPx,
                                    y = 0,
                                )
                            }
                        } else {
                            Modifier
                        },
                    ),
                ) {
                    HeaderPresenceSlotItem(
                        state = state,
                        interactive = false,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.onSizeChanged { size ->
                onActiveWidthChanged?.invoke(size.width)
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                8.dp,
                if (isTrailing) Alignment.End else Alignment.Start,
            ),
        ) {
            orderedActive.forEach { state ->
                key(state.instanceId) {
                    Box(
                        modifier = Modifier.onGloballyPositioned { itemCoords ->
                            val parentCoords = hostCoordinates
                            if (parentCoords != null && parentCoords.isAttached && itemCoords.isAttached) {
                                val relative = parentCoords.localPositionOf(itemCoords)
                                val leftPx = relative.x.roundToInt()
                                val parentWidth = parentCoords.size.width
                                val itemWidth = itemCoords.size.width
                                state.startOffsetPx = leftPx
                                state.endOffsetPx = (parentWidth - (leftPx + itemWidth)).coerceAtLeast(0)
                                state.hasMeasuredOffset = true
                            }
                        },
                    ) {
                        HeaderPresenceSlotItem(
                            state = state,
                            interactive = !state.isExiting && state.presence.value > 0.6f,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderPresenceSlotItem(
    state: SlotRenderState,
    interactive: Boolean,
) {
    val presenceValue = state.presence.value
    if (presenceValue <= 0.002f && state.isExiting) return

    val pulseProgress = state.pulse.value
    val isRest = !state.isExiting &&
        presenceValue >= 0.999f &&
        (pulseProgress <= 0f || pulseProgress >= 1f)

    val isHidden = state.spec.hidden
    val effectiveInteractive = interactive && !isHidden

    val presenceModifier = when {
        isHidden -> Modifier.graphicsLayer { alpha = 0f }
        isRest -> Modifier
        else -> {
            val baseScale = lerp(HeaderMotionTokens.ABSENT_SCALE, 1f, presenceValue)
            val pulseScale = HeaderSprings.pulseScaleAt(pulseProgress)
            Modifier.graphicsLayer {
                alpha = presenceValue.coerceIn(0f, 1f)
                scaleX = baseScale * pulseScale.scaleX
                scaleY = baseScale * pulseScale.scaleY
            }
        }
    }

    Box(modifier = presenceModifier) {
        when (val spec = state.spec) {
            is HeaderSlotSpec.SingleButton -> {
                SingleHeaderButtonSlot(
                    action = spec.action,
                    buttonSize = spec.buttonSize,
                    swapState = state.glyphSwaps[0],
                    interactive = effectiveInteractive,
                )
            }
            is HeaderSlotSpec.MergedGroup -> {
                MergedHeaderGroupSlot(
                    actions = spec.actions,
                    buttonSize = spec.buttonSize,
                    glyphSwaps = state.glyphSwaps,
                    interactive = effectiveInteractive,
                )
            }
            is HeaderSlotSpec.LegacyActions -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    spec.content.invoke(this)
                }
            }
        }
    }
}

@Composable
private fun SwappableGlyphBox(
    swapState: SlotGlyphSwapState?,
    content: @Composable () -> Unit,
) {
    val outgoing = swapState?.outgoingContent
    if (outgoing == null) {
        content()
        return
    }
    val progress = swapState.swap.value
    val outShown = 1f - progress
    val inShown = progress
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.graphicsLayer {
                val clamped = outShown.coerceIn(0f, 1f)
                val s = HeaderMotionTokens.SWAPPED_GLYPH_SCALE +
                    (1f - HeaderMotionTokens.SWAPPED_GLYPH_SCALE) * outShown
                alpha = clamped
                scaleX = s
                scaleY = s
            },
            contentAlignment = Alignment.Center,
        ) {
            outgoing()
        }
        Box(
            modifier = Modifier.graphicsLayer {
                val clamped = inShown.coerceIn(0f, 1f)
                val s = HeaderMotionTokens.SWAPPED_GLYPH_SCALE +
                    (1f - HeaderMotionTokens.SWAPPED_GLYPH_SCALE) * inShown
                alpha = clamped
                scaleX = s
                scaleY = s
            },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun SingleHeaderButtonSlot(
    action: SharedHeaderAction,
    buttonSize: Dp,
    swapState: SlotGlyphSwapState?,
    interactive: Boolean,
) {
    val menuSpec = action.menu
    if (menuSpec != null && menuSpec.items.isNotEmpty()) {
        NemoPopupMenuAnchor(
            items = menuSpec.items,
            modifier = Modifier
                .defaultMinSize(minWidth = buttonSize, minHeight = buttonSize)
                .height(buttonSize),
            onSelect = menuSpec.onSelect,
            onOpenChange = menuSpec.onOpenChange,
            onAnchorBoundsChanged = menuSpec.onAnchorCenterChanged?.let { callback ->
                { bounds -> callback(bounds.center) }
            },
            contentWithOpen = { openMenu ->
                NemoTonalButton(
                    onClick = openMenu,
                    enabled = interactive && action.enabled,
                    shape = Capsule(),
                    elevationLevel = NemoElevationLevel.None,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = buttonSize, minHeight = buttonSize)
                        .height(buttonSize)
                        .semantics {
                            if (action.contentDescription.isNotBlank()) {
                                contentDescription = action.contentDescription
                            }
                        },
                ) {
                    SwappableGlyphBox(
                        swapState = swapState,
                        content = action.content,
                    )
                }
            },
        )
        return
    }
    NemoTonalButton(
        onClick = action.onClick,
        enabled = interactive && action.enabled,
        shape = Capsule(),
        elevationLevel = NemoElevationLevel.None,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .defaultMinSize(minWidth = buttonSize, minHeight = buttonSize)
            .height(buttonSize)
            .semantics {
                if (action.contentDescription.isNotBlank()) {
                    contentDescription = action.contentDescription
                }
            },
    ) {
        SwappableGlyphBox(
            swapState = swapState,
            content = action.content,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MergedHeaderGroupSlot(
    actions: List<SharedHeaderAction>,
    buttonSize: Dp,
    glyphSwaps: Map<Int, SlotGlyphSwapState>,
    interactive: Boolean,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val containerColor = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surface

    Row(
        modifier = Modifier
            .height(buttonSize)
            .nemoElasticPress(enabled = interactive, maxGrowthDp = 16.dp)
            .clip(Capsule())
            .background(containerColor)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        actions.forEachIndexed { idx, action ->
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(buttonSize - 4.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = interactive && action.enabled,
                        role = Role.Button,
                        onClick = action.onClick,
                        onLongClick = action.onLongClick,
                    )
                    .semantics {
                        if (action.contentDescription.isNotBlank()) {
                            contentDescription = action.contentDescription
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides if (action.enabled) {
                        colorScheme.onSurface
                    } else {
                        colorScheme.onSurface.copy(alpha = 0.38f)
                    },
                ) {
                    SwappableGlyphBox(
                        swapState = glyphSwaps[idx],
                        content = action.content,
                    )
                }
            }
        }
    }
}
