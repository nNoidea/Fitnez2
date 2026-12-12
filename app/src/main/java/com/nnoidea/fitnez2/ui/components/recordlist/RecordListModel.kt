package com.nnoidea.fitnez2.ui.components.recordlist

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.models.RecordWithExercise
import com.nnoidea.fitnez2.data.models.WorkoutRecordWithExercise
import java.time.LocalDate
import java.time.ZoneId

sealed class RecordDisplayItem {
    data class DateHeader(
        val date: Long,
        val isPlaceholder: Boolean = false,
        val workoutDate: LocalDate = TimeUtils.getWorkoutLocalDate(date)
    ) : RecordDisplayItem()

    data class RecordGroup(
        val records: List<RecordWithExercise>,
        val isLight: Boolean
    ) : RecordDisplayItem()

    data object LoadingMore : RecordDisplayItem()
}

data class FlattenedRecordRow(
    val recordItem: RecordWithExercise,
    val groupIndex: Int,
    val lastIndex: Int,
    val isLight: Boolean
)

sealed class TimelineDragItem {
    abstract val itemKey: String

    data class DateHeader(
        val workoutDate: LocalDate,
        val displayDateMillis: Long,
        val isPlaceholder: Boolean,
        val isTopHeader: Boolean
    ) : TimelineDragItem() {
        override val itemKey: String get() = "$TIMELINE_HEADER_KEY_PREFIX$workoutDate"
    }

    data class CollapsedGroup(
        val records: List<RecordWithExercise>,
        val isLight: Boolean,
        val isTopGroup: Boolean
    ) : TimelineDragItem() {
        override val itemKey: String get() = "$TIMELINE_ROW_KEY_PREFIX${records.first().record.id}"
    }

    data class SingleRecord(
        val recordItem: RecordWithExercise,
        val isLight: Boolean,
        val isTopGroup: Boolean,
        val groupRecords: List<RecordWithExercise>
    ) : TimelineDragItem() {
        override val itemKey: String get() = "$TIMELINE_ROW_KEY_PREFIX${recordItem.record.id}"
    }

    data object LoadingMore : TimelineDragItem() {
        override val itemKey: String get() = "loading_more"
    }
}

data class TimelineDropResult(
    val movedRecords: List<Record>,
    val destinationDay: LocalDate,
    val destinationDayRecordsDesc: List<Record>
)

internal const val TIMELINE_HEADER_KEY_PREFIX = "tl_header_"
internal const val TIMELINE_ROW_KEY_PREFIX = "tl_row_"

fun isTimelineDraggableKey(key: Any): Boolean =
    key is String && key.startsWith(TIMELINE_ROW_KEY_PREFIX)

fun isGroupCollapsed(
    groupRecords: List<RecordWithExercise>,
    isTopGroup: Boolean,
    showCollapse: Boolean,
    expandedRecordIds: Map<String, Boolean>
): Boolean {
    if (!showCollapse || groupRecords.size <= 1) return false
    return if (isTopGroup) {
        groupRecords.all { expandedRecordIds[it.record.id] == false }
    } else {
        groupRecords.none { expandedRecordIds[it.record.id] == true }
    }
}

fun toggleGroupExpansion(
    groupRecords: List<RecordWithExercise>,
    isTopGroup: Boolean,
    showCollapse: Boolean,
    expandedRecordIds: MutableMap<String, Boolean>
) {
    if (!showCollapse || groupRecords.size <= 1) return
    val currentlyCollapsed = isGroupCollapsed(groupRecords, isTopGroup, showCollapse, expandedRecordIds)
    val nextExpanded = currentlyCollapsed
    groupRecords.forEach { item ->
        expandedRecordIds[item.record.id] = nextExpanded
    }
}

fun flattenRecordGroups(items: List<RecordDisplayItem>): List<FlattenedRecordRow> =
    items.filterIsInstance<RecordDisplayItem.RecordGroup>().flatMap { group ->
        val lastIdx = group.records.lastIndex
        group.records.mapIndexed { idx, recordItem ->
            FlattenedRecordRow(
                recordItem = recordItem,
                groupIndex = idx,
                lastIndex = lastIdx,
                isLight = group.isLight
            )
        }
    }

fun snapshotRowLightFlags(rows: List<FlattenedRecordRow>): Map<String, Boolean> =
    rows.associate { it.recordItem.record.id to it.isLight }

