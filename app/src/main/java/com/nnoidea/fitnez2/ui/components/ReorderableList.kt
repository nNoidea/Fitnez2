package com.nnoidea.fitnez2.ui.components

import android.content.Context
import android.os.VibrationEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val DEFAULT_LONG_PRESS_TIMEOUT_MS = 250L
private const val AUTO_SCROLL_EDGE_DP = 72f
private const val AUTO_SCROLL_MAX_SPEED_DP = 14f
private const val DRAG_LIFT_SCALE = 1.03f
private const val DRAG_ELEVATION_DP = 12f

internal data class ReorderItemBounds(
    val key: Any,
    val index: Int,
    val offset: Int,
    val size: Int
) {
    val center: Float get() = offset + size / 2f
}

internal fun findSwapTargetIndex(
    draggedKey: Any,
    draggedVisualTop: Float,
    draggedSize: Int,
    dragDeltaY: Float,
    visibleItems: List<ReorderItemBounds>,
    isDraggableKey: (Any) -> Boolean
): Int? {
    val draggable = visibleItems.filter { isDraggableKey(it.key) }
    val pos = draggable.indexOfFirst { it.key == draggedKey }
    if (pos == -1) return null

    val visualCenter = draggedVisualTop + draggedSize / 2f
    if (dragDeltaY >= 0f && pos < draggable.lastIndex) {
        val next = draggable[pos + 1]
        if (visualCenter > next.center) return next.index
    }
    if (dragDeltaY <= 0f && pos > 0) {
        val prev = draggable[pos - 1]
        if (visualCenter < prev.center) return prev.index
    }
    return null
}

internal fun computeAutoScrollDeltaPx(
    pointerY: Float,
    viewportStart: Int,
    viewportEnd: Int,
    edgeZonePx: Float,
    maxSpeedPxPerFrame: Float
): Float {
    if (edgeZonePx <= 0f || maxSpeedPxPerFrame <= 0f) return 0f
    val topThreshold = viewportStart + edgeZonePx
    val bottomThreshold = viewportEnd - edgeZonePx
    return when {
        pointerY < topThreshold -> {
            val fraction = ((topThreshold - pointerY) / edgeZonePx).coerceIn(0f, 1f)
            -maxSpeedPxPerFrame * fraction
        }
        pointerY > bottomThreshold -> {
            val fraction = ((pointerY - bottomThreshold) / edgeZonePx).coerceIn(0f, 1f)
            maxSpeedPxPerFrame * fraction
        }
        else -> 0f
    }
}

