package com.nnoidea.fitnez2.ui.components.recordlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.components.ReorderableItemBox
import com.nnoidea.fitnez2.ui.components.ReorderableListState
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.rememberReorderableListState
import com.nnoidea.fitnez2.ui.screens.timeline.computeAdjacentDragDays
import java.time.LocalDate
import kotlin.math.roundToInt

private val PLACEHOLDER_DATE_HEADER_HEIGHT_DP = 56.dp

@Stable
internal class TimelineDragController(
    val reorderState: ReorderableListState,
    val displayItemsProvider: () -> List<TimelineDragItem>,
    val viewportHeightPxProvider: () -> Int,
    val allowPlacementAnimProvider: () -> Boolean,
    val isTimestampTouchActive: () -> Boolean,
    val setTimestampTouchActive: (Boolean) -> Unit
) {
    val displayItems: List<TimelineDragItem> get() = displayItemsProvider()
    val viewportHeightPx: Int get() = viewportHeightPxProvider()
    val allowPlacementAnim: Boolean get() = allowPlacementAnimProvider()
}

@Composable
internal fun rememberTimelineDragController(
    items: List<RecordDisplayItem>,
    listState: LazyListState,
    showHeaders: Boolean,
    showCollapse: Boolean,
    editingDay: LocalDate?,
    expandedRecordIds: SnapshotStateMap<String, Boolean>,
    onTimelineDrop: (TimelineDropResult) -> Unit
): TimelineDragController {
    val globalUiState = LocalGlobalUiState.current
    val density = LocalDensity.current
    val placeholderHeaderHeightPx = remember(density) {
        with(density) { PLACEHOLDER_DATE_HEADER_HEIGHT_DP.toPx().roundToInt() }
    }
    val defaultItemHeightPx = remember(density) { with(density) { 80.dp.toPx().roundToInt() } }
    val rolloverHour = globalUiState.nightModeHour
    val expandedSnapshot = expandedRecordIds.toMap()
    val idleItems = remember(items, showHeaders, showCollapse, expandedSnapshot, rolloverHour, editingDay) {
        buildTimelineDragItems(
            items = items,
            showHeaders = showHeaders,
            showCollapse = showCollapse,
            expandedRecordIds = expandedSnapshot,
            rolloverHour = rolloverHour,
            editingDay = editingDay
        )
    }

    val measuredSizesByKey = remember { mutableMapOf<Any, Int>() }
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo }.collect { visible ->
            visible.forEach { info -> measuredSizesByKey[info.key] = info.size }
        }
    }

    var activeDragItems by remember { mutableStateOf<List<TimelineDragItem>?>(null) }
    var pendingDropItems by remember { mutableStateOf<List<TimelineDragItem>?>(null) }
    var dragSession by remember { mutableStateOf<ActiveTimelineDragSession?>(null) }
    var placementAnimEnabled by remember { mutableStateOf(true) }
    var timestampTouchActive by remember { mutableStateOf(false) }
    var bottomSheetHiddenBeforeDrag by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(idleItems) {
        if (pendingDropItems != null) {
            pendingDropItems = null
        }
    }

    // Safety net: if a drop is rejected (e.g. daily record limit reached), snap back cleanly.
    LaunchedEffect(pendingDropItems) {
        if (pendingDropItems != null) {
            kotlinx.coroutines.delay(400L)
            pendingDropItems = null
        }
    }

    // Re-arm placement animations one frame after drag-start header injection or post-drop settle
    // so LazyLayoutItemAnimator records every card's steady offset BEFORE the first swap occurs.
    LaunchedEffect(activeDragItems != null, pendingDropItems != null) {
        if (pendingDropItems == null && !placementAnimEnabled) {
            withFrameNanos { }
            placementAnimEnabled = true
        }
    }

    DisposableEffect(globalUiState) {
        onDispose {
            bottomSheetHiddenBeforeDrag?.let { globalUiState.isBottomSheetHidden = it }
            bottomSheetHiddenBeforeDrag = null
            globalUiState.isDragReorderActive = false
        }
    }

    val latestIdleItems by rememberUpdatedState(idleItems)
    val latestRolloverHour by rememberUpdatedState(rolloverHour)
    val latestEditingDay by rememberUpdatedState(editingDay)
    val latestOnDrop by rememberUpdatedState(onTimelineDrop)

    val reorderState = rememberReorderableListState(
        lazyListState = listState,
        headerItemCount = 1,
        isDraggableKey = remember { { key -> isTimelineDraggableKey(key) } },
        isSwapTargetKey = { key -> isTimelineSwapTarget(key, activeDragItems ?: latestIdleItems) },
        onDragStartKey = { key ->
            listState.layoutInfo.visibleItemsInfo.forEach { measuredSizesByKey[it.key] = it.size }
            placementAnimEnabled = false
            bottomSheetHiddenBeforeDrag = globalUiState.isBottomSheetHidden
            globalUiState.isBottomSheetHidden = true
            globalUiState.isDragReorderActive = true
            pendingDropItems = null
            val preScroll = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
            val start = prepareTimelineDragSession(key, latestIdleItems, latestRolloverHour, listState, placeholderHeaderHeightPx)
            activeDragItems = start.injectedItems
            start.scrollTarget?.let { (idx, off) -> listState.requestScrollToItem(index = idx, scrollOffset = off) }
            dragSession = start.toActiveSession(key, preScroll)
        },
        onMove = { fromIndex, toIndex ->
            val moved = moveTimelineDragItem(activeDragItems, fromIndex, toIndex)
            if (moved != activeDragItems) {
                dragSession = dragSession?.copy(hasSwapped = true)
                activeDragItems = moved
            }
        },
        onDragEnd = {
            listState.layoutInfo.visibleItemsInfo.forEach { measuredSizesByKey[it.key] = it.size }
            placementAnimEnabled = false
            bottomSheetHiddenBeforeDrag?.let { globalUiState.isBottomSheetHidden = it }
            bottomSheetHiddenBeforeDrag = null
            globalUiState.isDragReorderActive = false

            val finalItems = activeDragItems
            val session = dragSession
            dragSession = null
            activeDragItems = null
            pendingDropItems = completeTimelineDragEnd(
                listState = listState,
                finalItems = finalItems,
                idleItems = latestIdleItems,
                editingDay = latestEditingDay,
                session = session,
                measuredSizesByKey = measuredSizesByKey,
                defaultItemHeightPx = defaultItemHeightPx,
                onDrop = latestOnDrop
            )
        }
    )

    return remember(reorderState) {
        TimelineDragController(
            reorderState = reorderState,
            displayItemsProvider = { activeDragItems ?: pendingDropItems ?: latestIdleItems },
            viewportHeightPxProvider = { listState.layoutInfo.viewportSize.height },
            allowPlacementAnimProvider = {
                placementAnimEnabled && pendingDropItems == null
            },
            isTimestampTouchActive = { timestampTouchActive },
            setTimestampTouchActive = { timestampTouchActive = it }
        )
    }
}