fun resolveRowIsLight(
    row: FlattenedRecordRow,
    frozenLightByRecordId: Map<String, Boolean>?
): Boolean = frozenLightByRecordId?.get(row.recordItem.record.id) ?: row.isLight

fun recordCardShape(prevSame: Boolean, nextSame: Boolean): Shape = when {
    !prevSame && !nextSame -> RoundedCornerShape(28.dp)
    !prevSame && nextSame -> RoundedCornerShape(28.dp, 28.dp, 4.dp, 4.dp)
    prevSame && !nextSame -> RoundedCornerShape(4.dp, 4.dp, 28.dp, 28.dp)
    else -> RoundedCornerShape(4.dp)
}

fun prepareRecordDisplayItems(
    records: List<Record>,
    exerciseMap: Map<String, String>,
    useAlternatingColors: Boolean,
    rolloverHour: Int = 0,
    extraDays: Set<LocalDate> = emptySet(),
    zoneId: ZoneId = ZoneId.systemDefault()
): List<RecordDisplayItem> {
    if (records.isEmpty() && extraDays.isEmpty()) return emptyList()

    val sectionsByDay = linkedMapOf<LocalDate, MutableList<RecordDisplayItem>>()

    if (records.isNotEmpty()) {
        val dayGroups = buildChronologicalDayGroups(records, exerciseMap, rolloverHour, zoneId)
        for ((dayDate, groupRecords, groupIsLight) in dayGroups.reversed()) {
            val workoutDay = TimeUtils.getWorkoutLocalDate(dayDate, rolloverHour, zoneId)
            val section = sectionsByDay.getOrPut(workoutDay) {
                mutableListOf(RecordDisplayItem.DateHeader(dayDate, isPlaceholder = false, workoutDate = workoutDay))
            }
            section.add(
                RecordDisplayItem.RecordGroup(
                    records = groupRecords.reversed(),
                    isLight = if (useAlternatingColors) groupIsLight else true
                )
            )
        }
    }

    extraDays.forEach { extraDay ->
        if (!sectionsByDay.containsKey(extraDay)) {
            val headerDate = TimeUtils.getWorkoutDayStartEpochMillis(extraDay, rolloverHour, zoneId)
            sectionsByDay[extraDay] = mutableListOf(
                RecordDisplayItem.DateHeader(headerDate, isPlaceholder = true, workoutDate = extraDay)
            )
        }
    }

    return sectionsByDay.entries
        .sortedByDescending { it.key }
        .flatMap { it.value }
}

private fun buildChronologicalDayGroups(
    records: List<Record>,
    exerciseMap: Map<String, String>,
    rolloverHour: Int,
    zoneId: ZoneId
): List<Triple<Long, List<RecordWithExercise>, Boolean>> {
    val dayGroups = mutableListOf<Triple<Long, List<RecordWithExercise>, Boolean>>()
    val oldestFirst = records.reversed()

    var currentExerciseName: String? = null
    var currentGroup = mutableListOf<RecordWithExercise>()
    var isLight = true
    var currentDayDate: Long? = null

    fun flushGroup() {
        val dayDate = currentDayDate
        if (currentGroup.isNotEmpty() && dayDate != null) {
            dayGroups.add(Triple(dayDate, currentGroup.toList(), isLight))
            isLight = !isLight
            currentGroup = mutableListOf()
        }
    }

    for (record in oldestFirst) {
        val exerciseName = exerciseMap[record.exerciseId] ?: globalLocalization.labelUnknownExercise
        if (currentDayDate == null || !TimeUtils.isSameDay(currentDayDate, record.date, rolloverHour, zoneId)) {
            flushGroup()
            currentDayDate = record.date
            isLight = true
            currentExerciseName = null
        }
        if (exerciseName != currentExerciseName && currentGroup.isNotEmpty()) {
            flushGroup()
        }
        currentExerciseName = exerciseName
        currentGroup.add(RecordWithExercise(record, exerciseName))
    }
    flushGroup()
    return dayGroups
}

internal fun findFirstGroupIndexForDay(
    items: List<RecordDisplayItem>,
    targetDay: LocalDate?,
    rolloverHour: Int,
    zoneId: ZoneId = ZoneId.systemDefault()
): Int {
    if (targetDay == null) return -1
    var inTargetDay = false
    items.forEachIndexed { index, item ->
        when (item) {
            is RecordDisplayItem.DateHeader -> {
                inTargetDay = TimeUtils.getWorkoutLocalDate(item.date, rolloverHour, zoneId) == targetDay
            }
            is RecordDisplayItem.RecordGroup -> if (inTargetDay) return index
            is RecordDisplayItem.LoadingMore -> Unit
        }
    }
    return -1
}

