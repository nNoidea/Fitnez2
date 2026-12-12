package com.nnoidea.fitnez2.ui.components.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Stable
class PredictiveDrawerState(
    initialValue: DrawerValue = DrawerValue.Closed
) {
    var drawerWidthPx by mutableFloatStateOf(0f)
    val offsetX = Animatable(if (initialValue == DrawerValue.Open) 0f else -1000f)

    val isOpen: Boolean get() = offsetX.value > -drawerWidthPx * 0.5f
    val isClosed: Boolean get() = !isOpen

    val targetValue: DrawerValue get() = if (offsetX.targetValue > -drawerWidthPx * 0.5f) DrawerValue.Open else DrawerValue.Closed

    val progress: Float
        get() {
            if (drawerWidthPx <= 0f) return if (isOpen) 1f else 0f
            return (1f + offsetX.value / drawerWidthPx).coerceIn(0f, 1f)
        }

    suspend fun open() {
        offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
    }

    suspend fun close() {
        offsetX.animateTo(-drawerWidthPx, spring(stiffness = Spring.StiffnessMedium))
    }

    suspend fun snapTo(value: DrawerValue) {
        offsetX.snapTo(if (value == DrawerValue.Open) 0f else -drawerWidthPx)
    }

    suspend fun settle(velocity: Float) {
        val target = if (velocity > 800f) {
            0f // Flung open to the right
        } else if (velocity < -800f) {
            -drawerWidthPx // Flung closed to the left
        } else if (offsetX.value > -drawerWidthPx * 0.5f) {
            0f // Open
        } else {
            -drawerWidthPx // Closed
        }
        offsetX.animateTo(target, spring(stiffness = Spring.StiffnessMedium))
    }
}

@Composable
fun rememberPredictiveDrawerState(
    initialValue: DrawerValue = DrawerValue.Closed
): PredictiveDrawerState {
    return remember { PredictiveDrawerState(initialValue) }
}

/**
 * A smooth, progressive navigation drawer container.
 *
 * Provides true 1-to-1 finger tracking for rightward swipes (to open) and leftward swipes (to close)
 * across the entire screen and drawer sheet without blocking child taps or vertical scrolling.
 */
@Composable
fun PredictiveNavigationDrawer(
    drawerState: PredictiveDrawerState,
    drawerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    gesturesEnabled: Boolean = true,
    isDragBlocked: () -> Boolean = { false },
    edgeOnly: Boolean = false,
    edgeWidth: androidx.compose.ui.unit.Dp = 40.dp,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val viewConfig = LocalViewConfiguration.current
    val dragBlockedState = rememberUpdatedState(isDragBlocked)

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (gesturesEnabled) {
                    Modifier.drawerSwipePointerModifier(
                        drawerState = drawerState,
                        isDragBlocked = { dragBlockedState.value() },
                        edgeOnly = edgeOnly,
                        edgeWidth = edgeWidth,
                        touchSlop = viewConfig.touchSlop,
                        scope = scope
                    )
                } else Modifier
            )
    ) {
        val widthPx = with(density) { 320.dp.toPx() }

        LaunchedEffect(widthPx) {
            drawerState.drawerWidthPx = widthPx
            if (drawerState.isClosed && drawerState.offsetX.value < -widthPx) {
                drawerState.offsetX.snapTo(-widthPx)
            }
        }

        // Content slot
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }

        // Scrim overlay - only captures clicks when fully open and target is open
        if (drawerState.progress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("drawer_scrim")
                    .graphicsLayer { alpha = drawerState.progress * 0.45f }
                    .background(Color.Black)
                    .then(
                        if (drawerState.isOpen && drawerState.targetValue == DrawerValue.Open) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                scope.launch { drawerState.close() }
                            }
                        } else Modifier
                    )
            )
        }

        // Side Panel Drawer Sheet
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(320.dp)
                .offset { IntOffset(drawerState.offsetX.value.roundToInt(), 0) }
        ) {
            drawerContent()
        }
    }
}

private fun Modifier.drawerSwipePointerModifier(
    drawerState: PredictiveDrawerState,
    isDragBlocked: () -> Boolean,
    edgeOnly: Boolean,
    edgeWidth: androidx.compose.ui.unit.Dp,
    touchSlop: Float,
    scope: kotlinx.coroutines.CoroutineScope
): Modifier = pointerInput(edgeOnly, edgeWidth) {
    val widthPx = drawerState.drawerWidthPx.takeIf { it > 0f } ?: (320.dp.toPx())
    val edgeWidthPx = if (edgeOnly) edgeWidth.toPx() else Float.MAX_VALUE

    awaitEachGesture {
        val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
        if (isDragBlocked()) return@awaitEachGesture
        val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
        var isDragging = false
        val startPos = down.position

        if (drawerState.targetValue == DrawerValue.Closed && drawerState.offsetX.isRunning) {
            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
        }

        var done = false
        while (!done) {
            val change = awaitPointerEvent(pass = PointerEventPass.Initial).changes.firstOrNull()
            if (change == null) {
                done = true
            } else if (!isDragging && isDragBlocked()) {
                done = true
            } else {
                tracker.addPosition(change.uptimeMillis, change.position)
                val totalDx = change.position.x - startPos.x
                val totalDy = change.position.y - startPos.y
                if (!isDragging && shouldStartDrawerDrag(drawerState, startPos.x, totalDx, totalDy, edgeWidthPx, touchSlop)) {
                    isDragging = true
                    change.consume()
                }
                if (isDragging) {
                    val delta = change.position.x - change.previousPosition.x
                    val newOffset = (drawerState.offsetX.value + delta).coerceIn(-widthPx, 0f)
                    scope.launch { drawerState.offsetX.snapTo(newOffset) }
                    change.consume()
                }
                if (!change.pressed && change.previousPressed) {
                    if (isDragging) {
                        val velocity = tracker.calculateVelocity().x
                        scope.launch { drawerState.settle(velocity) }
                    }
                    done = true
                }
            }
        }
    }
}

private fun shouldStartDrawerDrag(
    drawerState: PredictiveDrawerState,
    startX: Float,
    totalDx: Float,
    totalDy: Float,
    edgeWidthPx: Float,
    touchSlop: Float
): Boolean {
    val horizontalDominant = abs(totalDx) > abs(totalDy) * 1.15f
    return when {
        drawerState.isClosed || drawerState.targetValue == DrawerValue.Closed ->
            startX <= edgeWidthPx && totalDx > touchSlop && horizontalDominant
        drawerState.isOpen && drawerState.targetValue == DrawerValue.Open ->
            totalDx < -touchSlop && horizontalDominant
        else -> false
    }
}