private fun completeTimelineDragEnd(
    listState: LazyListState,
    finalItems: List<TimelineDragItem>?,
    idleItems: List<TimelineDragItem>,
    editingDay: LocalDate?,
    session: ActiveTimelineDragSession?,
    measuredSizesByKey: Map<Any, Int>,
    defaultItemHeightPx: Int,
    onDrop: (TimelineDropResult) -> Unit
): List<TimelineDragItem>? {
    if (finalItems == null || session == null) return null
    val dropResult = resolveChangedDrop(finalItems, session)
    val postDropItems = if (dropResult != null) buildPostDropTimelineItems(finalItems, editingDay) else null
    anchorScrollAfterDrop(
        listState = listState,
        finalDragItems = finalItems,
        targetItems = postDropItems ?: idleItems,
        session = session,
        measuredSizesByKey = measuredSizesByKey,
        defaultItemHeightPx = defaultItemHeightPx
    )
    if (dropResult != null) onDrop(dropResult)
    return postDropItems
}

private data class ActiveTimelineDragSession(
    val draggedKey: Any,
    val initialDragIndex: Int,
    val anchorDay: LocalDate?,
    val hasSwapped: Boolean,
    val preDragScroll: Pair<Int, Int>,
    val postStartScroll: Pair<Int, Int>
)

