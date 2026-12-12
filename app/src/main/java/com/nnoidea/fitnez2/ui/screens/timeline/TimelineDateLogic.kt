package com.nnoidea.fitnez2.ui.screens.timeline

import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.data.entities.Record
import java.time.LocalDate
import java.time.ZoneId

private const val DEFAULT_RECORD_STEP_MS = 1_000L
private const val EDGE_DROP_OFFSET_MS = 60_000L
private const val ADJACENT_DRAG_DAY_RADIUS = 2L
const val MAX_RECORDS_PER_DAY = 500

/**
 * Returns the ±2 adjacent workout days around [anchorDay] (newest-first), strictly excluding
 * any future workout days after today.
 */
fun computeAdjacentDragDays(
    anchorDay: LocalDate,
    rolloverHour: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): List<LocalDate> {
    val today = TimeUtils.getWorkoutLocalDate(nowMillis, rolloverHour, zoneId)
    val startOffset = ADJACENT_DRAG_DAY_RADIUS
    return (startOffset downTo -startOffset)
        .map { anchorDay.plusDays(it) }
        .filter { !it.isAfter(today) }
}

data class TargetDatePlan(
    val newDates: List<Long>,
    val shiftedExisting: List<Record> = emptyList(),
    val limitReached: Boolean = false
)

data class DayMutationPlan(
    val updates: List<Record>,
    val limitReached: Boolean = false
)

enum class DayMergePlacement {
    TOP,
    BOTTOM
}

/**
 * Plans timestamp updates to move or merge an entire workout day ([sourceRecordsDesc], newest-first)
 * onto [destinationDay], placing the moved records either above ([DayMergePlacement.TOP]) or below
 * ([DayMergePlacement.BOTTOM]) any existing records on [destinationDay] while enforcing
 * [MAX_RECORDS_PER_DAY] and physical millisecond capacity.
 */
fun planMoveDayUpdates(
    sourceRecordsDesc: List<Record>,
    destinationDay: LocalDate,
    destinationExistingDesc: List<Record>,
    placement: DayMergePlacement,
    rolloverHour: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): DayMutationPlan {
    if (sourceRecordsDesc.isEmpty()) return DayMutationPlan(emptyList())
    val sourceIds = sourceRecordsDesc.map { it.id }.toSet()
    val filteredDest = destinationExistingDesc.filter { it.id !in sourceIds }
    val mergedDesc = when (placement) {
        DayMergePlacement.TOP -> sourceRecordsDesc + filteredDest
        DayMergePlacement.BOTTOM -> filteredDest + sourceRecordsDesc
    }
    return planReorderedDayUpdates(
        movedIds = sourceIds,
        destinationDay = destinationDay,
        destinationDayRecordsDesc = mergedDesc,
        rolloverHour = rolloverHour,
        nowMillis = nowMillis,
        zoneId = zoneId
    )
}

private fun availableMillisecondSlots(dayStart: Long, maxAllowed: Long): Long =
    if (maxAllowed < dayStart) 0L else (maxAllowed - dayStart) + 1L

/**
 * Plans [count] strictly increasing epoch-millis timestamps for newly inserted record(s) on
 * [targetDay] (clamped to today so future records are never created).
 *
 * Enforces [MAX_RECORDS_PER_DAY] and physical millisecond-window capacity so a saturated day
 * never produces colliding timestamps, day spillover, or database corruption.
 *
 * When existing records sit right against the day's upper boundary (for example `04:59:59.999`
 * under a 5 AM Night Owl rollover), the colliding tail of [existingDayRecords] is shifted back
 * by the minimal milliseconds needed so all records stay strictly inside [targetDay] with zero
 * timestamp collisions and preserved ordering.
 */