fun buildTimelineDragItems(
    items: List<RecordDisplayItem>,
    showHeaders: Boolean,
    showCollapse: Boolean,
    expandedRecordIds: Map<String, Boolean>,
    rolloverHour: Int = 0,
    editingDay: LocalDate? = null,
    zoneId: ZoneId = ZoneId.systemDefault()
): List<TimelineDragItem> {
    val firstGroupIndex = items.indexOfFirst { it is RecordDisplayItem.RecordGroup }
    val editingDayFirstGroupIndex = findFirstGroupIndexForDay(items, editingDay, rolloverHour, zoneId)
    val result = mutableListOf<TimelineDragItem>()
    val seenHeaderDays = HashSet<LocalDate>()

    items.forEachIndexed { index, item ->
        when (item) {
            is RecordDisplayItem.DateHeader -> {
                if (showHeaders && seenHeaderDays.add(item.workoutDate)) {
                    result.add(
                        TimelineDragItem.DateHeader(
                            workoutDate = item.workoutDate,
                            displayDateMillis = item.date,
                            isPlaceholder = item.isPlaceholder,
                            isTopHeader = seenHeaderDays.size == 1
                        )
                    )
                }
            }
            is RecordDisplayItem.LoadingMore -> result.add(TimelineDragItem.LoadingMore)
            is RecordDisplayItem.RecordGroup -> {
                val isTopGroup = index == firstGroupIndex ||
                    (editingDayFirstGroupIndex >= 0 && index == editingDayFirstGroupIndex)
                val collapsed = isGroupCollapsed(item.records, isTopGroup, showCollapse, expandedRecordIds)
                if (collapsed) {
                    result.add(
                        TimelineDragItem.CollapsedGroup(
                            records = item.records,
                            isLight = item.isLight,
                            isTopGroup = isTopGroup
                        )
                    )
                } else {
                    item.records.forEach { recordItem ->
                        result.add(
                            TimelineDragItem.SingleRecord(
                                recordItem = recordItem,
                                isLight = item.isLight,
                                isTopGroup = isTopGroup,
                                groupRecords = item.records
                            )
                        )
                    }
                }
            }
        }
    }
    return result
}

fun findAnchorDayForTimelineItem(items: List<TimelineDragItem>, itemKey: Any): LocalDate? {
    val idx = items.indexOfFirst { it.itemKey == itemKey }
    if (idx < 0) return null
    for (i in idx downTo 0) {
        val candidate = items[i]
        if (candidate is TimelineDragItem.DateHeader) return candidate.workoutDate
    }
    return null
}

/**
 * Inserts placeholder [TimelineDragItem.DateHeader] entries for any [adjacentDays] not already
 * present in [items], keeping day sections sorted newest-first and updating [isTopHeader].
 */
fun injectAdjacentDragHeaders(
    items: List<TimelineDragItem>,
    adjacentDays: List<LocalDate>,
    rolloverHour: Int = 0,
    zoneId: ZoneId = ZoneId.systemDefault()
): List<TimelineDragItem> {
    val existingDays = items.filterIsInstance<TimelineDragItem.DateHeader>().map { it.workoutDate }.toSet()
    val missingDays = adjacentDays.filter { it !in existingDays }
    if (missingDays.isEmpty()) return items

    val sections = mutableListOf<Pair<LocalDate, MutableList<TimelineDragItem>>>()
    val trailing = mutableListOf<TimelineDragItem>()
    var currentSection: MutableList<TimelineDragItem>? = null

    for (item in items) {
        when (item) {
            is TimelineDragItem.DateHeader -> {
                val list = mutableListOf<TimelineDragItem>(item)
                sections.add(item.workoutDate to list)
                currentSection = list
            }
            is TimelineDragItem.LoadingMore -> trailing.add(item)
            else -> currentSection?.add(item)
        }
    }

    missingDays.forEach { day ->
        val header = TimelineDragItem.DateHeader(
            workoutDate = day,
            displayDateMillis = TimeUtils.getWorkoutDayStartEpochMillis(day, rolloverHour, zoneId),
            isPlaceholder = true,
            isTopHeader = false
        )
        sections.add(day to mutableListOf(header))
    }

    val merged = sections
        .sortedByDescending { it.first }
        .flatMap { it.second } + trailing

    var seenHeader = false
    return merged.map { item ->
        if (item is TimelineDragItem.DateHeader) {
            val isTop = !seenHeader
            seenHeader = true
            item.copy(isTopHeader = isTop)
        } else {
            item
        }
    }
}

