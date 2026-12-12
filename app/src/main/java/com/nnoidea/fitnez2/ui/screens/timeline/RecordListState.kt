package com.nnoidea.fitnez2.ui.screens.timeline

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.service.RecordService
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.UiSignal
import com.nnoidea.fitnez2.ui.components.recordlist.RecordDisplayItem
import com.nnoidea.fitnez2.ui.components.recordlist.TimelineDragItem
import com.nnoidea.fitnez2.ui.components.recordlist.TimelineDropResult
import com.nnoidea.fitnez2.ui.components.recordlist.buildTimelineDragItems
import com.nnoidea.fitnez2.ui.components.recordlist.prepareRecordDisplayItems
import com.nnoidea.fitnez2.ui.components.recordlist.smoothScrollToTop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate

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
    fun setEditingDay(day: LocalDate?)
    fun showTimestampFor(recordId: String)
    suspend fun scrollToTop(recordId: String?)
    fun loadInitial()
    suspend fun loadUntilDate(targetDate: Long)
    fun updateExerciseMap(map: Map<String, String>)
}

@Stable
class RecordListStateImpl(
    private val scope: CoroutineScope,
    private val recordService: RecordService,
    private val globalUiState: GlobalUiState,
    private val onHapticFeedback: (Int) -> Unit,
    val filterExerciseIds: List<String>? = null,
    private val useAlternatingColors: Boolean = true
) : RecordListState {

    override val listState = LazyListState()
    override var weightUnit by mutableStateOf("kg")
    override var uiItems by mutableStateOf<List<RecordDisplayItem>>(emptyList())
    override var initialLoadDone by mutableStateOf(false)
    override val expandedRecordIds = mutableStateMapOf<String, Boolean>()
    override val timestampTokens = mutableStateMapOf<String, Long>()

    private var loadedRecords by mutableStateOf<List<Record>>(emptyList())
    private var hasMore by mutableStateOf(true)
    override var hasNewer by mutableStateOf(false)
    private var isLoading by mutableStateOf(false)
    private var activeEditingDay by mutableStateOf<LocalDate?>(null)

    var exerciseMap by mutableStateOf<Map<String, String>>(emptyMap())

    companion object {
        private const val INITIAL_LOAD = 100
        private const val PAGE_SIZE = 50
        private const val WINDOW_SIZE = 300
    }

    private val olderCursor get(): Triple<Long, Int, String>? {
        val last = loadedRecords.lastOrNull() ?: return null
        return Triple(last.date, last.orderNumber, last.id)
    }

    private val newerCursor get(): Triple<Long, Int, String>? {
        val first = loadedRecords.firstOrNull() ?: return null
        return Triple(first.date, first.orderNumber, first.id)
    }

    override fun loadInitial() {
        scope.launch {
            try {
                loadedRecords = if (filterExerciseIds.isNullOrEmpty()) {
                    recordService.getLatestRecords(INITIAL_LOAD)
                } else {
                    recordService.getRecordsByExerciseIds(filterExerciseIds, INITIAL_LOAD)
                }
                hasMore = loadedRecords.size >= INITIAL_LOAD
                hasNewer = false
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                loadedRecords = emptyList()
                hasMore = false
            }
            rebuildItems()
            initialLoadDone = true
            listState.scrollToItem(0)
        }
    }

    fun loadMore() {
        if (!hasMore || isLoading) return
        scope.launch {
            isLoading = true
            try {
                val cursor = olderCursor
                val more = if (cursor != null && filterExerciseIds.isNullOrEmpty()) {
                    recordService.getOlderRecordsAfter(cursor.first, cursor.second, cursor.third, PAGE_SIZE)
                } else if (cursor != null && !filterExerciseIds.isNullOrEmpty()) {
                    recordService.getOlderRecordsByExerciseIds(filterExerciseIds, loadedRecords.size, PAGE_SIZE)
                } else {
                    recordService.getLatestRecords(PAGE_SIZE)
                }
                if (more.isEmpty()) {
                    hasMore = false
                } else {
                    var updated = loadedRecords + more
                    if (updated.size > WINDOW_SIZE) {
                        updated = updated.drop(updated.size - WINDOW_SIZE)
                        hasNewer = true
                    }
                    loadedRecords = updated
                    hasMore = more.size >= PAGE_SIZE
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                hasMore = false
            } finally {
                isLoading = false
                rebuildItems()
            }
        }
    }

    fun loadNewer() {
        if (!hasNewer || isLoading) return
        scope.launch {
            isLoading = true
            try {
                val cursor = newerCursor ?: return@launch
                val more = recordService.getNewerRecordsBefore(cursor.first, cursor.second, cursor.third, PAGE_SIZE)
                if (more.isEmpty()) {
                    hasNewer = false
                } else {
                    var updated = more.reversed() + loadedRecords
                    if (updated.size > WINDOW_SIZE) {
                        updated = updated.take(WINDOW_SIZE)
                        hasMore = true
                    }
                    loadedRecords = updated
                    hasNewer = more.size >= PAGE_SIZE
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                hasNewer = false
            } finally {
                isLoading = false
                rebuildItems()
            }
        }
    }

    override suspend fun loadUntilDate(targetDate: Long) {
        val rolloverHour = globalUiState.nightModeHour
        val targetLocalDate = TimeUtils.getWorkoutLocalDate(targetDate, rolloverHour)
        try {
            val endOfDay = TimeUtils.getWorkoutDayEndEpochMillis(targetLocalDate, rolloverHour)
            val onOrBefore = recordService.getRecordsOnOrBeforeDate(endOfDay, limit = 100)
            val newer = recordService.getRecordsAfterDate(endOfDay, limit = 50)

            loadedRecords = newer.reversed() + onOrBefore
            hasNewer = newer.size >= 50
            hasMore = onOrBefore.size >= 100
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            loadedRecords = emptyList()
            hasMore = false
            hasNewer = false
        }
        rebuildItems()
        initialLoadDone = true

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

    override fun setEditingDay(day: LocalDate?) {
        if (activeEditingDay == day) return
        activeEditingDay = day
        rebuildItems()
    }

    internal fun rebuildItems() {
        val eligibleRecords = loadedRecords.filter {
            exerciseMap.containsKey(it.exerciseId) &&
            (filterExerciseIds == null || it.exerciseId in filterExerciseIds)
        }
        val extraDays = if (filterExerciseIds == null && activeEditingDay != null) {
            setOfNotNull(activeEditingDay)
        } else {
            emptySet()
        }
        val items = prepareRecordDisplayItems(
            records = eligibleRecords,
            exerciseMap = exerciseMap,
            useAlternatingColors = useAlternatingColors,
            rolloverHour = globalUiState.nightModeHour,
            extraDays = extraDays
        )
        uiItems = if (isLoading) {
            items + RecordDisplayItem.LoadingMore
        } else {
            items
        }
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
                val persisted = recordService.updateRecordDates(plan.updates)
                updateRecordsInList(persisted)
                globalUiState.emitSignal(UiSignal.RecordsUpdated(persisted))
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

                val sourceRecords = sortRecordsDesc(recordService.getRecordsByDateRange(sourceStart, sourceEnd))
                if (sourceRecords.isEmpty()) return@launch
                val destExisting = sortRecordsDesc(recordService.getRecordsByDateRange(destStart, destEnd))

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
                val persisted = recordService.updateRecordDates(plan.updates)
                updateRecordsInList(persisted)
                globalUiState.emitSignal(UiSignal.RecordsUpdated(persisted))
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
                    .toSet()

                val orderedDesc = sortRecordsDesc(records)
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
                val persisted = recordService.updateRecordDates(plan.updates)
                updateRecordsInList(persisted)
                globalUiState.emitSignal(UiSignal.RecordsUpdated(persisted))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep UI consistent if DB update fails
            }
        }
    }

    override fun onUpdateRequest(record: Record) {
        scope.launch {
            try {
                recordService.updateRecord(record.id, record.sets, record.reps, record.weight)
                updateRecordInList(record)
                globalUiState.emitSignal(UiSignal.RecordUpdated(record))
            } catch (e: CancellationException) { throw e } catch (_: Exception) {}
        }
    }

    override fun onDeleteRequest(record: Record) {
        val optimisticSnapshot = loadedRecords.firstOrNull { it.id == record.id } ?: record
        removeRecordFromList(record.id)
        scope.launch {
            val recordSnapshot = recordService.getRecordById(record.id) ?: optimisticSnapshot
            recordService.deleteRecord(record.id)
            globalUiState.emitSignal(UiSignal.RecordDeleted(record.id))
            globalUiState.showSnackbar(
                message = globalLocalization.labelRecordDeleted,
                actionLabel = globalLocalization.labelUndo,
                onActionPerformed = {
                    onHapticFeedback(HapticFeedbackConstants.GESTURE_START)
                    scope.launch {
                        val restoredRecord = recordService.restoreRecord(recordSnapshot)
                        globalUiState.emitSignal(UiSignal.RecordInserted(restoredRecord.id))
                    }
                }
            )
        }
    }

    override fun onDeleteGroupRequest(records: List<Record>) {
        if (records.isEmpty()) return
        val snapshotRecords = records.toList()
        removeRecordsFromList(snapshotRecords.mapTo(HashSet()) { it.id })
        scope.launch {
            snapshotRecords.forEach { recordService.deleteRecord(it.id) }
            globalUiState.emitSignal(UiSignal.RecordDeleted(snapshotRecords.last().id))
            globalUiState.showSnackbar(
                message = globalLocalization.labelRecordsDeleted,
                actionLabel = globalLocalization.labelUndo,
                onActionPerformed = {
                    onHapticFeedback(HapticFeedbackConstants.GESTURE_START)
                    scope.launch {
                        snapshotRecords.forEach {
                            val r = recordService.restoreRecord(it)
                            globalUiState.emitSignal(UiSignal.RecordInserted(r.id))
                        }
                    }
                }
            )
        }
    }

    private fun updateRecordInList(record: Record) {
        val idx = loadedRecords.indexOfFirst { it.id == record.id }
        if (idx >= 0) {
            val updated = loadedRecords.toMutableList()
            updated[idx] = record
            loadedRecords = sortRecordsDesc(updated)
            rebuildItems()
        }
    }

    private fun updateRecordsInList(records: List<Record>) {
        if (records.isEmpty()) return
        val byId = records.associateBy { it.id }
        var changed = false
        val updated = loadedRecords.map { existing ->
            val replacement = byId[existing.id]
            if (replacement != null && replacement != existing) {
                changed = true
                replacement
            } else {
                existing
            }
        }
        if (changed) {
            loadedRecords = sortRecordsDesc(updated)
            rebuildItems()
        }
    }

    private fun sortRecordsDesc(records: List<Record>): List<Record> =
        records.sortedWith(
            compareByDescending<Record> { it.date }
                .thenByDescending { it.orderNumber }
                .thenByDescending { it.id }
        )

    private fun removeRecordFromList(recordId: String) {
        loadedRecords = loadedRecords.filter { it.id != recordId }
        rebuildItems()
    }

    private fun removeRecordsFromList(recordIds: Set<String>) {
        if (recordIds.isEmpty()) return
        loadedRecords = loadedRecords.filter { it.id !in recordIds }
        rebuildItems()
    }

    private fun insertRecordIntoList(recordId: String) {
        scope.launch {
            if (loadedRecords.any { it.id == recordId }) return@launch
            val record = recordService.getRecordById(recordId) ?: return@launch
            if (filterExerciseIds != null && record.exerciseId !in filterExerciseIds) return@launch
            if (loadedRecords.any { it.id == record.id }) return@launch
            val insertAt = loadedRecords.indexOfFirst {
                it.date < record.date ||
                (it.date == record.date && it.orderNumber < record.orderNumber) ||
                (it.date == record.date && it.orderNumber == record.orderNumber && it.id <= record.id)
            }
            val updated = loadedRecords.toMutableList()
            if (insertAt < 0) updated.add(record) else updated.add(insertAt, record)
            loadedRecords = updated
            rebuildItems()
        }
    }

    fun handleSignalInsert(recordId: String) {
        if (loadedRecords.any { it.id == recordId }) return
        insertRecordIntoList(recordId)
    }

    fun handleSignalUpdate(record: Record) {
        if (filterExerciseIds != null && record.exerciseId !in filterExerciseIds) return
        val idx = loadedRecords.indexOfFirst { it.id == record.id }
        if (idx >= 0) {
            val existing = loadedRecords[idx]
            if (existing == record) return
        }
        updateRecordInList(record)
    }

    fun handleSignalBatchUpdate(records: List<Record>) {
        val relevant = if (filterExerciseIds != null) {
            records.filter { it.exerciseId in filterExerciseIds }
        } else {
            records
        }
        if (relevant.isEmpty()) return
        updateRecordsInList(relevant)
    }

    fun handleSignalDelete(recordId: String) {
        if (loadedRecords.none { it.id == recordId }) return
        removeRecordFromList(recordId)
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
                loadInitial()
            } else {
                listState.smoothScrollToTop()
            }
            return
        }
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

    override fun updateExerciseMap(map: Map<String, String>) {
        val prevMap = this.exerciseMap
        this.exerciseMap = map
        if ((loadedRecords.isNotEmpty() || activeEditingDay != null) && prevMap != map) {
            val filtered = loadedRecords.filter { it.exerciseId in map.keys }
            if (filtered.size != loadedRecords.size) {
                loadedRecords = filtered
            }
            rebuildItems()
        }
    }

    fun updateWeightUnit(unit: String) { this.weightUnit = unit }
}
