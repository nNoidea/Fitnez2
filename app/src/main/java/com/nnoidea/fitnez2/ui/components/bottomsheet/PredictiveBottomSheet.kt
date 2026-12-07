package com.nnoidea.fitnez2.ui.components.bottomsheet

import androidx.activity.compose.PredictiveBackHandler
import kotlinx.coroutines.CancellationException
import com.nnoidea.fitnez2.ui.components.dialog.DialogDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.composed
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.geometry.Offset

const val BUTTONHEIGHT = 45
const val PREDICTIVE_BOTTOM_SHEET_PEEK_HEIGHT_DP = 2 * BUTTONHEIGHT + 70 - 15
const val PREDICTIVE_BOTTOM_SHEET_COMPACT_PEEK_HEIGHT_DP =
    PREDICTIVE_BOTTOM_SHEET_PEEK_HEIGHT_DP - (BUTTONHEIGHT + 12)

/**
 * Generic, reusable Predictive Bottom Sheet animation shell.
 *
 * Handles ALL animation concerns:
 * - Drag-to-expand / drag-to-collapse with spring physics
 * - Predictive back gesture (scale + translate)
 * - Nested scroll integration
 * - Snackbar offset syncing
 *
 * The [content] slot receives the full available height via [ColumnScope]
 * and a drag handle is rendered automatically. Place your form fields,
 * lists, or any other UI in the content slot.
 *
 * Usage:
 * ```
 * PredictiveBottomSheet(state = myState) {
 *     MyFormRow(state)
 *     MyExpandedContent(modifier = Modifier.weight(1f))
 * }
 * ```
 */
@Composable
fun PredictiveBottomSheet(
    state: PredictiveBottomSheetState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val globalUiState = LocalGlobalUiState.current
    val isOverlayOpen = globalUiState.isOverlayOpen
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val topPaddingPx = with(density) { topPadding.toPx() }
        val expandedHeight = with(density) { constraints.maxHeight.toDp() } - topPadding

        val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val extraVerticalShiftPx = rememberBottomSheetVerticalShiftPx(
            state = state,
            globalUiState = globalUiState,
            navBarPadding = navBarPadding
        )

        // Predictive Back Handler
        PredictiveBackHandler(enabled = state.isExpanded && !isOverlayOpen) { progress ->
            try {
                progress.collect { state.onPredictiveBackProgress(it.progress) }
                scope.launch { state.onPredictiveBackCommit() }
            } catch (_: CancellationException) {
                state.onPredictiveBackCancel()
            }
        }

        // Overshoot buffer so spring can bounce past the edge
        val overshootBuffer = 150.dp
        val sheetTotalHeight = expandedHeight + overshootBuffer

        val sheetDraggableState = rememberDraggableState { delta ->
            if (!isOverlayOpen) {
                if (globalUiState.isBottomSheetHidden) {
                    globalUiState.isBottomSheetHidden = false
                }
                state.onDragDelta(delta)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .height(sheetTotalHeight)
                .fillMaxWidth()
                .offset { IntOffset(0, (state.offsetY.value + topPaddingPx + extraVerticalShiftPx).roundToInt()) }
                .testTag("predictive_bottom_sheet_surface")
                .graphicsLayer {
                    if (state.predictiveProgress > 0f) {
                        val p = state.predictiveProgress
                        val scale = 1f - (p * DialogDefaults.PredictiveScaleFactor)
                        scaleX = scale
                        scaleY = scale
                        translationY = size.height * p * DialogDefaults.PredictiveScaleFactor
                    }
                }
                .background(
                    MaterialTheme.colorScheme.surfaceContainer,
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .draggable(
                    state = sheetDraggableState,
                    orientation = Orientation.Vertical,
                    onDragStarted = { },
                    onDragStopped = { velocity ->
                        scope.launch { state.settleSpring(velocity) }
                    }
                )
                .nestedScroll(state.nestedScrollConnection)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(expandedHeight),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Custom Drag Handle with halved vertical padding (10.dp instead of standard 20-22.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(2.dp)
                            )
                    )
                }

                // Screen-specific content goes here
                content()
            }
        }
    }
}

@Composable
private fun rememberBottomSheetVerticalShiftPx(
    state: PredictiveBottomSheetState,
    globalUiState: GlobalUiState,
    navBarPadding: Dp
): Float {
    val density = LocalDensity.current
    val effectivePeekHeightDp = state.currentPeekHeightDp.dp

    LaunchedEffect(
        state.isExpanded,
        globalUiState.isBottomSheetHidden,
        globalUiState.isScrollToTopButtonVisible,
        navBarPadding,
        effectivePeekHeightDp
    ) {
        val buttonOffset = if (globalUiState.isScrollToTopButtonVisible) 80.dp else 0.dp
        globalUiState.snackbarBottomInset = when {
            globalUiState.isBottomSheetHidden -> navBarPadding + 80.dp
            state.isExpanded -> navBarPadding + buttonOffset
            else -> effectivePeekHeightDp + navBarPadding + buttonOffset
        }
        if (state.isExpanded && globalUiState.isBottomSheetHidden) {
            globalUiState.isBottomSheetHidden = false
        }
    }

    val compactShiftFraction by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (state.isCompactPeek) 1f else 0f,
        animationSpec = androidx.compose.animation.core.spring(
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
        ),
        label = "compactPeekAnim"
    )
    val collapseProgress = ((state.offsetY.value - state.minOffset) /
        (state.maxOffset - state.minOffset).coerceAtLeast(1f)).coerceIn(0f, 1f)
    val compactPeekDeltaPx = with(density) {
        (PREDICTIVE_BOTTOM_SHEET_PEEK_HEIGHT_DP - PREDICTIVE_BOTTOM_SHEET_COMPACT_PEEK_HEIGHT_DP).dp.toPx()
    }
    val compactShiftPx = compactPeekDeltaPx * compactShiftFraction * collapseProgress

    val hideOffsetPx by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (globalUiState.isBottomSheetHidden && !state.isExpanded) {
            with(density) { (effectivePeekHeightDp + navBarPadding).toPx() }
        } else 0f,
        animationSpec = androidx.compose.animation.core.spring(
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
        ),
        label = "hideOffsetAnim"
    )
    return compactShiftPx + hideOffsetPx
}

// ponytail: uses composed to read FocusManager & GlobalUiState; upgrade path is a CompositionLocalConsumerModifierNode.
@Suppress("ModifierComposed")
fun Modifier.autoHideBottomSheet(enable: Boolean = true): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val globalUiState = LocalGlobalUiState.current

    val connection = remember(enable) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                focusManager.clearFocus()

                if (enable && source == NestedScrollSource.UserInput) {
                    if (available.y > 2f && globalUiState.isBottomSheetHidden) {
                        globalUiState.isBottomSheetHidden = false
                    }
                }

                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (enable && source == NestedScrollSource.UserInput) {
                    if (consumed.y < -2f && !globalUiState.isBottomSheetHidden) {
                        globalUiState.isBottomSheetHidden = true
                    } else if (consumed.y > 2f && globalUiState.isBottomSheetHidden) {
                        globalUiState.isBottomSheetHidden = false
                    }
                }
                return Offset.Zero
            }
        }
    }

    this.nestedScroll(connection)
}
