package com.nnoidea.fitnez2.ui.screens.timeline

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.createDeterministicComposeRule
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.entities.Exercise
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.entities.Workout
import com.nnoidea.fitnez2.runDeterministic
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.getLatestRecords
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.components.recordlist.RecordDisplayItem
import com.nnoidea.fitnez2.ui.components.recordlist.RecordList
import com.nnoidea.fitnez2.ui.components.recordlist.TimelineDropResult
import com.nnoidea.fitnez2.ui.components.recordlist.buildTimelineDragItems
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/**
 * Stateful permutation and rapid-burst consistency suite verifying that the live Timeline UI state
 * ([RecordListState], [HomeBottomSheetState], and rendered [RecordList]) stays 100% consistent with
 * Room SQLite ground truth across rapid adds, deletes, inline edits, drag reorders, timestamp moves,
 * whole-day merges, exercise renames, exercise deletions, and Night Owl rollover toggles.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class TimelineDbUiConsistencyPermutationsTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val composeRule = createDeterministicComposeRule(testDispatcher)

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var settingsService: SettingsService
    private lateinit var container: AppContainer

    private lateinit var globalUiState: GlobalUiState
    private lateinit var bottomSheetState: HomeBottomSheetState
    private lateinit var recordListState: RecordListState

    private val zone: ZoneId = ZoneId.systemDefault()

    private fun <T> runDb(block: suspend () -> T): T = runDeterministic(testDispatcher, block)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = createTestDatabase(context, testDispatcher)
        settingsService = createTestSettingsService()
        container = AppContainer(context, database, settingsService, testDispatcher)
        LocalizationManager.setLanguage(null)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun awaitHistory(condition: () -> Boolean) {
        // Paging posts presentation events to the main looper, which Robolectric pauses.
        composeRule.waitUntil(10_000) {
            composeRule.waitForIdle()
            condition()
        }
    }

    private fun mountTimelineHarness() {
        composeRule.setContent {
            val gState = rememberGlobalUiState(settingsService)
            globalUiState = gState
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = gState) {
                    val sheet = rememberHomeBottomSheetState()
                    val list = rememberRecordListState(editingDay = sheet.editingDay)
                    bottomSheetState = sheet
                    recordListState = list

                    RecordList(
                        items = list.uiItems,
                        weightUnit = list.weightUnit,
                        listState = list.listState,
                        hasNewer = list.hasNewer,
                        expandedRecordIds = list.expandedRecordIds,
                        timestampTokens = list.timestampTokens,
                        onShowTimestamp = { list.showTimestampFor(it) },
                        modifier = Modifier.fillMaxSize(),
                        onUpdateRequest = { list.onUpdateRequest(it) },
                        onDeleteRequest = { list.onDeleteRequest(it) },
                        onDeleteGroupRequest = { list.onDeleteGroupRequest(it) },
                        editingDay = sheet.editingDay,
                        onTimelineDrop = { list.onTimelineDrop(it) }
                    )
                }
            }
        }
        awaitHistory {
            ::recordListState.isInitialized && recordListState.initialLoadDone
        }
    }

    @Test
    fun rapidBurstAdds_onTodayAndPastDays_preserveExactInsertionOrderAndDbUiParity() {
        val squat = runDb { container.exerciseService.createExercise("Squat") }
        val bench = runDb { container.exerciseService.createExercise("Bench Press") }
        val pullUp = runDb { container.exerciseService.createExercise("Pull Up") }
        val deadlift = runDb { container.exerciseService.createExercise("Deadlift") }

        mountTimelineHarness()

        val todayOrdered = listOf(
            squat to 80.0, squat to 82.5, squat to 85.0,
            bench to 60.0, bench to 65.0,
            pullUp to 0.0, pullUp to 5.0,
            deadlift to 100.0, deadlift to 110.0
        )
        val yesterday = LocalDate.now(zone).minusDays(1)
        val yesterdayOrdered = listOf(bench to 70.0, pullUp to 15.0, deadlift to 120.0)

        // 1) Fire 5 rapid un-awaited clicks for the same exercise to stress addMutex serialization
        composeRule.runOnUiThread {
            bottomSheetState.onExerciseSelected(squat, closeDialog = false)
            bottomSheetState.pendingSets = "3"
            bottomSheetState.pendingReps = "10"
            bottomSheetState.pendingWeight = "75.0"
            repeat(5) { bottomSheetState.onAddClick() }
        }
        awaitDbAndUiCount(expectedCount = 5)
        assertUiMatchesDatabaseExactly("After 5 rapid un-awaited burst clicks")

        // 2) Rapidly add varied exercises across Today and Yesterday and verify exact reverse-insertion order
        todayOrdered.forEach { (exercise, weight) ->
            addRecordViaBottomSheet(LocalDate.now(zone), exercise, sets = 3, reps = 8, weight = weight)
        }
        yesterdayOrdered.forEach { (exercise, weight) ->
            addRecordViaBottomSheet(yesterday, exercise, sets = 4, reps = 6, weight = weight)
        }
        assertUiMatchesDatabaseExactly("After varied Today + Yesterday adds")

        val dbAll = runDb { container.recordService.getLatestRecords(100) }
        val todayRecords = dbAll.filter { TimeUtils.getWorkoutLocalDate(it.date, 0, zone) == LocalDate.now(zone) }
        val expectedToday = List(5) { squat to 75.0 } + todayOrdered
        assertEquals(expectedToday.map { it.first.id }.reversed(), todayRecords.map { it.exerciseId })
        assertEquals(expectedToday.map { it.second }.reversed(), todayRecords.map { it.weight })

        val yestRecords = dbAll.filter { TimeUtils.getWorkoutLocalDate(it.date, 0, zone) == yesterday }
        assertEquals(yesterdayOrdered.map { it.first.id }.reversed(), yestRecords.map { it.exerciseId })
        assertEquals(yesterdayOrdered.map { it.second }.reversed(), yestRecords.map { it.weight })
    }

    @Test
    fun statefulRandomPermutations_addsDeletesEditsDragsMovesRenames_keepUiAndDbIdentical() {
        val (exercises, routine) = runDb {
            val exList = mutableListOf(
                container.exerciseService.createExercise("Exercise A"),
                container.exerciseService.createExercise("Exercise B"),
                container.exerciseService.createExercise("Exercise C"),
                container.exerciseService.createExercise("Exercise D")
            )
            val w = container.workoutService.createWorkout("Sample Routine")
            container.workoutService.addRecordToWorkout(w.id, exList[0].id, 3, 10, 60.0, orderNumber = 0)
            container.workoutService.addRecordToWorkout(w.id, exList[1].id, 3, 8, 50.0, orderNumber = 1)
            exList to w
        }

        mountTimelineHarness()

        val rng = Random(seed = 20260615L)
        fun currentCandidateDays(): List<LocalDate> {
            val workoutToday = TimeUtils.getWorkoutLocalDate(System.currentTimeMillis(), globalUiState.nightModeHour, zone)
            return (0L..4L).map { workoutToday.minusDays(it) }
        }
        var renameCounter = 0

        // Seed 6 initial records across 3 days so every mutation branch is active immediately
        val initialDays = currentCandidateDays()
        for (i in 0 until 6) {
            val day = initialDays[i % 3]
            val ex = exercises[i % exercises.size]
            addRecordViaBottomSheet(day, ex, sets = 3, reps = 8 + i, weight = 40.0 + i * 5.0)
        }
        assertUiMatchesDatabaseExactly("Initial seed")

        repeat(60) { step ->
            val candidateDays = currentCandidateDays()
            val currentDb = runDb { container.recordService.getLatestRecords(500) }
            val action = rng.nextInt(100)
            when {
                action < 24 -> {
                    val day = candidateDays[rng.nextInt(candidateDays.size)]
                    val ex = exercises[rng.nextInt(exercises.size)]
                    addRecordViaBottomSheet(
                        day = day,
                        exercise = ex,
                        sets = rng.nextInt(1, 6),
                        reps = rng.nextInt(3, 16),
                        weight = rng.nextInt(0, 30) * 2.5
                    )
                }
                action < 32 -> addWorkoutViaBottomSheet(candidateDays[rng.nextInt(candidateDays.size)], routine, expectedDelta = 2)
                action < 44 && currentDb.isNotEmpty() -> performInlineEditStep(currentDb[rng.nextInt(currentDb.size)], rng)
                action < 56 && currentDb.size > 2 -> performSingleDeleteStep(currentDb[rng.nextInt(currentDb.size)])
                action < 64 -> performGroupDeleteStep(rng)
                action < 76 && currentDb.size >= 2 -> performDragDropStep(candidateDays, rng)
                action < 84 && currentDb.isNotEmpty() -> performTimestampEditStep(currentDb, candidateDays, rng)
                action < 92 -> performMoveDayStep(candidateDays, rng)
                action < 96 -> {
                    renameCounter++
                    val idx = rng.nextInt(exercises.size)
                    val renamed = runDb { container.exerciseService.updateExercise(exercises[idx].id, "Renamed Ex $renameCounter") }
                    exercises[idx] = renamed
                    awaitUiMatchesDb("Step $step rename")
                }
                else -> {
                    val nextHour = if (globalUiState.nightModeHour == 0) 4 else 0
                    composeRule.runOnUiThread {
                        bottomSheetState.exitDayEditMode()
                        globalUiState.switchNightModeHour(nextHour)
                    }
                    awaitUiMatchesDb("Step $step nightMode=$nextHour")
                }
            }
            assertUiMatchesDatabaseExactly("Step #$step (action=$action)")
        }
    }

    @Test
    fun rapidConcurrentDeletesEditsAdds_andExerciseDeletion_neverCorruptsState() {
        val (exA, exB, exC) = runDb {
            Triple(
                container.exerciseService.createExercise("Exercise A"),
                container.exerciseService.createExercise("Exercise B"),
                container.exerciseService.createExercise("Exercise C")
            )
        }
        val today = LocalDate.now(zone)

        mountTimelineHarness()

        // Seed 9 records: 3 of each exercise
        listOf(exA, exB, exC, exA, exB, exC, exA, exB, exC).forEachIndexed { idx, ex ->
            addRecordViaBottomSheet(today, ex, sets = 3, reps = 10, weight = 50.0 + idx * 2.5)
        }
        assertUiMatchesDatabaseExactly("Before concurrent burst")

        val snapshot = runDb { container.recordService.getLatestRecords(100) }
        val toDelete = snapshot[0]
        val toUpdate = snapshot[2].copy(sets = 5, reps = 5, weight = 99.5)

        // Fire un-awaited delete + update + new add + rename back-to-back
        composeRule.runOnUiThread {
            recordListState.onDeleteRequest(toDelete)
            recordListState.onUpdateRequest(toUpdate)
            bottomSheetState.exitDayEditMode()
            bottomSheetState.onExerciseSelected(exC, closeDialog = false)
            bottomSheetState.pendingSets = "4"
            bottomSheetState.pendingReps = "12"
            bottomSheetState.pendingWeight = "77.5"
            bottomSheetState.onAddClick()
        }
        runDb { container.exerciseService.updateExercise(exA.id, "Exercise A Prime") }
        awaitUiMatchesDb("After rapid delete+update+add+rename burst")
        assertUiMatchesDatabaseExactly("After rapid delete+update+add+rename burst")

        // Delete exB completely (cascades its records in Room) and confirm UI immediately matches
        runDb { container.exerciseService.deleteExercise(exB.id) }
        awaitUiMatchesDb("After cascading exercise delete")
        assertUiMatchesDatabaseExactly("After cascading exercise delete")
        assertTrue(
            "Deleted exercise records must be absent from DB and UI",
            runDb { container.recordService.getLatestRecords(100) }.none { it.exerciseId == exB.id }
        )
    }

    @Test
    fun rapidMoveDayPingPong_andDragReorderChain_preservesExactRelativeOrder() {
        val exA = runDb { container.exerciseService.createExercise("Exercise A") }
        val exB = runDb { container.exerciseService.createExercise("Exercise B") }
        val exC = runDb { container.exerciseService.createExercise("Exercise C") }
        val exD = runDb { container.exerciseService.createExercise("Exercise D") }
        val exE = runDb { container.exerciseService.createExercise("Exercise E") }
        val exF = runDb { container.exerciseService.createExercise("Exercise F") }

        val today = LocalDate.now(zone)
        val day1 = today
        val day2 = today.minusDays(1)
        val day3 = today.minusDays(2)

        mountTimelineHarness()

        // Day 1 desc order: [A, B, C] (inserted C, B, A)
        listOf(exC, exB, exA).forEach { addRecordViaBottomSheet(day1, it, 3, 8, 60.0) }
        // Day 2 desc order: [D, E] (inserted E, D)
        listOf(exE, exD).forEach { addRecordViaBottomSheet(day2, it, 3, 8, 70.0) }
        assertUiMatchesDatabaseExactly("Initial ping-pong setup")

        // 1) Merge Day 1 -> Day 2 at BOTTOM => Day 2 must be [D, E, A, B, C]
        composeRule.runOnUiThread { recordListState.onMoveDay(day1, day2, DayMergePlacement.BOTTOM) }
        awaitOrderOnDay(day2, listOf(exD.id, exE.id, exA.id, exB.id, exC.id))
        assertUiMatchesDatabaseExactly("After Day1->Day2 BOTTOM")

        // 2) Drag-reorder C to the very top of Day 2 => [C, D, E, A, B]
        val day2Recs = recordsOnDay(day2)
        val movedC = day2Recs.last()
        val reorderedDesc = listOf(movedC) + day2Recs.dropLast(1)
        composeRule.runOnUiThread {
            recordListState.onTimelineDrop(
                TimelineDropResult(
                    movedRecords = listOf(movedC),
                    destinationDay = day2,
                    destinationDayRecordsDesc = reorderedDesc
                )
            )
        }
        awaitOrderOnDay(day2, listOf(exC.id, exD.id, exE.id, exA.id, exB.id))
        assertUiMatchesDatabaseExactly("After drag C to top of Day2")

        // 3) Move Day 2 -> empty Day 3 (TOP) => Day 3 is [C, D, E, A, B], Day 2 empty
        composeRule.runOnUiThread { recordListState.onMoveDay(day2, day3, DayMergePlacement.TOP) }
        awaitOrderOnDay(day3, listOf(exC.id, exD.id, exE.id, exA.id, exB.id))
        assertTrue("Day 2 must be empty after full move", recordsOnDay(day2).isEmpty())
        assertUiMatchesDatabaseExactly("After Day2->Day3 move")

        // 4) Add [F] to Day 1, then merge Day 3 -> Day 1 at BOTTOM => [F, C, D, E, A, B]
        addRecordViaBottomSheet(day1, exF, 3, 10, 80.0)
        composeRule.runOnUiThread { recordListState.onMoveDay(day3, day1, DayMergePlacement.BOTTOM) }
        awaitOrderOnDay(day1, listOf(exF.id, exC.id, exD.id, exE.id, exA.id, exB.id))
        assertTrue("Day 3 must be empty after merge back", recordsOnDay(day3).isEmpty())
        assertUiMatchesDatabaseExactly("After Day3->Day1 BOTTOM merge")
    }

    private fun addRecordViaBottomSheet(
        day: LocalDate,
        exercise: Exercise,
        sets: Int,
        reps: Int,
        weight: Double
    ) {
        val beforeCount = runDb { container.recordService.getLatestRecords(500).size }
        val today = TimeUtils.getWorkoutLocalDate(System.currentTimeMillis(), globalUiState.nightModeHour, zone)
        composeRule.runOnUiThread {
            if (day == today) {
                bottomSheetState.exitDayEditMode()
            } else {
                bottomSheetState.enterDayEditMode(day)
            }
            bottomSheetState.onExerciseSelected(exercise, closeDialog = false)
            bottomSheetState.pendingSets = sets.toString()
            bottomSheetState.pendingReps = reps.toString()
            bottomSheetState.pendingWeight = weight.toString()
            bottomSheetState.onAddClick()
        }
        awaitDbAndUiCount(beforeCount + 1)
    }

    private fun addWorkoutViaBottomSheet(day: LocalDate, workout: Workout, expectedDelta: Int) {
        val beforeCount = runDb { container.recordService.getLatestRecords(500).size }
        val today = TimeUtils.getWorkoutLocalDate(System.currentTimeMillis(), globalUiState.nightModeHour, zone)
        composeRule.runOnUiThread {
            if (day == today) bottomSheetState.exitDayEditMode() else bottomSheetState.enterDayEditMode(day)
            bottomSheetState.onWorkoutSelected(workout, closeDialog = false)
            bottomSheetState.onAddClick()
        }
        awaitDbAndUiCount(beforeCount + expectedDelta)
    }

    private fun performInlineEditStep(target: Record, rng: Random) {
        val updated = target.copy(
            sets = rng.nextInt(1, 7),
            reps = rng.nextInt(1, 20),
            weight = rng.nextInt(0, 40) * 2.5
        )
        composeRule.runOnUiThread { recordListState.onUpdateRequest(updated) }
        awaitHistory {
            runDb {
                val dbRec = container.recordService.getRecordById(target.id)
                dbRec == updated && uiRecords().any { it == updated }
            }
        }
        composeRule.waitForIdle()
    }

    private fun performSingleDeleteStep(target: Record) {
        val beforeCount = runDb { container.recordService.getLatestRecords(500).size }
        composeRule.runOnUiThread { recordListState.onDeleteRequest(target) }
        awaitDbAndUiCount(beforeCount - 1)
    }

    private fun performGroupDeleteStep(rng: Random) {
        val groups = recordListState.uiItems.filterIsInstance<RecordDisplayItem.RecordGroup>()
        val multi = groups.filter { it.records.size >= 2 }
        if (multi.isEmpty()) return
        val chosen = multi[rng.nextInt(multi.size)].records.map { it.record }
        val beforeCount = runDb { container.recordService.getLatestRecords(500).size }
        composeRule.runOnUiThread { recordListState.onDeleteGroupRequest(chosen) }
        awaitDbAndUiCount(beforeCount - chosen.size)
    }

    private fun performDragDropStep(candidateDays: List<LocalDate>, rng: Random) {
        val db = runDb { container.recordService.getLatestRecords(500) }
        if (db.isEmpty()) return
        val moved = db[rng.nextInt(db.size)]
        val destDay = candidateDays[rng.nextInt(candidateDays.size)]
        val originalOrder = recordsOnDay(destDay)
        val existingOnDest = originalOrder.filter { it.id != moved.id }.toMutableList()
        val insertIdx = rng.nextInt(existingOnDest.size + 1)
        existingOnDest.add(insertIdx, moved)
        // The drag controller only emits a drop when the day or position changes.
        if (existingOnDest == originalOrder) return

        composeRule.runOnUiThread {
            recordListState.onTimelineDrop(
                TimelineDropResult(
                    movedRecords = listOf(moved),
                    destinationDay = destDay,
                    destinationDayRecordsDesc = existingOnDest
                )
            )
        }
        awaitHistory {
            val persistedOrder = recordsOnDay(destDay).map { it.id }
            persistedOrder == existingOnDest.map { it.id } &&
                uiRecords() == runDb { container.recordService.getLatestRecords(500) }
        }
        composeRule.waitForIdle()
    }

    private fun performTimestampEditStep(currentDb: List<Record>, candidateDays: List<LocalDate>, rng: Random) {
        val rollover = globalUiState.nightModeHour
        val target = currentDb[rng.nextInt(currentDb.size)]
        val destDay = candidateDays[rng.nextInt(candidateDays.size)]
        val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(destDay, rollover, zone)
        val dayEnd = minOf(TimeUtils.getWorkoutDayEndEpochMillis(destDay, rollover, zone), System.currentTimeMillis() - 1_000L)
        if (dayEnd <= dayStart) return
        val originalDate = target.date
        val chosenMillis = dayStart + rng.nextLong(0L, (dayEnd - dayStart).coerceAtLeast(1L))
        if (chosenMillis == originalDate) return

        composeRule.runOnUiThread {
            recordListState.onEditRecordsTimestamp(listOf(target), chosenMillis)
        }
        awaitHistory {
            runDb {
                val fresh = container.recordService.getRecordById(target.id) ?: return@runDb false
                fresh.date != originalDate && uiRecords() == container.recordService.getLatestRecords(500)
            }
        }
        composeRule.waitForIdle()
    }

    private fun performMoveDayStep(candidateDays: List<LocalDate>, rng: Random) {
        val rollover = globalUiState.nightModeHour
        val populated = candidateDays.filter { recordsOnDay(it).isNotEmpty() }
        if (populated.isEmpty()) return
        val src = populated[rng.nextInt(populated.size)]
        val destChoices = candidateDays.filter { it != src }
        if (destChoices.isEmpty()) return
        val dest = destChoices[rng.nextInt(destChoices.size)]
        val placement = if (rng.nextBoolean()) DayMergePlacement.TOP else DayMergePlacement.BOTTOM

        composeRule.runOnUiThread {
            recordListState.onMoveDay(src, dest, placement)
        }
        awaitHistory {
            val srcEmpty = recordsOnDay(src).isEmpty()
            val synced = uiRecords() == runDb { container.recordService.getLatestRecords(500) }
            srcEmpty && synced
        }
        composeRule.waitForIdle()
        // Confirm all moved records are strictly on dest under current rollover
        assertTrue(recordsOnDay(dest).all { TimeUtils.getWorkoutLocalDate(it.date, rollover, zone) == dest })
    }

    private fun recordsOnDay(day: LocalDate): List<Record> {
        val rollover = globalUiState.nightModeHour
        val start = TimeUtils.getWorkoutDayStartEpochMillis(day, rollover, zone)
        val end = TimeUtils.getWorkoutDayEndEpochMillis(day, rollover, zone)
        return runDb { container.recordService.getRecordsByDateRange(start, end) }
            .sortedWith(
                compareByDescending<Record> { it.date }
                    .thenByDescending { it.orderNumber }
                    .thenByDescending { it.id }
            )
    }

    private fun uiRecords(): List<Record> = recordListState.uiItems
        .filterIsInstance<RecordDisplayItem.RecordGroup>()
        .flatMap { g -> g.records.map { it.record } }

    private fun awaitDbAndUiCount(expectedCount: Int) {
        try {
            awaitHistory {
                runDb {
                    val db = container.recordService.getLatestRecords(500)
                    db.size == expectedCount && uiRecords() == db
                }
            }
        } catch (e: Throwable) {
            val db = runDb { container.recordService.getLatestRecords(500) }
            val ui = uiRecords()
            throw AssertionError(
                "awaitDbAndUiCount($expectedCount) timed out: dbSize=${db.size}, uiSize=${ui.size}, " +
                    "recsMatch=${ui == db}, selectedWorkout=${bottomSheetState.selectedWorkout?.id}, " +
                    "selectedExercise=${bottomSheetState.selectedExerciseId}, editingDay=${bottomSheetState.editingDay}, " +
                    "nightMode=${globalUiState.nightModeHour}",
                e
            )
        }
        composeRule.waitForIdle()
    }

    private fun awaitUiMatchesDb(contextLabel: String) {
        try {
            awaitHistory {
                runDb {
                    val rollover = globalUiState.nightModeHour
                    val db = container.recordService.getLatestRecords(500)
                    val exMap = container.exerciseService.getAllExercises().associate { it.id to it.name }
                    val uiWithEx = recordListState.uiItems
                        .filterIsInstance<RecordDisplayItem.RecordGroup>()
                        .flatMap { it.records }
                    val headersAligned = recordListState.uiItems
                        .filterIsInstance<RecordDisplayItem.DateHeader>()
                        .all { it.workoutDate == TimeUtils.getWorkoutLocalDate(it.date, rollover, zone) }
                    headersAligned &&
                        uiWithEx.map { it.record } == db &&
                        uiWithEx.all { exMap[it.record.exerciseId] == it.exerciseName }
                }
            }
        } catch (e: Throwable) {
            val rollover = globalUiState.nightModeHour
            val db = runDb { container.recordService.getLatestRecords(500) }
            val uiHeaders = recordListState.uiItems.filterIsInstance<RecordDisplayItem.DateHeader>()
            val uiRecs = uiRecords()
            val headerSummary = uiHeaders.map { h ->
                val actualDay = TimeUtils.getWorkoutLocalDate(h.date, rollover, zone)
                "${h.workoutDate} vs $actualDay (ph=${h.isPlaceholder})"
            }
            throw AssertionError(
                "$contextLabel timed out (rollover=$rollover, dbSize=${db.size}, " +
                    "uiSize=${uiRecs.size}, recsMatch=${uiRecs == db}, headers=$headerSummary)",
                e
            )
        }
        composeRule.waitForIdle()
        assertNotEquals("", contextLabel)
    }

    private fun awaitOrderOnDay(day: LocalDate, expectedExerciseIdsDesc: List<String>) {
        awaitHistory {
            val onDay = recordsOnDay(day)
            onDay.map { it.exerciseId } == expectedExerciseIdsDesc &&
                uiRecords() == runDb { container.recordService.getLatestRecords(500) }
        }
        composeRule.waitForIdle()
    }

    private fun assertUiMatchesDatabaseExactly(stepLabel: String) {
        val rollover = globalUiState.nightModeHour
        val dbRecords = runDb { container.recordService.getLatestRecords(500) }
        val exerciseMap = runDb { container.exerciseService.getAllExercises() }.associate { it.id to it.name }
        val uiItems = recordListState.uiItems
        val uiRecordsWithEx = uiItems
            .filterIsInstance<RecordDisplayItem.RecordGroup>()
            .flatMap { it.records }

        // 1. Exact sequence & field parity between UI and Room DB
        assertEquals("$stepLabel: UI record order/values diverged from DB", dbRecords, uiRecordsWithEx.map { it.record })

        // 2. Exact exercise name parity (catches stale UI labels after rename)
        uiRecordsWithEx.forEach { item ->
            assertEquals(
                "$stepLabel: Stale exercise name for record ${item.record.id}",
                exerciseMap[item.record.exerciseId],
                item.exerciseName
            )
        }

        // 3. Date header ordering, section placement, and adjacent-group coalescing invariants
        var currentHeaderDay: LocalDate? = null
        var prevGroupExercise: String? = null
        var recordsUnderCurrentHeader = 0
        var currentHeaderIsPlaceholder = false
        for (item in uiItems) {
            when (item) {
                is RecordDisplayItem.DateHeader -> {
                    if (currentHeaderDay != null && !currentHeaderIsPlaceholder) {
                        assertTrue("$stepLabel: Non-placeholder header $currentHeaderDay had 0 records", recordsUnderCurrentHeader > 0)
                    }
                    val headerDay = TimeUtils.getWorkoutLocalDate(item.date, rollover, zone)
                    currentHeaderDay?.let { prevDay ->
                        assertTrue("$stepLabel: Headers not strictly descending ($prevDay -> $headerDay)", headerDay.isBefore(prevDay))
                    }
                    currentHeaderDay = headerDay
                    currentHeaderIsPlaceholder = item.isPlaceholder
                    prevGroupExercise = null
                    recordsUnderCurrentHeader = 0
                }
                is RecordDisplayItem.RecordGroup -> {
                    val expectedDay = requireNotNull(currentHeaderDay) { "$stepLabel: RecordGroup without DateHeader" }
                    val groupName = item.records.first().exerciseName
                    assertNotEquals(
                        "$stepLabel: Adjacent RecordGroups on $expectedDay had same exercise '$groupName'",
                        prevGroupExercise,
                        groupName
                    )
                    item.records.forEach { r ->
                        assertEquals("$stepLabel: Mixed exercise inside RecordGroup", groupName, r.exerciseName)
                        assertEquals(
                            "$stepLabel: Record ${r.record.id} placed under wrong day header",
                            expectedDay,
                            TimeUtils.getWorkoutLocalDate(r.record.date, rollover, zone)
                        )
                    }
                    prevGroupExercise = groupName
                    recordsUnderCurrentHeader += item.records.size
                }
                is RecordDisplayItem.LoadingMore -> Unit
            }
        }

        // 4. Unique LazyColumn item keys across buildTimelineDragItems (prevents duplicate-key crashes)
        val dragItems = buildTimelineDragItems(
            items = uiItems,
            showHeaders = true,
            showCollapse = true,
            expandedRecordIds = recordListState.expandedRecordIds.toMap(),
            rolloverHour = rollover,
            editingDay = bottomSheetState.editingDay,
            zoneId = zone
        )
        val keys = dragItems.map { it.itemKey }
        assertEquals("$stepLabel: Duplicate LazyColumn item keys detected!", keys.size, keys.toSet().size)
    }
}