@Stable
class ReorderableListState internal constructor(
    private val lazyListState: LazyListState,
    private val scope: CoroutineScope,
    private val context: Context,
    private val headerItemCount: Int,
    private val isDraggableKey: (Any) -> Boolean,
    private val onMoveState: State<(fromIndex: Int, toIndex: Int) -> Unit>,
    private val onDragStartState: State<() -> Unit>,
    private val onDragEndState: State<() -> Unit>
) {
    var draggingKey by mutableStateOf<Any?>(null)
        private set

    var settlingKey by mutableStateOf<Any?>(null)
        private set

    private var visualTopPx by mutableFloatStateOf(0f)
    private var expectedLazyIndex by mutableStateOf<Int?>(null)
    private var lastPointerY by mutableFloatStateOf(0f)
    private var edgeZonePx by mutableFloatStateOf(0f)
    private var maxScrollSpeedPx by mutableFloatStateOf(0f)
    private var settlingOffsetY = Animatable(0f)
    private var autoScrollJob: Job? = null

    fun itemTranslationY(key: Any): Float {
        if (draggingKey == key) {
            val info = findVisibleItemByKey(key) ?: return 0f
            return visualTopPx - info.offset.toFloat()
        }
        if (settlingKey == key) {
            return settlingOffsetY.value
        }
        return 0f
    }

    internal fun findDraggableItemAt(pointerY: Float): LazyListItemInfo? =
        lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            isDraggableKey(item.key) &&
                pointerY >= item.offset.toFloat() &&
                pointerY <= (item.offset + item.size).toFloat()
        }

    internal fun startDrag(
        item: LazyListItemInfo,
        pointerY: Float,
        edgeZonePx: Float,
        maxScrollSpeedPx: Float
    ) {
        autoScrollJob?.cancel()
        autoScrollJob = null
        settlingKey = null
        draggingKey = item.key
        visualTopPx = item.offset.toFloat()
        expectedLazyIndex = null
        lastPointerY = pointerY
        this.edgeZonePx = edgeZonePx
        this.maxScrollSpeedPx = maxScrollSpeedPx

        onDragStartState.value.invoke()
        HapticEngine.performSpringSnap(context, scale = 0.7f)
        updateAutoScroll()
    }

    internal fun onDragBy(deltaY: Float, pointerY: Float) {
        val activeKey = draggingKey ?: return
        val current = findVisibleItemByKey(activeKey) ?: return
        val layoutInfo = lazyListState.layoutInfo
        val minTop = layoutInfo.viewportStartOffset - current.size * 0.5f
        val maxTop = layoutInfo.viewportEndOffset - current.size * 0.5f
        visualTopPx = (visualTopPx + deltaY).coerceIn(minTop, maxOf(minTop, maxTop))
        lastPointerY = pointerY
        checkForSwap(deltaY)
        updateAutoScroll()
    }

    internal fun endDrag() {
        autoScrollJob?.cancel()
        autoScrollJob = null
        val activeKey = draggingKey ?: return
        val startOffset = itemTranslationY(activeKey)
        draggingKey = null
        expectedLazyIndex = null
        onDragEndState.value.invoke()
        HapticEngine.performClick(context, scale = 0.4f)

        if (abs(startOffset) > 0.5f) {
            settlingKey = activeKey
            scope.launch {
                settlingOffsetY.snapTo(startOffset)
                settlingOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                if (settlingKey == activeKey) {
                    settlingKey = null
                }
            }
        }
    }

    private fun updateAutoScroll() {
        if (draggingKey == null) {
            autoScrollJob?.cancel()
            autoScrollJob = null
            return
        }
        val layoutInfo = lazyListState.layoutInfo
        val scrollDelta = computeAutoScrollDeltaPx(
            pointerY = lastPointerY,
            viewportStart = layoutInfo.viewportStartOffset,
            viewportEnd = layoutInfo.viewportEndOffset,
            edgeZonePx = edgeZonePx,
            maxSpeedPxPerFrame = maxScrollSpeedPx
        )
        if (abs(scrollDelta) > 0.5f) {
            if (autoScrollJob?.isActive != true) {
                startAutoScrollLoop()
            }
        } else {
            autoScrollJob?.cancel()
            autoScrollJob = null
        }
    }

    private fun startAutoScrollLoop() {
        autoScrollJob = scope.launch {
            var shouldContinue = true
            while (shouldContinue && draggingKey != null) {
                withFrameNanos { /* Wait for next display frame */ }
                val layoutInfo = lazyListState.layoutInfo
                val scrollDelta = if (draggingKey != null) {
                    computeAutoScrollDeltaPx(
                        pointerY = lastPointerY,
                        viewportStart = layoutInfo.viewportStartOffset,
                        viewportEnd = layoutInfo.viewportEndOffset,
                        edgeZonePx = edgeZonePx,
                        maxSpeedPxPerFrame = maxScrollSpeedPx
                    )
                } else {
                    0f
                }
                if (abs(scrollDelta) <= 0.5f) {
                    shouldContinue = false
                } else {
                    val consumed = lazyListState.scrollBy(scrollDelta)
                    if (abs(consumed) > 0.1f) {
                        checkForSwap(0f)
                    } else {
                        shouldContinue = false
                    }
                }
            }
            autoScrollJob = null
        }
    }

    private fun checkForSwap(dragDeltaY: Float) {
        val activeKey = draggingKey ?: return
        val current = findVisibleItemByKey(activeKey) ?: return
        val pendingIndex = expectedLazyIndex
        if (pendingIndex != null) {
            if (current.index != pendingIndex) return
            expectedLazyIndex = null
        }

        val visibleBounds = lazyListState.layoutInfo.visibleItemsInfo.map {
            ReorderItemBounds(key = it.key, index = it.index, offset = it.offset, size = it.size)
        }
        val targetLazyIndex = findSwapTargetIndex(
            draggedKey = activeKey,
            draggedVisualTop = visualTopPx,
            draggedSize = current.size,
            dragDeltaY = dragDeltaY,
            visibleItems = visibleBounds,
            isDraggableKey = isDraggableKey
        ) ?: return

        val fromDomain = current.index - headerItemCount
        val toDomain = targetLazyIndex - headerItemCount
        if (fromDomain < 0 || toDomain < 0) return

        expectedLazyIndex = targetLazyIndex
        onMoveState.value.invoke(fromDomain, toDomain)
        HapticEngine.playPrimitive(
            context,
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
            scale = 0.55f
        )
    }

    private fun findVisibleItemByKey(key: Any): LazyListItemInfo? =
        lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
}

