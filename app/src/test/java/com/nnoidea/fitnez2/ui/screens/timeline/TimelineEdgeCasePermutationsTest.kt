package com.nnoidea.fitnez2.ui.screens.timeline

import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.ui.components.recordlist.TimelineDragItem
import com.nnoidea.fitnez2.ui.components.recordlist.buildPostDropTimelineItems
import com.nnoidea.fitnez2.ui.components.recordlist.buildTimelineDragItems
import com.nnoidea.fitnez2.ui.components.recordlist.computeExactDropScrollTarget
import com.nnoidea.fitnez2.ui.components.recordlist.prepareRecordDisplayItems
import com.nnoidea.fitnez2.ui.components.recordlist.toggleGroupExpansion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class TimelineEdgeCasePermutationsTest {

    private val utc = ZoneOffset.UTC

    private fun rec(id: String, exId: String, date: Long, sets: Int = 3, reps: Int = 10, weight: Double = 80.0) =
        Record(id = id, exerciseId = exId, sets = sets, reps = reps, weight = weight, date = date, orderNumber = 0)

    @Test
    fun nightOwlBoundary_existingAtLastMillisecondBeforeRollover_staysInSameDayWithNoCollision() {
        val rollover = 5 // 05:00 AM rollover
        val targetDay = LocalDate.of(2026, 6, 10)
        val nowMillis = LocalDate.of(2026, 6, 15).atTime(14, 0).atZone(utc).toInstant().toEpochMilli()
        val dayEnd = TimeUtils.getWorkoutDayEndEpochMillis(targetDay, rollover, utc) // June 11 04:59:59.999
        val existing = listOf(rec("e_old", "ex1", dayEnd))

        // Add 1 record -> MUST stay on June 10, strictly newer than shifted existing, zero collision!
        val plan1 = planTargetDatesForDay(
            targetDay = targetDay,
            existingDayRecords = existing,
            count = 1,
            rolloverHour = rollover,
            nowMillis = nowMillis,
            zoneId = utc
        )
        assertEquals(1, plan1.newDates.size)
        val newDate = plan1.newDates.first()
        assertEquals(targetDay, TimeUtils.getWorkoutLocalDate(newDate, rollover, utc))
        val shiftedOldDate = plan1.shiftedExisting.firstOrNull { it.id == "e_old" }?.date ?: dayEnd
        assertTrue("New record ($newDate) must be strictly newer than existing ($shiftedOldDate)", newDate > shiftedOldDate)
        assertEquals(targetDay, TimeUtils.getWorkoutLocalDate(shiftedOldDate, rollover, utc))

        // Add 4-exercise workout -> ALL 4 stay on June 10, strictly ordered, strictly newer than existing!
        val plan4 = planTargetDatesForDay(
            targetDay = targetDay,
            existingDayRecords = existing,
            count = 4,
            rolloverHour = rollover,
            nowMillis = nowMillis,
            zoneId = utc
        )
        assertEquals(4, plan4.newDates.size)
        val shiftedOld4 = plan4.shiftedExisting.firstOrNull { it.id == "e_old" }?.date ?: dayEnd
        assertEquals(targetDay, TimeUtils.getWorkoutLocalDate(shiftedOld4, rollover, utc))
        assertTrue(plan4.newDates.first() > shiftedOld4)
        for (i in 1 until plan4.newDates.size) {
            assertTrue(plan4.newDates[i] > plan4.newDates[i - 1])
        }
        plan4.newDates.forEach { d ->
            assertEquals(targetDay, TimeUtils.getWorkoutLocalDate(d, rollover, utc))
            assertTrue(d <= dayEnd)
        }
    }

    @Test
    fun nightOwlBoundary_existingAtExactRolloverStart_andAllRolloverHours_stayInTargetDay() {
        val targetDay = LocalDate.of(2026, 6, 10)
        val lateNightNow = LocalDate.of(2026, 6, 15).atTime(2, 30).atZone(utc).toInstant().toEpochMilli()

        for (rollover in listOf(0, 1, 4, 5, 12)) {
            val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(targetDay, rollover, utc)
            val existing = listOf(rec("at_start", "ex1", dayStart))
            val plan = planTargetDatesForDay(
                targetDay = targetDay,
                existingDayRecords = existing,
                count = 3,
                rolloverHour = rollover,
                nowMillis = lateNightNow,
                zoneId = utc
            )
            assertEquals(3, plan.newDates.size)
            assertTrue(plan.shiftedExisting.isEmpty())
            assertTrue(plan.newDates.first() > dayStart)
            plan.newDates.forEach { d ->
                assertEquals("Rollover $rollover spilled day", targetDay, TimeUtils.getWorkoutLocalDate(d, rollover, utc))
            }
        }
    }

    @Test
    fun dstSpringForwardAndFallBack_safeAnchorAndReorderingStayInExactDay() {
        val berlin = ZoneId.of("Europe/Berlin")
        val nowMillis = LocalDate.of(2026, 11, 10).atTime(12, 0).atZone(berlin).toInstant().toEpochMilli()

        for (dstDay in listOf(LocalDate.of(2026, 3, 29), LocalDate.of(2026, 10, 25))) {
            for (rollover in listOf(0, 4, 5)) {
                val plan = planTargetDatesForDay(
                    targetDay = dstDay,
                    existingDayRecords = emptyList(),
                    count = 2,
                    rolloverHour = rollover,
                    nowMillis = nowMillis,
                    zoneId = berlin
                )
                plan.newDates.forEach { d ->
                    assertEquals("DST $dstDay rollover=$rollover", dstDay, TimeUtils.getWorkoutLocalDate(d, rollover, berlin))
                }
                val r1 = rec("r1", "e1", plan.newDates[1])
                val r2 = rec("r2", "e2", plan.newDates[0])
                val reordered = computeReorderedDayUpdates(
                    movedIds = setOf("r2"),
                    destinationDay = dstDay,
                    destinationDayRecordsDesc = listOf(r2, r1),
                    rolloverHour = rollover,
                    nowMillis = nowMillis,
                    zoneId = berlin
                )
                assertEquals(1, reordered.size)
                assertEquals(dstDay, TimeUtils.getWorkoutLocalDate(reordered[0].date, rollover, berlin))
                assertTrue(reordered[0].date > r1.date)
            }
        }
    }

    @Test
    fun editingDayTopGroup_staysUncollapsedWhileAddingSameExercise_andCollapsesWhenDifferentExerciseAdded() {
        val today = LocalDate.of(2026, 6, 15)
        val pastDay = LocalDate.of(2026, 6, 10)
        val exMap = mapOf("sq" to "Squat", "bp" to "Bench Press")

        val todayRec = rec("t1", "sq", today.atTime(15, 0).atZone(utc).toInstant().toEpochMilli())
        val pastSq1 = rec("p1", "sq", pastDay.atTime(13, 0).atZone(utc).toInstant().toEpochMilli())
        val pastSq2 = rec("p2", "sq", pastDay.atTime(13, 1).atZone(utc).toInstant().toEpochMilli())
        val pastSq3 = rec("p3", "sq", pastDay.atTime(13, 2).atZone(utc).toInstant().toEpochMilli())
        val pastSq4 = rec("p4", "sq", pastDay.atTime(13, 3).atZone(utc).toInstant().toEpochMilli())

        // Logging 4 consecutive Squats on pastDay while editingDay == pastDay -> MUST NOT collapse!
        val itemsWith4Squats = prepareRecordDisplayItems(
            records = listOf(todayRec, pastSq4, pastSq3, pastSq2, pastSq1),
            exerciseMap = exMap,
            useAlternatingColors = true,
            rolloverHour = 0,
            extraDays = setOf(pastDay),
            zoneId = utc
        )
        val dragItems1 = buildTimelineDragItems(
            items = itemsWith4Squats,
            showHeaders = true,
            showCollapse = true,
            expandedRecordIds = emptyMap(),
            rolloverHour = 0,
            editingDay = pastDay,
            zoneId = utc
        )
        assertTrue(
            "Top group of active editingDay must stay uncollapsed (got $dragItems1)",
            dragItems1.none { it is TimelineDragItem.CollapsedGroup }
        )
        assertEquals(4, dragItems1.count { it is TimelineDragItem.SingleRecord && it.recordItem.record.id.startsWith("p") })

        // Now add 2 Bench Presses on pastDay -> Squat collapses, Bench Press stays uncollapsed!
        val pastBp1 = rec("pb1", "bp", pastDay.atTime(13, 4).atZone(utc).toInstant().toEpochMilli())
        val pastBp2 = rec("pb2", "bp", pastDay.atTime(13, 5).atZone(utc).toInstant().toEpochMilli())
        val itemsWithBench = prepareRecordDisplayItems(
            records = listOf(todayRec, pastBp2, pastBp1, pastSq4, pastSq3, pastSq2, pastSq1),
            exerciseMap = exMap,
            useAlternatingColors = true,
            rolloverHour = 0,
            extraDays = setOf(pastDay),
            zoneId = utc
        )
        val dragItems2 = buildTimelineDragItems(
            items = itemsWithBench,
            showHeaders = true,
            showCollapse = true,
            expandedRecordIds = emptyMap(),
            rolloverHour = 0,
            editingDay = pastDay,
            zoneId = utc
        )
        val collapsedGroups = dragItems2.filterIsInstance<TimelineDragItem.CollapsedGroup>()
        assertEquals("Older Squat group on editingDay must collapse once Bench Press is logged", 1, collapsedGroups.size)
        assertEquals("Squat", collapsedGroups.first().records.first().exerciseName)
        assertEquals(
            "Newest Bench Press group on editingDay must stay uncollapsed",
            2,
            dragItems2.count { it is TimelineDragItem.SingleRecord && it.recordItem.exerciseName == "Bench Press" }
        )

        // Exiting Day Edit Mode (editingDay = null) -> both pastDay groups collapse normally
        val dragItemsAfterExit = buildTimelineDragItems(
            items = itemsWithBench,
            showHeaders = true,
            showCollapse = true,
            expandedRecordIds = emptyMap(),
            rolloverHour = 0,
            editingDay = null,
            zoneId = utc
        )
        assertEquals(2, dragItemsAfterExit.filterIsInstance<TimelineDragItem.CollapsedGroup>().size)
    }

    @Test
    fun buildPostDropTimelineItems_andComputeExactDropScrollTarget_coverEmptySourceAndTopClamping() {
        val day15 = LocalDate.of(2026, 6, 15)
        val day14 = LocalDate.of(2026, 6, 14)
        val day13 = LocalDate.of(2026, 6, 13)
        val r1 = rec("r1", "e1", day15.atTime(12, 0).atZone(utc).toInstant().toEpochMilli())
        val r2 = rec("r2", "e1", day14.atTime(12, 0).atZone(utc).toInstant().toEpochMilli())
        val exMap = mapOf("e1" to "Squat")

        val base = buildTimelineDragItems(
            prepareRecordDisplayItems(listOf(r1, r2), exMap, true, 0, zoneId = utc),
            showHeaders = true,
            showCollapse = true,
            expandedRecordIds = emptyMap(),
            rolloverHour = 0,
            zoneId = utc
        )
        // Simulate dragging r2 out of day14 into empty placeholder day13
        val emptyDay13Header = TimelineDragItem.DateHeader(day13, TimeUtils.getWorkoutDayStartEpochMillis(day13, 0, utc), true, false)
        val simulated = listOf(base[0], base[1], base[2], emptyDay13Header, base[3])
        val postDrop = buildPostDropTimelineItems(simulated, editingDay = null)

        // Empty day14 header removed; day13 promoted to non-placeholder!
        val headers = postDrop.filterIsInstance<TimelineDragItem.DateHeader>()
        assertEquals(listOf(day15, day13), headers.map { it.workoutDate })
        assertTrue(headers.none { it.isPlaceholder })

        // Backward walk pins day13 header at y=220px given sizes above: topSpacer(3) + H15(64) + r1(100) = 167 < 220 -> clamps to (0, 0)
        val clampedTarget = computeExactDropScrollTarget(
            postDropItems = postDrop,
            anchorKey = "tl_header_$day13",
            anchorViewportOffsetPx = 220,
            measuredSizesByKey = mapOf("top_spacer_anchor" to 3, "tl_header_$day15" to 64, "tl_row_r1" to 100),
            defaultItemHeightPx = 80
        )
        assertEquals(0 to 0, clampedTarget)

        // When anchorOffsetPx = 120 (< 164): skips r1 (100, rem=20), lands inside H15 (64 - 20 = 44) at lazyIdx=1
        val exactTarget = computeExactDropScrollTarget(
            postDropItems = postDrop,
            anchorKey = "tl_header_$day13",
            anchorViewportOffsetPx = 120,
            measuredSizesByKey = mapOf("top_spacer_anchor" to 3, "tl_header_$day15" to 64, "tl_row_r1" to 100),
            defaultItemHeightPx = 80
        )
        assertEquals(1 to 44, exactTarget)
    }

    @Test
    fun editTimestampToMidnightStartOfDay_collapsedGroupNeverSpillsToPreviousDay() {
        val targetDay = LocalDate.of(2026, 6, 10)
        val midnight = targetDay.atTime(0, 0, 0).atZone(utc).toInstant().toEpochMilli()
        val nowMillis = LocalDate.of(2026, 6, 15).atTime(12, 0).atZone(utc).toInstant().toEpochMilli()
        val g1 = rec("g1", "e1", LocalDate.of(2026, 6, 14).atTime(15, 10).atZone(utc).toInstant().toEpochMilli())
        val g2 = rec("g2", "e1", LocalDate.of(2026, 6, 14).atTime(15, 5).atZone(utc).toInstant().toEpochMilli())
        val g3 = rec("g3", "e1", LocalDate.of(2026, 6, 14).atTime(15, 0).atZone(utc).toInstant().toEpochMilli())

        val updated = planEditedTimestampUpdates(
            targetRecordsDesc = listOf(g1, g2, g3),
            chosenDateMillis = midnight,
            existingDates = emptyList(),
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = utc
        ).updates
        assertEquals(3, updated.size)
        updated.forEach { r ->
            assertEquals("Must not spill to previous day", targetDay, TimeUtils.getWorkoutLocalDate(r.date, 0, utc))
        }
        assertEquals("Timestamps must stay unique", 3, updated.map { it.date }.toSet().size)
    }

    @Test
    fun nightOwlBoundary_repeatedAddsAtLastMillisecond_neverCollideOrSpillDay() {
        val rollover = 5
        val targetDay = LocalDate.of(2026, 6, 10)
        val nowMillis = LocalDate.of(2026, 6, 15).atTime(14, 0).atZone(utc).toInstant().toEpochMilli()
        val dayEnd = TimeUtils.getWorkoutDayEndEpochMillis(targetDay, rollover, utc)

        // Start with 1 record at the exact last millisecond before rollover, then add 10 more sequentially
        val dayRecords = mutableListOf(rec("seed", "ex0", dayEnd))
        for (i in 1..10) {
            val plan = planTargetDatesForDay(
                targetDay = targetDay,
                existingDayRecords = dayRecords,
                count = 1,
                rolloverHour = rollover,
                nowMillis = nowMillis,
                zoneId = utc
            )
            val shiftedById = plan.shiftedExisting.associateBy { it.id }
            for (idx in dayRecords.indices) {
                shiftedById[dayRecords[idx].id]?.let { dayRecords[idx] = it }
            }
            dayRecords.add(rec("add_$i", "ex$i", plan.newDates.single()))
        }

        assertEquals(11, dayRecords.size)
        assertEquals("All 11 timestamps must be strictly unique", 11, dayRecords.map { it.date }.toSet().size)
        dayRecords.forEach { r ->
            assertEquals("Record ${r.id} spilled out of $targetDay", targetDay, TimeUtils.getWorkoutLocalDate(r.date, rollover, utc))
            assertTrue("Record ${r.id} exceeded dayEnd", r.date <= dayEnd)
        }
        val sortedIdsDesc = dayRecords.sortedByDescending { it.date }.map { it.id }
        val expectedDesc = (10 downTo 1).map { "add_$it" } + "seed"
        assertEquals("Newest-first chronological order must stay exact", expectedDesc, sortedIdsDesc)
    }

    @Test
    fun nightOwlLateNightNow_blocksCalendarTomorrowAsFuture_andKeepsTodayWorkoutInToday() {
        val rollover = 5
        // Wall clock: June 15 at 02:30 AM -> workout day is STILL June 14!
        val lateNightNow = LocalDate.of(2026, 6, 15).atTime(2, 30).atZone(utc).toInstant().toEpochMilli()
        val workoutToday = TimeUtils.getWorkoutLocalDate(lateNightNow, rollover, utc)
        assertEquals(LocalDate.of(2026, 6, 14), workoutToday)
        assertTrue(TimeUtils.isFutureWorkoutDay(LocalDate.of(2026, 6, 15), rollover, lateNightNow, utc))
        assertFalse(TimeUtils.isFutureWorkoutDay(LocalDate.of(2026, 6, 14), rollover, lateNightNow, utc))

        // Adjacent drag days for every anchor offset must NEVER include June 15!
        for (offset in 0L..5L) {
            val anchor = workoutToday.minusDays(offset)
            val adjacent = computeAdjacentDragDays(anchor, rollover, lateNightNow, utc)
            assertTrue("Adjacent days for $anchor must never include future day", adjacent.none { it.isAfter(workoutToday) })
        }

        // Attempting to plan records for future June 15 clamps safely to workoutToday (June 14)
        assertTrue(
            planTargetDatesForDay(workoutToday, emptyList(), count = 0, rolloverHour = rollover, nowMillis = lateNightNow, zoneId = utc)
                .newDates.isEmpty()
        )
        val clampedPlan = planTargetDatesForDay(
            targetDay = LocalDate.of(2026, 6, 15),
            existingDayRecords = emptyList(),
            count = 3,
            rolloverHour = rollover,
            nowMillis = lateNightNow,
            zoneId = utc
        )
        clampedPlan.newDates.forEach { d ->
            assertEquals(workoutToday, TimeUtils.getWorkoutLocalDate(d, rollover, utc))
        }

        // Tight past day with 500ms room left (< 1_000ms default step, >= count) uses 1ms step with no shifts
        val tightPastDay = LocalDate.of(2026, 6, 10)
        val tightPastEnd = TimeUtils.getWorkoutDayEndEpochMillis(tightPastDay, rollover, utc)
        val tightPlan = planTargetDatesForDay(
            targetDay = tightPastDay,
            existingDayRecords = listOf(rec("near_end", "ex1", tightPastEnd - 500L)),
            count = 3,
            rolloverHour = rollover,
            nowMillis = lateNightNow,
            zoneId = utc
        )
        assertTrue(tightPlan.shiftedExisting.isEmpty())
        assertEquals(listOf(tightPastEnd - 499L, tightPastEnd - 498L, tightPastEnd - 497L), tightPlan.newDates)

        // Multi-exercise workout logged at 04:59:59.998 on Today (2ms before 5 AM rollover) stays on workoutToday
        val todayEnd = TimeUtils.getWorkoutDayEndEpochMillis(workoutToday, rollover, utc)
        val nearRolloverNow = todayEnd - 1L
        val workoutPlan = planTargetDatesForDay(
            targetDay = workoutToday,
            existingDayRecords = emptyList(),
            count = 5,
            rolloverHour = rollover,
            nowMillis = nearRolloverNow,
            zoneId = utc
        )
        assertEquals(5, workoutPlan.newDates.size)
        assertEquals(5, workoutPlan.newDates.toSet().size)
        workoutPlan.newDates.forEach { d ->
            assertEquals(workoutToday, TimeUtils.getWorkoutLocalDate(d, rollover, utc))
            assertTrue(d <= todayEnd)
        }
    }

    @Test
    fun dragReorderPermutations_collapsedGroupIntoEmptyTightTopBottomAndEarlyToday_alwaysValid() {
        val rollover = 5
        val today = LocalDate.of(2026, 6, 15)
        val pastDay = LocalDate.of(2026, 6, 12)
        // Wall clock is 05:00:01 AM on June 15 (only 1 second into Today!)
        val earlyTodayNow = today.atTime(5, 0, 1).atZone(utc).toInstant().toEpochMilli()
        val pastDayStart = TimeUtils.getWorkoutDayStartEpochMillis(pastDay, rollover, utc)
        val pastDayEnd = TimeUtils.getWorkoutDayEndEpochMillis(pastDay, rollover, utc)

        val group = (0..3).map { idx ->
            rec("g$idx", "ex1", LocalDate.of(2026, 6, 13).atTime(12, 10 - idx).atZone(utc).toInstant().toEpochMilli())
        }
        val movedIds = group.map { it.id }.toSet()

        // 1. Collapsed 4-set group dropped into an EMPTY day
        val emptyUpdates = computeReorderedDayUpdates(movedIds, pastDay, group, rollover, earlyTodayNow, utc)
        assertEquals(4, emptyUpdates.size)
        assertEquals(4, emptyUpdates.map { it.date }.toSet().size)
        emptyUpdates.forEach { assertEquals(pastDay, TimeUtils.getWorkoutLocalDate(it.date, rollover, utc)) }

        // 2. Collapsed 4-set group dropped into the MIDDLE of 2 tight 1ms-spaced records
        val tightTop = rec("tight_top", "ex2", pastDayEnd)
        val tightBot = rec("tight_bot", "ex3", pastDayEnd - 1L)
        val middleOrder = listOf(tightTop) + group + listOf(tightBot)
        val middleUpdates = computeReorderedDayUpdates(movedIds, pastDay, middleOrder, rollover, earlyTodayNow, utc)
        val mergedMiddle = mergeUpdates(middleOrder, middleUpdates)
        assertStrictDescendingWithinDay(mergedMiddle, pastDay, rollover, earlyTodayNow)

        // 3. Collapsed 4-set group dropped ABOVE a record at dayEnd
        val topOrder = group + listOf(tightTop)
        val topUpdates = computeReorderedDayUpdates(movedIds, pastDay, topOrder, rollover, earlyTodayNow, utc)
        assertStrictDescendingWithinDay(mergeUpdates(topOrder, topUpdates), pastDay, rollover, earlyTodayNow)

        // 4. Collapsed 4-set group dropped BELOW a record at dayStart
        val atStart = rec("at_start", "ex2", pastDayStart)
        val bottomOrder = listOf(atStart) + group
        val bottomUpdates = computeReorderedDayUpdates(movedIds, pastDay, bottomOrder, rollover, earlyTodayNow, utc)
        assertStrictDescendingWithinDay(mergeUpdates(bottomOrder, bottomUpdates), pastDay, rollover, earlyTodayNow)

        // 5. Dragging 4-set group UP into Today when Today is only 1s after rollover -> NEVER > earlyTodayNow!
        val intoTodayUpdates = computeReorderedDayUpdates(movedIds, today, group, rollover, earlyTodayNow, utc)
        assertStrictDescendingWithinDay(mergeUpdates(group, intoTodayUpdates), today, rollover, earlyTodayNow)
    }

    @Test
    fun editTimestampPermutations_collisionsAtBoundariesAndFutureAttempts_staySafeAndUnique() {
        val rollover = 5
        val targetDay = LocalDate.of(2026, 6, 10)
        val nowMillis = LocalDate.of(2026, 6, 15).atTime(14, 0).atZone(utc).toInstant().toEpochMilli()
        val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(targetDay, rollover, utc)
        val dayEnd = TimeUtils.getWorkoutDayEndEpochMillis(targetDay, rollover, utc)

        val group = (0..3).map { i ->
            rec("eg$i", "ex1", LocalDate.of(2026, 6, 12).atTime(15, 10 - i).atZone(utc).toInstant().toEpochMilli())
        }

        // Colliding at dayStart (05:00:00.000) when dayStart and dayStart+1 are already occupied
        val startUpdates = planEditedTimestampUpdates(
            targetRecordsDesc = group,
            chosenDateMillis = dayStart,
            existingDates = listOf(dayStart, dayStart + 1L),
            rolloverHour = rollover,
            nowMillis = nowMillis,
            zoneId = utc
        ).updates
        assertEquals(4, startUpdates.map { it.date }.toSet().size)
        assertEquals(group.map { it.id }, startUpdates.sortedByDescending { it.date }.map { it.id })
        startUpdates.forEach { r ->
            assertEquals(targetDay, TimeUtils.getWorkoutLocalDate(r.date, rollover, utc))
            assertFalse(r.date in setOf(dayStart, dayStart + 1L))
        }

        // Colliding at dayEnd (04:59:59.999) when dayEnd and dayEnd-1 are already occupied
        val endUpdates = planEditedTimestampUpdates(
            targetRecordsDesc = group,
            chosenDateMillis = dayEnd,
            existingDates = listOf(dayEnd, dayEnd - 1L),
            rolloverHour = rollover,
            nowMillis = nowMillis,
            zoneId = utc
        ).updates
        assertEquals(4, endUpdates.map { it.date }.toSet().size)
        endUpdates.forEach { r ->
            assertEquals(targetDay, TimeUtils.getWorkoutLocalDate(r.date, rollover, utc))
            assertFalse(r.date in setOf(dayEnd, dayEnd - 1L))
        }

        // Attempting to edit into the future (+2 days) -> strictly clamped <= nowMillis
        val futureAttempt = nowMillis + 2L * 86_400_000L
        val clampedFuture = planEditedTimestampUpdates(
            targetRecordsDesc = listOf(group.first()),
            chosenDateMillis = futureAttempt,
            existingDates = listOf(nowMillis),
            rolloverHour = rollover,
            nowMillis = nowMillis,
            zoneId = utc
        ).updates
        assertEquals(1, clampedFuture.size)
        assertTrue("Future edit must clamp <= nowMillis", clampedFuture.single().date <= nowMillis)
        assertTrue("Must avoid colliding with existing nowMillis", clampedFuture.single().date != nowMillis)
    }

    @Test
    fun editingDayManualCollapseToggle_andEmptyEditingDayRetentionOnDrop() {
        val pastDay = LocalDate.of(2026, 6, 10)
        val today = LocalDate.of(2026, 6, 15)
        val exMap = mapOf("sq" to "Squat")
        val rToday = rec("t1", "sq", today.atTime(15, 0).atZone(utc).toInstant().toEpochMilli())
        val p1 = rec("p1", "sq", pastDay.atTime(13, 0).atZone(utc).toInstant().toEpochMilli())
        val p2 = rec("p2", "sq", pastDay.atTime(13, 1).atZone(utc).toInstant().toEpochMilli())
        val display = prepareRecordDisplayItems(listOf(rToday, p2, p1), exMap, true, 0, zoneId = utc)
        val expanded = mutableMapOf<String, Boolean>()

        // Default uncollapsed on editingDay
        val open = buildTimelineDragItems(display, true, true, expanded, 0, editingDay = pastDay, zoneId = utc)
        val pastRecords = open.filterIsInstance<TimelineDragItem.SingleRecord>().filter { it.recordItem.record.id.startsWith("p") }
        assertEquals(2, pastRecords.size)
        assertTrue(pastRecords.all { it.isTopGroup })

        // User manually collapses the editing day's top group -> collapses cleanly!
        toggleGroupExpansion(pastRecords.first().groupRecords, isTopGroup = true, showCollapse = true, expandedRecordIds = expanded)
        val collapsed = buildTimelineDragItems(display, true, true, expanded, 0, editingDay = pastDay, zoneId = utc)
        assertEquals(1, collapsed.filterIsInstance<TimelineDragItem.CollapsedGroup>().size)

        // Post-drop keeps empty header ONLY when it equals editingDay
        val pastMillis = pastDay.atTime(12, 0).atZone(utc).toInstant().toEpochMilli()
        val prevDay = LocalDate.of(2026, 6, 9)
        val prevMillis = prevDay.atTime(12, 0).atZone(utc).toInstant().toEpochMilli()
        val emptyEditHeader = TimelineDragItem.DateHeader(pastDay, pastMillis, true, false)
        val otherEmpty = TimelineDragItem.DateHeader(prevDay, prevMillis, true, false)
        val postDrop = buildPostDropTimelineItems(listOf(open[0], open[1], emptyEditHeader, otherEmpty), editingDay = pastDay)
        assertEquals(listOf(today, pastDay), postDrop.filterIsInstance<TimelineDragItem.DateHeader>().map { it.workoutDate })
        assertTrue(postDrop.filterIsInstance<TimelineDragItem.DateHeader>().last().isPlaceholder)
    }

    @Test
    fun dailyRecordLimit_blocksExcessAddsWorkoutsCrossDayDragsAndTimestampEdits() {
        val targetDay = LocalDate.of(2026, 6, 10)
        val otherDay = LocalDate.of(2026, 6, 11)
        val nowMillis = LocalDate.of(2026, 6, 15).atTime(14, 0).atZone(utc).toInstant().toEpochMilli()
        val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(targetDay, 0, utc)

        val fullDayRecords = (0 until MAX_RECORDS_PER_DAY).map { idx ->
            rec("r_$idx", "ex1", dayStart + (MAX_RECORDS_PER_DAY - idx) * 1_000L)
        }
        val incomingFromOtherDay = rec("foreign", "ex2", otherDay.atTime(12, 0).atZone(utc).toInstant().toEpochMilli())

        // 1. Adding 1 more record to a 500-record day -> rejected cleanly
        val addRejected = planTargetDatesForDay(targetDay, fullDayRecords, count = 1, rolloverHour = 0, nowMillis = nowMillis, zoneId = utc)
        assertTrue(addRejected.limitReached)
        assertTrue(addRejected.newDates.isEmpty())
        assertTrue(addRejected.shiftedExisting.isEmpty())

        // 2. Adding 5-exercise workout to 496-record day (501 > 500) -> rejected cleanly; 4 exercises (500) -> succeeds!
        val almostFull = fullDayRecords.take(MAX_RECORDS_PER_DAY - 4)
        val workoutRejected = planTargetDatesForDay(targetDay, almostFull, count = 5, rolloverHour = 0, nowMillis = nowMillis, zoneId = utc)
        assertTrue(workoutRejected.limitReached)
        assertTrue(workoutRejected.newDates.isEmpty())

        val workoutAllowed = planTargetDatesForDay(targetDay, almostFull, count = 4, rolloverHour = 0, nowMillis = nowMillis, zoneId = utc)
        assertFalse(workoutAllowed.limitReached)
        assertEquals(4, workoutAllowed.newDates.size)

        // 3. Cross-day drag into a 500-record day -> rejected cleanly
        val crossDayDrag = planReorderedDayUpdates(
            movedIds = setOf(incomingFromOtherDay.id),
            destinationDay = targetDay,
            destinationDayRecordsDesc = listOf(incomingFromOtherDay) + fullDayRecords,
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = utc
        )
        assertTrue(crossDayDrag.limitReached)
        assertTrue(crossDayDrag.updates.isEmpty())

        // 4. Reordering WITHIN a 500-record day -> still allowed!
        val swappedInPlace = listOf(fullDayRecords[1], fullDayRecords[0]) + fullDayRecords.drop(2)
        val sameDayDrag = planReorderedDayUpdates(
            movedIds = setOf(fullDayRecords[1].id),
            destinationDay = targetDay,
            destinationDayRecordsDesc = swappedInPlace,
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = utc
        )
        assertFalse(sameDayDrag.limitReached)
        assertTrue(sameDayDrag.updates.isNotEmpty())

        // 5. Timestamp edit from another day onto a 500-record day -> rejected cleanly
        val editRejected = planEditedTimestampUpdates(
            targetRecordsDesc = listOf(incomingFromOtherDay),
            chosenDateMillis = dayStart + 500_000L,
            existingDates = fullDayRecords.map { it.date },
            rolloverHour = 0,
            nowMillis = nowMillis,
            zoneId = utc
        )
        assertTrue(editRejected.limitReached)
        assertTrue(editRejected.updates.isEmpty())
    }

    @Test
    fun millisecondWindowExhaustion_1msAfterRollover_rejectsWithoutCollisionOrCorruption() {
        val rollover = 5
        val today = LocalDate.of(2026, 6, 15)
        val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(today, rollover, utc)
        // Wall clock is literally 1 millisecond into Today -> only 2 slots exist: [dayStart, dayStart + 1]
        val oneMsIntoToday = dayStart + 1L
        val yesterday = today.minusDays(1)
        val group4 = (0..3).map { i ->
            rec("g_$i", "ex1", yesterday.atTime(14, 10 - i).atZone(utc).toInstant().toEpochMilli())
        }

        // Dragging 4-set group into a 2-ms window -> rejected cleanly instead of piling collisions
        val dragPlan = planReorderedDayUpdates(
            movedIds = group4.map { it.id }.toSet(),
            destinationDay = today,
            destinationDayRecordsDesc = group4,
            rolloverHour = rollover,
            nowMillis = oneMsIntoToday,
            zoneId = utc
        )
        assertTrue(dragPlan.limitReached)
        assertTrue(dragPlan.updates.isEmpty())

        // Editing 3-set group timestamp into a 2-ms window -> rejected cleanly
        val editGroupPlan = planEditedTimestampUpdates(
            targetRecordsDesc = group4.take(3),
            chosenDateMillis = oneMsIntoToday,
            existingDates = emptyList(),
            rolloverHour = rollover,
            nowMillis = oneMsIntoToday,
            zoneId = utc
        )
        assertTrue(editGroupPlan.limitReached)
        assertTrue(editGroupPlan.updates.isEmpty())

        // Editing 1 record when both existing ms slots [dayStart, dayStart + 1] are already occupied -> rejected cleanly
        val editOccupiedPlan = planEditedTimestampUpdates(
            targetRecordsDesc = listOf(group4.first()),
            chosenDateMillis = dayStart,
            existingDates = listOf(dayStart, dayStart + 1L),
            rolloverHour = rollover,
            nowMillis = oneMsIntoToday,
            zoneId = utc
        )
        assertTrue(editOccupiedPlan.limitReached)
        assertTrue(editOccupiedPlan.updates.isEmpty())
    }

    @Test
    fun nightOwlMergesTwo500RecordDaysInto1000_blocksNewAddsAndCrossDayMoves_butAllowsInDayReorder() {
        val day10 = LocalDate.of(2026, 6, 10)
        val day11 = LocalDate.of(2026, 6, 11)
        val nowMillis = LocalDate.of(2026, 6, 15).atTime(14, 0).atZone(utc).toInstant().toEpochMilli()

        // 500 records on June 10 at 23:00 + 500 records on June 11 at 01:00
        val lateNightDay10Base = day10.atTime(23, 0).atZone(utc).toInstant().toEpochMilli()
        val earlyMorningDay11Base = day11.atTime(1, 0).atZone(utc).toInstant().toEpochMilli()
        val batchDay10 = (0 until MAX_RECORDS_PER_DAY).map { i -> rec("d10_$i", "ex1", lateNightDay10Base + i * 1_000L) }
        val batchDay11 = (0 until MAX_RECORDS_PER_DAY).map { i -> rec("d11_$i", "ex1", earlyMorningDay11Base + i * 1_000L) }

        // User now enables Night Owl = 2:00 AM -> all 1,000 records now belong to workout day June 10!
        val rollover = 2
        val merged1000Desc = (batchDay11 + batchDay10).sortedByDescending { it.date }
        assertEquals(1_000, merged1000Desc.size)
        assertTrue(merged1000Desc.all { TimeUtils.getWorkoutLocalDate(it.date, rollover, utc) == day10 })

        // 1. Adding another record to that 1,000-record day -> cleanly blocked!
        val addPlan = planTargetDatesForDay(day10, merged1000Desc, count = 1, rolloverHour = rollover, nowMillis = nowMillis, zoneId = utc)
        assertTrue(addPlan.limitReached)
        assertTrue(addPlan.newDates.isEmpty())

        // 2. Dragging a record FROM another day into that 1,000-record day -> cleanly blocked!
        val foreign = rec("foreign", "ex2", LocalDate.of(2026, 6, 12).atTime(12, 0).atZone(utc).toInstant().toEpochMilli())
        val crossDrag = planReorderedDayUpdates(
            movedIds = setOf(foreign.id),
            destinationDay = day10,
            destinationDayRecordsDesc = listOf(foreign) + merged1000Desc,
            rolloverHour = rollover,
            nowMillis = nowMillis,
            zoneId = utc
        )
        assertTrue(crossDrag.limitReached)
        assertTrue(crossDrag.updates.isEmpty())

        // 3. Reordering WITHIN that 1,000-record day -> still works cleanly with zero collisions!
        val swapped = listOf(merged1000Desc[1], merged1000Desc[0]) + merged1000Desc.drop(2)
        val sameDayDrag = planReorderedDayUpdates(
            movedIds = setOf(merged1000Desc[1].id),
            destinationDay = day10,
            destinationDayRecordsDesc = swapped,
            rolloverHour = rollover,
            nowMillis = nowMillis,
            zoneId = utc
        )
        assertFalse(sameDayDrag.limitReached)
        val afterReorder = mergeUpdates(swapped, sameDayDrag.updates)
        assertStrictDescendingWithinDay(afterReorder, day10, rollover, nowMillis)
    }

    @Test
    fun planMoveDayUpdates_topAndBottomMerge_emptyDay_and500LimitGuardrail() {
        val sourceDay = LocalDate.of(2026, 6, 12)
        val destDay = LocalDate.of(2026, 6, 10)
        val emptyDay = LocalDate.of(2026, 6, 9)
        val nowMillis = LocalDate.of(2026, 6, 15).atTime(14, 0).atZone(utc).toInstant().toEpochMilli()

        val s1 = rec("s1", "e1", sourceDay.atTime(16, 0).atZone(utc).toInstant().toEpochMilli())
        val s2 = rec("s2", "e2", sourceDay.atTime(15, 0).atZone(utc).toInstant().toEpochMilli())
        val d1 = rec("d1", "e3", destDay.atTime(14, 0).atZone(utc).toInstant().toEpochMilli())
        val d2 = rec("d2", "e4", destDay.atTime(13, 0).atZone(utc).toInstant().toEpochMilli())

        // TOP merge -> [s1, s2, d1, d2]
        val topPlan = planMoveDayUpdates(listOf(s1, s2), destDay, listOf(d1, d2), DayMergePlacement.TOP, 0, nowMillis, utc)
        assertFalse(topPlan.limitReached)
        val topMerged = mergeUpdates(listOf(s1, s2, d1, d2), topPlan.updates)
        assertStrictDescendingWithinDay(topMerged, destDay, 0, nowMillis)

        // BOTTOM merge -> [d1, d2, s1, s2]
        val botPlan = planMoveDayUpdates(listOf(s1, s2), destDay, listOf(d1, d2), DayMergePlacement.BOTTOM, 0, nowMillis, utc)
        assertFalse(botPlan.limitReached)
        val botMerged = mergeUpdates(listOf(d1, d2, s1, s2), botPlan.updates)
        assertStrictDescendingWithinDay(botMerged, destDay, 0, nowMillis)

        // Empty destination day -> [s1, s2]
        val emptyPlan = planMoveDayUpdates(listOf(s1, s2), emptyDay, emptyList(), DayMergePlacement.TOP, 0, nowMillis, utc)
        assertFalse(emptyPlan.limitReached)
        assertStrictDescendingWithinDay(mergeUpdates(listOf(s1, s2), emptyPlan.updates), emptyDay, 0, nowMillis)

        // 500-cap guardrail when merging 50 into 460 (510 > 500)
        val destStart = TimeUtils.getWorkoutDayStartEpochMillis(destDay, 0, utc)
        val srcStart = TimeUtils.getWorkoutDayStartEpochMillis(sourceDay, 0, utc)
        val bigDest = (0 until 460).map { i -> rec("bd_$i", "e1", destStart + (460 - i) * 1_000L) }
        val bigSrc = (0 until 50).map { i -> rec("bs_$i", "e2", srcStart + (50 - i) * 1_000L) }
        val capped = planMoveDayUpdates(bigSrc, destDay, bigDest, DayMergePlacement.TOP, 0, nowMillis, utc)
        assertTrue(capped.limitReached)
        assertTrue(capped.updates.isEmpty())
    }

    @Test
    fun collapsedGroupPreservesLeadingRecordKeyAcrossCollapseAndExpand() {
        val day = LocalDate.of(2026, 6, 15)
        val t1 = day.atTime(10, 0).atZone(utc).toInstant().toEpochMilli()
        val t2 = day.atTime(10, 5).atZone(utc).toInstant().toEpochMilli()
        val t3 = day.atTime(10, 10).atZone(utc).toInstant().toEpochMilli()
        val squat2 = rec("sq2", "e1", t2)
        val squat1 = rec("sq1", "e1", t1)
        val bench = rec("bp1", "e2", t3)
        val map = mapOf("e1" to "Squat", "e2" to "Bench Press")

        // Before adding Bench: [sq2, sq1] is the top group -> expanded into SingleRecords
        val before = buildTimelineDragItems(
            items = prepareRecordDisplayItems(listOf(squat2, squat1), map, true, 0, emptySet(), utc),
            showHeaders = true,
            showCollapse = true,
            expandedRecordIds = emptyMap(),
            rolloverHour = 0,
            zoneId = utc
        )
        val expandedLeadKey = before.filterIsInstance<TimelineDragItem.SingleRecord>()
            .first { it.recordItem.record.id == "sq2" }.itemKey

        // After adding Bench: [sq2, sq1] collapses into CollapsedGroup -> MUST keep the exact same itemKey!
        val after = buildTimelineDragItems(
            items = prepareRecordDisplayItems(listOf(bench, squat2, squat1), map, true, 0, emptySet(), utc),
            showHeaders = true,
            showCollapse = true,
            expandedRecordIds = emptyMap(),
            rolloverHour = 0,
            zoneId = utc
        )
        val collapsedGroup = after.filterIsInstance<TimelineDragItem.CollapsedGroup>().single()
        assertEquals(
            "CollapsedGroup must preserve leading SingleRecord's itemKey so LazyColumn animates it in lockstep with headers",
            expandedLeadKey,
            collapsedGroup.itemKey
        )
    }

    private fun mergeUpdates(ordered: List<Record>, updates: List<Record>): List<Record> {
        val byId = updates.associateBy { it.id }
        return ordered.map { byId[it.id] ?: it }
    }

    private fun assertStrictDescendingWithinDay(
        recordsDesc: List<Record>,
        expectedDay: LocalDate,
        rolloverHour: Int,
        maxAllowedMillis: Long
    ) {
        recordsDesc.forEach { r ->
            assertEquals("Record ${r.id} must be in $expectedDay", expectedDay, TimeUtils.getWorkoutLocalDate(r.date, rolloverHour, utc))
            assertTrue("Record ${r.id} must be <= maxAllowedMillis", r.date <= maxAllowedMillis)
        }
        for (i in 1 until recordsDesc.size) {
            assertTrue(
                "Expected strictly descending order: [${i - 1}]=${recordsDesc[i - 1].date} > [$i]=${recordsDesc[i].date}",
                recordsDesc[i - 1].date > recordsDesc[i].date
            )
        }
    }
}
