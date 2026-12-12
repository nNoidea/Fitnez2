package com.nnoidea.fitnez2.ui.components.recordlist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.models.RecordWithExercise
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.components.ReorderableItemBox
import com.nnoidea.fitnez2.ui.components.ReorderableListState
import com.nnoidea.fitnez2.ui.components.bottomsheet.autoHideBottomSheet
import com.nnoidea.fitnez2.ui.components.rememberReorderableListState
import com.nnoidea.fitnez2.ui.components.reorderableListContainer
import java.time.LocalDate

private const val REORDER_ROW_KEY_PREFIX = "reorder_row_"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecordListContent(
    items: List<RecordDisplayItem>,
    weightUnit: String,
    listState: LazyListState,
    expandedRecordIds: SnapshotStateMap<String, Boolean>,
    timestampTokens: SnapshotStateMap<String, Long>,
    onShowTimestamp: (String) -> Unit,
    extraTopPadding: Dp = 0.dp,
    extraBottomPadding: Dp,
    enableAutoHide: Boolean,
    showHeaders: Boolean,
    showCollapse: Boolean,
    showSwipe: Boolean,
    onUpdateRequest: ((Record) -> Unit)?,
    onDeleteRequest: ((Record) -> Unit)?,
    onDeleteGroupRequest: ((List<Record>) -> Unit)?,
    onReorderRequest: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
    editingDay: LocalDate? = null,
    onDateHeaderLongPress: ((LocalDate) -> Unit)? = null,
    onTimestampLongPress: ((List<Record>) -> Unit)? = null,
    onTimelineDrop: ((TimelineDropResult) -> Unit)? = null
) {
    val rolloverHour = LocalGlobalUiState.current.nightModeHour
    val firstGroupIndex = remember(items) {
        items.indexOfFirst { it is RecordDisplayItem.RecordGroup }
    }
    val editingDayFirstGroupIndex = remember(items, editingDay, rolloverHour) {
        findFirstGroupIndexForDay(items, editingDay, rolloverHour)
    }
    var frozenLightByRecordId by remember { mutableStateOf<Map<String, Boolean>?>(null) }
    val flattenedRows = remember(items, onReorderRequest != null) {
        if (onReorderRequest != null) flattenRecordGroups(items) else emptyList()
    }
    val reorderState = if (onReorderRequest != null) {
        rememberWorkoutReorderState(
            listState = listState,
            flattenedRows = flattenedRows,
            onReorderRequest = onReorderRequest,
            onFrozenLightChanged = { frozenLightByRecordId = it }
        )
    } else {
        null
    }

    val timelineController = if (onReorderRequest == null && onTimelineDrop != null) {
        rememberTimelineDragController(
            items = items,
            listState = listState,
            showHeaders = showHeaders,
            showCollapse = showCollapse,
            editingDay = editingDay,
            expandedRecordIds = expandedRecordIds,
            onTimelineDrop = onTimelineDrop
        )
    } else {
        null
    }

    val longPressTimeoutMs = LocalViewConfiguration.current.longPressTimeoutMillis
    val containerDragModifier = when {
        reorderState != null -> Modifier.reorderableListContainer(reorderState)
        timelineController != null -> Modifier.reorderableListContainer(
            state = timelineController.reorderState,
            longPressTimeoutMs = longPressTimeoutMs,
            isGestureSuppressed = timelineController.isTimestampTouchActive
        )
        else -> Modifier
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(containerDragModifier)
            .autoHideBottomSheet(enableAutoHide),
        state = listState,
        contentPadding = PaddingValues(bottom = 80.dp + extraBottomPadding)
    ) {
        item(key = "top_spacer_anchor") {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(extraTopPadding.coerceAtLeast(1.dp))
                    .then(if (extraTopPadding > 0.dp) Modifier.testTag("record_list_top_spacer") else Modifier)
            )
        }

        when {
            reorderState != null -> {
                reorderableRecordRows(
                    rows = flattenedRows,
                    frozenLightByRecordId = frozenLightByRecordId,
                    reorderState = reorderState,
                    weightUnit = weightUnit,
                    showSwipe = showSwipe,
                    onUpdateRequest = onUpdateRequest,
                    onDeleteRequest = onDeleteRequest
                )
            }
            timelineController != null -> {
                timelineDraggableItems(
                    controller = timelineController,
                    weightUnit = weightUnit,
                    showCollapse = showCollapse,
                    showSwipe = showSwipe,
                    editingDay = editingDay,
                    expandedRecordIds = expandedRecordIds,
                    timestampTokens = timestampTokens,
                    onShowTimestamp = onShowTimestamp,
                    onUpdateRequest = onUpdateRequest,
                    onDeleteRequest = onDeleteRequest,
                    onDeleteGroupRequest = onDeleteGroupRequest,
                    onDateHeaderLongPress = onDateHeaderLongPress,
                    onTimestampLongPress = onTimestampLongPress
                )
            }
            else -> {
                standardRecordItems(
                    items = items,
                    firstGroupIndex = firstGroupIndex,
                    editingDayFirstGroupIndex = editingDayFirstGroupIndex,
                    showHeaders = showHeaders,
                    showCollapse = showCollapse,
                    showSwipe = showSwipe,
                    weightUnit = weightUnit,
                    editingDay = editingDay,
                    expandedRecordIds = expandedRecordIds,
                    timestampTokens = timestampTokens,
                    onShowTimestamp = onShowTimestamp,
                    onUpdateRequest = onUpdateRequest,
                    onDeleteRequest = onDeleteRequest,
                    onDeleteGroupRequest = onDeleteGroupRequest,
                    onDateHeaderLongPress = onDateHeaderLongPress,
                    onTimestampLongPress = onTimestampLongPress
                )
            }
        }
    }
}

