package com.nnoidea.fitnez2.ui.screens.timeline

import android.content.Context
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.createDeterministicComposeRule
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.runDeterministic
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.getLatestRecords
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PastWorkoutEdgeCasesUiTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val composeRule = createDeterministicComposeRule(testDispatcher)

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var settingsService: SettingsService
    private lateinit var container: AppContainer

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

    @Test
    fun timelineScreen_firstSwapWithinSameDay_neighborSlidesSmoothlyWithoutFlyingFromBottom() {
        val now = System.currentTimeMillis()
        runDb {
            val squat = container.exerciseService.createExercise("Squat")
            val bench = container.exerciseService.createExercise("Bench Press")
            val deadlift = container.exerciseService.createExercise("Deadlift")
            // Newest-first on Today: Squat (top), Bench Press (middle), Deadlift (bottom)
            container.recordService.createRecord(deadlift.id, 3, 5, 120.0, now - 120_000L)
            container.recordService.createRecord(bench.id, 3, 8, 80.0, now - 60_000L)
            container.recordService.createRecord(squat.id, 3, 10, 100.0, now - 10_000L)
        }

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val squatMatcher = hasTestTag("record_card_Squat") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        val benchMatcher = hasTestTag("record_card_Bench Press") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(squatMatcher).fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(benchMatcher).fetchSemanticsNodes().isNotEmpty()
        }

        val initialSquatTop = composeRule.onNode(squatMatcher).getUnclippedBoundsInRoot().top
        val initialBenchTop = composeRule.onNode(benchMatcher).getUnclippedBoundsInRoot().top
        assertTrue("Squat must start above Bench Press", initialSquatTop < initialBenchTop)

        // Hold Squat to enter drag mode
        composeRule.onNode(squatMatcher).performTouchInput { down(centerLeft) }
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()

        // Drag Squat down past Bench Press step-by-step with manual 16ms frames to inspect EVERY frame of swap #1
        val stepPx = with(composeRule.density) { 18.dp.toPx() }
        composeRule.mainClock.autoAdvance = false
        var benchMovedAboveSquat = false
        for (step in 0 until 10) {
            composeRule.onNode(squatMatcher).performTouchInput { moveBy(Offset(0f, stepPx)) }
            repeat(3) { subFrame ->
                composeRule.mainClock.advanceTimeBy(16L)
                val benchTop = composeRule.onNode(benchMatcher).getUnclippedBoundsInRoot().top
                assertTrue(
                    "Step $step frame $subFrame: Bench Press flew outside swap corridor " +
                        "(benchTop=$benchTop, expected in [${initialSquatTop - 16.dp}..${initialBenchTop + 16.dp}])",
                    benchTop >= initialSquatTop - 16.dp && benchTop <= initialBenchTop + 16.dp
                )
                if (benchTop < initialBenchTop - 20.dp) {
                    benchMovedAboveSquat = true
                }
            }
        }
        repeat(30) {
            composeRule.mainClock.advanceTimeBy(16L)
            val benchTop = composeRule.onNode(benchMatcher).getUnclippedBoundsInRoot().top
            assertTrue(
                "Settle frame: Bench Press flew outside swap corridor ($benchTop)",
                benchTop >= initialSquatTop - 16.dp && benchTop <= initialBenchTop + 16.dp
            )
            if (benchTop < initialBenchTop - 20.dp) {
                benchMovedAboveSquat = true
            }
        }
        assertTrue("First swap must have moved Bench Press upward into Squat's slot", benchMovedAboveSquat)

        composeRule.onNode(squatMatcher).performTouchInput { up() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    @Test
    fun timelineScreen_dayEditMode_topGroupStaysUncollapsedUntilDifferentExerciseLogged() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val pastDay = today.minusDays(3)
        val (squat, bench) = runDb {
            val pullUp = container.exerciseService.createExercise("Pull Up")
            val sq = container.exerciseService.createExercise("Squat")
            val bn = container.exerciseService.createExercise("Bench Press")
            container.recordService.createRecord(pullUp.id, 3, 8, 0.0, today.atTime(15, 0).atZone(zone).toInstant().toEpochMilli())
            container.recordService.createRecord(sq.id, 3, 10, 80.0, pastDay.atTime(14, 0).atZone(zone).toInstant().toEpochMilli())
            sq to bn
        }

        lateinit var bottomSheetState: HomeBottomSheetState
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    bottomSheetState = rememberHomeBottomSheetState()
                    TimelineScreen(
                        targetDate = TimeUtils.getWorkoutDayStartEpochMillis(pastDay, 0, zone),
                        editMode = true,
                        onOpenDrawer = {},
                        bottomSheetState = bottomSheetState
                    )
                }
            }
        }

        val mainSquatMatcher = hasTestTag("record_card_Squat") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        val mainBenchMatcher = hasTestTag("record_card_Bench Press") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("day_edit_mode_banner").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(mainSquatMatcher).fetchSemanticsNodes().size == 1
        }

        composeRule.runOnIdle { bottomSheetState.onExerciseSelected(squat, closeDialog = true) }
        composeRule.waitForIdle()
        repeat(3) {
            composeRule.onNodeWithTag("add_record_button").performClick()
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(mainSquatMatcher).fetchSemanticsNodes().size == 4
        }
        assertEquals(4, composeRule.onAllNodes(mainSquatMatcher).fetchSemanticsNodes().size)

        composeRule.runOnIdle { bottomSheetState.onExerciseSelected(bench, closeDialog = true) }
        composeRule.waitForIdle()
        repeat(2) {
            composeRule.onNodeWithTag("add_record_button").performClick()
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(mainSquatMatcher).fetchSemanticsNodes().size == 1 &&
                composeRule.onAllNodes(mainBenchMatcher).fetchSemanticsNodes().size == 2
        }
        assertEquals(1, composeRule.onAllNodes(mainSquatMatcher).fetchSemanticsNodes().size)
        assertEquals(2, composeRule.onAllNodes(mainBenchMatcher).fetchSemanticsNodes().size)
    }

    @Test
    fun dayEditMode_logMultiExerciseWorkoutToEmptyPastDay_andToggleHeaderOff_andBackupRoundTrip() {
        val zone = ZoneId.systemDefault()
        val (exerciseIds, workout) = runDb {
            val squat = container.exerciseService.createExercise("Squat")
            val bench = container.exerciseService.createExercise("Bench Press")
            val deadlift = container.exerciseService.createExercise("Deadlift")
            val w = container.workoutService.createWorkout("Full Body")
            container.workoutService.addRecordToWorkout(w.id, squat.id, 3, 10, 100.0, orderNumber = 0)
            container.workoutService.addRecordToWorkout(w.id, bench.id, 3, 8, 80.0, orderNumber = 1)
            container.workoutService.addRecordToWorkout(w.id, deadlift.id, 3, 5, 120.0, orderNumber = 2)
            listOf(squat.id, bench.id, deadlift.id) to w
        }

        val emptyPastDay = LocalDate.now(zone).minusDays(4)
        val targetMillis = TimeUtils.getWorkoutDayStartEpochMillis(emptyPastDay, 0, zone)

        lateinit var bottomSheetState: HomeBottomSheetState
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    bottomSheetState = rememberHomeBottomSheetState()
                    TimelineScreen(
                        targetDate = targetMillis,
                        editMode = true,
                        onOpenDrawer = {},
                        bottomSheetState = bottomSheetState
                    )
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("day_edit_mode_banner").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.runOnIdle { bottomSheetState.onWorkoutSelected(workout, closeDialog = true) }
        composeRule.waitUntil(3_000) { bottomSheetState.selectedWorkoutRecords.size == 3 }
        composeRule.onNodeWithTag("add_record_button").performClick()

        composeRule.waitUntil(3_000) {
            runDb { container.recordService.getTotalRecordCount() == 3 }
        }
        val logged = runDb { container.recordService.getLatestRecords(10) }
        assertEquals(exerciseIds, logged.map { it.exerciseId })
        logged.forEach { rec ->
            assertEquals(emptyPastDay, TimeUtils.getWorkoutLocalDate(rec.date, 0, zone))
        }

        // Exit Day Edit Mode cleanly via top pill close button
        composeRule.onNodeWithTag("exit_day_edit_mode_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_edit_mode_banner").assertDoesNotExist()

        val tempFile = File.createTempFile("fitnez2_perm_backup_", ".json", context.cacheDir)
        try {
            val backupUri = Uri.fromFile(tempFile)
            assertTrue(runDb { container.backupService.exportData(backupUri) }.isSuccess)
            assertTrue(runDb { container.backupService.importData(backupUri) }.isSuccess)
            val restored = runDb { container.recordService.getLatestRecords(10) }
            assertEquals(3, restored.size)
            assertEquals(logged.map { it.date }, restored.map { it.date })
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun timelineScreen_nightOwl5AmBoundary_addRecordsAtDayEnd_neverSpillsToNextDay() {
        val zone = ZoneId.systemDefault()
        val rollover = 5
        val workoutToday = TimeUtils.getWorkoutLocalDate(System.currentTimeMillis(), rollover, zone)
        val pastDay = workoutToday.minusDays(2)
        val dayEnd = TimeUtils.getWorkoutDayEndEpochMillis(pastDay, rollover, zone)
        val squat = runDb {
            settingsService.setNightModeHour(rollover)
            val sq = container.exerciseService.createExercise("Squat")
            container.recordService.createRecord(sq.id, 3, 10, 90.0, dayEnd)
            sq
        }

        lateinit var globalUiState: GlobalUiState
        lateinit var bottomSheetState: HomeBottomSheetState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    bottomSheetState = rememberHomeBottomSheetState()
                    TimelineScreen(
                        targetDate = TimeUtils.getWorkoutDayStartEpochMillis(pastDay, rollover, zone),
                        editMode = true,
                        onOpenDrawer = {},
                        bottomSheetState = bottomSheetState
                    )
                }
            }
        }

        composeRule.waitUntil(3_000) {
            globalUiState.nightModeHour == rollover &&
                composeRule.onAllNodesWithTag("day_edit_mode_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.runOnIdle { bottomSheetState.onExerciseSelected(squat, closeDialog = true) }
        composeRule.waitForIdle()

        repeat(2) {
            composeRule.onNodeWithTag("add_record_button").performClick()
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(3_000) {
            runDb { container.recordService.getTotalRecordCount() == 3 }
        }

        val all = runDb { container.recordService.getLatestRecords(10) }
        assertEquals(3, all.size)
        assertEquals("All 3 timestamps must be distinct", 3, all.map { it.date }.toSet().size)
        all.forEach { rec ->
            assertEquals(
                "Night Owl 5 AM add must never spill out of $pastDay",
                pastDay,
                TimeUtils.getWorkoutLocalDate(rec.date, rollover, zone)
            )
            assertTrue(rec.date <= dayEnd)
        }
    }

    @Test
    fun timelineScreen_rapidRepeatedHoldAndRelease_restoresGlobalFlagsAndTutorialRenders() {
        val now = System.currentTimeMillis()
        runDb {
            val squat = container.exerciseService.createExercise("Squat")
            val bench = container.exerciseService.createExercise("Bench Press")
            container.recordService.createRecord(bench.id, 3, 8, 75.0, now - 60_000L)
            container.recordService.createRecord(squat.id, 3, 10, 100.0, now - 10_000L)
        }

        lateinit var globalUiState: GlobalUiState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val squatMatcher = hasTestTag("record_card_Squat") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(squatMatcher).fetchSemanticsNodes().isNotEmpty()
        }

        repeat(3) {
            composeRule.onNode(squatMatcher).performTouchInput { down(centerLeft) }
            composeRule.mainClock.advanceTimeBy(600L)
            composeRule.waitForIdle()
            assertTrue(globalUiState.isBottomSheetHidden)
            assertTrue(globalUiState.isDragReorderActive)
            composeRule.onNode(squatMatcher).performTouchInput { up() }
            composeRule.waitForIdle()
            assertFalse("Bottom sheet must restore after cycle $it", globalUiState.isBottomSheetHidden)
            assertFalse("Drag reorder flag must restore after cycle $it", globalUiState.isDragReorderActive)
        }

        composeRule.onNodeWithTag("tutorial_help_button_timeline").performClick()
        composeRule.waitForIdle()
        // Advance animation clock so all animated full-size tutorial cards & overlays render
        composeRule.mainClock.advanceTimeBy(4_500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_stage_timeline_date_header", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("tutorial_stage_timeline_timestamp", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("tutorial_ok_timeline").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun timelineScreen_holdDateHeaderToEnterDayEditMode_showsEditIconAndDoesNotShiftVertically() {
        val zone = ZoneId.systemDefault()
        val pastDay = LocalDate.now(zone).minusDays(3)
        val pastMillis = pastDay.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
        runDb {
            val squat = container.exerciseService.createExercise("Squat")
            container.recordService.createRecord(squat.id, 3, 10, 80.0, pastMillis)
        }

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val headerTag = "date_header_$pastDay"
        val headerMatcher = hasTestTag(headerTag) and hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        val dayName = com.nnoidea.fitnez2.core.localization.EnglishStrings.formatDayName(
            TimeUtils.getWorkoutEpochMillis(pastMillis, 0, zone)
        )
        val dayTextMatcher = hasText(dayName) and hasAnyAncestor(hasTestTag(headerTag)) and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        val editIconMatcher = hasTestTag("date_header_edit_icon_$pastDay") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(headerMatcher).fetchSemanticsNodes().isNotEmpty()
        }

        val initialHeaderBounds = composeRule.onNode(headerMatcher).getUnclippedBoundsInRoot()
        val initialDayTextBounds = composeRule.onNode(dayTextMatcher, useUnmergedTree = true).getUnclippedBoundsInRoot()
        composeRule.onNode(editIconMatcher, useUnmergedTree = true).assertDoesNotExist()

        // Hold date header -> enters Day Edit Mode: shows calendar-edit icon, shifts day name right, ZERO vertical jump
        composeRule.onNode(headerMatcher).performTouchInput { longClick() }
        composeRule.waitForIdle()

        val bannerBounds = composeRule.onNodeWithTag("day_edit_mode_banner").getUnclippedBoundsInRoot()
        val bannerCenterX = (bannerBounds.left + bannerBounds.right) / 2
        assertTrue(
            "Day edit pill must be centered horizontally on the 411dp screen (center=$bannerCenterX)",
            kotlin.math.abs((bannerCenterX - 205.5.dp).value) <= 6f
        )

        composeRule.onNode(editIconMatcher, useUnmergedTree = true).assertIsDisplayed()
        val editingHeaderBounds = composeRule.onNode(headerMatcher).getUnclippedBoundsInRoot()
        val editingDayTextBounds = composeRule.onNode(dayTextMatcher, useUnmergedTree = true).getUnclippedBoundsInRoot()

        val verticalTextDrift = kotlin.math.abs((editingDayTextBounds.top - initialDayTextBounds.top).value)
        assertTrue(
            "Day header text shifted vertically on edit mode entry (before=${initialDayTextBounds.top}, after=${editingDayTextBounds.top})",
            verticalTextDrift <= 1f
        )
        val headerHeightDrift = kotlin.math.abs(
            ((editingHeaderBounds.bottom - editingHeaderBounds.top) - (initialHeaderBounds.bottom - initialHeaderBounds.top)).value
        )
        assertTrue("Header total height changed ($headerHeightDrift dp)", headerHeightDrift <= 1f)
        assertTrue(
            "Day name should shift right for edit icon (before=${initialDayTextBounds.left}, after=${editingDayTextBounds.left})",
            editingDayTextBounds.left > initialDayTextBounds.left + 12.dp
        )

        // Exit Day Edit Mode via top pill close button -> header slides back to original position
        composeRule.onNodeWithTag("exit_day_edit_mode_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(editIconMatcher, useUnmergedTree = true).assertDoesNotExist()
        val restoredDayTextBounds = composeRule.onNode(dayTextMatcher, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(
            "Day text left should restore after exit",
            kotlin.math.abs((restoredDayTextBounds.left - initialDayTextBounds.left).value) <= 1f
        )
        assertTrue(
            "Day text top should stay exact after exit",
            kotlin.math.abs((restoredDayTextBounds.top - initialDayTextBounds.top).value) <= 1f
        )
    }

    @Test
    fun timelineScreen_dailyRecordLimitReached_blocksInsertAndShowsSnackbar() {
        val zone = ZoneId.systemDefault()
        val pastDay = LocalDate.now(zone).minusDays(3)
        val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(pastDay, 0, zone)
        val squat = runDb {
            val sq = container.exerciseService.createExercise("Squat")
            // Seed MAX_RECORDS_PER_DAY records directly into Room to simulate a completely saturated day
            val saturated = (0 until MAX_RECORDS_PER_DAY).map { i ->
                com.nnoidea.fitnez2.data.entities.Record(
                    id = "sat_$i",
                    exerciseId = sq.id,
                    sets = 3,
                    reps = 10,
                    weight = 80.0,
                    date = dayStart + i * 1_000L,
                    orderNumber = 0
                )
            }
            database.recordDao().insertAll(saturated)
            sq
        }

        lateinit var globalUiState: GlobalUiState
        lateinit var bottomSheetState: HomeBottomSheetState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    bottomSheetState = rememberHomeBottomSheetState()
                    TimelineScreen(
                        targetDate = dayStart,
                        editMode = true,
                        onOpenDrawer = {},
                        bottomSheetState = bottomSheetState
                    )
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("day_edit_mode_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.runOnIdle { bottomSheetState.onExerciseSelected(squat, closeDialog = true) }
        composeRule.waitForIdle()

        // Tap Add -> MUST be blocked (DB stays at 500) and emit the daily limit snackbar!
        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitUntil(3_000) {
            globalUiState.snackbarHostState.currentSnackbarData?.visuals?.message ==
                com.nnoidea.fitnez2.core.localization.EnglishStrings.errorDailyRecordLimitReached
        }
        composeRule.runOnIdle { globalUiState.snackbarHostState.currentSnackbarData?.dismiss() }
        composeRule.waitForIdle()
        val workout = runDb {
            val w = container.workoutService.createWorkout("Sample Workout")
            container.workoutService.addRecordToWorkout(w.id, squat.id, 3, 10, 80.0)
            w
        }
        composeRule.waitUntil(3_000) { bottomSheetState.workouts.any { it.id == workout.id } }
        composeRule.runOnIdle { bottomSheetState.onWorkoutSelected(workout, closeDialog = true) }
        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitUntil(3_000) {
            globalUiState.snackbarHostState.currentSnackbarData?.visuals?.message == EnglishStrings.errorDailyRecordLimitReached
        }
        assertEquals(MAX_RECORDS_PER_DAY, runDb { container.recordService.getTotalRecordCount() })
    }

    @Test
    fun timelineScreen_holdActiveDateHeaderTwice_opensMoveDayDialog_andMergesBottom() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val yesterday = today.minusDays(1)
        val now = System.currentTimeMillis()
        val expectedOrder = runDb {
            val squat = container.exerciseService.createExercise("Squat")
            val bench = container.exerciseService.createExercise("Bench Press")
            val pullUp = container.exerciseService.createExercise("Pull Up")
            val deadlift = container.exerciseService.createExercise("Deadlift")
            // Yesterday: Bench Press (newer), Squat (older)
            container.recordService.createRecord(squat.id, 3, 10, 80.0, yesterday.atTime(13, 0).atZone(zone).toInstant().toEpochMilli())
            container.recordService.createRecord(bench.id, 3, 8, 75.0, yesterday.atTime(14, 0).atZone(zone).toInstant().toEpochMilli())
            // Today: Deadlift (newer), Pull Up (older)
            container.recordService.createRecord(pullUp.id, 3, 10, 0.0, now - 60_000L)
            container.recordService.createRecord(deadlift.id, 3, 5, 120.0, now - 10_000L)
            listOf(bench.id, squat.id, deadlift.id, pullUp.id)
        }

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val todayHeaderMatcher = hasTestTag("date_header_$today") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(todayHeaderMatcher).fetchSemanticsNodes().isNotEmpty()
        }

        // 1st hold on Today header -> enters Day Edit Mode
        composeRule.onNode(todayHeaderMatcher).performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_edit_mode_banner").assertIsDisplayed()

        // 2nd hold on Today header -> opens Move Day dialog (future Next disabled; Save on same day shows snackbar, not body text!)
        composeRule.onNode(todayHeaderMatcher).performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timestamp_dialog_next_day").assertIsNotEnabled()
        composeRule.onNodeWithTag("move_day_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("move_day_same_day_error", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText(EnglishStrings.errorCannotExtendSameDay).assertIsDisplayed()

        // Step back 1 day to Yesterday -> snackbar clears; preview headers show destination weekday; choose Bottom merge and Save!
        composeRule.onNodeWithTag("timestamp_dialog_prev_day").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.errorCannotExtendSameDay).assertDoesNotExist()
        composeRule.onNodeWithTag("move_day_preview_header_top", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("move_day_preview_header_bottom", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("move_day_placement_bottom").performClick()
        composeRule.onNodeWithTag("move_day_save_button").assertIsEnabled()
        composeRule.onNodeWithTag("move_day_save_button").performClick()

        composeRule.waitUntil(3_000) {
            runDb {
                val all = container.recordService.getLatestRecords(10)
                all.size == 4 && all.all { TimeUtils.getWorkoutLocalDate(it.date, 0, zone) == yesterday }
            }
        }
        val merged = runDb { container.recordService.getLatestRecords(10) }
        // Yesterday's [Bench Press, Squat] stay on TOP; Today's [Deadlift, Pull Up] land at BOTTOM!
        assertEquals(expectedOrder, merged.map { it.exerciseId })
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_edit_mode_banner").assertDoesNotExist()
    }

    @Test
    fun moveDayDialog_hidesExtendFromSectionForEmptyDestinationAndShowsForOccupied() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)

        val squat = runDb {
            val sq = container.exerciseService.createExercise("Squat")
            val bench = container.exerciseService.createExercise("Bench Press")
            // Today has 1 record, Yesterday is EMPTY, twoDaysAgo has 1 record
            container.recordService.createRecord(
                sq.id, 3, 10, 80.0,
                today.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
            )
            container.recordService.createRecord(
                bench.id, 3, 8, 75.0,
                twoDaysAgo.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
            )
            sq
        }

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val todayHeaderMatcher = hasTestTag("date_header_$today") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(todayHeaderMatcher).fetchSemanticsNodes().isNotEmpty()
        }

        // Hold twice on Today header -> opens Move Day dialog (initially on Today = same day -> hidden)
        composeRule.onNode(todayHeaderMatcher).performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNode(todayHeaderMatcher).performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("move_day_extend_section", useUnmergedTree = true).assertDoesNotExist()

        // Step back 1 day to Yesterday (empty day) -> Extend From section stays hidden!
        composeRule.onNodeWithTag("timestamp_dialog_prev_day").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("move_day_extend_section", useUnmergedTree = true).assertDoesNotExist()

        // Step back another day to twoDaysAgo (occupied day) -> Extend From section appears!
        composeRule.onNodeWithTag("timestamp_dialog_prev_day").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("move_day_extend_section", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("move_day_extend_section", useUnmergedTree = true).assertIsDisplayed()

        // Step forward back to Yesterday (empty) -> hides again, and Save moves Today's record cleanly!
        composeRule.onNodeWithTag("timestamp_dialog_next_day").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("move_day_extend_section", useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("move_day_save_button").performClick()
        composeRule.waitUntil(3_000) {
            runDb {
                val all = container.recordService.getLatestRecords(10)
                all.any { it.exerciseId == squat.id && TimeUtils.getWorkoutLocalDate(it.date, 0, zone) == yesterday }
            }
        }
    }

    @Test
    fun timelineScreen_nightOwl4Am_dateTimePickerPrefillsActualDate_andTimestampOnlyEditMovesToTuesdayGroup() {
        val rollover = 4
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        // Use a real past Tuesday (at least 2 days before today) so Tuesday 05:00 is strictly in the past.
        val tuesday = today.minusDays(2).with(TemporalAdjusters.previousOrSame(DayOfWeek.TUESDAY))
        val monday = tuesday.minusDays(1)

        val monday2000 = monday.atTime(20, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val tuesday0130 = tuesday.atTime(1, 30, 0).atZone(zone).toInstant().toEpochMilli()
        val tuesday1000 = tuesday.atTime(10, 0, 0).atZone(zone).toInstant().toEpochMilli()

        val nightOwlRecord = runDb {
            settingsService.setNightModeHour(rollover)
            val squat = container.exerciseService.createExercise("Squat")
            val bench = container.exerciseService.createExercise("Bench Press")
            val deadlift = container.exerciseService.createExercise("Deadlift")
            container.recordService.createRecord(squat.id, 3, 10, 100.0, monday2000)
            val rec = container.recordService.createRecord(bench.id, 3, 8, 80.0, tuesday0130)
            container.recordService.createRecord(deadlift.id, 3, 5, 120.0, tuesday1000)
            rec
        }

        var capturedGlobalUiState: GlobalUiState? = null
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            capturedGlobalUiState = globalUiState
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val listAncestor = hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        val tuesdayHeader = hasTestTag("date_header_$tuesday") and listAncestor
        val mondayHeader = hasTestTag("date_header_$monday") and listAncestor
        val deadliftCard = hasTestTag("record_card_Deadlift") and listAncestor
        val benchCard = hasTestTag("record_card_Bench Press") and listAncestor
        val squatCard = hasTestTag("record_card_Squat") and listAncestor

        composeRule.waitUntil(3_000) {
            capturedGlobalUiState?.nightModeHour == rollover &&
                composeRule.onAllNodes(tuesdayHeader).fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(mondayHeader).fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(benchCard).fetchSemanticsNodes().isNotEmpty()
        }

        // Initially: Tuesday 01:30 Bench Press appears UNDER Monday's header (above Monday 20:00 Squat).
        val initTuesdayY = composeRule.onNode(tuesdayHeader).getUnclippedBoundsInRoot().top
        val initDeadliftY = composeRule.onNode(deadliftCard).getUnclippedBoundsInRoot().top
        val initMondayY = composeRule.onNode(mondayHeader).getUnclippedBoundsInRoot().top
        val initBenchY = composeRule.onNode(benchCard).getUnclippedBoundsInRoot().top
        val initSquatY = composeRule.onNode(squatCard).getUnclippedBoundsInRoot().top
        assertTrue(
            "Tuesday 01:30 must start under Monday's header under Night Owl 04:00",
            initTuesdayY < initDeadliftY && initDeadliftY < initMondayY && initMondayY < initBenchY && initBenchY < initSquatY
        )

        // Open the date/time picker for the Tuesday 01:30 record.
        fun openTimestampPickerForBench() {
            composeRule.mainClock.autoAdvance = false
            composeRule.onNode(benchCard).performClick()
            composeRule.mainClock.advanceTimeBy(300L)
            composeRule.waitForIdle()

            val timestampNode = hasTestTag("record_timestamp_${nightOwlRecord.id}") and listAncestor
            composeRule.onNode(timestampNode, useUnmergedTree = true).assertIsDisplayed()
            composeRule.onNode(timestampNode, useUnmergedTree = true).performTouchInput { longClick() }
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("timestamp_dialog_date_button").assertIsDisplayed()
        }

        openTimestampPickerForBench()

        // Picker must pre-fill from the record's actual calendar date (Tuesday), NOT the Night Owl group date (Monday).
        val expectedTuesdayLabel = EnglishStrings.formatDateShort(
            tuesday.atStartOfDay(zone).toInstant().toEpochMilli()
        )
        composeRule.onNodeWithTag("timestamp_dialog_date_button")
            .assertTextContains(expectedTuesdayLabel, substring = false)

        // Saving without edits must preserve Tuesday 01:30 and keep the record under Monday's group.
        composeRule.onNodeWithTag("timestamp_dialog_save_button").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("timestamp_dialog_save_button").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()

        val afterUnchangedSave = runDb { container.recordService.getRecordById(nightOwlRecord.id)!! }
        val preservedZoned = Instant.ofEpochMilli(afterUnchangedSave.date).atZone(zone)
        assertEquals(tuesday, preservedZoned.toLocalDate())
        assertEquals(1, preservedZoned.hour)
        assertEquals(30, preservedZoned.minute)
        assertEquals(monday, TimeUtils.getWorkoutLocalDate(afterUnchangedSave.date, rollover, zone))
        assertTrue(
            "Unchanged save must keep Tuesday 01:30 under Monday's header",
            composeRule.onNode(mondayHeader).getUnclippedBoundsInRoot().top <
                composeRule.onNode(benchCard).getUnclippedBoundsInRoot().top
        )

        // Re-open the picker and change ONLY the time to 05:00 (still Tuesday, identical sets/reps/weight).
        openTimestampPickerForBench()
        composeRule.onNode(hasContentDescription("5 hours")).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasContentDescription("Select minutes")).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasContentDescription("0 minutes")).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("timestamp_dialog_save_button").performClick()

        val expectedTuesday0500 = tuesday.atTime(5, 0, 0).atZone(zone).toInstant().toEpochMilli()
        composeRule.waitUntil(3_000) {
            runDb {
                val updated = container.recordService.getRecordById(nightOwlRecord.id)
                updated != null &&
                    updated.date == expectedTuesday0500 &&
                    composeRule.onNode(benchCard).getUnclippedBoundsInRoot().top <
                    composeRule.onNode(mondayHeader).getUnclippedBoundsInRoot().top
            }
        }

        val moved = runDb { container.recordService.getRecordById(nightOwlRecord.id)!! }
        assertEquals(nightOwlRecord.sets, moved.sets)
        assertEquals(nightOwlRecord.reps, moved.reps)
        assertEquals(nightOwlRecord.weight, moved.weight, 0.0)
        assertEquals(tuesday, TimeUtils.getWorkoutLocalDate(moved.date, rollover, zone))

        // Verify UI sort & grouping: Tuesday header -> Deadlift (10:00) -> Bench Press (05:00) -> Monday header -> Squat (20:00).
        val movedTuesdayY = composeRule.onNode(tuesdayHeader).getUnclippedBoundsInRoot().top
        val movedDeadliftY = composeRule.onNode(deadliftCard).getUnclippedBoundsInRoot().top
        val movedBenchY = composeRule.onNode(benchCard).getUnclippedBoundsInRoot().top
        val movedMondayY = composeRule.onNode(mondayHeader).getUnclippedBoundsInRoot().top
        val movedSquatY = composeRule.onNode(squatCard).getUnclippedBoundsInRoot().top
        assertTrue(
            "Tuesday 05:00 must move into Tuesday's group below Deadlift (10:00) and above Monday's header",
            movedTuesdayY < movedDeadliftY && movedDeadliftY < movedBenchY && movedBenchY < movedMondayY && movedMondayY < movedSquatY
        )

        // Room also needs to refresh when only the date changes.
        val reverted = moved.copy(date = tuesday0130)
        runDb { container.recordService.updateRecordDates(listOf(reverted)) }
        composeRule.waitUntil(3_000) {
            composeRule.onNode(mondayHeader).getUnclippedBoundsInRoot().top <
                composeRule.onNode(benchCard).getUnclippedBoundsInRoot().top
        }
    }
}
