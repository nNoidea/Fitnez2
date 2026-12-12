package com.nnoidea.fitnez2.ui.components.recordlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.exp

private const val SMOOTH_SCROLL_MAX_ANIMATED_INDEX = 15
private const val SMOOTH_SCROLL_DECEL_RATE = 20f
private const val SMOOTH_SCROLL_ACCEL_RATE = 56f
private const val SMOOTH_SCROLL_MAX_SPEED_VIEWPORTS_PER_SEC = 9f
private const val SMOOTH_SCROLL_MIN_VIEWPORT_PX = 600
private const val SMOOTH_SCROLL_TOP_ANCHOR_ESTIMATE_PX = 24f
private const val SMOOTH_SCROLL_MAX_FRAMES = 240

internal fun estimateRemainingTopPx(
    layoutInfo: LazyListLayoutInfo,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int
): Float {
    if (firstVisibleItemIndex == 0) return firstVisibleItemScrollOffset.toFloat()
    val visibleItems = layoutInfo.visibleItemsInfo
    val avgSize = if (visibleItems.isNotEmpty()) {
        visibleItems.sumOf { it.size }.toFloat() / visibleItems.size
    } else {
        0f
    }
    val itemsAbove = if (firstVisibleItemIndex == 1) {
        avgSize.coerceAtMost(SMOOTH_SCROLL_TOP_ANCHOR_ESTIMATE_PX)
    } else {
        (firstVisibleItemIndex - 1) * avgSize
    }
    return (itemsAbove + firstVisibleItemScrollOffset.toFloat()).coerceAtLeast(1f)
}

private data class SmoothScrollStep(
    val stepPx: Float,
    val nextSpeedPxPerSec: Float,
    val decelerating: Boolean
)

private fun computeSmoothScrollStep(
    remainingPx: Float,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    viewportHeightPx: Int,
    currentSpeedPxPerSec: Float,
    decelerating: Boolean,
    dtSec: Float
): SmoothScrollStep {
    val viewportHeight = viewportHeightPx.coerceAtLeast(SMOOTH_SCROLL_MIN_VIEWPORT_PX).toFloat()
    val maxSpeed = viewportHeight * SMOOTH_SCROLL_MAX_SPEED_VIEWPORTS_PER_SEC
    val desiredSpeed = (remainingPx * SMOOTH_SCROLL_DECEL_RATE).coerceAtMost(maxSpeed)
    val blend = 1f - exp(-SMOOTH_SCROLL_ACCEL_RATE * dtSec)
    val blendedSpeed = currentSpeedPxPerSec + (desiredSpeed - currentSpeedPxPerSec) * blend

    val nowDecelerating = decelerating || blendedSpeed >= desiredSpeed * 0.92f
    val nextSpeed = if (decelerating) blendedSpeed.coerceAtMost(currentSpeedPxPerSec) else blendedSpeed
    val rawStep = (nextSpeed * dtSec).coerceAtLeast(1f)
    val stepPx = if (firstVisibleItemIndex == 0) {
        rawStep.coerceAtMost(firstVisibleItemScrollOffset.toFloat())
    } else {
        rawStep
    }
    return SmoothScrollStep(stepPx = stepPx, nextSpeedPxPerSec = nextSpeed, decelerating = nowDecelerating)
}

/**
 * Scrolls smoothly to `(0, 0)` in a single continuous pass.
 *
 * Unlike [LazyListState.animateScrollToItem], which estimates total distance once from currently
 * visible items and restarts a new spring loop whenever taller items above (such as an uncollapsed
 * top record group) cause an underestimate, this updates the remaining distance every frame and
 * enforces monotonic deceleration so motion never stalls and bumps at the top.
 */
suspend fun LazyListState.smoothScrollToTop() {
    if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) return
    if (firstVisibleItemIndex > SMOOTH_SCROLL_MAX_ANIMATED_INDEX) {
        scrollToItem(SMOOTH_SCROLL_MAX_ANIMATED_INDEX)
    }

    scroll {
        var lastFrameNanos = withFrameNanos { it }
        var speedPxPerSec = 0f
        var decelerating = false
        var frames = 0
        var active = true

        while (active && frames < SMOOTH_SCROLL_MAX_FRAMES) {
            val frameNanos = withFrameNanos { it }
            val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = frameNanos
            if (dt > 0f) {
                frames++
                val remainingPx = estimateRemainingTopPx(layoutInfo, firstVisibleItemIndex, firstVisibleItemScrollOffset)
                val step = computeSmoothScrollStep(
                    remainingPx = remainingPx,
                    firstVisibleItemIndex = firstVisibleItemIndex,
                    firstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
                    viewportHeightPx = layoutInfo.viewportSize.height,
                    currentSpeedPxPerSec = speedPxPerSec,
                    decelerating = decelerating,
                    dtSec = dt
                )
                speedPxPerSec = step.nextSpeedPxPerSec
                decelerating = step.decelerating

                val consumed = scrollBy(-step.stepPx)
                val reachedTop = firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0
                active = abs(consumed) >= 0.1f && !reachedTop
            }
        }
    }

    if (firstVisibleItemIndex != 0 || firstVisibleItemScrollOffset != 0) {
        scrollToItem(0)
    }
}

