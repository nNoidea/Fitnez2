package com.nnoidea.fitnez2.ui.navigation

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.createDeterministicAndroidComposeRule
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.runDeterministic
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.getLatestRecords
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import kotlinx.coroutines.test.StandardTestDispatcher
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
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavigationBehaviorPermutationsUiTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val composeRule = createDeterministicAndroidComposeRule(testDispatcher)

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
        composeRule.activityRule.scenario.close()
        database.close()
    }

    private fun openDrawerAndNavigateTo(label: String, globalUiState: GlobalUiState) {
        composeRule.onNodeWithContentDescription(EnglishStrings.labelOpenDrawer).performClick()
        composeRule.waitUntil(3_000) { globalUiState.isOverlayOpen }
        composeRule.onNode(hasText(label) and hasClickAction()).performClick()
        composeRule.waitUntil(3_000) { !globalUiState.isOverlayOpen }
        composeRule.waitForIdle()
    }

    private fun pressSystemBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun monthlyHoldDay_cancelEditMode_reopenMonthly_pressBack_doesNotResurrectEditMode() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val pastDay = if (today.dayOfMonth > 2) today.minusDays(2) else today.minusDays(1)
        runDb {
            val squat = container.exerciseService.createExercise("Squat")
            container.recordService.createRecord(
                squat.id,
                3,
                10,
                80.0,
                today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            )
        }

        lateinit var globalUiState: GlobalUiState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            FitnezApp(
                container = container,
                globalUiState = globalUiState,
                initialRoute = AppPage.TIMELINE_ROUTE_PATTERN
            )
        }
        composeRule.waitForIdle()

        // 1. Open Monthly view via drawer
        openDrawerAndNavigateTo(EnglishStrings.labelMonthly, globalUiState)
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("monthly_day_$pastDay").fetchSemanticsNodes().isNotEmpty()
        }

        // 2. Hold pastDay -> jumps to Timeline in Day Edit Mode
        composeRule.onNodeWithTag("monthly_day_$pastDay").performTouchInput { longClick() }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("day_edit_mode_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("day_edit_mode_banner").assertIsDisplayed()

        // 3. Cancel Day Edit Mode
        composeRule.onNodeWithTag("exit_day_edit_mode_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_edit_mode_banner").assertDoesNotExist()

        // 4. Reopen Monthly view via drawer
        openDrawerAndNavigateTo(EnglishStrings.labelMonthly, globalUiState)
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("monthly_day_$pastDay").fetchSemanticsNodes().isNotEmpty()
        }

        // 5. Hit system Back -> returns to Timeline with Day Edit Mode STILL CANCELLED!
        pressSystemBack()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("main_timeline_record_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("day_edit_mode_banner").assertDoesNotExist()

        // 6. Logging a record now MUST land on Today, NOT stale pastDay!
        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitUntil(3_000) {
            runDb { container.recordService.getTotalRecordCount() == 2 }
        }
        val latest = runDb { container.recordService.getLatestRecords(1).single() }
        assertEquals("Record added after Back must log to Today", today, TimeUtils.getWorkoutLocalDate(latest.date, 0, zone))
    }

    @Test
    fun monthlyHoldDay_withoutCancelling_switchToMonthlyOrGraph_andPressBack_doesNotResurrectEditMode() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val pastDay = if (today.dayOfMonth > 1) today.minusDays(1) else today
        runDb {
            val squat = container.exerciseService.createExercise("Squat")
            container.recordService.createRecord(
                squat.id,
                3,
                10,
                80.0,
                today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            )
        }

        lateinit var globalUiState: GlobalUiState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            FitnezApp(
                container = container,
                globalUiState = globalUiState,
                initialRoute = AppPage.TIMELINE_ROUTE_PATTERN
            )
        }
        composeRule.waitForIdle()

        // Enter Day Edit Mode from Monthly
        openDrawerAndNavigateTo(EnglishStrings.labelMonthly, globalUiState)
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("monthly_day_$pastDay").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("monthly_day_$pastDay").performTouchInput { longClick() }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("day_edit_mode_banner").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate away to Graph via drawer (without clicking Cancel first!) -> log a record on Graph -> MUST land on Today!
        openDrawerAndNavigateTo(EnglishStrings.labelGraph, globalUiState)
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("metric_picker_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitUntil(3_000) {
            runDb { container.recordService.getTotalRecordCount() == 2 }
        }
        val loggedFromGraph = runDb { container.recordService.getLatestRecords(1).single() }
        assertEquals("Graph log must always land on Today", today, TimeUtils.getWorkoutLocalDate(loggedFromGraph.date, 0, zone))

        // Press Back from Graph -> returns to Timeline with Day Edit Mode OFF
        pressSystemBack()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("main_timeline_record_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("day_edit_mode_banner").assertDoesNotExist()
    }

    @Test
    fun monthlyHoldSameDayTwice_andBackHandlerPriorityWithDrawerAndSettings() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val pastDay = if (today.dayOfMonth > 2) today.minusDays(2) else today
        runDb { container.exerciseService.createExercise("Squat") }

        lateinit var globalUiState: GlobalUiState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            FitnezApp(
                container = container,
                globalUiState = globalUiState,
                initialRoute = AppPage.TIMELINE_ROUTE_PATTERN
            )
        }
        composeRule.waitForIdle()

        // 1st hold of pastDay -> enters Day Edit Mode
        openDrawerAndNavigateTo(EnglishStrings.labelMonthly, globalUiState)
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("monthly_day_$pastDay").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("monthly_day_$pastDay").performTouchInput { longClick() }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("day_edit_mode_banner").fetchSemanticsNodes().isNotEmpty()
        }

        // Open drawer while in Day Edit Mode, press Back -> closes ONLY drawer, keeps Day Edit Mode active!
        composeRule.onNodeWithContentDescription(EnglishStrings.labelOpenDrawer).performClick()
        composeRule.waitUntil(3_000) { globalUiState.isOverlayOpen }
        composeRule.waitForIdle()
        pressSystemBack()
        composeRule.waitUntil(3_000) { !globalUiState.isOverlayOpen }
        composeRule.onNodeWithTag("day_edit_mode_banner").assertIsDisplayed()

        // Press Back again -> exits Day Edit Mode and stays on Timeline!
        pressSystemBack()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_edit_mode_banner").assertDoesNotExist()
        composeRule.onNodeWithTag("main_timeline_record_list").assertIsDisplayed()

        // 2nd intentional hold of the SAME pastDay from Monthly -> MUST enter Day Edit Mode again!
        openDrawerAndNavigateTo(EnglishStrings.labelMonthly, globalUiState)
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("monthly_day_$pastDay").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("monthly_day_$pastDay").performTouchInput { longClick() }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("day_edit_mode_banner").fetchSemanticsNodes().isNotEmpty()
        }

        // Cancel -> Settings -> Back -> straight to Timeline with NO zombie edit mode or stale Monthly stack!
        composeRule.onNodeWithTag("exit_day_edit_mode_button").performClick()
        composeRule.waitForIdle()
        openDrawerAndNavigateTo(EnglishStrings.labelSettings, globalUiState)
        pressSystemBack()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("main_timeline_record_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("day_edit_mode_banner").assertDoesNotExist()

        // Creating a new exercise while on Timeline(targetDate=pastDay) must NOT resurrect Day Edit Mode
        runDb { container.exerciseService.createExercise("Deadlift") }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_edit_mode_banner").assertDoesNotExist()
        val pastHeaderMatcher = hasTestTag("date_header_$pastDay") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.onNode(pastHeaderMatcher).assertDoesNotExist()
    }

    @Test
    fun monthlyHoldDay_cancelEditMode_openWorkoutEditor_pressBack_doesNotResurrectEditMode() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val pastDay = if (today.dayOfMonth > 1) today.minusDays(1) else today
        runDb { container.exerciseService.createExercise("Squat") }

        lateinit var globalUiState: GlobalUiState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            FitnezApp(
                container = container,
                globalUiState = globalUiState,
                initialRoute = AppPage.TIMELINE_ROUTE_PATTERN
            )
        }
        composeRule.waitForIdle()

        // Hold pastDay on Monthly -> enters Day Edit Mode -> cancel
        openDrawerAndNavigateTo(EnglishStrings.labelMonthly, globalUiState)
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("monthly_day_$pastDay").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("monthly_day_$pastDay").performTouchInput { longClick() }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("day_edit_mode_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("exit_day_edit_mode_button").performClick()
        composeRule.waitForIdle()

        // Open Workout Editor via exercise selector dialog -> hit Back -> Timeline MUST stay out of edit mode!
        composeRule.onNodeWithTag("exercise_selector_button").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(hasText(EnglishStrings.labelWorkout) and hasClickAction())
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText(EnglishStrings.labelWorkout) and hasClickAction()).performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("tutorial_help_button_workout").fetchSemanticsNodes().isNotEmpty()
        }

        pressSystemBack()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("main_timeline_record_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("day_edit_mode_banner").assertDoesNotExist()
    }

    @Test
    fun openingSidePanel_keepsScreenSnackbarAtBottomInsteadOfJumpingToTop() {
        lateinit var globalUiState: GlobalUiState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            FitnezApp(
                container = container,
                globalUiState = globalUiState,
                initialRoute = AppPage.TIMELINE_ROUTE_PATTERN
            )
        }
        composeRule.waitForIdle()

        // Trigger a regular screen snackbar (e.g. Record deleted)
        composeRule.runOnUiThread {
            globalUiState.showSnackbar(EnglishStrings.labelRecordDeleted)
        }
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(hasText(EnglishStrings.labelRecordDeleted)).fetchSemanticsNodes().isNotEmpty()
        }
        val beforeTop = composeRule.onNode(hasText(EnglishStrings.labelRecordDeleted)).getUnclippedBoundsInRoot().top

        // Open side panel -> snackbar MUST stay at the exact same Y (side panel slides on top, no jump to top!)
        composeRule.onNodeWithContentDescription(EnglishStrings.labelOpenDrawer).performClick()
        composeRule.waitUntil(3_000) { globalUiState.isOverlayOpen }
        composeRule.waitForIdle()

        val afterTop = composeRule.onNode(hasText(EnglishStrings.labelRecordDeleted)).getUnclippedBoundsInRoot().top
        assertTrue(
            "Screen snackbar must NOT jump to the top when opening side panel (before=$beforeTop, after=$afterTop)",
            kotlin.math.abs((afterTop - beforeTop).value) <= 2f
        )
    }
}