private fun resolveChangedDrop(
    finalItems: List<TimelineDragItem>,
    session: ActiveTimelineDragSession
): TimelineDropResult? {
    val endIdx = finalItems.indexOfFirst { it.itemKey == session.draggedKey }
    val result = extractDroppedDayOrder(finalItems, session.draggedKey) ?: return null
    return if (endIdx != session.initialDragIndex || result.destinationDay != session.anchorDay) result else null
}

private fun anchorScrollAfterDrop(
    listState: LazyListState,
    finalDragItems: List<TimelineDragItem>,
    targetItems: List<TimelineDragItem>,
    session: ActiveTimelineDragSession,
    measuredSizesByKey: Map<Any, Int>,
    defaultItemHeightPx: Int
) {
    val currentScroll = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
    if (!session.hasSwapped && currentScroll == session.postStartScroll) {
        listState.requestScrollToItem(index = session.preDragScroll.first, scrollOffset = session.preDragScroll.second)
        return
    }
    val visibleItems = listState.layoutInfo.visibleItemsInfo
    val destDay = findAnchorDayForTimelineItem(finalDragItems, session.draggedKey)
    val destHeaderKey = destDay?.let { "$TIMELINE_HEADER_KEY_PREFIX$it" }
    val visibleDestHeader = destHeaderKey?.let { key -> visibleItems.firstOrNull { it.key == key } }
    val visibleDraggedCard = visibleItems.firstOrNull { it.key == session.draggedKey }
    val anchorInfo = visibleDestHeader ?: visibleDraggedCard ?: return

    val target = computeExactDropScrollTarget(
        postDropItems = targetItems,
        anchorKey = anchorInfo.key,
        anchorViewportOffsetPx = anchorInfo.offset,
        measuredSizesByKey = measuredSizesByKey,
        defaultItemHeightPx = defaultItemHeightPx
    ) ?: return
    listState.requestScrollToItem(index = target.first, scrollOffset = target.second)
}

private data class TimelineDragSessionStart(
    val injectedItems: List<TimelineDragItem>,
    val initialDragIndex: Int,
    val anchorDay: LocalDate?,
    val scrollTarget: Pair<Int, Int>?
) {
    fun toActiveSession(draggedKey: Any, preDragScroll: Pair<Int, Int>) = ActiveTimelineDragSession(
        draggedKey = draggedKey,
        initialDragIndex = initialDragIndex,
        anchorDay = anchorDay,
        hasSwapped = false,
        preDragScroll = preDragScroll,
        postStartScroll = scrollTarget ?: preDragScroll
    )
}

private fun isTimelineSwapTarget(key: Any, items: List<TimelineDragItem>): Boolean {
    if (isTimelineDraggableKey(key)) return true
    val topHeaderKey = items.firstOrNull { it is TimelineDragItem.DateHeader }?.itemKey
    return key is String && key.startsWith(TIMELINE_HEADER_KEY_PREFIX) && key != topHeaderKey
}

private fun prepareTimelineDragSession(
    key: Any,
    baseItems: List<TimelineDragItem>,
    rolloverHour: Int,
    listState: LazyListState,
    placeholderHeaderHeightPx: Int
): TimelineDragSessionStart {
    val anchorDay = findAnchorDayForTimelineItem(baseItems, key)
    val adjacentDays = anchorDay?.let { computeAdjacentDragDays(it, rolloverHour = rolloverHour) } ?: emptyList()
    val injected = injectAdjacentDragHeaders(baseItems, adjacentDays, rolloverHour = rolloverHour)
    val visibleItems = listState.layoutInfo.visibleItemsInfo
    val visibleSizesByKey = visibleItems.associate { it.key to it.size }
    val topSpacerHeightPx = visibleSizesByKey["top_spacer_anchor"] ?: 0

    val scrollTarget = computeExactDragStartScrollTarget(
        baseItems = baseItems,
        injectedItems = injected,
        draggedKey = key,
        firstVisibleItemIndex = listState.firstVisibleItemIndex,
        firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
        visibleItemSizesByKey = visibleSizesByKey,
        topSpacerHeightPx = topSpacerHeightPx,
        placeholderHeaderHeightPx = placeholderHeaderHeightPx
    )

    return TimelineDragSessionStart(
        injectedItems = injected,
        initialDragIndex = injected.indexOfFirst { it.itemKey == key },
        anchorDay = anchorDay,
        scrollTarget = scrollTarget
    )
}

