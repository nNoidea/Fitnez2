package com.nnoidea.fitnez2.ui.screens.timeline

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.paging.LoadState
import androidx.paging.CombinedLoadStates
import androidx.paging.ItemSnapshotList
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.service.RecordService
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.recordlist.RecordDisplayItem
import com.nnoidea.fitnez2.ui.components.recordlist.TimelineDragItem
import com.nnoidea.fitnez2.ui.components.recordlist.TimelineDropResult
import com.nnoidea.fitnez2.ui.components.recordlist.buildTimelineDragItems
import com.nnoidea.fitnez2.ui.components.recordlist.prepareRecordDisplayItems
import com.nnoidea.fitnez2.ui.components.recordlist.smoothScrollToTop
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Stable
interface RecordListState {
    val listState: LazyListState
    val uiItems: List<RecordDisplayItem>
    val weightUnit: String
    val initialLoadDone: Boolean
    val hasNewer: Boolean
    val expandedRecordIds: SnapshotStateMap<String, Boolean>
    val timestampTokens: SnapshotStateMap<String, Long>
    fun onUpdateRequest(record: Record)
    fun onDeleteRequest(record: Record)
    fun onDeleteGroupRequest(records: List<Record>)
    fun onTimelineDrop(result: TimelineDropResult)
    fun onEditRecordsTimestamp(records: List<Record>, chosenDateMillis: Long)
    fun onMoveDay(
        sourceDay: LocalDate,
        destinationDay: LocalDate,
        placement: DayMergePlacement,
        onMoved: () -> Unit = {}
    )
    suspend fun hasRecordsOnDay(day: LocalDate): Boolean
    fun showTimestampFor(recordId: String)
    suspend fun scrollToTop(recordId: String?)
}