fun planTargetDatesForDay(
    targetDay: LocalDate,
    existingDayRecords: List<Record>,
    count: Int,
    rolloverHour: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): TargetDatePlan {
    if (count <= 0) return TargetDatePlan(emptyList())
    val today = TimeUtils.getWorkoutLocalDate(nowMillis, rolloverHour, zoneId)
    val effectiveDay = if (targetDay.isAfter(today)) today else targetDay
    val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(effectiveDay, rolloverHour, zoneId)
    val dayEnd = TimeUtils.getWorkoutDayEndEpochMillis(effectiveDay, rolloverHour, zoneId)
    val maxAllowed = if (effectiveDay == today) dayEnd else minOf(dayEnd, nowMillis)
    val totalAfter = existingDayRecords.size + count
    if (totalAfter > MAX_RECORDS_PER_DAY || totalAfter.toLong() > availableMillisecondSlots(dayStart, maxAllowed)) {
        return TargetDatePlan(newDates = emptyList(), limitReached = true)
    }

    val existingDesc = existingDayRecords.sortedWith(
        compareByDescending<Record> { it.date }
            .thenByDescending { it.orderNumber }
            .thenByDescending { it.id }
    )
    if (existingDesc.isEmpty()) {
        val anchor = if (effectiveDay == today) {
            nowMillis
        } else {
            TimeUtils.getSafeAnchorEpochMillis(effectiveDay, rolloverHour, nowMillis, zoneId)
        }
        val start = anchor.coerceIn(dayStart, (maxAllowed - (count - 1L)).coerceAtLeast(dayStart))
        return TargetDatePlan(newDates = (0 until count).map { start + it })
    }

    val latestExisting = existingDesc.first().date
    if (latestExisting + count <= maxAllowed) {
        val desiredStart = if (effectiveDay == today) {
            maxOf(nowMillis, latestExisting + 1L)
        } else if (latestExisting + DEFAULT_RECORD_STEP_MS + (count - 1L) <= maxAllowed) {
            latestExisting + DEFAULT_RECORD_STEP_MS
        } else {
            latestExisting + 1L
        }
        val start = desiredStart.coerceIn(dayStart, (maxAllowed - (count - 1L)).coerceAtLeast(dayStart))
        return TargetDatePlan(newDates = (0 until count).map { start + it })
    }

    // Boundary path: existing records sit within [count] ms of maxAllowed (e.g. 04:59:59.999 under 5 AM Night Owl).
    // Keep all new records at the very end of the day and shift only the colliding tail backwards.
    val newStart = (maxAllowed - (count - 1L)).coerceAtLeast(dayStart)
    val newDates = (0 until count).map { newStart + it }
    val shifted = mutableListOf<Record>()
    var ceiling = (newStart - 1L).coerceAtLeast(dayStart)
    for (rec in existingDesc) {
        if (rec.date <= ceiling) break
        val adjusted = ceiling.coerceAtLeast(dayStart)
        shifted.add(rec.copy(date = adjusted, orderNumber = 0))
        ceiling = (adjusted - 1L).coerceAtLeast(dayStart)
    }
    return TargetDatePlan(newDates = newDates, shiftedExisting = shifted)
}

/**
 * Computes [count] strictly increasing epoch-millis timestamps for newly inserted record(s)
 * logged onto [targetDay] (clamped to today so future records are never created).
 *
 * Strictly increasing order matches [HomeBottomSheetState] inserting workouts in reverse order
 * so `ORDER BY date DESC` renders them in the user's exact workout sequence.
 */
fun computeTargetDatesForDay(
    targetDay: LocalDate,
    existingDayRecords: List<Record>,
    count: Int,
    rolloverHour: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): List<Long> = planTargetDatesForDay(
    targetDay = targetDay,
    existingDayRecords = existingDayRecords,
    count = count,
    rolloverHour = rolloverHour,
    nowMillis = nowMillis,
    zoneId = zoneId
).newDates

/**
 * Given [destinationDay] and its full list of records in the new visual order (newest-first,
 * already containing [movedIds] at their dropped slot), computes the minimal list of updated
 * [Record]s needed to persist that exact order strictly inside `[dayStart, min(dayEnd, nowMillis)]`.
 */
