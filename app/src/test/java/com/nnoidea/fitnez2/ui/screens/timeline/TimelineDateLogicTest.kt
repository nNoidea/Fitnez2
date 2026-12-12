package com.nnoidea.fitnez2.ui.screens.timeline

import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.data.entities.Record
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TimelineDateLogicTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 6, 15)
    private val nowMillis = today.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()

    private fun at(day: LocalDate, hour: Int, minute: Int = 0, second: Int = 0): Long =
        day.atTime(hour, minute, second).atZone(zone).toInstant().toEpochMilli()

    private fun rec(id: String, date: Long, exId: String = "e1") =
        Record(id = id, exerciseId = exId, sets = 3, reps = 10, weight = 80.0, date = date, orderNumber = 0)

    @Test
    fun editCollapsedGroup_atDayStart_preservesNewestFirstOrder() {
        val start = at(today, 5)
        val group = listOf(rec("newer", at(today, 12)), rec("older", at(today, 11)))
        val plan = planEditedTimestampUpdates(group, start, emptyList(), 5, nowMillis, zone)
        assertEquals(listOf(start + 1, start), plan.updates.map { it.date })
    }

    @Test
    fun computeAdjacentDragDays_forToday_excludesFutureDays() {
        val days = computeAdjacentDragDays(today, rolloverHour = 0, nowMillis = nowMillis, zoneId = zone)
        assertEquals(listOf(today, today.minusDays(1), today.minusDays(2)), days)
    }

    @Test
    fun computeAdjacentDragDays_forYesterday_includesTodayAndTwoBefore() {
        val yesterday = today.minusDays(1)
        val days = computeAdjacentDragDays(yesterday, rolloverHour = 0, nowMillis = nowMillis, zoneId = zone)
        assertEquals(
            listOf(today, yesterday, today.minusDays(2), today.minusDays(3)),
            days
        )
    }

    @Test
    fun computeAdjacentDragDays_forOldDay_returnsFullPlusMinusTwo() {
        val anchor = today.minusDays(5)
        val days = computeAdjacentDragDays(anchor, rolloverHour = 0, nowMillis = nowMillis, zoneId = zone)
        assertEquals(
            listOf(
                anchor.plusDays(2),
                anchor.plusDays(1),
                anchor,
                anchor.minusDays(1),
                anchor.minusDays(2)
            ),
            days
        )
    }

    @Test
    fun computeTargetDatesForDay_emptyPastDay_usesSafeAnchorEvenUnderNightOwl() {
        val lateNightNow = today.atTime(1, 30).atZone(zone).toInstant().toEpochMilli()
        val pastDay = today.minusDays(4)

        val dates = computeTargetDatesForDay(
            targetDay = pastDay,
            existingDayRecords = emptyList(),
            count = 3,
            rolloverHour = 4,
            nowMillis = lateNightNow,
            zoneId = zone
        )
        assertEquals(3, dates.size)
        assertTrue(dates[0] < dates[1] && dates[1] < dates[2])
        dates.forEach { d ->
            assertEquals(pastDay, TimeUtils.getWorkoutLocalDate(d, rolloverHour = 4, zoneId = zone))
            assertTrue(d <= lateNightNow)
        }
    }

    @Test
    fun computeTargetDatesForDay_nonEmptyPastDay_appendsAfterLatestRecord() {
        val pastDay = today.minusDays(3)
        val existing = listOf(rec("r1", at(pastDay, 15, 0)), rec("r2", at(pastDay, 16, 30)))

        val dates = computeTargetDatesForDay(
            targetDay = pastDay,
            existingDayRecords = existing,
            count = 2,
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = zone
        )
        assertEquals(2, dates.size)
        assertTrue(dates[0] > at(pastDay, 16, 30))
        assertTrue(dates[1] > dates[0])
        assertEquals(pastDay, TimeUtils.getWorkoutLocalDate(dates[1], 0, zone))
    }

    @Test
    fun computeTargetDatesForDay_futureDay_clampsToToday() {
        val future = today.plusDays(5)
        val dates = computeTargetDatesForDay(
            targetDay = future,
            existingDayRecords = emptyList(),
            count = 1,
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = zone
        )
        assertEquals(listOf(nowMillis), dates)
    }

    @Test
    fun computeReorderedDayUpdates_droppedBetweenTwoRecords_computesMidpoint() {
        val upper = rec("u", at(today, 17, 0))
        val moved = rec("m", at(today, 14, 0))
        val lower = rec("l", at(today, 16, 0))

        val updates = computeReorderedDayUpdates(
            movedIds = setOf("m"),
            destinationDay = today,
            destinationDayRecordsDesc = listOf(upper, moved, lower),
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = zone
        )
        assertEquals(1, updates.size)
        assertEquals("m", updates.first().id)
        assertEquals(at(today, 16, 30), updates.first().date)
    }

    @Test
    fun computeReorderedDayUpdates_droppedIntoEmptyPastDay_anchorsSafelyAndPreservesGroupOrder() {
        val yesterday = today.minusDays(1)
        val g1 = rec("g1", at(today, 17, 10))
        val g2 = rec("g2", at(today, 17, 5))

        val updates = computeReorderedDayUpdates(
            movedIds = setOf("g1", "g2"),
            destinationDay = yesterday,
            destinationDayRecordsDesc = listOf(g1, g2),
            rolloverHour = 4,
            nowMillis = nowMillis,
            zoneId = zone
        )
        assertEquals(2, updates.size)
        assertEquals("g1", updates[0].id)
        assertEquals("g2", updates[1].id)
        assertTrue(updates[0].date > updates[1].date)
        updates.forEach {
            assertEquals(yesterday, TimeUtils.getWorkoutLocalDate(it.date, rolloverHour = 4, zoneId = zone))
        }
    }

    @Test
    fun computeReorderedDayUpdates_tightGapBetweenNeighbors_respacesMonotonically() {
        val base = at(today, 15, 0)
        val upper = rec("u", base + 1L)
        val moved = rec("m", base - 5000L)
        val lower = rec("l", base)

        val updates = computeReorderedDayUpdates(
            movedIds = setOf("m"),
            destinationDay = today,
            destinationDayRecordsDesc = listOf(upper, moved, lower),
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = zone
        )
        val byId = updates.associateBy { it.id }
        val uDate = byId["u"]?.date ?: upper.date
        val mDate = byId["m"]?.date ?: moved.date
        val lDate = byId["l"]?.date ?: lower.date
        assertTrue("Expected u($uDate) > m($mDate) > l($lDate)", uDate > mDate && mDate > lDate)
    }

    @Test
    fun computeReorderedDayUpdates_topAndBottomOfDay_clampsInsideDayAndNow() {
        val existing = rec("e", at(today, 17, 59, 50))
        val movedTop = rec("mt", at(today, 12, 0))
        val topUpdates = computeReorderedDayUpdates(
            movedIds = setOf("mt"),
            destinationDay = today,
            destinationDayRecordsDesc = listOf(movedTop, existing),
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = zone
        )
        assertEquals(1, topUpdates.size)
        assertTrue(topUpdates[0].date > existing.date && topUpdates[0].date <= nowMillis)

        val movedBottom = rec("mb", at(today, 17, 59, 55))
        val bottomUpdates = computeReorderedDayUpdates(
            movedIds = setOf("mb"),
            destinationDay = today,
            destinationDayRecordsDesc = listOf(existing, movedBottom),
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = zone
        )
        assertEquals(1, bottomUpdates.size)
        assertTrue(bottomUpdates[0].date < existing.date)
        assertEquals(today, TimeUtils.getWorkoutLocalDate(bottomUpdates[0].date, 0, zone))
    }

    @Test
    fun planEditedTimestampUpdates_clampsFutureAndAvoidsCollision() {
        val futureTime = today.plusDays(2).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val r = rec("r1", at(today, 10, 0))
        val updates = planEditedTimestampUpdates(
            targetRecordsDesc = listOf(r),
            chosenDateMillis = futureTime,
            existingDates = listOf(nowMillis),
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = zone
        ).updates
        assertEquals(1, updates.size)
        assertTrue(updates[0].date < nowMillis)
        assertTrue(updates[0].date != nowMillis)
    }

    @Test
    fun planEditedTimestampUpdates_collapsedGroup_movesWholeGroupPreservingOrder() {
        val targetDay = today.minusDays(3)
        val chosen = at(targetDay, 14, 0)
        val g1 = rec("g1", at(today, 17, 10))
        val g2 = rec("g2", at(today, 17, 5))
        val g3 = rec("g3", at(today, 17, 0))

        val updates = planEditedTimestampUpdates(
            targetRecordsDesc = listOf(g1, g2, g3),
            chosenDateMillis = chosen,
            existingDates = emptyList(),
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = zone
        ).updates
        assertEquals(3, updates.size)
        assertEquals(chosen, updates[0].date)
        assertTrue(updates[0].date > updates[1].date && updates[1].date > updates[2].date)
        updates.forEach {
            assertEquals(targetDay, TimeUtils.getWorkoutLocalDate(it.date, 0, zone))
        }
    }
}