private fun moveTimelineDragItem(
    current: List<TimelineDragItem>?,
    fromIndex: Int,
    toIndex: Int
): List<TimelineDragItem>? {
    if (current == null || fromIndex !in current.indices || toIndex !in current.indices) return current
    val firstHeaderIdx = current.indexOfFirst { it is TimelineDragItem.DateHeader }
    if (firstHeaderIdx >= 0 && toIndex <= firstHeaderIdx) return current
    return current.toMutableList().apply {
        add(toIndex, removeAt(fromIndex))
    }
}

// Headers and collapsed cards are boundaries even if the exercises on both sides match.
private fun TimelineDragItem.SingleRecord.groupsWith(neighbor: TimelineDragItem?): Boolean =
    neighbor is TimelineDragItem.SingleRecord && neighbor.recordItem.exerciseName == recordItem.exerciseName

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.timelineDraggableItems(
    controller: TimelineDragController,
    weightUnit: String,
    showCollapse: Boolean,
    showSwipe: Boolean,
    editingDay: LocalDate?,
    expandedRecordIds: SnapshotStateMap<String, Boolean>,
    timestampTokens: SnapshotStateMap<String, Long>,
    onShowTimestamp: (String) -> Unit,
    onUpdateRequest: ((Record) -> Unit)?,
    onDeleteRequest: ((Record) -> Unit)?,
    onDeleteGroupRequest: ((List<Record>) -> Unit)?,
    onDateHeaderLongPress: ((LocalDate) -> Unit)?,
    onTimestampLongPress: ((List<Record>) -> Unit)?
) {
    val displayItems = controller.displayItems
    val isAnyDragging = controller.reorderState.draggingKey != null
    val allowPlacementAnim = controller.allowPlacementAnim
    val swipeEnabled = showSwipe && !isAnyDragging

    itemsIndexed(
        items = displayItems,
        key = { _, item -> item.itemKey },
        contentType = { _, item ->
            when (item) {
                is TimelineDragItem.DateHeader -> "tl_header"
                is TimelineDragItem.CollapsedGroup -> "tl_group"
                is TimelineDragItem.SingleRecord -> "tl_row"
                is TimelineDragItem.LoadingMore -> "loading"
            }
        }
    ) { index, item ->
        val previous = displayItems.getOrNull(index - 1)
        val animateFade = allowPlacementAnim && !isAnyDragging
        val placementMod = Modifier.animateItem(
            fadeInSpec = if (animateFade) tween(durationMillis = 220) else null,
            placementSpec = if (allowPlacementAnim) {
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                    visibilityThreshold = IntOffset.VisibilityThreshold
                )
            } else {
                null
            },
            fadeOutSpec = if (animateFade) tween(durationMillis = 180) else null
        )
        when (item) {
            is TimelineDragItem.DateHeader -> {
                RecordDateHeader(
                    date = item.displayDateMillis,
                    workoutDate = item.workoutDate,
                    isPlaceholder = item.isPlaceholder,
                    isEditing = editingDay == item.workoutDate,
                    onLongPress = onDateHeaderLongPress?.let { cb -> { cb(item.workoutDate) } },
                    modifier = placementMod
                )
            }
            is TimelineDragItem.LoadingMore -> {
                LoadingMoreIndicator(modifier = placementMod)
            }
            is TimelineDragItem.CollapsedGroup -> {
                TimelineCollapsedGroupRow(
                    item = item,
                    showLabels = previous is TimelineDragItem.DateHeader,
                    reorderState = controller.reorderState,
                    weightUnit = weightUnit,
                    showCollapse = showCollapse,
                    showSwipe = swipeEnabled,
                    expandedRecordIds = expandedRecordIds,
                    timestampTokens = timestampTokens,
                    onShowTimestamp = onShowTimestamp,
                    onUpdateRequest = onUpdateRequest,
                    onDeleteGroupRequest = onDeleteGroupRequest,
                    onTimestampLongPress = onTimestampLongPress,
                    onTimestampTouchActive = controller.setTimestampTouchActive,
                    modifier = placementMod
                )
            }
            is TimelineDragItem.SingleRecord -> {
                val record = item.recordItem.record
                val prevSame = item.groupsWith(previous)
                ReorderableRecordRow(
                    recordItem = item.recordItem,
                    prevSame = prevSame,
                    nextSame = item.groupsWith(displayItems.getOrNull(index + 1)),
                    isLight = item.isLight,
                    rowKey = item.itemKey,
                    reorderState = controller.reorderState,
                    weightUnit = weightUnit,
                    showSwipe = swipeEnabled,
                    showLabels = previous is TimelineDragItem.DateHeader,
                    showTimestamp = timestampTokens.containsKey(record.id),
                    onCardClick = {
                        if (!prevSame) {
                            toggleGroupExpansion(item.groupRecords, item.isTopGroup, showCollapse, expandedRecordIds)
                        }
                        onShowTimestamp(record.id)
                    },
                    onUpdateRequest = onUpdateRequest,
                    onDeleteRequest = onDeleteRequest,
                    onTimestampLongPress = onTimestampLongPress?.let { cb -> { cb(listOf(record)) } },
                    onTimestampTouchActive = controller.setTimestampTouchActive,
                    modifier = placementMod
                )
            }
        }
    }

    if (isAnyDragging) {
        item(key = "drag_anchor_bottom_runway", contentType = "drag_runway") {
            val density = LocalDensity.current
            val viewportHeightDp = with(density) { controller.viewportHeightPx.toDp() }
            Spacer(modifier = Modifier.fillMaxWidth().height(viewportHeightDp))
        }
    }
}

