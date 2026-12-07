package com.nnoidea.fitnez2.ui.components.recordlist

import androidx.compose.foundation.ExperimentalFoundationApi
import com.nnoidea.fitnez2.core.TimeUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.components.ReorderableItemBox
import com.nnoidea.fitnez2.ui.components.ReorderableListState
import com.nnoidea.fitnez2.ui.components.bottomsheet.autoHideBottomSheet
import com.nnoidea.fitnez2.ui.components.rememberReorderableListState
import com.nnoidea.fitnez2.ui.components.reorderableListContainer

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
    onReorderRequest: ((fromIndex: Int, toIndex: Int) -> Unit)? = null
) {
    val firstGroupIndex = remember(items) {
        items.indexOfFirst { it is RecordDisplayItem.RecordGroup }
    }
    var frozenLightByRecordId by remember { mutableStateOf<Map<String, Boolean>?>(null) }
    val flattenedRows = remember(items, onReorderRequest != null) {
        if (onReorderRequest != null) flattenRecordGroups(items) else emptyList()
    }
    val latestRows by rememberUpdatedState(flattenedRows)
    val reorderState = if (onReorderRequest != null) {
        rememberReorderableListState(
            lazyListState = listState,
            headerItemCount = 1,
            isDraggableKey = remember { { key -> key is String && key.startsWith(REORDER_ROW_KEY_PREFIX) } },
            onMove = onReorderRequest,
            onDragStart = { frozenLightByRecordId = snapshotRowLightFlags(latestRows) },
            onDragEnd = { frozenLightByRecordId = null }
        )
    } else {
        null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(if (reorderState != null) Modifier.reorderableListContainer(reorderState) else Modifier)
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

        if (reorderState != null) {
            reorderableRecordRows(
                rows = flattenedRows,
                frozenLightByRecordId = frozenLightByRecordId,
                reorderState = reorderState,
                weightUnit = weightUnit,
                showSwipe = showSwipe,
                onUpdateRequest = onUpdateRequest,
                onDeleteRequest = onDeleteRequest
            )
        } else {
            standardRecordItems(
                items = items,
                firstGroupIndex = firstGroupIndex,
                showHeaders = showHeaders,
                showCollapse = showCollapse,
                showSwipe = showSwipe,
                weightUnit = weightUnit,
                expandedRecordIds = expandedRecordIds,
                timestampTokens = timestampTokens,
                onShowTimestamp = onShowTimestamp,
                onUpdateRequest = onUpdateRequest,
                onDeleteRequest = onDeleteRequest,
                onDeleteGroupRequest = onDeleteGroupRequest
            )
        }
    }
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
            row = row,
            frozenLightByRecordId = frozenLightByRecordId,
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
private fun ReorderableRecordRow(
    row: FlattenedRecordRow,
    frozenLightByRecordId: Map<String, Boolean>?,
    rowKey: String,
    reorderState: ReorderableListState,
    weightUnit: String,
    showSwipe: Boolean,
    onUpdateRequest: ((Record) -> Unit)?,
    onDeleteRequest: ((Record) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isDragging = reorderState.draggingKey == rowKey
    val isFirstInGroup = row.groupIndex == 0
    val isLastInGroup = row.groupIndex == row.lastIndex
    val displayIsLight = resolveRowIsLight(row, frozenLightByRecordId)
    val cardPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = if (row.groupIndex > 0) 1.dp else 2.dp,
        bottom = if (row.groupIndex < row.lastIndex) 1.dp else 2.dp
    )
    val shape = rememberAnimatedRecordCardShape(
        prevSame = !isFirstInGroup,
        nextSame = !isLastInGroup,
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
            onDelete = { onDeleteRequest?.invoke(row.recordItem.record) },
            modifier = Modifier.fillMaxWidth()
        ) {
            RecordCard(
                recordItem = row.recordItem,
                timestamp = null,
                showTimestamp = false,
                isLight = displayIsLight,
                showTitle = isFirstInGroup,
                weightUnit = weightUnit,
                shape = shape,
                showLabels = false,
                inputsEnabled = !isDragging && reorderState.settlingKey != rowKey,
                onCardClick = null,
                onUpdateRequest = onUpdateRequest
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.standardRecordItems(
    items: List<RecordDisplayItem>,
    firstGroupIndex: Int,
    showHeaders: Boolean,
    showCollapse: Boolean,
    showSwipe: Boolean,
    weightUnit: String,
    expandedRecordIds: SnapshotStateMap<String, Boolean>,
    timestampTokens: SnapshotStateMap<String, Long>,
    onShowTimestamp: (String) -> Unit,
    onUpdateRequest: ((Record) -> Unit)?,
    onDeleteRequest: ((Record) -> Unit)?,
    onDeleteGroupRequest: ((List<Record>) -> Unit)?
) {
    itemsIndexed(
        items = items,
        key = { _, model ->
            when (model) {
                is RecordDisplayItem.DateHeader -> "header_${model.date}"
                is RecordDisplayItem.RecordGroup -> "record_group_${model.records.first().record.id}"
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
                        modifier = Modifier.animateItem()
                    )
                }
            }
            is RecordDisplayItem.LoadingMore -> {
                LoadingMoreIndicator(modifier = Modifier.animateItem())
            }
            is RecordDisplayItem.RecordGroup -> {
                val isTopGroup = index == firstGroupIndex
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
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun LoadingMoreIndicator(modifier: Modifier = Modifier) {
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

@Composable
private fun RecordDateHeader(
    date: Long,
    modifier: Modifier = Modifier
) {
    val globalUiState = LocalGlobalUiState.current
    val currentLocale = globalLocalization.appLocale
    val rolloverHour = globalUiState.nightModeHour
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
        if (isToday) globalLocalization.labelToday
        else if (isYesterday) globalLocalization.labelYesterday
        else globalLocalization.formatDayName(displayDateMillis)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 32.dp, end = 32.dp, top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = dayName,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            ),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = dateString,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}
