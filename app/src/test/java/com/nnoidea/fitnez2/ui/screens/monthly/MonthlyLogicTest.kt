package com.nnoidea.fitnez2.ui.screens.monthly

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.unit.Density
import com.nnoidea.fitnez2.data.entities.Record
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset

class MonthlyLogicTest {

    @Test
    fun buildMonthGridDays_returns42DaysStartingOnMonday() {
        val monthStart = LocalDate.of(2026, 4, 1) // Wednesday
        val days = buildMonthGridDays(monthStart)

        assertEquals(42, days.size)
        assertEquals(DayOfWeek.MONDAY, days.first().dayOfWeek)
        assertEquals(LocalDate.of(2026, 3, 30), days.first())
        assertTrue(days.contains(LocalDate.of(2026, 4, 30)))
    }

    @Test
    fun monthWindowMillis_spansFiveMonths() {
        val monthStart = LocalDate.of(2026, 6, 1)
        val (start, end) = monthWindowMillis(monthStart, ZoneOffset.UTC)

        assertEquals(LocalDate.of(2026, 4, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), start)
        assertEquals(LocalDate.of(2026, 9, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() - 1L, end)
    }

    @Test
    fun extractDayExerciseNames_deduplicatesAndCapsAtMaxItems() {
        val map = (1..10).associate { "ex-$it" to "Exercise $it" }
        val records = (1..10).flatMap { i ->
            listOf(
                Record(id = "r-$i-a", exerciseId = "ex-$i", sets = 3, reps = 10, weight = 50.0, date = 1000L),
                Record(id = "r-$i-b", exerciseId = "ex-$i", sets = 3, reps = 10, weight = 50.0, date = 1000L)
            )
        }
        val names = extractDayExerciseNames(records, map, maxItems = 7)
        assertEquals(7, names.size)
        assertEquals("Exercise 1", names.first())
    }

    @Test
    fun calendarCellShape_roundsOuterCornersOnly() {
        val density = Density(1f)
        val size = androidx.compose.ui.geometry.Size(100f, 100f)
        fun CornerSize.px() = toPx(size, density)

        assertEquals(18f, calendarCellShape(0).topStart.px(), 0.01f)
        assertEquals(4f, calendarCellShape(0).topEnd.px(), 0.01f)
        assertEquals(18f, calendarCellShape(6).topEnd.px(), 0.01f)
        assertEquals(18f, calendarCellShape(35).bottomStart.px(), 0.01f)
        assertEquals(18f, calendarCellShape(41).bottomEnd.px(), 0.01f)
        assertEquals(4f, calendarCellShape(10).topStart.px(), 0.01f)
    }
}