fun extractDroppedDayOrder(
    items: List<TimelineDragItem>,
    droppedKey: Any
): TimelineDropResult? {
    val droppedIdx = items.indexOfFirst { it.itemKey == droppedKey }
    if (droppedIdx < 0) return null

    val movedRecords = when (val dropped = items[droppedIdx]) {
        is TimelineDragItem.CollapsedGroup -> dropped.records.map { it.record }
        is TimelineDragItem.SingleRecord -> listOf(dropped.recordItem.record)
        else -> return null
    }

    var headerIdx = -1
    var destinationDay: LocalDate? = null
    for (i in droppedIdx downTo 0) {
        val candidate = items[i]
        if (candidate is TimelineDragItem.DateHeader) {
            headerIdx = i
            destinationDay = candidate.workoutDate
            break
        }
    }
    val resolvedDay = destinationDay ?: return null

    val dayRecords = mutableListOf<Record>()
    for (i in (headerIdx + 1) until items.size) {
        when (val item = items[i]) {
            is TimelineDragItem.DateHeader, is TimelineDragItem.LoadingMore -> break
            is TimelineDragItem.CollapsedGroup -> dayRecords.addAll(item.records.map { it.record })
            is TimelineDragItem.SingleRecord -> dayRecords.add(item.recordItem.record)
        }
    }

    return TimelineDropResult(
        movedRecords = movedRecords,
        destinationDay = resolvedDay,
        destinationDayRecordsDesc = dayRecords
    )
}

/**
 * Computes the exact `(lazyIndex, scrollOffsetPx)` needed synchronously on drag start so that
 * injecting ±2 empty [TimelineDragItem.DateHeader]s above [draggedKey] causes zero pixel drift
 * for [draggedKey] and its date header — whether at the top of the list, scrolled down with
 * headers injected offscreen above, or scrolled down with headers injected on-screen above it.
 */
fun computeExactDragStartScrollTarget(
    baseItems: List<TimelineDragItem>,
    injectedItems: List<TimelineDragItem>,
    draggedKey: Any,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    visibleItemSizesByKey: Map<Any, Int>,
    topSpacerHeightPx: Int,
    placeholderHeaderHeightPx: Int
): Pair<Int, Int>? {
    val newDraggedIdx = injectedItems.indexOfFirst { it.itemKey == draggedKey }
    if (newDraggedIdx < 0) return null

    val baseKeys = baseItems.mapTo(HashSet()) { it.itemKey }
    val hasInjectedAboveDragged = injectedItems.subList(0, newDraggedIdx).any { it.itemKey !in baseKeys }
    if (!hasInjectedAboveDragged) return null

    val startLazyIdx = resolveDragStartLazyIndex(baseItems, injectedItems, firstVisibleItemIndex) ?: return null

    val scanDomainStart = (startLazyIdx - 1).coerceAtLeast(0)
    val insertedOnScreenBeforeDragged = injectedItems
        .subList(scanDomainStart, newDraggedIdx)
        .count { it.itemKey !in baseKeys }
    val deltaPx = insertedOnScreenBeforeDragged * placeholderHeaderHeightPx

    var curLazyIdx = startLazyIdx
    var remPx = firstVisibleItemScrollOffset + deltaPx
    val maxLazyIdx = newDraggedIdx + 1
    while (curLazyIdx < maxLazyIdx) {
        val itemSize = if (curLazyIdx == 0) {
            topSpacerHeightPx
        } else {
            val item = injectedItems[curLazyIdx - 1]
            visibleItemSizesByKey[item.itemKey] ?: placeholderHeaderHeightPx
        }
        if (itemSize <= 0 || remPx < itemSize) {
            break
        }
        remPx -= itemSize
        curLazyIdx++
    }
    return curLazyIdx to remPx.coerceAtLeast(0)
}