fun planReorderedDayUpdates(
    movedIds: Set<String>,
    destinationDay: LocalDate,
    destinationDayRecordsDesc: List<Record>,
    rolloverHour: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): DayMutationPlan {
    if (movedIds.isEmpty() || destinationDayRecordsDesc.isEmpty()) return DayMutationPlan(emptyList())
    val today = TimeUtils.getWorkoutLocalDate(nowMillis, rolloverHour, zoneId)
    val effectiveDay = if (destinationDay.isAfter(today)) today else destinationDay
    val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(effectiveDay, rolloverHour, zoneId)
    val maxAllowed = minOf(TimeUtils.getWorkoutDayEndEpochMillis(effectiveDay, rolloverHour, zoneId), nowMillis)

    val movedRangeStart = destinationDayRecordsDesc.indexOfFirst { it.id in movedIds }
    val movedRangeEnd = destinationDayRecordsDesc.indexOfLast { it.id in movedIds }
    if (movedRangeStart < 0) return DayMutationPlan(emptyList())

    val movedSlice = destinationDayRecordsDesc.subList(movedRangeStart, movedRangeEnd + 1)
    val hasMovedFromOtherDay = movedSlice.any { TimeUtils.getWorkoutLocalDate(it.date, rolloverHour, zoneId) != effectiveDay }
    val availableMs = availableMillisecondSlots(dayStart, maxAllowed)
    if ((hasMovedFromOtherDay && destinationDayRecordsDesc.size > MAX_RECORDS_PER_DAY) ||
        destinationDayRecordsDesc.size.toLong() > availableMs
    ) {
        return DayMutationPlan(emptyList(), limitReached = true)
    }

    val upperDate = destinationDayRecordsDesc.getOrNull(movedRangeStart - 1)?.date
    val lowerDate = destinationDayRecordsDesc.getOrNull(movedRangeEnd + 1)?.date

    val fastAssigned = assignMovedSliceTimestamps(
        movedSlice = movedSlice,
        upperDate = upperDate,
        lowerDate = lowerDate,
        effectiveDay = effectiveDay,
        dayStart = dayStart,
        maxAllowed = maxAllowed,
        rolloverHour = rolloverHour,
        nowMillis = nowMillis,
        zoneId = zoneId
    )
    if (fastAssigned != null) {
        val diff = fastAssigned.filterIndexed { idx, updated ->
            updated.date != movedSlice[idx].date || updated.orderNumber != movedSlice[idx].orderNumber
        }
        return DayMutationPlan(diff)
    }

    val updates = respaceDayRecords(
        destinationDayRecordsDesc = destinationDayRecordsDesc,
        movedIds = movedIds,
        effectiveDay = effectiveDay,
        dayStart = dayStart,
        maxAllowed = maxAllowed,
        rolloverHour = rolloverHour,
        nowMillis = nowMillis,
        zoneId = zoneId
    )
    return DayMutationPlan(updates)
}

private fun respaceDayRecords(
    destinationDayRecordsDesc: List<Record>,
    movedIds: Set<String>,
    effectiveDay: LocalDate,
    dayStart: Long,
    maxAllowed: Long,
    rolloverHour: Int,
    nowMillis: Long,
    zoneId: ZoneId
): List<Record> {
    val anchor = destinationDayRecordsDesc
        .firstOrNull { it.id !in movedIds }
        ?.date
        ?.coerceIn(dayStart, maxOf(dayStart, maxAllowed))
        ?: TimeUtils.getSafeAnchorEpochMillis(effectiveDay, rolloverHour, nowMillis, zoneId)
    val n = destinationDayRecordsDesc.size
    val top = maxOf(anchor, dayStart + (n - 1L)).coerceAtMost(maxAllowed)
    val spacing = if (top - dayStart >= (n - 1L) * DEFAULT_RECORD_STEP_MS) DEFAULT_RECORD_STEP_MS else 1L
    return destinationDayRecordsDesc.mapIndexedNotNull { idx, record ->
        val newDate = (top - idx * spacing).coerceIn(dayStart, maxOf(dayStart, maxAllowed))
        if (record.date != newDate || record.orderNumber != 0) {
            record.copy(date = newDate, orderNumber = 0)
        } else {
            null
        }
    }
}

fun computeReorderedDayUpdates(
    movedIds: Set<String>,
    destinationDay: LocalDate,
    destinationDayRecordsDesc: List<Record>,
    rolloverHour: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): List<Record> = planReorderedDayUpdates(
    movedIds = movedIds,
    destinationDay = destinationDay,
    destinationDayRecordsDesc = destinationDayRecordsDesc,
    rolloverHour = rolloverHour,
    nowMillis = nowMillis,
    zoneId = zoneId
).updates

