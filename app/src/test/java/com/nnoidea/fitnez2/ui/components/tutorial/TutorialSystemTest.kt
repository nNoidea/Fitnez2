package com.nnoidea.fitnez2.ui.components.tutorial

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.TutorialId
import com.nnoidea.fitnez2.core.localization.DeStrings
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.core.localization.FrStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.dataStore
import com.nnoidea.fitnez2.data.entities.Exercise
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.components.dialog.ExerciseSelectionDialog
import com.nnoidea.fitnez2.ui.screens.graph.GraphScreen
import com.nnoidea.fitnez2.ui.screens.workout.WorkoutScreen
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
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
class TutorialSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var settingsService: SettingsService
    private lateinit var container: AppContainer

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.dataStore.edit { it.clear() }
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsService = SettingsService(context)
        container = AppContainer(context, database, settingsService)
        LocalizationManager.setLanguage(null)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun tutorialVersions_keepLatestDismissalPerTutorialAndIgnoreInvalidKeys() {
        val history = setOf("workout", "timeline", "timeline@501", "timeline@invalid", "timeline@403", "graph@600")
        assertEquals(501, TutorialId.TIMELINE.dismissedVersion(history))
        assertEquals(0, TutorialId.WORKOUT.dismissedVersion(history))
        assertEquals(null, TutorialId.EXERCISE_PICKER.dismissedVersion(history))
        TutorialId.entries.forEach { id ->
            assertEquals(id.version, id.dismissedVersion(setOf(id.storageKey)))
        }
    }

    @Test
    fun timelineTutorial_opensVisualDialog_andGotItHidesButtonForever() = runBlocking {
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineTutorialButton()
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_help_button_timeline").assertIsDisplayed()

        composeRule.onNodeWithTag("tutorial_help_button_timeline").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(EnglishStrings.titleTimelineTutorial).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.tutorialTimelineTapHint).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.tutorialTimelineSwipeHint).assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_stage_timeline_drag", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("tutorial_stage_timeline_date_header", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("tutorial_stage_timeline_move_day", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("tutorial_stage_timeline_timestamp", useUnmergedTree = true).assertExists()

        // Pressing OK closes the dialog WITHOUT hiding the tutorial badge
        composeRule.onNodeWithTag("tutorial_ok_timeline").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(EnglishStrings.titleTimelineTutorial).assertDoesNotExist()
        composeRule.onNodeWithTag("tutorial_help_button_timeline").assertIsDisplayed()
        assertTrue(settingsService.dismissedTutorialsFlow.first().isEmpty())

        // Re-opening and pressing Hide permanently hides the tutorial badge
        composeRule.onNodeWithTag("tutorial_help_button_timeline").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_hide_timeline").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tutorial_help_button_timeline").assertDoesNotExist()
        composeRule.onNodeWithText(EnglishStrings.titleTimelineTutorial).assertDoesNotExist()

        withTimeout(3000) {
            while (!settingsService.dismissedTutorialsFlow.first().contains(TutorialId.TIMELINE.storageKey)) {
                delay(10)
            }
        }
        assertTrue(settingsService.dismissedTutorialsFlow.first().contains(TutorialId.TIMELINE.storageKey))
    }

    @Test
    fun exercisePickerTutorial_dismissesIndependently_andResetTutorialsRestoresBoth() = runBlocking {
        lateinit var globalUiState: GlobalUiState
        val exercises = listOf(Exercise(id = "e1", name = "Squat"))
        val exerciseService = ExerciseService(database)

        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineTutorialButton()
                    ExerciseSelectionDialog(
                        show = true,
                        exercises = exercises,
                        selectedExerciseId = null,
                        exerciseService = exerciseService,
                        onDismissRequest = {},
                        onExerciseSelected = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_help_button_timeline").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_help_button_exercise_picker").assertIsDisplayed()

        // Open and dismiss exercise picker tutorial
        composeRule.onNodeWithTag("tutorial_help_button_exercise_picker").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.titleExercisePickerTutorial).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.tutorialExerciseHoldHint).assertIsDisplayed()

        composeRule.onNodeWithTag("tutorial_hide_exercise_picker").performClick()
        composeRule.waitForIdle()

        // Picker badge gone forever; timeline badge stays visible independently
        composeRule.onNodeWithTag("tutorial_help_button_exercise_picker").assertDoesNotExist()
        composeRule.onNodeWithTag("tutorial_help_button_timeline").assertIsDisplayed()

        withTimeout(3000) {
            while (!settingsService.dismissedTutorialsFlow.first().contains(TutorialId.EXERCISE_PICKER.storageKey)) {
                delay(10)
            }
        }

        // Reset tutorials brings everything back and clears DataStore set
        composeRule.runOnUiThread {
            globalUiState.resetTutorials()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tutorial_help_button_exercise_picker").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_help_button_timeline").assertIsDisplayed()
        withTimeout(3000) {
            while (settingsService.dismissedTutorialsFlow.first().isNotEmpty()) {
                delay(10)
            }
        }
        assertEquals(emptySet<String>(), settingsService.dismissedTutorialsFlow.first())
    }

    @Test
    fun workoutTutorial_opensInWorkoutScreen_dismissesIndependently_andResetRestores(): Unit = runBlocking {
        lateinit var globalUiState: GlobalUiState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    WorkoutScreen(onBack = {})
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_help_button_workout").assertIsDisplayed()

        composeRule.onNodeWithTag("tutorial_help_button_workout").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(EnglishStrings.titleWorkoutTutorial).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.tutorialWorkoutIntro).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.tutorialWorkoutReorderHint).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.tutorialTimelineSwipeHint).assertIsDisplayed()

        composeRule.onNodeWithTag("tutorial_hide_workout").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tutorial_help_button_workout").assertDoesNotExist()
        composeRule.onNodeWithText(EnglishStrings.titleWorkoutTutorial).assertDoesNotExist()

        composeRule.waitUntil(3_000) {
            runBlocking { settingsService.dismissedTutorialsFlow.first().contains(TutorialId.WORKOUT.storageKey) }
        }
        val dismissed = settingsService.dismissedTutorialsFlow.first()
        assertTrue(dismissed.contains(TutorialId.WORKOUT.storageKey))
        assertTrue(!dismissed.contains(TutorialId.TIMELINE.storageKey))

        composeRule.runOnUiThread {
            globalUiState.resetTutorials()
        }
        composeRule.waitUntil(3_000) {
            runBlocking { settingsService.dismissedTutorialsFlow.first().isEmpty() } &&
                composeRule.onAllNodesWithTag("tutorial_help_button_workout").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tutorial_help_button_workout").assertIsDisplayed()
    }

    @Test
    fun graphTutorial_opensInGraphScreen_explainsAllCompareModes_andDismissesIndependently(): Unit = runBlocking {
        lateinit var globalUiState: GlobalUiState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    GraphScreen(onOpenDrawer = {})
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_help_button_graph").assertIsDisplayed()

        composeRule.onNodeWithTag("tutorial_help_button_graph").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(EnglishStrings.labelCompareBy).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.labelGraphMaxWeight).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.tutorialGraphWeightHint).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.labelGraphVolume).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.tutorialGraphVolumeHint).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.labelGraphOneRm).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.tutorialGraphOneRmHint).assertIsDisplayed()

        // Pressing OK closes without permanently hiding
        composeRule.onNodeWithTag("tutorial_ok_graph").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.tutorialGraphOneRmHint).assertDoesNotExist()
        composeRule.onNodeWithTag("tutorial_help_button_graph").assertIsDisplayed()

        // Pressing Hide dismisses TutorialId.GRAPH permanently until reset
        composeRule.onNodeWithTag("tutorial_help_button_graph").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_hide_graph").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tutorial_help_button_graph").assertDoesNotExist()
        composeRule.waitUntil(3_000) {
            runBlocking { settingsService.dismissedTutorialsFlow.first().contains(TutorialId.GRAPH.storageKey) }
        }
        val dismissed = settingsService.dismissedTutorialsFlow.first()
        assertTrue(dismissed.contains(TutorialId.GRAPH.storageKey))
        assertTrue(!dismissed.contains(TutorialId.TIMELINE.storageKey))

        composeRule.runOnUiThread {
            globalUiState.resetTutorials()
        }
        composeRule.waitUntil(3_000) {
            runBlocking { settingsService.dismissedTutorialsFlow.first().isEmpty() } &&
                composeRule.onAllNodesWithTag("tutorial_help_button_graph").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tutorial_help_button_graph").assertIsDisplayed()
    }

    @Test
    fun timelineAndWorkoutTutorials_localizeSampleExerciseNames_whenLanguageChanges(): Unit = runBlocking {
        settingsService.setLanguageCode(DeStrings.appLocale.language)
        LocalizationManager.setLanguage(DeStrings)
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    Row {
                        TimelineTutorialButton()
                        WorkoutTutorialButton()
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_help_button_timeline").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Squat", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Pull Up", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onAllNodesWithText(DeStrings.tutorialSampleSquat, useUnmergedTree = true)
            .onFirst()
            .assertIsDisplayed()
        composeRule.onAllNodesWithText(DeStrings.tutorialSamplePullUp, useUnmergedTree = true)
            .onFirst()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("tutorial_ok_timeline").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tutorial_help_button_workout").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Bench Press", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText(DeStrings.tutorialSampleBenchPress, useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(DeStrings.tutorialSampleSquat, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun swipeToDeleteTutorial_inRtlLayout_slidesCardPhysicallyLeft() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Fitnez2Theme {
                    SwipeToDeleteVisualDemo()
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.waitForIdle()
        val initialLeft = composeRule.onNodeWithText(EnglishStrings.tutorialSamplePullUp)
            .getUnclippedBoundsInRoot().left

        composeRule.mainClock.advanceTimeBy(1_000L)
        composeRule.waitForIdle()
        val midSwipeLeft = composeRule.onNodeWithText(EnglishStrings.tutorialSamplePullUp)
            .getUnclippedBoundsInRoot().left

        assertTrue(
            "In RTL, SwipeToDeleteVisualDemo must still slide card physically left (initial=$initialLeft, mid=$midSwipeLeft)",
            midSwipeLeft < initialLeft
        )
    }

    @Test
    fun exercisePickerTutorial_inFrench_actionBarButtonsHaveGapAndDoNotOverlap() {
        LocalizationManager.setLanguage(FrStrings)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Fitnez2Theme {
                // 264.dp matches CorePredictiveDialog's inner content width on a 360.dp phone.
                Box(modifier = Modifier.width(264.dp)) {
                    HoldToEditExerciseVisualDemo()
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.mainClock.advanceTimeBy(1_800L)
        composeRule.waitForIdle()

        val deleteBounds = composeRule.onNodeWithText(FrStrings.labelDelete).getUnclippedBoundsInRoot()
        val cancelBounds = composeRule.onNodeWithText(FrStrings.labelCancel).getUnclippedBoundsInRoot()
        val saveBounds = composeRule.onNodeWithText(FrStrings.labelSave).getUnclippedBoundsInRoot()

        assertTrue(
            "Delete and Cancel must have visible separation (deleteRight=${deleteBounds.right}, cancelLeft=${cancelBounds.left})",
            deleteBounds.right + 4.dp <= cancelBounds.left
        )
        assertTrue(
            "Cancel and Save must have visible separation (cancelRight=${cancelBounds.right}, saveLeft=${saveBounds.left})",
            cancelBounds.right + 4.dp <= saveBounds.left
        )
        assertTrue(
            "Save button must remain inside the 264.dp stage (saveRight=${saveBounds.right})",
            saveBounds.right <= 264.dp
        )
    }

    @Test
    fun timelineTutorials_shareSingleSourceOfTruthDateHeadersWithIdenticalHeight() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Fitnez2Theme {
                Column(
                    modifier = Modifier
                        .width(300.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    TimelineDragAcrossDaysVisualDemo()
                    TimelineDateHeaderVisualDemo()
                    TimelineMoveDayVisualDemo()
                    TimelineTimestampVisualDemo()
                }
            }
        }

        // Advance across picker overlay, Move Day dialog, and post-move slide keyframes
        composeRule.mainClock.advanceTimeBy(3_500L)
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(2_000L)
        composeRule.waitForIdle()

        val headerNodes = composeRule.onAllNodesWithTag("tutorial_date_header", useUnmergedTree = true)
            .fetchSemanticsNodes()
        // 2 headers in each of the 4 Timeline demos = 8 SSOT headers
        assertEquals(8, headerNodes.size)
        val expectedPx = with(composeRule.density) { TUTORIAL_DATE_HEADER_HEIGHT.toPx() }
        headerNodes.forEachIndexed { idx, node ->
            val heightPx = node.size.height.toFloat()
            assertTrue(
                "Header #$idx height must match SSOT TUTORIAL_DATE_HEADER_HEIGHT (got $heightPx, expected $expectedPx)",
                kotlin.math.abs(heightPx - expectedPx) <= 2f
            )
        }
    }

    @Test
    fun allTutorials_everyAnimatedTapAndHold_displaysVisibleTouchIndicatorInsideStage() {
        data class TutorialGestureCase(
            val name: String,
            val gestureTimesMs: List<Pair<String, Long>>,
            val content: @Composable () -> Unit
        )

        val cases = listOf(
            TutorialGestureCase("TapToUnfold", listOf("tap card" to 850L)) { TapToUnfoldVisualDemo() },
            TutorialGestureCase("SwipeToDelete", listOf("swipe card" to 1_200L)) { SwipeToDeleteVisualDemo() },
            TutorialGestureCase("HoldToEditExercise", listOf("hold exercise" to 900L)) { HoldToEditExerciseVisualDemo() },
            TutorialGestureCase("DragToReorder", listOf("drag card" to 1_200L)) { DragToReorderVisualDemo() },
            TutorialGestureCase("MonthlyTap", listOf("tap day" to 750L)) { MonthlyTapVisualDemo() },
            TutorialGestureCase("MonthlyHold", listOf("hold day" to 900L)) { MonthlyHoldVisualDemo() },
            TutorialGestureCase("TimelineDragAcrossDays", listOf("drag card" to 1_400L)) { TimelineDragAcrossDaysVisualDemo() },
            TutorialGestureCase("TimelineDateHeader", listOf("hold yesterday header" to 2_200L)) { TimelineDateHeaderVisualDemo() },
            TutorialGestureCase(
                "TimelineMoveDay",
                listOf(
                    "first hold today header" to 1_050L,
                    "second hold today header" to 2_200L,
                    "tap previous day arrow" to 2_820L,
                    "tap bottom placement" to 3_450L,
                    "tap save" to 4_100L
                )
            ) { TimelineMoveDayVisualDemo() },
            TutorialGestureCase(
                "TimelineTimestamp",
                listOf(
                    "tap card" to 650L,
                    "hold timestamp" to 2_000L,
                    "tap previous day arrow" to 2_950L,
                    "tap save" to 3_560L
                )
            ) { TimelineTimestampVisualDemo() }
        )

        composeRule.mainClock.autoAdvance = false
        var activeCase by mutableStateOf(cases.first())
        composeRule.setContent {
            Fitnez2Theme {
                Box(modifier = Modifier.width(300.dp)) {
                    key(activeCase.name) {
                        activeCase.content()
                    }
                }
            }
        }

        for (case in cases) {
            activeCase = case
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()

            val stageBounds = composeRule.onNodeWithTag(TUTORIAL_STAGE_TAG, useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
            var elapsedMs = 0L
            for ((gestureLabel, targetMs) in case.gestureTimesMs) {
                val delta = targetMs - elapsedMs
                if (delta > 0L) {
                    composeRule.mainClock.advanceTimeBy(delta)
                    elapsedMs = targetMs
                }
                composeRule.waitForIdle()

                val indicator = composeRule.onNodeWithTag(TUTORIAL_TOUCH_INDICATOR_TAG, useUnmergedTree = true)
                indicator.assertIsDisplayed()
                val bounds = indicator.getUnclippedBoundsInRoot()
                val width = bounds.right - bounds.left
                val height = bounds.bottom - bounds.top
                val centerX = (bounds.left + bounds.right) / 2f
                val centerY = (bounds.top + bounds.bottom) / 2f

                assertTrue(
                    "${case.name} [$gestureLabel @ ${targetMs}ms]: TouchIndicator must have visible size ($width x $height)",
                    width >= 10.dp && height >= 10.dp
                )
                assertTrue(
                    "${case.name} [$gestureLabel @ ${targetMs}ms]: " +
                        "TouchIndicator center ($centerX, $centerY) must be inside stage $stageBounds",
                    centerX >= stageBounds.left && centerX <= stageBounds.right &&
                        centerY >= stageBounds.top && centerY <= stageBounds.bottom
                )
            }
        }
    }

    @Test
    fun timelineMoveDayTutorial_showsVisibleTouchIndicatorWhenSelectingPreviousDay() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Fitnez2Theme {
                Box(modifier = Modifier.width(300.dp)) {
                    TimelineMoveDayVisualDemo()
                }
            }
        }

        // Advance to peak of previous-day selection inside the Move Day dialog (~2_820ms)
        composeRule.mainClock.advanceTimeBy(2_820L)
        composeRule.waitForIdle()

        val stageBounds = composeRule.onNodeWithTag(TUTORIAL_STAGE_TAG, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val prevTap = composeRule.onNodeWithTag("tutorial_move_day_prev_tap", useUnmergedTree = true)
        prevTap.assertIsDisplayed()
        val prevCenterX = (prevTap.getUnclippedBoundsInRoot().left + prevTap.getUnclippedBoundsInRoot().right) / 2f
        val stageThird = stageBounds.left + (stageBounds.right - stageBounds.left) / 3f
        assertTrue(
            "Previous-day tap indicator must align over the left '<' arrow (centerX=$prevCenterX, leftThird=$stageThird)",
            prevCenterX <= stageThird
        )
    }

    @Test
    fun timelineTimestampTutorial_showsVisibleTouchIndicatorsForPrevDayAndSave() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Fitnez2Theme {
                Box(modifier = Modifier.width(300.dp)) {
                    TimelineTimestampVisualDemo()
                }
            }
        }

        // Advance to peak of previous-day tap (~2_950ms)
        composeRule.mainClock.advanceTimeBy(2_950L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_timestamp_prev_tap", useUnmergedTree = true)
            .assertIsDisplayed()

        // Advance to peak of Save tap (~3_560ms)
        composeRule.mainClock.advanceTimeBy(610L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_timestamp_save_tap", useUnmergedTree = true)
            .assertIsDisplayed()
    }
}