private fun resolveDragStartLazyIndex(
    baseItems: List<TimelineDragItem>,
    injectedItems: List<TimelineDragItem>,
    firstVisibleItemIndex: Int
): Int? {
    if (firstVisibleItemIndex == 0) return 0
    val topKey = baseItems.getOrNull(firstVisibleItemIndex - 1)?.itemKey ?: return null
    val newTopDomainIdx = injectedItems.indexOfFirst { it.itemKey == topKey }
    return if (newTopDomainIdx >= 0) newTopDomainIdx + 1 else null
}

/**
 * Produces the optimistic post-drop timeline list by removing empty day headers (unless that day
 * is actively pinned by [editingDay]) and promoting any formerly-placeholder header that now holds
 * dropped record(s) to a regular header.
 */
fun buildPostDropTimelineItems(
    dragItems: List<TimelineDragItem>,
    editingDay: LocalDate?
): List<TimelineDragItem> {
    val result = mutableListOf<TimelineDragItem>()
    var idx = 0
    while (idx < dragItems.size) {
        when (val item = dragItems[idx]) {
            is TimelineDragItem.DateHeader -> {
                val sectionCards = mutableListOf<TimelineDragItem>()
                var scan = idx + 1
                while (scan < dragItems.size &&
                    dragItems[scan] !is TimelineDragItem.DateHeader &&
                    dragItems[scan] !is TimelineDragItem.LoadingMore
                ) {
                    sectionCards.add(dragItems[scan])
                    scan++
                }
                val keepHeader = sectionCards.isNotEmpty() || item.workoutDate == editingDay
                if (keepHeader) {
                    val isTop = result.none { it is TimelineDragItem.DateHeader }
                    result.add(
                        item.copy(
                            isPlaceholder = sectionCards.isEmpty(),
                            isTopHeader = isTop
                        )
                    )
                    result.addAll(sectionCards)
                }
                idx = scan
            }
            is TimelineDragItem.LoadingMore -> {
                result.add(item)
                idx++
            }
            else -> {
                result.add(item)
                idx++
            }
        }
    }
    return result
}

/**
 * Computes the exact `(lazyIndex, scrollOffsetPx)` needed on drag release so [anchorKey] stays at
 * its exact viewport Y position ([anchorViewportOffsetPx]) after unused empty headers are removed.
 */
fun computeExactDropScrollTarget(
    postDropItems: List<TimelineDragItem>,
    anchorKey: Any,
    anchorViewportOffsetPx: Int,
    measuredSizesByKey: Map<Any, Int>,
    defaultItemHeightPx: Int
): Pair<Int, Int>? {
    val anchorDomainIdx = postDropItems.indexOfFirst { it.itemKey == anchorKey }
    if (anchorDomainIdx < 0) return null
    val anchorLazyIdx = anchorDomainIdx + 1
    if (anchorViewportOffsetPx <= 0) {
        return anchorLazyIdx to (-anchorViewportOffsetPx)
    }

    var remainingPx = anchorViewportOffsetPx
    var curLazyIdx = anchorLazyIdx - 1
    while (curLazyIdx >= 0) {
        val itemSize = if (curLazyIdx == 0) {
            measuredSizesByKey["top_spacer_anchor"] ?: 1
        } else {
            measuredSizesByKey[postDropItems[curLazyIdx - 1].itemKey] ?: defaultItemHeightPx
        }
        if (itemSize > 0 && remainingPx < itemSize) {
            return curLazyIdx to (itemSize - remainingPx)
        }
        remainingPx -= itemSize.coerceAtLeast(0)
        curLazyIdx--
    }
    return 0 to 0
}

fun prepareRecordDisplayItems(
    workoutItems: List<WorkoutRecordWithExercise>,
    useAlternatingColors: Boolean = true,
    rolloverHour: Int = 0
): List<RecordDisplayItem> {
    if (workoutItems.isEmpty()) return emptyList()

    val records = workoutItems.map { item ->
        Record(
            id = item.workoutRecord.id,
            exerciseId = item.workoutRecord.exerciseId,
            sets = item.workoutRecord.sets,
            reps = item.workoutRecord.reps,
            weight = item.workoutRecord.weight,
            date = 0L
        )
    }
    val exerciseMap = workoutItems.associate { it.workoutRecord.exerciseId to it.exerciseName }
    return prepareRecordDisplayItems(
        records = records,
        exerciseMap = exerciseMap,
        useAlternatingColors = useAlternatingColors,
        rolloverHour = rolloverHour
    )
}