private fun assignMovedSliceTimestamps(
    movedSlice: List<Record>,
    upperDate: Long?,
    lowerDate: Long?,
    effectiveDay: LocalDate,
    dayStart: Long,
    maxAllowed: Long,
    rolloverHour: Int,
    nowMillis: Long,
    zoneId: ZoneId
): List<Record>? {
    val n = movedSlice.size
    return when {
        upperDate != null && lowerDate != null -> {
            val clampedUpper = upperDate.coerceIn(dayStart, maxOf(dayStart, maxAllowed))
            val clampedLower = lowerDate.coerceIn(dayStart, maxOf(dayStart, maxAllowed))
            val span = clampedUpper - clampedLower
            if (span <= n) return null
            val step = span / (n + 1L)
            movedSlice.mapIndexed { idx, record ->
                record.copy(date = clampedUpper - step * (idx + 1L), orderNumber = 0)
            }
        }
        lowerDate != null -> {
            val clampedLower = lowerDate.coerceIn(dayStart, maxOf(dayStart, maxAllowed))
            val available = maxAllowed - clampedLower
            if (available < n) return null
            val step = minOf(EDGE_DROP_OFFSET_MS, available / n).coerceAtLeast(1L)
            val top = minOf(clampedLower + step * n, maxAllowed)
            movedSlice.mapIndexed { idx, record ->
                record.copy(date = top - step * idx, orderNumber = 0)
            }
        }
        upperDate != null -> {
            val clampedUpper = upperDate.coerceIn(dayStart, maxOf(dayStart, maxAllowed))
            val available = clampedUpper - dayStart
            if (available < n) return null
            val step = minOf(EDGE_DROP_OFFSET_MS, available / n).coerceAtLeast(1L)
            movedSlice.mapIndexed { idx, record ->
                record.copy(date = clampedUpper - step * (idx + 1L), orderNumber = 0)
            }
        }
        else -> {
            val anchor = TimeUtils.getSafeAnchorEpochMillis(effectiveDay, rolloverHour, nowMillis, zoneId)
            val step = if (anchor - dayStart >= (n - 1L) * DEFAULT_RECORD_STEP_MS) DEFAULT_RECORD_STEP_MS else 1L
            val top = maxOf(anchor, dayStart + (n - 1L) * step).coerceAtMost(maxAllowed)
            movedSlice.mapIndexed { idx, record ->
                record.copy(date = top - idx * step, orderNumber = 0)
            }
        }
    }
}

/**
 * Computes updated [Record] timestamps when the user edits the exact date/time of either a single
 * record or a collapsed group ([targetRecordsDesc], newest-first).
 *
 * Strictly clamps timestamps to `<= nowMillis`, stays inside the chosen workout day, and avoids
 * colliding with [existingDates] so ordering survives backup/import without relying on `orderNumber`.
 */
fun planEditedTimestampUpdates(
    targetRecordsDesc: List<Record>,
    chosenDateMillis: Long,
    existingDates: Set<Long>,
    rolloverHour: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): DayMutationPlan {
    if (targetRecordsDesc.isEmpty()) return DayMutationPlan(emptyList())
    val clampedChosen = minOf(chosenDateMillis, nowMillis)
    val chosenDay = TimeUtils.getWorkoutLocalDate(clampedChosen, rolloverHour, zoneId)
    val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(chosenDay, rolloverHour, zoneId)
    val maxAllowed = minOf(TimeUtils.getWorkoutDayEndEpochMillis(chosenDay, rolloverHour, zoneId), nowMillis)

    val hasMovedFromOtherDay = targetRecordsDesc.any { TimeUtils.getWorkoutLocalDate(it.date, rolloverHour, zoneId) != chosenDay }
    val totalAfter = existingDates.size + targetRecordsDesc.size
    if ((hasMovedFromOtherDay && totalAfter > MAX_RECORDS_PER_DAY) ||
        totalAfter.toLong() > availableMillisecondSlots(dayStart, maxAllowed)
    ) {
        return DayMutationPlan(emptyList(), limitReached = true)
    }

    val used = existingDates.toMutableSet()
    val anchor = clampedChosen.coerceIn(dayStart, maxOf(dayStart, maxAllowed))
    val baseTopDate = targetRecordsDesc.first().date

    var previousAssigned: Long? = null
    val updated = ArrayList<Record>(targetRecordsDesc.size)
    for ((idx, record) in targetRecordsDesc.withIndex()) {
        val rawDelta = (baseTopDate - record.date).coerceAtLeast(idx.toLong())
        val ideal = if (idx == 0) anchor else (anchor - rawDelta).coerceAtLeast(dayStart)
        val upperBound = if (previousAssigned != null) previousAssigned - 1L else maxAllowed
        var candidate = ideal.coerceIn(dayStart, maxOf(dayStart, upperBound))
        while (candidate in used && candidate > dayStart) {
            candidate--
        }
        while (candidate in used && candidate < maxAllowed) {
            candidate++
        }
        if (candidate in used) {
            return DayMutationPlan(emptyList(), limitReached = true)
        }
        used.add(candidate)
        previousAssigned = candidate
        updated.add(record.copy(date = candidate, orderNumber = 0))
    }
    return DayMutationPlan(updated)
}

fun computeEditedTimestampUpdates(
    targetRecordsDesc: List<Record>,
    chosenDateMillis: Long,
    existingDates: Set<Long>,
    rolloverHour: Int = 0,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): List<Record> = planEditedTimestampUpdates(
    targetRecordsDesc = targetRecordsDesc,
    chosenDateMillis = chosenDateMillis,
    existingDates = existingDates,
    rolloverHour = rolloverHour,
    nowMillis = nowMillis,
    zoneId = zoneId
).updates