@Composable
private fun TimelineCollapsedGroupRow(
    item: TimelineDragItem.CollapsedGroup,
    showLabels: Boolean,
    reorderState: ReorderableListState,
    weightUnit: String,
    showCollapse: Boolean,
    showSwipe: Boolean,
    expandedRecordIds: SnapshotStateMap<String, Boolean>,
    timestampTokens: SnapshotStateMap<String, Long>,
    onShowTimestamp: (String) -> Unit,
    onUpdateRequest: ((Record) -> Unit)?,
    onDeleteGroupRequest: ((List<Record>) -> Unit)?,
    onTimestampLongPress: ((List<Record>) -> Unit)?,
    onTimestampTouchActive: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDragging = reorderState.draggingKey == item.itemKey
    val isSettling = reorderState.settlingKey == item.itemKey
    val cardPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 2.dp)

    ReorderableItemBox(
        state = reorderState,
        key = item.itemKey,
        cardShape = RoundedCornerShape(28.dp),
        cardPadding = cardPadding,
        itemPlacementModifier = modifier
    ) {
        MaybeSwipeContainer(
            enabled = showSwipe,
            onDelete = { onDeleteGroupRequest?.invoke(item.records.map { it.record }) },
            modifier = Modifier.fillMaxWidth()
        ) {
            CollapsedRecordGroupContent(
                groupRecords = item.records,
                isLight = item.isLight,
                weightUnit = weightUnit,
                showLabelsForTop = showLabels,
                timestampTokens = timestampTokens,
                inputsEnabled = !isDragging && !isSettling,
                onCardClick = { recordId ->
                    toggleGroupExpansion(item.records, item.isTopGroup, showCollapse, expandedRecordIds)
                    onShowTimestamp(recordId)
                },
                onUpdateRequest = onUpdateRequest,
                onTimestampLongPress = onTimestampLongPress?.let { cb ->
                    { cb(item.records.map { it.record }) }
                },
                onTimestampTouchActive = onTimestampTouchActive
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RecordDateHeader(
    date: Long,
    modifier: Modifier = Modifier,
    workoutDate: LocalDate? = null,
    isPlaceholder: Boolean = false,
    isEditing: Boolean = false,
    onLongPress: (() -> Unit)? = null
) {
    val view = LocalView.current
    val globalUiState = LocalGlobalUiState.current
    val currentLocale = globalLocalization.appLocale
    val rolloverHour = globalUiState.nightModeHour
    val resolvedWorkoutDate = remember(date, workoutDate, rolloverHour) {
        workoutDate ?: TimeUtils.getWorkoutLocalDate(date, rolloverHour)
    }
    val isToday = remember(date, globalUiState.midnightTransitionTimestamp, rolloverHour) {
        TimeUtils.isToday(date, rolloverHour)
    }
    val isYesterday = remember(date, globalUiState.midnightTransitionTimestamp, rolloverHour) {
        TimeUtils.isYesterday(date, rolloverHour)
    }
    val displayDateMillis = remember(date, rolloverHour) {
        TimeUtils.getWorkoutEpochMillis(date, rolloverHour)
    }
    val dateString = remember(displayDateMillis, currentLocale) {
        globalLocalization.formatDateShort(displayDateMillis)
    }
    val dayName = remember(displayDateMillis, currentLocale, isToday, isYesterday) {
        when {
            isToday -> globalLocalization.labelToday
            isYesterday -> globalLocalization.labelYesterday
            else -> globalLocalization.formatDayName(displayDateMillis)
        }
    }

    val interactiveModifier = if (onLongPress != null) {
        Modifier.combinedClickable(
            onClick = {},
            onLongClick = {
                HapticEngine.performConfirm(view)
                onLongPress()
            }
        )
    } else {
        Modifier
    }

    val colors = rememberDateHeaderColors(isEditing = isEditing, isPlaceholder = isPlaceholder)

    // Non-placeholder headers keep identical outer (18dp top / 2dp bottom) + inner (6dp vertical)
    // padding in both idle and editing states so the text stays at the exact same Y (24dp/8dp).
    val outerModifier = if (isPlaceholder) {
        modifier
            .fillMaxWidth()
            .height(PLACEHOLDER_DATE_HEADER_HEIGHT_DP)
            .testTag("date_header_$resolvedWorkoutDate")
            .padding(horizontal = 16.dp, vertical = 6.dp)
    } else {
        modifier
            .fillMaxWidth()
            .testTag("date_header_$resolvedWorkoutDate")
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 2.dp)
    }
    val innerModifier = if (isPlaceholder) {
        Modifier
            .fillMaxWidth()
            .height(PLACEHOLDER_DATE_HEADER_HEIGHT_DP - 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.container)
            .then(interactiveModifier)
            .padding(horizontal = 16.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.container)
            .then(interactiveModifier)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    }

    Box(modifier = outerModifier) {
        Row(
            modifier = innerModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DateHeaderEditIcon(
                    visible = isEditing,
                    tint = colors.day,
                    workoutDate = resolvedWorkoutDate
                )
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.day
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = dateString,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = colors.date
                ),
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DateHeaderEditIcon(
    visible: Boolean,
    tint: Color,
    workoutDate: LocalDate
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandHorizontally(
            expandFrom = Alignment.Start,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(tween(durationMillis = 200)),
        exit = shrinkHorizontally(
            shrinkTowards = Alignment.Start,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) + fadeOut(tween(durationMillis = 150))
    ) {
        Icon(
            imageVector = Icons.Default.EditCalendar,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(end = 8.dp)
                .size(22.dp)
                .testTag("date_header_edit_icon_$workoutDate")
        )
    }
}

private data class DateHeaderColors(
    val container: Color,
    val day: Color,
    val date: Color
)

@Composable
private fun rememberDateHeaderColors(
    isEditing: Boolean,
    isPlaceholder: Boolean
): DateHeaderColors {
    val container by animateColorAsState(
        targetValue = when {
            isEditing -> MaterialTheme.colorScheme.primaryContainer
            isPlaceholder -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 220),
        label = "DateHeaderContainerColor"
    )
    val day by animateColorAsState(
        targetValue = when {
            isEditing -> MaterialTheme.colorScheme.onPrimaryContainer
            isPlaceholder -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(durationMillis = 220),
        label = "DateHeaderDayColor"
    )
    val date by animateColorAsState(
        targetValue = if (isEditing) {
            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 220),
        label = "DateHeaderDateColor"
    )
    return DateHeaderColors(container = container, day = day, date = date)
}
