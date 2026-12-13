package com.nnoidea.fitnez2.ui.navigation

import android.content.Context
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.createDeterministicAndroidComposeRule
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.runDeterministic
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.RecordService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.After
import org.junit.Assert.assertFalse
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
class BackGesturePriorityTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val composeRule = createDeterministicAndroidComposeRule(testDispatcher)

    private lateinit var database: AppDatabase
    private lateinit var settingsService: SettingsService
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = createTestDatabase(context, testDispatcher)
        settingsService = createTestSettingsService()
        container = AppContainer(context, database, settingsService, testDispatcher)

        runDeterministic(testDispatcher) {
            val exerciseService = ExerciseService(database)
            val recordService = RecordService(database)
            val squat = exerciseService.createExercise("Squat")
            recordService.createRecord(
                exerciseId = squat.id,
                sets = 3,
                reps = 10,
                weight = 100.0,
                date = System.currentTimeMillis()
            )
        }

        LocalizationManager.setLanguage(null)
        Snapshot.sendApplyNotifications()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun mountApp() {
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            FitnezApp(
                container = container,
                globalUiState = globalUiState,
                initialRoute = AppPage.Timeline.route
            )
        }
        composeRule.waitForIdle()
    }

    private fun pressSystemBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.mainClock.advanceTimeBy(1_000L)
        composeRule.waitForIdle()
    }

    private fun openDrawerViaMenuButton() {
        composeRule.onNodeWithContentDescription(EnglishStrings.labelOpenDrawer).performClick()
        composeRule.mainClock.advanceTimeBy(1_000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_scrim").assertIsDisplayed()
    }

    private fun navigateViaDrawerTo(label: String) {
        openDrawerViaMenuButton()
        composeRule.onNodeWithText(label).performClick()
        composeRule.mainClock.advanceTimeBy(1_000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_scrim").assertDoesNotExist()
    }

    private fun expandBottomSheet() {
        composeRule.onNodeWithTag("exercise_selector_button").performTouchInput {
            down(center)
            repeat(6) {
                moveBy(Offset(0f, -120f), delayMillis = 16L)
            }
            up()
        }
        composeRule.mainClock.advanceTimeBy(1_000L)
        composeRule.waitForIdle()
    }

    private fun isBottomSheetExpanded(): Boolean {
        val rootHeight = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.height
        val selectorBounds = composeRule.onNodeWithTag("exercise_selector_button")
            .fetchSemanticsNode().boundsInRoot
        return selectorBounds.height > 0f && selectorBounds.top < rootHeight / 2f
    }

    @Test
    fun backWithSidePanelOpenOnSecondaryScreen_closesSidePanelWithoutPoppingScreen() {
        mountApp()

        // Navigate Timeline -> Settings so NavHost has a back stack entry to pop
        navigateViaDrawerTo(EnglishStrings.labelSettings)
        composeRule.onNodeWithText(EnglishStrings.labelLanguage).assertIsDisplayed()

        // Open side panel while on Settings
        openDrawerViaMenuButton()

        // 1st back must close the side panel and keep us on Settings
        pressSystemBack()
        composeRule.onNodeWithTag("drawer_scrim").assertDoesNotExist()
        composeRule.onNodeWithText(EnglishStrings.labelLanguage).assertIsDisplayed()

        // 2nd back (with side panel closed) now pops Settings back to Timeline
        pressSystemBack()
        composeRule.onNodeWithTag("main_timeline_record_list").assertIsDisplayed()
    }

    @Test
    fun backWithExpandedBottomSheetOnSecondaryScreen_collapsesSheetBeforePoppingScreen() {
        mountApp()

        // Navigate Timeline -> Graph (secondary screen that also hosts HomeBottomSheet)
        navigateViaDrawerTo(EnglishStrings.labelGraph)
        composeRule.onNodeWithTag("main_timeline_record_list").assertDoesNotExist()

        // Expand bottom sheet
        expandBottomSheet()
        assertTrue("Bottom sheet should be expanded after swipe up", isBottomSheetExpanded())

        // 1st back must collapse the bottom sheet without popping Graph
        pressSystemBack()
        assertFalse("Bottom sheet should collapse on first back", isBottomSheetExpanded())
        composeRule.onNodeWithTag("main_timeline_record_list").assertDoesNotExist()

        // 2nd back now pops Graph back to Timeline
        pressSystemBack()
        composeRule.onNodeWithTag("main_timeline_record_list").assertIsDisplayed()
    }

    @Test
    fun backPriority_sidePanel_thenBottomSheet_thenScreen() {
        mountApp()

        // Navigate Timeline -> Graph
        navigateViaDrawerTo(EnglishStrings.labelGraph)
        composeRule.onNodeWithTag("main_timeline_record_list").assertDoesNotExist()

        // Expand bottom sheet
        expandBottomSheet()
        assertTrue("Bottom sheet should be expanded", isBottomSheetExpanded())

        // Swipe right from left edge to open side panel on top of expanded bottom sheet
        composeRule.onRoot().performTouchInput {
            swipeRight(startX = 10f, endX = width * 0.85f)
        }
        composeRule.mainClock.advanceTimeBy(1_000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_scrim").assertIsDisplayed()

        // 1st back: closes side panel only; bottom sheet stays expanded on Graph
        pressSystemBack()
        composeRule.onNodeWithTag("drawer_scrim").assertDoesNotExist()
        assertTrue("Bottom sheet should still be expanded after closing side panel", isBottomSheetExpanded())
        composeRule.onNodeWithTag("main_timeline_record_list").assertDoesNotExist()

        // 2nd back: collapses bottom sheet only; stays on Graph
        pressSystemBack()
        assertFalse("Bottom sheet should collapse on second back", isBottomSheetExpanded())
        composeRule.onNodeWithTag("main_timeline_record_list").assertDoesNotExist()

        // 3rd back: pops Graph back to Timeline
        pressSystemBack()
        composeRule.onNodeWithTag("main_timeline_record_list").assertIsDisplayed()
    }
}