@Composable
fun rememberReorderableListState(
    lazyListState: LazyListState,
    headerItemCount: Int = 0,
    isDraggableKey: (Any) -> Boolean,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    onDragStart: () -> Unit = {},
    onDragEnd: () -> Unit = {}
): ReorderableListState {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val onMoveState = rememberUpdatedState(onMove)
    val onDragStartState = rememberUpdatedState(onDragStart)
    val onDragEndState = rememberUpdatedState(onDragEnd)
    return remember(lazyListState, scope, context, headerItemCount, isDraggableKey) {
        ReorderableListState(
            lazyListState = lazyListState,
            scope = scope,
            context = context,
            headerItemCount = headerItemCount,
            isDraggableKey = isDraggableKey,
            onMoveState = onMoveState,
            onDragStartState = onDragStartState,
            onDragEndState = onDragEndState
        )
    }
}

// ponytail: uses composed to read FocusManager & Density; upgrade path is a CompositionLocalConsumerModifierNode.
@Suppress("ModifierComposed")
fun Modifier.reorderableListContainer(
    state: ReorderableListState,
    longPressTimeoutMs: Long = DEFAULT_LONG_PRESS_TIMEOUT_MS
): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val edgeZonePx = with(density) { AUTO_SCROLL_EDGE_DP.dp.toPx() }
    val maxScrollSpeedPx = with(density) { AUTO_SCROLL_MAX_SPEED_DP.dp.toPx() }

    pointerInput(state, edgeZonePx, maxScrollSpeedPx, longPressTimeoutMs) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val targetItem = state.findDraggableItemAt(down.position.y) ?: return@awaitEachGesture

            var latestPointerY = down.position.y
            val cancelledBeforeLongPress = withTimeoutOrNull(longPressTimeoutMs) {
                awaitLongPressCancellation(
                    pointerId = down.id,
                    startPosition = down.position,
                    touchSlop = touchSlop,
                    onPointerMove = { latestPointerY = it }
                )
            }
            if (cancelledBeforeLongPress != null) return@awaitEachGesture

            val refreshedItem = state.findDraggableItemAt(latestPointerY) ?: targetItem
            handleActiveReorderDrag(
                pointerId = down.id,
                focusManager = focusManager,
                state = state,
                targetItem = refreshedItem,
                initialPointerY = latestPointerY,
                edgeZonePx = edgeZonePx,
                maxScrollSpeedPx = maxScrollSpeedPx
            )
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitLongPressCancellation(
    pointerId: PointerId,
    startPosition: Offset,
    touchSlop: Float,
    onPointerMove: (Float) -> Unit
): Boolean {
    while (true) {
        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
        val change = event.changes.firstOrNull { it.id == pointerId } ?: return true
        if (!change.pressed || change.isConsumed) return true
        onPointerMove(change.position.y)
        if ((change.position - startPosition).getDistance() > touchSlop) return true
    }
}

private suspend fun AwaitPointerEventScope.handleActiveReorderDrag(
    pointerId: PointerId,
    focusManager: FocusManager,
    state: ReorderableListState,
    targetItem: LazyListItemInfo,
    initialPointerY: Float,
    edgeZonePx: Float,
    maxScrollSpeedPx: Float
) {
    focusManager.clearFocus()
    state.startDrag(targetItem, initialPointerY, edgeZonePx, maxScrollSpeedPx)

    try {
        var active = true
        while (active) {
            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == pointerId }
            if (change == null) {
                active = false
            } else if (!change.pressed) {
                change.consume()
                active = false
            } else {
                val dy = change.position.y - change.previousPosition.y
                change.consume()
                if (abs(dy) > 0f) {
                    state.onDragBy(dy, change.position.y)
                }
            }
        }
    } finally {
        state.endDrag()
    }
}

@Composable
fun ReorderableItemBox(
    state: ReorderableListState,
    key: Any,
    cardShape: Shape,
    cardPadding: PaddingValues,
    modifier: Modifier = Modifier,
    itemPlacementModifier: Modifier = Modifier,
    content: @Composable (isDragging: Boolean) -> Unit
) {
    val isDragging = state.draggingKey == key
    val isSettling = state.settlingKey == key
    val scale by animateFloatAsState(
        targetValue = if (isDragging) DRAG_LIFT_SCALE else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ReorderItemScale"
    )
    val elevation by animateDpAsState(
        targetValue = if (isDragging) DRAG_ELEVATION_DP.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ReorderItemElevation"
    )
    val placementMod = if (isDragging || isSettling) Modifier else itemPlacementModifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(
                when {
                    isDragging -> 2f
                    isSettling -> 1f
                    else -> 0f
                }
            )
            .then(placementMod)
            .graphicsLayer {
                translationY = state.itemTranslationY(key)
                scaleX = scale
                scaleY = scale
            }
            .padding(cardPadding)
            .graphicsLayer {
                shadowElevation = elevation.toPx()
                shape = cardShape
                clip = false
            }
    ) {
        content(isDragging)
    }
}