@Stable
class RecordListStateImpl(
    private val scope: CoroutineScope,
    private val recordService: RecordService,
    private val globalUiState: GlobalUiState,
    private val haptics: HapticEngine,
    private val filterExerciseIds: List<String>?,
    targetDate: Long?,
    private val useAlternatingColors: Boolean = true
) : RecordListState {

    override val listState = LazyListState()
    override var weightUnit by mutableStateOf("kg")
    override val expandedRecordIds = mutableStateMapOf<String, Boolean>()
    override val timestampTokens = mutableStateMapOf<String, Long>()
    var activeEditingDay by mutableStateOf<LocalDate?>(null)
    var exerciseMap by mutableStateOf<Map<String, String>?>(null)
    private val newestFirst = compareByDescending<Record> { it.date }
        .thenByDescending { it.orderNumber }
        .thenByDescending { it.id }

    val targetDay = targetDate?.let { TimeUtils.getWorkoutLocalDate(it, globalUiState.nightModeHour) }
    private fun historyFor(day: LocalDate?): Flow<PagingData<Record>> = recordService.history(
        filterExerciseIds, day?.let { TimeUtils.getWorkoutDayEndEpochMillis(it, globalUiState.nightModeHour) }
    ).catch {
        // The calendar position query runs before Paging owns the load.
        showHistoryRetry { history = historyFor(day) }
    }

    private var history by mutableStateOf(historyFor(targetDay))
    var pages by mutableStateOf(ItemSnapshotList<Record>(0, 0, emptyList()), referentialEqualityPolicy())
        private set
    private var loads by mutableStateOf<CombinedLoadStates?>(null)
    private val presenter = object : PagingDataPresenter<Record>(scope.coroutineContext.minusKey(Job)) {
        override suspend fun presentPagingDataEvent(event: PagingDataEvent<Record>) {
            pages = snapshot()
        }
    }.apply {
        addLoadStateListener { states ->
            if (states.hasError && loads?.hasError != true) showHistoryRetry(::retry)
            loads = states
        }
    }

    private fun showHistoryRetry(retry: () -> Unit) {
        globalUiState.showSnackbar(globalLocalization.errorHistoryLoad, globalLocalization.labelRetry, onActionPerformed = retry)
    }

    suspend fun collectHistory() {
        snapshotFlow { history }.collectLatest { flow -> flow.collectLatest(presenter::collectFrom) }
    }

    fun accessRecord(index: Int) {
        if (index in 0 until presenter.size) presenter[index]
    }

    private val pendingDeletes = mutableStateMapOf<String, Any>()
    override val initialLoadDone: Boolean
        get() = exerciseMap != null && loads?.refresh is LoadState.NotLoading
    override val hasNewer: Boolean
        get() = pages.placeholdersBefore > 0

    // Group only the loaded slice. Placeholder counts still locate it within Room's full result.
    override val uiItems by derivedStateOf {
        val records = pages.items
        val names = exerciseMap.orEmpty()
        val groups = prepareRecordDisplayItems(
            records = records.filter { it.exerciseId in names && it.id !in pendingDeletes },
            exerciseMap = names,
            useAlternatingColors = useAlternatingColors,
            rolloverHour = globalUiState.nightModeHour,
            extraDays = if (filterExerciseIds == null) setOfNotNull(activeEditingDay) else emptySet()
        )
        if (loads?.append is LoadState.Loading || (groups.isEmpty() && loads?.refresh is LoadState.Loading)) {
            groups + RecordDisplayItem.LoadingMore
        } else groups
    }

    fun resetToLatest() {
        history = historyFor(null)
        listState.requestScrollToItem(0)
    }

    suspend fun scrollToDate(targetLocalDate: LocalDate) {
        val rolloverHour = globalUiState.nightModeHour
        val flattened = buildTimelineDragItems(
            items = uiItems,
            showHeaders = true,
            showCollapse = true,
            expandedRecordIds = expandedRecordIds.toMap(),
            rolloverHour = rolloverHour
        )
        val targetIndex = flattened.indexOfFirst {
            it is TimelineDragItem.DateHeader && it.workoutDate == targetLocalDate
        }.takeIf { it >= 0 } ?: flattened.indexOfFirst {
            it is TimelineDragItem.DateHeader && it.workoutDate.isBefore(targetLocalDate)
        }.takeIf { it >= 0 }

        val targetLazyIndex = if (targetIndex != null) targetIndex + 1 else 0
        if (targetLazyIndex > 0) {
            withTimeoutOrNull(1_000) {
                snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > targetLazyIndex }
            }
        }
        listState.scrollToItem(targetLazyIndex)
    }

    override fun onTimelineDrop(result: TimelineDropResult) {
        if (result.movedRecords.isEmpty()) return
        scope.launch {
            try {
                val rolloverHour = globalUiState.nightModeHour
                val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(result.destinationDay, rolloverHour)
                val dayEnd = TimeUtils.getWorkoutDayEndEpochMillis(result.destinationDay, rolloverHour)
                val movedIds = result.movedRecords.map { it.id }.toSet()
                val dbOnDay = recordService.getRecordsByDateRange(dayStart, dayEnd)
                val inVisualOrderIds = result.destinationDayRecordsDesc.map { it.id }.toSet()
                val mergedDayOrder = result.destinationDayRecordsDesc +
                    dbOnDay.filter { it.id !in inVisualOrderIds && it.id !in movedIds }

                val plan = planReorderedDayUpdates(
                    movedIds = movedIds,
                    destinationDay = result.destinationDay,
                    destinationDayRecordsDesc = mergedDayOrder,
                    rolloverHour = rolloverHour
                )
                if (plan.limitReached) {
                    globalUiState.showSnackbar(globalLocalization.errorDailyRecordLimitReached)
                    return@launch
                }
                if (plan.updates.isEmpty()) return@launch
                recordService.updateRecordDates(plan.updates)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep UI consistent if DB update fails
            }
        }
    }

    override fun onMoveDay(
        sourceDay: LocalDate,
        destinationDay: LocalDate,
        placement: DayMergePlacement,
        onMoved: () -> Unit
    ) {
        if (sourceDay == destinationDay) return
        scope.launch {
            try {
                val rolloverHour = globalUiState.nightModeHour
                if (TimeUtils.isFutureWorkoutDay(destinationDay, rolloverHour)) return@launch
                val sourceStart = TimeUtils.getWorkoutDayStartEpochMillis(sourceDay, rolloverHour)
                val sourceEnd = TimeUtils.getWorkoutDayEndEpochMillis(sourceDay, rolloverHour)
                val destStart = TimeUtils.getWorkoutDayStartEpochMillis(destinationDay, rolloverHour)
                val destEnd = TimeUtils.getWorkoutDayEndEpochMillis(destinationDay, rolloverHour)

                val sourceRecords = recordService.getRecordsByDateRange(sourceStart, sourceEnd)
                if (sourceRecords.isEmpty()) return@launch
                val destExisting = recordService.getRecordsByDateRange(destStart, destEnd)

                val plan = planMoveDayUpdates(
                    sourceRecordsDesc = sourceRecords,
                    destinationDay = destinationDay,
                    destinationExistingDesc = destExisting,
                    placement = placement,
                    rolloverHour = rolloverHour
                )
                if (plan.limitReached) {
                    globalUiState.showSnackbar(globalLocalization.errorDailyRecordLimitReached)
                    return@launch
                }
                if (plan.updates.isEmpty()) return@launch
                recordService.updateRecordDates(plan.updates)
                onMoved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep UI consistent if DB update fails
            }
        }
    }

    override suspend fun hasRecordsOnDay(day: LocalDate): Boolean {
        val rolloverHour = globalUiState.nightModeHour
        val start = TimeUtils.getWorkoutDayStartEpochMillis(day, rolloverHour)
        val end = TimeUtils.getWorkoutDayEndEpochMillis(day, rolloverHour)
        return recordService.getRecordsByDateRange(start, end).isNotEmpty()
    }

    override fun onEditRecordsTimestamp(records: List<Record>, chosenDateMillis: Long) {
        if (records.isEmpty()) return
        scope.launch {
            try {
                val rolloverHour = globalUiState.nightModeHour
                val targetIds = records.map { it.id }.toSet()
                val chosenDay = TimeUtils.getWorkoutLocalDate(chosenDateMillis, rolloverHour)
                val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(chosenDay, rolloverHour)
                val dayEnd = TimeUtils.getWorkoutDayEndEpochMillis(chosenDay, rolloverHour)
                val existingDates = recordService.getRecordsByDateRange(dayStart, dayEnd)
                    .filter { it.id !in targetIds }
                    .map { it.date }

                val orderedDesc = records.sortedWith(newestFirst)
                val plan = planEditedTimestampUpdates(
                    targetRecordsDesc = orderedDesc,
                    chosenDateMillis = chosenDateMillis,
                    existingDates = existingDates,
                    rolloverHour = rolloverHour
                )
                if (plan.limitReached) {
                    globalUiState.showSnackbar(globalLocalization.errorDailyRecordLimitReached)
                    return@launch
                }
                if (plan.updates.isEmpty()) return@launch
                recordService.updateRecordDates(plan.updates)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep UI consistent if DB update fails
            }
        }
    }

    private fun launchRecordChange(change: suspend () -> Unit) {
        scope.launch {
            try {
                change()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                globalUiState.showSnackbar(globalLocalization.errorHistoryUpdate)
            }
        }
    }

    override fun onUpdateRequest(record: Record) {
        launchRecordChange { recordService.updateRecord(record.id, record.sets, record.reps, record.weight) }
    }

    override fun onDeleteRequest(record: Record) = delete(listOf(record), globalLocalization.labelRecordDeleted)

    override fun onDeleteGroupRequest(records: List<Record>) = delete(records, globalLocalization.labelRecordsDeleted)

    private fun delete(records: List<Record>, message: String) {
        if (records.isEmpty()) return
        val ids = records.map { it.id }.toSet()
        val deletion = Any()
        ids.forEach { pendingDeletes[it] = deletion }
        // A late refresh from this swipe must not clear a newer swipe of the same record.
        fun clearPending() = ids.forEach { pendingDeletes.remove(it, deletion) }
        launchRecordChange {
            try {
                val deleted = recordService.deleteRecords(ids)
                globalUiState.showSnackbar(
                    message = message,
                    actionLabel = globalLocalization.labelUndo,
                    onActionPerformed = {
                        haptics.confirm()
                        launchRecordChange {
                            recordService.restoreRecords(deleted)
                            // A quick Undo can reach Room before Paging ever sees the missing row.
                            clearPending()
                        }
                    }
                )
                // Keep the swipe optimistic until Room publishes the deletion.
                withTimeoutOrNull(2_000) {
                    snapshotFlow { pages.items }.first { rows -> rows.none { it.id in ids } }
                }
            } finally {
                clearPending()
            }
        }
    }

    override fun showTimestampFor(recordId: String) {
        val token = System.currentTimeMillis()
        timestampTokens[recordId] = token
        scope.launch {
            delay(5000)
            if (timestampTokens[recordId] == token) timestampTokens.remove(recordId)
        }
    }

    override suspend fun scrollToTop(recordId: String?) {
        if (recordId == null) {
            if (hasNewer) {
                resetToLatest()
            } else {
                listState.smoothScrollToTop()
            }
            return
        }
        if (hasNewer && activeEditingDay == null) resetToLatest()
        withTimeoutOrNull(2000) {
            snapshotFlow { uiItems }.first { items ->
                items.any { it is RecordDisplayItem.RecordGroup && it.records.any { r -> r.record.id == recordId } }
            }
        }
        val activeEditDay = activeEditingDay
        if (activeEditDay != null && filterExerciseIds == null) {
            val flattened = buildTimelineDragItems(
                items = uiItems,
                showHeaders = true,
                showCollapse = true,
                expandedRecordIds = expandedRecordIds.toMap(),
                rolloverHour = globalUiState.nightModeHour
            )
            val headerIdx = flattened.indexOfFirst {
                it is TimelineDragItem.DateHeader && it.workoutDate == activeEditDay
            }
            if (headerIdx >= 0) {
                val targetLazyIdx = headerIdx + 1
                val isAlreadyVisible = listState.layoutInfo.visibleItemsInfo.any { it.index == targetLazyIdx }
                if (!isAlreadyVisible) {
                    listState.scrollToItem(targetLazyIdx)
                }
                return
            }
        }
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0)
        }
    }
}
