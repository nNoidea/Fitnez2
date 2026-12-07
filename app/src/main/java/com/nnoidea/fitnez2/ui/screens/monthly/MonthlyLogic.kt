package com.nnoidea.fitnez2.ui.screens.monthly

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.data.entities.Record
import java.time.LocalDate
import java.time.ZoneId

private const val GRID_CELL_COUNT = 42
private const val TOP_LEFT_CORNER_INDEX = 0
private const val TOP_RIGHT_CORNER_INDEX = 6
private const val BOTTOM_LEFT_CORNER_INDEX = 35
private const val BOTTOM_RIGHT_CORNER_INDEX = 41

/**
 * Builds a fixed 6x7 (42-day) calendar grid starting on the Monday of the week
 * containing the first day of [monthStart].
 */
fun buildMonthGridDays(monthStart: LocalDate): List<LocalDate> {
    val firstDayOfMonth = monthStart.withDayOfMonth(1)
    val offset = firstDayOfMonth.dayOfWeek.value - 1 // Monday = 1 -> 0 offset
    val gridStartDate = firstDayOfMonth.minusDays(offset.toLong())
    return (0 until GRID_CELL_COUNT).map { gridStartDate.plusDays(it.toLong()) }
}

/**
 * Computes the 5-month prefetch epoch-millis window centered on [monthStart].
 */
fun monthWindowMillis(
    monthStart: LocalDate,
    zoneId: ZoneId = ZoneId.systemDefault()
): Pair<Long, Long> {
    val start = monthStart.minusMonths(2).atStartOfDay(zoneId).toInstant().toEpochMilli()
    val end = monthStart.plusMonths(3).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
    return start to end
}

/**
 * Resolves up to [maxItems] distinct exercise display names for a day's records.
 */
fun extractDayExerciseNames(
    dayRecords: List<Record>,
    exerciseMap: Map<String, String>,
    maxItems: Int = 7
): List<String> {
    return dayRecords.asSequence()
        .mapNotNull { record -> exerciseMap[record.exerciseId] }
        .distinct()
        .take(maxItems)
        .toList()
}

/**
 * Applies rounded outer corners (18.dp) to the four outermost grid cells and soft 4.dp corners inside.
 */
fun calendarCellShape(gridIndex: Int): RoundedCornerShape {
    return when (gridIndex) {
        TOP_LEFT_CORNER_INDEX -> RoundedCornerShape(
            topStart = 18.dp, topEnd = 4.dp, bottomEnd = 4.dp, bottomStart = 4.dp
        )
        TOP_RIGHT_CORNER_INDEX -> RoundedCornerShape(
            topStart = 4.dp, topEnd = 18.dp, bottomEnd = 4.dp, bottomStart = 4.dp
        )
        BOTTOM_LEFT_CORNER_INDEX -> RoundedCornerShape(
            topStart = 4.dp, topEnd = 4.dp, bottomEnd = 4.dp, bottomStart = 18.dp
        )
        BOTTOM_RIGHT_CORNER_INDEX -> RoundedCornerShape(
            topStart = 4.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 4.dp
        )
        else -> RoundedCornerShape(4.dp)
    }
}