@Composable
private fun rememberWorkoutReorderState(
    listState: LazyListState,
    flattenedRows: List<FlattenedRecordRow>,
    onReorderRequest: (fromIndex: Int, toIndex: Int) -> Unit,
    onFrozenLightChanged: (Map<String, Boolean>?) -> Unit
): ReorderableListState {
    val globalUiState = LocalGlobalUiState.current
    val latestRows by rememberUpdatedState(flattenedRows)
    var bottomSheetHiddenBeforeReorder by remember { mutableStateOf<Boolean?>(null) }
    DisposableEffect(globalUiState) {
        onDispose {
            bottomSheetHiddenBeforeReorder?.let { globalUiState.isBottomSheetHidden = it }
            bottomSheetHiddenBeforeReorder = null
            globalUiState.isDragReorderActive = false
        }
    }
    return rememberReorderableListState(
        lazyListState = listState,
        headerItemCount = 1,
        isDraggableKey = remember { { key -> key is String && key.startsWith(REORDER_ROW_KEY_PREFIX) } },
        onMove = onReorderRequest,
        onDragStart = {
            bottomSheetHiddenBeforeReorder = globalUiState.isBottomSheetHidden
            globalUiState.isBottomSheetHidden = true
            globalUiState.isDragReorderActive = true
            onFrozenLightChanged(snapshotRowLightFlags(latestRows))
        },
        onDragEnd = {
            bottomSheetHiddenBeforeReorder?.let { globalUiState.isBottomSheetHidden = it }
            bottomSheetHiddenBeforeReorder = null
            globalUiState.isDragReorderActive = false
            onFrozenLightChanged(null)
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.reorderableRecordRows(
    rows: List<FlattenedRecordRow>,
    frozenLightByRecordId: Map<String, Boolean>?,
    reorderState: ReorderableListState,
    weightUnit: String,
    showSwipe: Boolean,
    onUpdateRequest: ((Record) -> Unit)?,
    onDeleteRequest: ((Record) -> Unit)?
) {
    items(
        items = rows,
        key = { "$REORDER_ROW_KEY_PREFIX${it.recordItem.record.id}" },
        contentType = { "record_row" }
    ) { row ->
        ReorderableRecordRow(
            recordItem = row.recordItem,
            prevSame = row.groupIndex > 0,
            nextSame = row.groupIndex < row.lastIndex,
            isLight = resolveRowIsLight(row, frozenLightByRecordId),
            rowKey = "$REORDER_ROW_KEY_PREFIX${row.recordItem.record.id}",
            reorderState = reorderState,
            weightUnit = weightUnit,
            showSwipe = showSwipe,
            onUpdateRequest = onUpdateRequest,
            onDeleteRequest = onDeleteRequest,
            modifier = Modifier.animateItem()
        )
    }
}

@Composable
internal fun ReorderableRecordRow(
    recordItem: RecordWithExercise,
    prevSame: Boolean,
    nextSame: Boolean,
    isLight: Boolean,
    rowKey: String,
    reorderState: ReorderableListState,
    weightUnit: String,
    showSwipe: Boolean,
    onUpdateRequest: ((Record) -> Unit)?,
    onDeleteRequest: ((Record) -> Unit)?,
    modifier: Modifier = Modifier,
    showLabels: Boolean = false,
    showTimestamp: Boolean = false,
    onCardClick: (() -> Unit)? = null,
    onTimestampLongPress: (() -> Unit)? = null,
    onTimestampTouchActive: ((Boolean) -> Unit)? = null
) {
    val isDragging = reorderState.draggingKey == rowKey
    val date = recordItem.record.date
    val rolloverHour = LocalGlobalUiState.current.nightModeHour
    val cardPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = if (prevSame) 1.dp else 2.dp,
        bottom = if (nextSame) 1.dp else 2.dp
    )
    val shape = rememberAnimatedRecordCardShape(
        prevSame = prevSame,
        nextSame = nextSame,
        isLifted = isDragging
    )

    ReorderableItemBox(
        state = reorderState,
        key = rowKey,
        cardShape = shape,
        cardPadding = cardPadding,
        itemPlacementModifier = modifier
    ) {
        MaybeSwipeContainer(
            enabled = showSwipe,
            onDelete = { onDeleteRequest?.invoke(recordItem.record) },
            modifier = Modifier.fillMaxWidth()
        ) {
            RecordCard(
                recordItem = recordItem,
                timestamp = remember(date) { TimeUtils.formatTime(date) },
                showTimestamp = showTimestamp,
                isNightOwlTimestamp = remember(date, rolloverHour) { TimeUtils.isNightOwlRollover(date, rolloverHour) },
                isLight = isLight,
                showTitle = !prevSame,
                weightUnit = weightUnit,
                shape = shape,
                showLabels = showLabels,
                inputsEnabled = !isDragging && reorderState.settlingKey != rowKey,
                onCardClick = onCardClick,
                onTimestampLongPress = onTimestampLongPress,
                onTimestampTouchActive = onTimestampTouchActive,
                onUpdateRequest = onUpdateRequest
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.standardRecordItems(
    items: List<RecordDisplayItem>,
    firstGroupIndex: Int,
    editingDayFirstGroupIndex: Int,
    showHeaders: Boolean,
    showCollapse: Boolean,
    showSwipe: Boolean,
    weightUnit: String,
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
    itemsIndexed(
        items = items,
        key = { _, model ->
            when (model) {
                is RecordDisplayItem.DateHeader -> "header_${model.date}"
                is RecordDisplayItem.RecordGroup -> "$TIMELINE_ROW_KEY_PREFIX${model.records.first().record.id}"
                is RecordDisplayItem.LoadingMore -> "loading_more"
            }
        },
        contentType = { _, model ->
            when (model) {
                is RecordDisplayItem.DateHeader -> "header"
                is RecordDisplayItem.RecordGroup -> "record_group"
                is RecordDisplayItem.LoadingMore -> "loading"
            }
        }
    ) { index, item ->
        when (item) {
            is RecordDisplayItem.DateHeader -> {
                if (showHeaders) {
                    RecordDateHeader(
                        date = item.date,
                        workoutDate = item.workoutDate,
                        isPlaceholder = item.isPlaceholder,
                        isEditing = editingDay == item.workoutDate,
                        onLongPress = onDateHeaderLongPress?.let { cb -> { cb(item.workoutDate) } },
                        modifier = Modifier.animateItem()
                    )
                }
            }
            is RecordDisplayItem.LoadingMore -> {
                LoadingMoreIndicator(modifier = Modifier.animateItem())
            }
            is RecordDisplayItem.RecordGroup -> {
                val isTopGroup = index == firstGroupIndex ||
                    (editingDayFirstGroupIndex >= 0 && index == editingDayFirstGroupIndex)
                val prevRenderItem = if (index > 0) items[index - 1] else null

                RecordListGroupCard(
                    groupRecords = item.records,
                    isLight = item.isLight,
                    isTopGroup = isTopGroup,
                    showCollapse = showCollapse,
                    showSwipe = showSwipe,
                    showHeaders = showHeaders,
                    weightUnit = weightUnit,
                    expandedRecordIds = expandedRecordIds,
                    timestampTokens = timestampTokens,
                    showTimestamp = onShowTimestamp,
                    onUpdateRequest = onUpdateRequest,
                    onDeleteRequest = onDeleteRequest,
                    onDeleteGroupRequest = onDeleteGroupRequest,
                    prevRenderItem = prevRenderItem,
                    onTimestampLongPress = onTimestampLongPress,
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
internal fun LoadingMoreIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularWavyProgressIndicator(
            modifier = Modifier.size(32.dp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}