@Composable
fun RecordList(
    items: List<RecordDisplayItem>,
    weightUnit: String,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    extraTopPadding: Dp = 0.dp,
    extraBottomPadding: Dp = 0.dp,
    enableAutoHide: Boolean = false,
    showHeaders: Boolean = true,
    showCollapse: Boolean = true,
    showSwipe: Boolean = true,
    showTimestamps: Boolean = true,
    hasNewer: Boolean = false,
    expandedRecordIds: SnapshotStateMap<String, Boolean> = remember { mutableStateMapOf() },
    timestampTokens: SnapshotStateMap<String, Long> = remember { mutableStateMapOf() },
    onShowTimestamp: (String) -> Unit = { _ -> },
    onUpdateRequest: ((Record) -> Unit)? = null,
    onDeleteRequest: ((Record) -> Unit)? = null,
    onDeleteGroupRequest: ((List<Record>) -> Unit)? = null,
    onReorderRequest: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onScrollToTopClick: (suspend () -> Unit)? = null,
    editingDay: LocalDate? = null,
    onDateHeaderLongPress: ((LocalDate) -> Unit)? = null,
    onTimestampLongPress: ((List<Record>) -> Unit)? = null,
    onTimelineDrop: ((TimelineDropResult) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val effectiveShowTimestamp: (String) -> Unit = if (showTimestamps) onShowTimestamp else { _ -> }

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(28.dp)
        ) {
            if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = globalLocalization.labelHistoryEmpty,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                RecordListContent(
                    items = items,
                    weightUnit = weightUnit,
                    listState = listState,
                    extraTopPadding = extraTopPadding,
                    extraBottomPadding = extraBottomPadding,
                    enableAutoHide = enableAutoHide,
                    showHeaders = showHeaders,
                    showCollapse = showCollapse,
                    showSwipe = showSwipe,
                    expandedRecordIds = expandedRecordIds,
                    timestampTokens = timestampTokens,
                    onShowTimestamp = effectiveShowTimestamp,
                    onUpdateRequest = onUpdateRequest,
                    onDeleteRequest = onDeleteRequest,
                    onDeleteGroupRequest = onDeleteGroupRequest,
                    onReorderRequest = onReorderRequest,
                    editingDay = editingDay,
                    onDateHeaderLongPress = onDateHeaderLongPress,
                    onTimestampLongPress = onTimestampLongPress,
                    onTimelineDrop = onTimelineDrop
                )
            }
        }

        ScrollToTopButton(
            listState = listState,
            hasNewer = hasNewer,
            onClick = {
                scope.launch {
                    onScrollToTopClick?.invoke() ?: listState.smoothScrollToTop()
                }
            },
            extraBottomPadding = extraBottomPadding,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 24.dp)
        )
    }
}

@Composable
private fun ScrollToTopButton(
    listState: LazyListState,
    hasNewer: Boolean,
    onClick: () -> Unit,
    extraBottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val globalUiState = LocalGlobalUiState.current
    val haptics = HapticEngine.current
    val showButton by remember(hasNewer) {
        derivedStateOf { hasNewer || listState.firstVisibleItemIndex > 3 }
    }

    LaunchedEffect(showButton) {
        globalUiState.isScrollToTopButtonVisible = showButton
    }

    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val animatedBottomPadding by animateDpAsState(
        targetValue = if (globalUiState.isBottomSheetHidden) navBarPadding else extraBottomPadding,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "fabBottomPadding"
    )

    AnimatedVisibility(
        visible = showButton,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
        modifier = modifier.padding(bottom = animatedBottomPadding)
    ) {
        FloatingActionButton(
            modifier = Modifier.testTag("scroll_to_top_button"),
            onClick = {
                haptics.tap()
                onClick()
            },
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
