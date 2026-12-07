package com.nnoidea.fitnez2.ui.components.tutorial

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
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

        composeRule.onNodeWithTag("tutorial_got_it_timeline").performClick()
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

        composeRule.onNodeWithTag("tutorial_got_it_exercise_picker").performClick()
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

        composeRule.onNodeWithTag("tutorial_got_it_workout").performClick()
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
        composeRule.onNodeWithText(DeStrings.tutorialSampleSquat, useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(DeStrings.tutorialSamplePullUp, useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("tutorial_got_it_timeline").performClick()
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
}
