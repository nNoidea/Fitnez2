package com.nnoidea.fitnez2.ui.screens.workout

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.dataStore
import com.nnoidea.fitnez2.data.entities.Exercise
import com.nnoidea.fitnez2.data.entities.Workout
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.getLatestRecords
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.components.bottomsheet.PredictiveBottomSheetState
import com.nnoidea.fitnez2.ui.components.dialog.ExerciseSelectionDialog
import com.nnoidea.fitnez2.ui.components.recordlist.RecordCardIsLightKey
import com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheet
import com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheetState
import com.nnoidea.fitnez2.ui.screens.timeline.rememberHomeBottomSheetState
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WorkoutScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var settingsService: SettingsService
    private lateinit var container: AppContainer
    private lateinit var exerciseService: ExerciseService

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.dataStore.edit { it.clear() }
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsService = SettingsService(context)
        container = AppContainer(context, database, settingsService)
        exerciseService = container.exerciseService
        LocalizationManager.setLanguage(null)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun awaitExerciseSelected(name: String) {
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasTestTag("exercise_selector_button") and hasText(name, substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun awaitCardCount(exerciseName: String, count: Int) {
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("record_card_$exerciseName").fetchSemanticsNodes().size == count
        }
    }

    @Test
    fun workoutSheet_historySwitchesToSelectedExercise() = runBlocking {
        val a = exerciseService.createExercise("Exercise A")
        val b = exerciseService.createExercise("Exercise B")
        container.recordService.createRecord(a.id, 2, 8, 40.0, 1000L)
        container.recordService.createRecord(b.id, 2, 8, 40.0, 2000L)
        lateinit var sheet: PredictiveBottomSheetState
        composeRule.setContent {
            val global = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = global) {
                    sheet = rememberWorkoutBottomSheetState { }
                    WorkoutBottomSheet(sheet)
                }
            }
        }
        composeRule.runOnIdle {
            sheet.onExerciseSelected(a, closeDialog = false)
            sheet.onDragDelta(-10_000f)
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("record_card_Exercise A").fetchSemanticsNodes().size == 1
        }
        composeRule.runOnIdle { sheet.onExerciseSelected(b, closeDialog = false) }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("record_card_Exercise B").fetchSemanticsNodes().size == 1
        }
        composeRule.onAllNodesWithTag("record_card_Exercise A").assertCountEquals(0)
        Unit
    }

    @Test
    fun exerciseSelectionDialog_workoutRow_hasNoInlineDeleteButton() {
        val exercises = listOf(Exercise(id = "e1", name = "Squat"))
        val workouts = listOf(Workout(id = "w1", name = "Push Day"))

        composeRule.setContent {
            Fitnez2Theme {
                ExerciseSelectionDialog(
                    show = true,
                    exercises = exercises,
                    workouts = workouts,
                    selectedExerciseId = null,
                    exerciseService = exerciseService,
                    onDismissRequest = {},
                    onExerciseSelected = {},
                    onWorkoutEdit = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Push Day").assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription(EnglishStrings.labelDelete).assertCountEquals(0)
    }

    @Test
    fun workoutScreen_hasTopSpacerWithoutPersistingExtraRows(): Unit = runBlocking {
        exerciseService.createExercise("Dips")

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    WorkoutScreen(onBack = {})
                }
            }
        }

        awaitExerciseSelected("Dips")
        composeRule.onNodeWithTag("add_record_button").performClick()
        awaitCardCount("Dips", 1)

        composeRule.onAllNodesWithTag("record_card_Dips").assertCountEquals(1)
        composeRule.onNodeWithTag("record_list_top_spacer").assertExists()
    }

    @Test
    fun workoutScreen_nonScrollableList_verticalSwipeDoesNotHideBottomSheet() = runBlocking {
        exerciseService.createExercise("Dips")
        lateinit var globalUiState: GlobalUiState

        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    WorkoutScreen(onBack = {})
                }
            }
        }

        awaitExerciseSelected("Dips")
        composeRule.onNodeWithTag("add_record_button").performClick()
        awaitCardCount("Dips", 1)

        // Swipe up over a non-scrollable 1-item list
        composeRule.onNodeWithTag("record_card_Dips").performTouchInput {
            swipeUp()
        }
        composeRule.waitForIdle()

        assertFalse(
            "Non-scrollable workout list must not hide the bottom sheet",
            globalUiState.isBottomSheetHidden
        )
    }

    @Test
    fun workoutScreen_deletingExercises_fallsBackCleanlyAndShowsCreatePromptWithAddFeedback(): Unit = runBlocking {
        val dips = exerciseService.createExercise("Dips")
        val squat = exerciseService.createExercise("Squat")

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    WorkoutScreen(onBack = {})
                }
            }
        }

        awaitExerciseSelected("Dips")
        composeRule.onNode(
            hasTestTag("exercise_selector_button") and hasText("Dips", substring = true)
        ).assertIsDisplayed()

        // Delete currently selected exercise -> falls back to Squat automatically
        exerciseService.deleteExercise(dips.id)
        withTimeout(3000) {
            while (
                composeRule.onAllNodes(
                    androidx.compose.ui.test.hasTestTag("exercise_selector_button") and
                        hasText("Squat", substring = true)
                ).fetchSemanticsNodes().isEmpty()
            ) {
                delay(10)
            }
        }

        // Delete last remaining exercise -> selector becomes "Create an exercise" and Add shows feedback
        exerciseService.deleteExercise(squat.id)
        withTimeout(3000) {
            while (
                composeRule.onAllNodes(
                    androidx.compose.ui.test.hasTestTag("exercise_selector_button") and
                        hasText(EnglishStrings.labelCreateExercise, substring = true)
                ).fetchSemanticsNodes().isEmpty()
            ) {
                delay(10)
            }
        }

        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.labelNoExercises).assertIsDisplayed()
    }

    @Test
    fun workoutScreen_createAddMultipleSwipeDeleteSaveAndDelete_persistsExactRecords(): Unit = runBlocking {
        exerciseService.createExercise("Dips")
        exerciseService.createExercise("Squat")
        var activeWorkoutId by mutableStateOf<String?>(null)
        var backCalledCount = 0

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    androidx.compose.runtime.key(activeWorkoutId) {
                        WorkoutScreen(
                            workoutId = activeWorkoutId,
                            onBack = { backCalledCount++ }
                        )
                    }
                }
            }
        }

        awaitExerciseSelected("Dips")
        // Add Dips (default) then switch to Squat and add it too
        composeRule.onNodeWithTag("add_record_button").performClick()
        awaitCardCount("Dips", 1)

        composeRule.onNodeWithTag("exercise_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exercise_option_Squat").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_record_button").performClick()
        awaitCardCount("Squat", 1)

        composeRule.onAllNodesWithTag("record_card_Dips").assertCountEquals(1)
        composeRule.onAllNodesWithTag("record_card_Squat").assertCountEquals(1)

        // Swipe-delete Dips from the in-memory workout draft
        composeRule.onNodeWithTag("record_card_Dips").performTouchInput {
            swipeLeft()
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("record_card_Dips").assertCountEquals(0)
        composeRule.onAllNodesWithTag("record_card_Squat").assertCountEquals(1)

        // Name & save workout
        composeRule.onNodeWithTag("workout_name_input").performTextInput("Push Day")
        composeRule.onNodeWithTag("save_workout_button").performClick()
        composeRule.waitUntil(3_000) { backCalledCount >= 1 }

        val saved = container.workoutService.getWorkoutByName("Push Day")!!
        val createdWorkoutId = saved.id
        val savedRecords = container.workoutService.getRecordsForWorkout(createdWorkoutId)
        assertEquals(1, savedRecords.size)
        assertEquals("Squat", savedRecords.first().exerciseName)

        // Reopen existing workout in edit mode and delete it via the header Delete button
        activeWorkoutId = createdWorkoutId
        awaitCardCount("Squat", 1)

        composeRule.onNode(hasTestTag("workout_name_input") and hasText("Push Day")).assertIsDisplayed()
        composeRule.onAllNodesWithTag("record_card_Squat").assertCountEquals(1)
        composeRule.onNodeWithTag("delete_workout_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(EnglishStrings.labelDeleteWorkoutWarning).assertIsDisplayed()
        composeRule.onNode(hasClickAction() and isEnabled() and hasText(EnglishStrings.labelDelete)).performClick()
        composeRule.waitUntil(3_000) { backCalledCount >= 2 }

        assertNull(container.workoutService.getWorkoutById(createdWorkoutId))
        assertTrue(container.workoutService.getRecordsForWorkout(createdWorkoutId).isEmpty())
    }

    @Test
    fun workoutScreen_unsavedChangesAndNoNameGuards_showExpectedDialogs(): Unit = runBlocking {
        exerciseService.createExercise("Dips")
        var backCalled = false

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    WorkoutScreen(onBack = { backCalled = true })
                }
            }
        }

        awaitExerciseSelected("Dips")
        composeRule.onNodeWithTag("add_record_button").performClick()
        awaitCardCount("Dips", 1)

        // Clicking back with records but blank name opens NoNameDialog
        composeRule.onNodeWithContentDescription(EnglishStrings.labelBack).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.titleNoName).assertIsDisplayed()

        // Choose Edit to return to editor
        composeRule.onNodeWithText(EnglishStrings.labelEditAction).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.titleNoName).assertDoesNotExist()

        // Enter name and tap back -> UnsavedWorkDialog appears, Discard exits cleanly
        composeRule.onNodeWithTag("workout_name_input").performTextInput("Quick Workout")
        composeRule.onNodeWithContentDescription(EnglishStrings.labelBack).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.titleUnsavedWork).assertIsDisplayed()

        composeRule.onNodeWithText(EnglishStrings.labelDiscard).performClick()
        composeRule.waitForIdle()

        assertTrue(backCalled)
        assertTrue(container.workoutService.getAllWorkouts().isEmpty())
    }

    @Test
    fun exerciseSelectionDialog_emptyWorkoutShowsWarningBadgeAtFront() {
        val emptyWorkout = Workout(id = "w-empty", name = "Empty Plan")
        val fullWorkout = Workout(id = "w-full", name = "Full Plan")

        composeRule.setContent {
            Fitnez2Theme {
                ExerciseSelectionDialog(
                    show = true,
                    exercises = listOf(Exercise(id = "e1", name = "Squat")),
                    workouts = listOf(emptyWorkout, fullWorkout),
                    emptyWorkoutIds = setOf(emptyWorkout.id),
                    selectedExerciseId = null,
                    exerciseService = exerciseService,
                    onDismissRequest = {},
                    onExerciseSelected = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empty_workout_badge_Empty Plan", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onAllNodesWithTag("empty_workout_badge_Full Plan", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun homeBottomSheet_whenSelectedWorkoutBecomesEmpty_showsSelectorWarningBadgeAndPromptsOnAdd(): Unit = runBlocking {
        val dips = exerciseService.createExercise("Dips")
        val workout = container.workoutService.createWorkout("Upper")
        container.workoutService.addRecordToWorkout(workout.id, dips.id, sets = 3, reps = 10, weight = 20.0)

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    val sheetState = rememberHomeBottomSheetState()
                    HomeBottomSheet(state = sheetState)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exercise_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Upper").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("selector_warning_badge", useUnmergedTree = true).assertCountEquals(0)

        // Deleting Dips cascades workout_record removal, making "Upper" empty
        exerciseService.deleteExercise(dips.id)
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("selector_warning_badge", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("selector_warning_badge", useUnmergedTree = true).assertIsDisplayed()

        // Tapping Add warns with errorWorkoutEmpty without adding any broken records
        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.errorWorkoutEmpty).assertIsDisplayed()
    }

    @Test
    fun homeBottomSheet_whenSelectedWorkoutIsDeleted_fallsBackToExerciseImmediately(): Unit = runBlocking {
        val bench = exerciseService.createExercise("Bench Press")
        val squat = exerciseService.createExercise("Squat")
        container.recordService.createRecord(bench.id, sets = 4, reps = 8, weight = 85.0, date = 1_000L)
        val workout = container.workoutService.createWorkout("Upper")
        container.workoutService.addRecordToWorkout(workout.id, squat.id, sets = 3, reps = 10, weight = 100.0)
        lateinit var sheetState: HomeBottomSheetState

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    sheetState = rememberHomeBottomSheetState()
                    HomeBottomSheet(state = sheetState)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exercise_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Upper").performClick()
        composeRule.waitForIdle()
        assertEquals(workout.id, sheetState.selectedWorkout?.id)
        composeRule.onNode(hasTestTag("exercise_selector_button") and hasText("Upper")).assertIsDisplayed()

        // Deleting the active workout should immediately fall back to the first exercise
        container.workoutService.deleteWorkout(workout)
        composeRule.waitUntil(3_000) {
            sheetState.selectedWorkout == null && sheetState.selectedExerciseId == bench.id
        }
        composeRule.waitForIdle()

        assertNull(sheetState.selectedWorkout)
        assertEquals(bench.id, sheetState.selectedExerciseId)
        assertEquals("Bench Press", sheetState.selectedExerciseName)
        composeRule.onNode(hasTestTag("exercise_selector_button") and hasText("Bench Press")).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.labelSelectExercise).assertDoesNotExist()
        composeRule.waitUntil(3_000) {
            sheetState.committedSets == "4" && sheetState.committedReps == "8" && sheetState.committedWeight == "85.0"
        }

        // Pressing Add logs the displayed fallback exercise with its loaded inputs
        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitUntil(3_000) {
            runBlocking { container.recordService.getLatestRecords(10).size == 2 }
        }
        val latest = container.recordService.getLatestRecord()!!
        assertEquals(bench.id, latest.record.exerciseId)
        assertEquals(4, latest.record.sets)
        assertEquals(8, latest.record.reps)
        assertEquals(85.0, latest.record.weight, 0.001)
    }

    @Test
    fun homeBottomSheet_whenSelectedWorkoutIsDeletedAndCatalogEmpty_showsCreateExercise(): Unit = runBlocking {
        val dips = exerciseService.createExercise("Dips")
        val workout = container.workoutService.createWorkout("Upper")
        container.workoutService.addRecordToWorkout(workout.id, dips.id, sets = 3, reps = 10, weight = 20.0)
        lateinit var sheetState: HomeBottomSheetState

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    sheetState = rememberHomeBottomSheetState()
                    HomeBottomSheet(state = sheetState)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exercise_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Upper").performClick()
        composeRule.waitForIdle()

        exerciseService.deleteExercise(dips.id)
        composeRule.waitUntil(3_000) { sheetState.exercises.isEmpty() }

        container.workoutService.deleteWorkout(workout)
        composeRule.waitUntil(3_000) { sheetState.selectedWorkout == null }
        composeRule.waitForIdle()

        assertNull(sheetState.selectedExerciseId)
        assertNull(sheetState.selectedExerciseName)
        composeRule.onNode(
            hasTestTag("exercise_selector_button") and hasText(EnglishStrings.labelCreateExercise)
        ).assertIsDisplayed()
    }

    @Test
    fun homeBottomSheet_selectingWorkoutShrinksVisiblePeekHeightAndRestoresForExercise(): Unit = runBlocking {
        val dips = exerciseService.createExercise("Dips")
        val workout = container.workoutService.createWorkout("Upper")
        container.workoutService.addRecordToWorkout(workout.id, dips.id, sets = 3, reps = 10, weight = 20.0)
        lateinit var globalUiState: GlobalUiState

        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    val sheetState = rememberHomeBottomSheetState()
                    HomeBottomSheet(state = sheetState)
                }
            }
        }

        composeRule.waitForIdle()
        val exerciseTop = composeRule.onNodeWithTag("predictive_bottom_sheet_surface")
            .getUnclippedBoundsInRoot().top
        val exerciseSnackbarInset = globalUiState.snackbarBottomInset

        // Select workout -> inputs hidden & sheet shifts down to compact height
        composeRule.onNodeWithTag("exercise_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Upper").performClick()
        composeRule.waitForIdle()

        val workoutTop = composeRule.onNodeWithTag("predictive_bottom_sheet_surface")
            .getUnclippedBoundsInRoot().top
        val expectedShiftDp = (
            com.nnoidea.fitnez2.ui.components.bottomsheet.PREDICTIVE_BOTTOM_SHEET_PEEK_HEIGHT_DP -
                com.nnoidea.fitnez2.ui.components.bottomsheet.PREDICTIVE_BOTTOM_SHEET_COMPACT_PEEK_HEIGHT_DP
            ).toFloat()
        assertEquals(expectedShiftDp, (workoutTop - exerciseTop).value, 2.0f)
        assertEquals(expectedShiftDp, (exerciseSnackbarInset - globalUiState.snackbarBottomInset).value, 1.0f)

        // Switch back to exercise -> full peek height restored cleanly
        composeRule.onNodeWithTag("exercise_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exercise_option_Dips").performClick()
        composeRule.waitForIdle()

        val restoredTop = composeRule.onNodeWithTag("predictive_bottom_sheet_surface")
            .getUnclippedBoundsInRoot().top
        assertEquals(exerciseTop.value, restoredTop.value, 2.0f)
    }

    @Test
    fun workoutScreen_longPressDragReordersIndividualSetRowAndPersistsOrder(): Unit = runBlocking {
        val bench = exerciseService.createExercise("Bench Press")
        val squat = exerciseService.createExercise("Squat")
        val workout = container.workoutService.createWorkout("Split Test")
        container.workoutService.addRecordToWorkout(workout.id, bench.id, sets = 3, reps = 10, weight = 80.0, orderNumber = 0)
        container.workoutService.addRecordToWorkout(workout.id, bench.id, sets = 3, reps = 8, weight = 85.0, orderNumber = 1)
        container.workoutService.addRecordToWorkout(workout.id, squat.id, sets = 4, reps = 6, weight = 100.0, orderNumber = 2)

        var backCalled = false
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    WorkoutScreen(workoutId = workout.id, onBack = { backCalled = true })
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("record_card_Bench Press").fetchSemanticsNodes().size == 2 &&
                composeRule.onAllNodesWithTag("record_card_Squat").fetchSemanticsNodes().size == 1
        }
        composeRule.waitForIdle()

        val initialBenchTop = composeRule.onAllNodesWithTag("record_card_Bench Press")[0]
            .getUnclippedBoundsInRoot().top.value
        val initialSquatBottom = composeRule.onNodeWithTag("record_card_Squat")
            .getUnclippedBoundsInRoot().bottom.value
        val dragDistancePx = with(composeRule.density) {
            (initialSquatBottom - initialBenchTop + 40f).dp.toPx()
        }

        // Long-press the first Bench Press set row, wait past 300ms timeout, and drag past Squat
        composeRule.onAllNodesWithTag("record_card_Bench Press")[0].performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.waitForIdle()

        val steps = 8
        repeat(steps) {
            composeRule.onNodeWithTag("workout_record_list").performTouchInput {
                moveBy(Offset(0f, dragDistancePx / steps))
            }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("workout_record_list").performTouchInput {
            up()
        }
        composeRule.waitForIdle()

        // Verify UI positions: remaining Bench Press above Squat, and Squat above moved Bench Press row
        val benchTops = (0..1).map { idx ->
            composeRule.onAllNodesWithTag("record_card_Bench Press")[idx].getUnclippedBoundsInRoot().top.value
        }.sorted()
        val squatTop = composeRule.onNodeWithTag("record_card_Squat").getUnclippedBoundsInRoot().top.value
        assertTrue("Expected Squat ($squatTop) between the two Bench Press rows ($benchTops)", benchTops[0] < squatTop)
        assertTrue("Expected moved Bench Press row ($benchTops) below Squat ($squatTop)", benchTops[1] > squatTop)

        composeRule.onNodeWithTag("save_workout_button").performClick()
        composeRule.waitUntil(3_000) { backCalled }

        val savedRecords = container.workoutService.getRecordsForWorkout(workout.id)
        assertEquals(listOf("Bench Press", "Squat", "Bench Press"), savedRecords.map { it.exerciseName })
        assertEquals(listOf(0, 1, 2), savedRecords.map { it.workoutRecord.orderNumber })
    }

    @Test
    fun homeBottomSheet_loggingReorderedWorkout_preservesCustomOrderInTimeline(): Unit = runBlocking {
        val squat = exerciseService.createExercise("Squat")
        val bench = exerciseService.createExercise("Bench Press")
        val workout = container.workoutService.createWorkout("LegThenPush")
        container.workoutService.addRecordToWorkout(workout.id, squat.id, sets = 3, reps = 8, weight = 100.0, orderNumber = 0)
        container.workoutService.addRecordToWorkout(workout.id, bench.id, sets = 3, reps = 10, weight = 80.0, orderNumber = 1)

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    val sheetState = rememberHomeBottomSheetState()
                    HomeBottomSheet(state = sheetState)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exercise_selector_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("LegThenPush").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitUntil(3_000) {
            runBlocking { container.recordService.getLatestRecords(10).size == 2 }
        }

        val logged = container.recordService.getLatestRecords(10)
        assertEquals(listOf(squat.id, bench.id), logged.map { it.exerciseId })
    }

    @Test
    fun workoutScreen_dragFreezesColorsMidDragAndUpdatesAfterDrop(): Unit = runBlocking {
        val bench = exerciseService.createExercise("Bench Press")
        val squat = exerciseService.createExercise("Squat")
        val workout = container.workoutService.createWorkout("ColorFreeze")
        container.workoutService.addRecordToWorkout(workout.id, bench.id, sets = 3, reps = 10, weight = 80.0, orderNumber = 0)
        container.workoutService.addRecordToWorkout(workout.id, bench.id, sets = 3, reps = 8, weight = 85.0, orderNumber = 1)
        container.workoutService.addRecordToWorkout(workout.id, squat.id, sets = 4, reps = 6, weight = 100.0, orderNumber = 2)

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    WorkoutScreen(workoutId = workout.id, onBack = {})
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("record_card_Bench Press").fetchSemanticsNodes().size == 2 &&
                composeRule.onAllNodesWithTag("record_card_Squat").fetchSemanticsNodes().size == 1
        }
        composeRule.waitForIdle()

        // Before drag: bottom group starts light = true -> Bench Press is false (dark), Squat is true (light)
        assertEquals(
            listOf(false, false),
            (0..1).map {
                composeRule.onAllNodesWithTag("record_card_Bench Press")[it]
                    .fetchSemanticsNode().config[RecordCardIsLightKey]
            }
        )
        assertEquals(true, composeRule.onNodeWithTag("record_card_Squat").fetchSemanticsNode().config[RecordCardIsLightKey])

        val initialBenchTop = composeRule.onAllNodesWithTag("record_card_Bench Press")[0]
            .getUnclippedBoundsInRoot().top.value
        val initialSquatBottom = composeRule.onNodeWithTag("record_card_Squat")
            .getUnclippedBoundsInRoot().bottom.value
        val dragDistancePx = with(composeRule.density) {
            (initialSquatBottom - initialBenchTop + 40f).dp.toPx()
        }

        // Long-press and drag Bench[0] past Squat WITHOUT releasing yet
        composeRule.onAllNodesWithTag("record_card_Bench Press")[0].performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.waitForIdle()

        val steps = 8
        repeat(steps) {
            composeRule.onNodeWithTag("workout_record_list").performTouchInput {
                moveBy(Offset(0f, dragDistancePx / steps))
            }
            composeRule.waitForIdle()
        }

        // Row moved past Squat, yet EVERY card keeps its pre-drag color while still held
        val benchNodesMidDrag = composeRule.onAllNodesWithTag("record_card_Bench Press").fetchSemanticsNodes()
        val benchSortedMidDrag = benchNodesMidDrag.sortedBy { it.boundsInRoot.top }
        val squatMidTop = composeRule.onNodeWithTag("record_card_Squat").fetchSemanticsNode().boundsInRoot.top
        assertTrue(benchSortedMidDrag[0].boundsInRoot.top < squatMidTop)
        assertTrue(benchSortedMidDrag[1].boundsInRoot.top > squatMidTop)
        assertEquals(listOf(false, false), benchSortedMidDrag.map { it.config[RecordCardIsLightKey] })
        assertEquals(true, composeRule.onNodeWithTag("record_card_Squat").fetchSemanticsNode().config[RecordCardIsLightKey])

        // Release -> alternating parity updates for 3 groups: [Bench(true), Squat(false), Bench(true)]!
        composeRule.onNodeWithTag("workout_record_list").performTouchInput {
            up()
        }
        composeRule.waitForIdle()

        assertEquals(false, composeRule.onNodeWithTag("record_card_Squat").fetchSemanticsNode().config[RecordCardIsLightKey])
        assertEquals(
            listOf(true, true),
            composeRule.onAllNodesWithTag("record_card_Bench Press").fetchSemanticsNodes()
                .map { it.config[RecordCardIsLightKey] }
        )

        // Drag Squat to top (merges remaining Bench group underneath) and check freeze -> drop flip
        val squatTopAfterSplitPx = composeRule.onNodeWithTag("record_card_Squat").fetchSemanticsNode().boundsInRoot.top
        val topBenchTopPx = composeRule.onAllNodesWithTag("record_card_Bench Press")
            .fetchSemanticsNodes().minOf { it.boundsInRoot.top }
        val upDistancePx = -(squatTopAfterSplitPx - topBenchTopPx + with(composeRule.density) { 40.dp.toPx() })

        composeRule.onNodeWithTag("record_card_Squat").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.waitForIdle()
        repeat(steps) {
            composeRule.onNodeWithTag("workout_record_list").performTouchInput {
                moveBy(Offset(0f, upDistancePx / steps))
            }
            composeRule.waitForIdle()
        }

        // Mid-drag holding Squat at top: Squat STILL keeps false, both Bench rows STILL keep true
        val squatMidTop2 = composeRule.onNodeWithTag("record_card_Squat").fetchSemanticsNode()
        val benchMid2 = composeRule.onAllNodesWithTag("record_card_Bench Press").fetchSemanticsNodes()
            .sortedBy { it.boundsInRoot.top }
        assertTrue(squatMidTop2.boundsInRoot.top < benchMid2[0].boundsInRoot.top)
        assertEquals(false, squatMidTop2.config[RecordCardIsLightKey])
        assertEquals(listOf(true, true), benchMid2.map { it.config[RecordCardIsLightKey] })

        // Release Squat -> parity flips! Top Squat = false, merged Bench group below = true
        composeRule.onNodeWithTag("workout_record_list").performTouchInput {
            up()
        }
        composeRule.waitForIdle()

        assertEquals(false, composeRule.onNodeWithTag("record_card_Squat").fetchSemanticsNode().config[RecordCardIsLightKey])
        assertEquals(
            listOf(true, true),
            composeRule.onAllNodesWithTag("record_card_Bench Press").fetchSemanticsNodes()
                .map { it.config[RecordCardIsLightKey] }
        )
    }

    @Test
    fun workoutScreen_dragUpwardFromBottomToTop_quickDragNoOpAndSwipeDeleteStillWorks(): Unit = runBlocking {
        val bench = exerciseService.createExercise("Bench Press")
        val squat = exerciseService.createExercise("Squat")
        val workout = container.workoutService.createWorkout("UpwardAndSwipe")
        container.workoutService.addRecordToWorkout(workout.id, bench.id, sets = 3, reps = 10, weight = 80.0, orderNumber = 0)
        container.workoutService.addRecordToWorkout(workout.id, bench.id, sets = 3, reps = 8, weight = 85.0, orderNumber = 1)
        container.workoutService.addRecordToWorkout(workout.id, squat.id, sets = 4, reps = 6, weight = 100.0, orderNumber = 2)

        var backCalled = false
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    WorkoutScreen(workoutId = workout.id, onBack = { backCalled = true })
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("record_card_Bench Press").fetchSemanticsNodes().size == 2 &&
                composeRule.onAllNodesWithTag("record_card_Squat").fetchSemanticsNodes().size == 1
        }

        // Quick vertical drag without long-press does NOT reorder Squat
        composeRule.onNodeWithTag("record_card_Squat").performTouchInput {
            down(centerLeft)
            moveBy(Offset(0f, -200f))
            up()
        }
        composeRule.waitForIdle()
        val maxBenchTop = composeRule.onAllNodesWithTag("record_card_Bench Press").fetchSemanticsNodes()
            .maxOf { it.boundsInRoot.top }
        assertTrue(composeRule.onNodeWithTag("record_card_Squat").fetchSemanticsNode().boundsInRoot.top > maxBenchTop)

        // Long-press Squat and drag upward to top
        val squatTopPx = composeRule.onNodeWithTag("record_card_Squat").fetchSemanticsNode().boundsInRoot.top
        val firstBenchTopPx = composeRule.onAllNodesWithTag("record_card_Bench Press").fetchSemanticsNodes()
            .minOf { it.boundsInRoot.top }
        val dragUpPx = -(squatTopPx - firstBenchTopPx + with(composeRule.density) { 40.dp.toPx() })
        composeRule.onNodeWithTag("record_card_Squat").performTouchInput {
            down(centerLeft)
        }
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.waitForIdle()
        repeat(8) {
            composeRule.onNodeWithTag("workout_record_list").performTouchInput {
                moveBy(Offset(0f, dragUpPx / 8))
            }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("workout_record_list").performTouchInput {
            up()
        }
        composeRule.waitForIdle()

        // Swipe-delete one Bench Press row cleanly alongside reorderable list
        composeRule.onAllNodesWithTag("record_card_Bench Press")[0].performTouchInput {
            swipeLeft()
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("record_card_Bench Press").assertCountEquals(1)

        composeRule.onNodeWithTag("save_workout_button").performClick()
        composeRule.waitUntil(3_000) { backCalled }

        val savedRecords = container.workoutService.getRecordsForWorkout(workout.id)
        assertEquals(listOf("Squat", "Bench Press"), savedRecords.map { it.exerciseName })
    }

    @Test
    fun workoutScreen_longPressAndReleaseWithoutMoving_doesNotTriggerUnsavedChanges(): Unit = runBlocking {
        val bench = exerciseService.createExercise("Bench Press")
        val squat = exerciseService.createExercise("Squat")
        val workout = container.workoutService.createWorkout("StableHold")
        container.workoutService.addRecordToWorkout(workout.id, bench.id, sets = 3, reps = 10, weight = 80.0, orderNumber = 0)
        container.workoutService.addRecordToWorkout(workout.id, squat.id, sets = 4, reps = 6, weight = 100.0, orderNumber = 1)

        var backCalled = false
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    WorkoutScreen(workoutId = workout.id, onBack = { backCalled = true })
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("record_card_Bench Press").fetchSemanticsNodes().size == 1
        }
        composeRule.onNodeWithTag("record_card_Bench Press").performTouchInput {
            down(center)
        }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("workout_record_list").performTouchInput {
            up()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(EnglishStrings.labelBack).performClick()
        composeRule.waitForIdle()
        assertTrue(backCalled)
        composeRule.onNodeWithText(EnglishStrings.titleUnsavedWork).assertDoesNotExist()
    }
}
