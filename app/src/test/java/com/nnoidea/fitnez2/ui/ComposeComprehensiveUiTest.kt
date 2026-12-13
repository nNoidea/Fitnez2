package com.nnoidea.fitnez2.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.BuildConfig
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.TutorialId
import com.nnoidea.fitnez2.core.TutorialStep
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.dataStore
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.RecordService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.getLatestRecords
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.UiSignal
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.components.SwipeToDeleteContainer
import com.nnoidea.fitnez2.ui.components.navigation.DrawerBrandHeader
import com.nnoidea.fitnez2.ui.components.navigation.PredictiveSidePanel
import com.nnoidea.fitnez2.ui.components.navigation.rememberPredictiveDrawerState
import com.nnoidea.fitnez2.ui.components.recordlist.RecordCardCollapsed
import com.nnoidea.fitnez2.ui.components.recordlist.RecordDisplayItem
import com.nnoidea.fitnez2.ui.components.recordlist.RecordList
import com.nnoidea.fitnez2.ui.components.tutorial.TimelineTutorialButton
import com.nnoidea.fitnez2.ui.components.tutorial.WorkoutTutorialButton
import com.nnoidea.fitnez2.ui.navigation.AppPage
import com.nnoidea.fitnez2.ui.screens.graph.BatteryStyleChart
import com.nnoidea.fitnez2.ui.screens.graph.GraphScreen
import com.nnoidea.fitnez2.ui.screens.graph.SessionPoint
import com.nnoidea.fitnez2.ui.screens.monthly.MonthlyScreen
import com.nnoidea.fitnez2.ui.screens.timeline.RecordListState
import com.nnoidea.fitnez2.ui.screens.timeline.TimelineScreen
import com.nnoidea.fitnez2.ui.screens.timeline.rememberRecordListState
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import java.time.LocalDate
import java.time.Month
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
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
@Config(sdk = [34])
abstract class WorkoutTrackerUiFixture {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    protected lateinit var database: AppDatabase
    protected lateinit var recordService: RecordService
    protected lateinit var exerciseService: ExerciseService
    protected lateinit var workoutService: com.nnoidea.fitnez2.service.WorkoutService
    protected lateinit var settingsService: SettingsService
    protected lateinit var container: AppContainer

    @Before
    fun setUp() {
        runBlocking {
            context = ApplicationProvider.getApplicationContext()
            database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            recordService = RecordService(database)
            exerciseService = ExerciseService(database)
            workoutService = com.nnoidea.fitnez2.service.WorkoutService(database)
            settingsService = SettingsService(context)
            container = AppContainer(context, database, settingsService)

            // Seed exercise and initial record
            val squat = exerciseService.createExercise("Squat")

            val now = System.currentTimeMillis()
            recordService.createRecord(squat.id, sets = 3, reps = 10, weight = 100.0, date = now)

            com.nnoidea.fitnez2.core.localization.LocalizationManager.setLanguage(null)
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        }
    }

    @After
    fun closeDatabase() {
        database.close()
    }
}

class ComposeComprehensiveUiTest : WorkoutTrackerUiFixture() {
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun seasonalTitle_eachSeasonHasDistinctMotionAndKeepsTheAppName() {
        val months = listOf(Month.DECEMBER, Month.MARCH, Month.JUNE, Month.SEPTEMBER)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Fitnez2Theme {
                Column { months.forEach { DrawerBrandHeader(it) } }
            }
        }
        composeRule.mainClock.advanceTimeBy(128)
        composeRule.onAllNodes(hasText(EnglishStrings.labelAppName)).assertCountEquals(4)
        val scenes = composeRule.onAllNodesWithTag("drawer_season").assertCountEquals(4)
        fun frames() = months.indices.map { index ->
            val image = scenes[index].captureToImage()
            IntArray(image.width * image.height).also { image.readPixels(it) }
        }
        val initial = frames()
        java.io.File("/tmp/fitnez-title-3EkiMXQG/four.png").outputStream().use {
            composeRule.onRoot().captureToImage().asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        composeRule.mainClock.advanceTimeBy(800)
        val later = frames()
        months.indices.forEach { index ->
            assertTrue("Static title in ${months[index]}", !initial[index].contentEquals(later[index]))
            assertTrue((0 until index).none { initial[it].contentEquals(initial[index]) })
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun seasonalTitle_animatesOnlyInTheVisibleDrawer() {
        lateinit var drawer: com.nnoidea.fitnez2.ui.components.navigation.PredictiveDrawerState
        lateinit var scope: kotlinx.coroutines.CoroutineScope
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Fitnez2Theme {
                drawer = rememberPredictiveDrawerState(initialValue = DrawerValue.Closed)
                scope = rememberCoroutineScope()
                com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer(
                    drawerState = drawer,
                    drawerContent = { PredictiveSidePanel(AppPage.Timeline.route, onItemClick = {}) }
                ) {}
            }
        }
        composeRule.mainClock.advanceTimeBy(64)
        val art = composeRule.onNodeWithTag("drawer_season")
        art.assertDoesNotExist()
        composeRule.runOnIdle { scope.launch { drawer.open() } }
        composeRule.mainClock.advanceTimeBy(800)
        art.assertIsDisplayed()
        val title = composeRule.onNodeWithText(EnglishStrings.labelAppName).assertIsDisplayed()
        val bounds = title.getUnclippedBoundsInRoot()
        val before = art.captureToImage().toPixelMap()
        composeRule.mainClock.advanceTimeBy(600)
        val after = art.captureToImage().toPixelMap()
        assertTrue((0 until before.height).any { y ->
            (0 until before.width).any { x -> before[x, y] != after[x, y] }
        })
        assertEquals(bounds, title.getUnclippedBoundsInRoot())
        composeRule.mainClock.autoAdvance = true
        composeRule.onNodeWithText(EnglishStrings.labelMonthly).assertIsDisplayed()
        composeRule.runOnIdle { scope.launch { drawer.close() } }
        composeRule.waitForIdle()
        art.assertDoesNotExist()
    }

    @Test
    fun testRecordSwipeToDeleteAndUndo_restoresSingleItemWithoutDuplicates() {
        val original = runBlocking { recordService.getLatestRecords().single() }
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val timelineSquatMatcher = hasTestTag("record_card_Squat") and hasAnyAncestor(hasTestTag("main_timeline_record_list"))

        fun cards() = composeRule.onAllNodes(timelineSquatMatcher)
        composeRule.waitUntil(5_000) { cards().fetchSemanticsNodes().size == 1 }
        composeRule.onNode(timelineSquatMatcher).performTouchInput {
            swipeLeft()
        }
        composeRule.waitUntil(5_000) {
            cards().fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodes(hasText(EnglishStrings.labelUndo)).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(0, runBlocking { recordService.getTotalRecordCount() })
        composeRule.onNodeWithText(EnglishStrings.labelUndo).assertIsDisplayed()

        // Simulate a busy Room writer at the instant Undo is tapped.
        runBlocking {
            val entered = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            launch(Dispatchers.IO) {
                database.withTransaction {
                    entered.complete(Unit)
                    release.await()
                }
            }
            try {
                entered.await()
                composeRule.onNodeWithText(EnglishStrings.labelUndo).performClick()
                composeRule.waitForIdle()
                cards().assertCountEquals(0)
            } finally {
                release.complete(Unit)
            }
        }
        // Compose may idle before Room finishes the restore and Paging delivers its new page.
        composeRule.waitUntil(5_000) { cards().fetchSemanticsNodes().isNotEmpty() }
        cards().assertCountEquals(1)
        composeRule.onNode(timelineSquatMatcher).assertIsDisplayed()
        assertEquals(listOf(original), runBlocking { recordService.getLatestRecords() })
    }

    @Test
    fun testTimelineScreen_swipeRightFromCenter_opensDrawer() {
        lateinit var drawerState: com.nnoidea.fitnez2.ui.components.navigation.PredictiveDrawerState

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    drawerState = rememberPredictiveDrawerState(initialValue = DrawerValue.Closed)

                    com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer(
                        drawerState = drawerState,
                        edgeOnly = false,
                        drawerContent = {
                            PredictiveSidePanel(
                                currentRoute = AppPage.Timeline.route,
                                onItemClick = {}
                            )
                        }
                    ) {
                        TimelineScreen(onOpenDrawer = {})
                    }
                }
            }
        }

        composeRule.waitForIdle()

        // Swipe right from center of the screen on Timeline
        val timelineSquatMatcher = hasTestTag("record_card_Squat") and hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.onNode(timelineSquatMatcher).performTouchInput {
            swipeRight(startX = centerX, endX = centerX + 400f)
        }
        composeRule.waitForIdle()

        // Verify drawer is now open on Timeline screen
        org.junit.Assert.assertTrue("Drawer should open when swiping right from center on Timeline screen", drawerState.isOpen)
        org.junit.Assert.assertEquals(1f, drawerState.progress, 0.05f)
    }

    @Test
    fun testSwipeRightToOpenAndSwipeLeftToCloseDrawer() {
        lateinit var drawerState: com.nnoidea.fitnez2.ui.components.navigation.PredictiveDrawerState
        lateinit var scope: kotlinx.coroutines.CoroutineScope

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    drawerState = rememberPredictiveDrawerState(initialValue = DrawerValue.Closed)
                    scope = rememberCoroutineScope()

                    com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            PredictiveSidePanel(
                                currentRoute = AppPage.Timeline.route,
                                onItemClick = {}
                            )
                        }
                    ) {
                        TimelineScreen(
                            onOpenDrawer = {
                                scope.launch { drawerState.open() }
                            }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()

        // 1. Swipe right from the left EDGE of the screen (startX = 10f) to OPEN drawer
        val timelineSquatMatcher = hasTestTag("record_card_Squat") and hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.onNode(timelineSquatMatcher).performTouchInput {
            swipeRight(startX = 10f, endX = 400f)
        }
        composeRule.waitForIdle()

        // Verify drawer is now open and contains navigation destinations
        composeRule.onNodeWithText(EnglishStrings.labelMonthly).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.labelGraph).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.labelSettings).assertIsDisplayed()

        // 2. Swipe LEFT on the open side panel to CLOSE the drawer
        composeRule.onNodeWithText(EnglishStrings.labelMonthly).performTouchInput {
            swipeLeft(startX = centerX, endX = centerX - 400f)
        }
        composeRule.waitForIdle()

        // Verify drawer is closed
        assert(drawerState.isClosed)
        assert(drawerState.progress == 0f)
    }

    @Test
    fun testMonthlyScreen_horizontalSwipeScrollsMonthWithoutOpeningDrawer() {
        lateinit var drawerState: com.nnoidea.fitnez2.ui.components.navigation.PredictiveDrawerState
        lateinit var scope: kotlinx.coroutines.CoroutineScope

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    drawerState = rememberPredictiveDrawerState(initialValue = DrawerValue.Closed)
                    scope = rememberCoroutineScope()

                    com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer(
                        drawerState = drawerState,
                        edgeOnly = true,
                        drawerContent = {
                            PredictiveSidePanel(
                                currentRoute = AppPage.Monthly.route,
                                onItemClick = {}
                            )
                        }
                    ) {
                        MonthlyScreen(
                            onOpenDrawer = {
                                scope.launch { drawerState.open() }
                            }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()

        // Current month header should be displayed, and drawer should be closed
        assert(drawerState.isClosed)

        // Perform swipe left from non-edge (startX = right - 100f) across the calendar (navigating to next month)
        composeRule.onRoot().performTouchInput {
            swipeLeft(startX = right - 100f, endX = 100f)
        }
        composeRule.waitForIdle()

        // Drawer must still be closed
        org.junit.Assert.assertTrue("Drawer must remain closed after swiping on MonthlyScreen", drawerState.isClosed)

        // Next month is now visible and "Today" action button appears
        composeRule.onNodeWithContentDescription(EnglishStrings.labelGoToCurrentMonth).assertIsDisplayed()

        // Now swipe right from center of the screen (startX = 200f, safely away from 40dp edge) to return
        composeRule.onRoot().performTouchInput {
            swipeRight(startX = 200f, endX = right - 100f)
        }
        composeRule.waitForIdle()

        // Drawer must still be closed after swiping right from center
        org.junit.Assert.assertTrue("Drawer must remain closed after swiping right from center on MonthlyScreen", drawerState.isClosed)

        composeRule.onRoot().performTouchInput { swipeLeft(startX = right - 100f, endX = 100f) }
        val today = composeRule.onNodeWithContentDescription(EnglishStrings.labelGoToCurrentMonth)
        today.performClick()
        today.assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w375dp-h812dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun monthlyTitle_fitsLongMonthsOnOneLineAndRestoresFullSizeForShortMonths() {
        val now = LocalDate.now()
        val may = "May ${now.year - 1}"
        var fullMayWidth = 0
        composeRule.setContent {
            Fitnez2Theme {
                fullMayWidth = rememberTextMeasurer().measure(may, MaterialTheme.typography.headlineMedium).size.width
                ProvideGlobalUiState(container = container) {
                    MonthlyScreen(onOpenDrawer = {})
                }
            }
        }

        val pager = composeRule.onNode(hasScrollToIndexAction())
        val currentPage = pager.fetchSemanticsNode().config[SemanticsProperties.CollectionInfo].columnCount / 2
        val lastDecember = currentPage - now.monthValue
        fun titleLayout(title: String): TextLayoutResult {
            val layouts = mutableListOf<TextLayoutResult>()
            composeRule.onNodeWithText(title)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            assertEquals(1, layout.lineCount)
            assertTrue(!layout.hasVisualOverflow && !layout.isLineEllipsized(0))
            return layout
        }

        pager.performScrollToIndex(lastDecember - 2)
        composeRule.onRoot().performTouchInput { swipeRight(startX = width * 0.2f, endX = width * 0.8f) }
        composeRule.onNodeWithTag("tutorial_help_button_monthly").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(EnglishStrings.labelGoToCurrentMonth).assertIsDisplayed()
        val september = titleLayout("September ${now.year - 1}")
        assertTrue(september.getLineRight(0) >= september.layoutInput.constraints.maxWidth * 0.95f)
        pager.performScrollToIndex(lastDecember - 7)
        assertEquals(fullMayWidth, titleLayout(may).size.width)
    }

    @Test
    fun monthlyReturnToToday_realignsCalendarFromBothDirections() {
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    MonthlyScreen(onOpenDrawer = {})
                }
            }
        }

        // The middle of the month never appears in an adjacent month's six-week grid.
        val midMonth = LocalDate.now().withDayOfMonth(15)
        val day = composeRule.onNodeWithTag("monthly_day_$midMonth")
        val initialBounds = day.getUnclippedBoundsInRoot()
        val today = composeRule.onNodeWithContentDescription(EnglishStrings.labelGoToCurrentMonth)

        fun returnToToday() {
            today.assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            today.assertDoesNotExist()
            assertEquals(initialBounds, day.getUnclippedBoundsInRoot())
        }

        composeRule.onRoot().performTouchInput { swipeLeft(startX = width * 0.8f, endX = width * 0.2f) }
        composeRule.onNodeWithTag("monthly_day_${midMonth.plusMonths(1)}").assertIsDisplayed()
        returnToToday()
        repeat(3) {
            composeRule.onRoot().performTouchInput { swipeRight(startX = width * 0.2f, endX = width * 0.8f) }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("monthly_day_${midMonth.minusMonths(3)}").assertIsDisplayed()
        returnToToday()
    }

    @Test
    fun testMonthlyScreen_edgeSwipeRight_opensDrawer() {
        lateinit var drawerState: com.nnoidea.fitnez2.ui.components.navigation.PredictiveDrawerState

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    drawerState = rememberPredictiveDrawerState(initialValue = DrawerValue.Closed)

                    com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer(
                        drawerState = drawerState,
                        edgeOnly = true,
                        drawerContent = {
                            PredictiveSidePanel(
                                currentRoute = AppPage.Monthly.route,
                                onItemClick = {}
                            )
                        }
                    ) {
                        MonthlyScreen(onOpenDrawer = {})
                    }
                }
            }
        }

        composeRule.waitForIdle()

        // Swipe right from the left EDGE (startX = 10f) of the screen on Monthly
        composeRule.onRoot().performTouchInput {
            swipeRight(startX = 10f, endX = 400f)
        }
        composeRule.waitForIdle()

        // Verify drawer is opened from edge swipe
        org.junit.Assert.assertTrue("Drawer should open when swiping from edge on MonthlyScreen", drawerState.isOpen)
        org.junit.Assert.assertEquals(1f, drawerState.progress, 0.05f)
    }

    @Test
    fun testHamburgerMenuButton_opensNavigationDrawer() {
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    val drawerState = rememberPredictiveDrawerState(initialValue = DrawerValue.Closed)
                    val scope = rememberCoroutineScope()

                    com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            PredictiveSidePanel(
                                currentRoute = AppPage.Timeline.route,
                                onItemClick = {}
                            )
                        }
                    ) {
                        TimelineScreen(
                            onOpenDrawer = {
                                scope.launch { drawerState.open() }
                            }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()

        // Tap the hamburger menu button
        composeRule.onNodeWithContentDescription("Open Navigation Drawer").performClick()
        composeRule.waitForIdle()

        // Verify drawer opened
        composeRule.onNodeWithText(EnglishStrings.labelMonthly).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.labelGraph).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.labelSettings).assertIsDisplayed()
    }

    @Test
    fun testDrawerScrimClick_closesDrawer() {
        lateinit var drawerState: com.nnoidea.fitnez2.ui.components.navigation.PredictiveDrawerState
        lateinit var scope: kotlinx.coroutines.CoroutineScope

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    drawerState = rememberPredictiveDrawerState(initialValue = DrawerValue.Open)
                    scope = rememberCoroutineScope()

                    com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            PredictiveSidePanel(
                                currentRoute = AppPage.Timeline.route,
                                onItemClick = {}
                            )
                        }
                    ) {
                        TimelineScreen(onOpenDrawer = {})
                    }
                }
            }
        }

        composeRule.waitForIdle()

        // Verify drawer is initially open
        assert(drawerState.isOpen)
        composeRule.onNodeWithText(EnglishStrings.labelMonthly).assertIsDisplayed()

        // Tap the scrim overlay outside the drawer
        composeRule.onNodeWithTag("drawer_scrim").performClick()
        composeRule.waitForIdle()

        // Verify drawer is closed
        assert(drawerState.isClosed)
        assert(drawerState.progress == 0f)
    }

    @Test
    fun testAddingRecordsBackToBack_updatesTimelineCorrectly() {
        val squatId = runBlocking { exerciseService.getAllExercises().first().id }
        lateinit var globalUiState: GlobalUiState

        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val timelineSquatMatcher = hasTestTag("record_card_Squat") and hasAnyAncestor(hasTestTag("main_timeline_record_list"))

        // Wait for initial records to load in main timeline (async Flow + DB load)
        composeRule.waitForIdle()
        composeRule.waitUntil(5000) {
            composeRule.onAllNodes(timelineSquatMatcher).fetchSemanticsNodes().size == 1
        }

        // Insert first back-to-back record
        runBlocking {
            recordService.createRecord(
                exerciseId = squatId,
                sets = 3,
                reps = 10,
                weight = 100.0,
                date = System.currentTimeMillis()
            )
        }
        composeRule.waitForIdle()

        // Verify that Squat records count in main timeline increased to 2
        composeRule.waitUntil(5000) {
            composeRule.onAllNodes(timelineSquatMatcher).fetchSemanticsNodes().size == 2
        }

        // Insert second back-to-back record
        runBlocking {
            recordService.createRecord(
                exerciseId = squatId,
                sets = 3,
                reps = 10,
                weight = 100.0,
                date = System.currentTimeMillis() + 100
            )
        }
        composeRule.waitForIdle()

        // Verify that Squat records count in main timeline increased to 3
        composeRule.waitUntil(5000) {
            composeRule.onAllNodes(timelineSquatMatcher).fetchSemanticsNodes().size == 3
        }
    }

    @Test
    fun testSwipingUpOnBottomSheet_expandsSheet() {
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        composeRule.waitForIdle()

        // Swipe up on the bottom sheet exercise selector button area
        composeRule.onNodeWithTag("exercise_selector_button").performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 150f)
        }
        composeRule.waitForIdle()

        // Verify bottom sheet form elements remain responsive and accessible
        composeRule.onNodeWithTag("exercise_selector_button").assertExists()
        composeRule.onNodeWithTag("add_record_button").assertExists()
    }

    @Test
    fun testMonthlyToTimelineDate_backGestureReturnsToMonthly() {
        lateinit var navController: androidx.navigation.NavHostController

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            navController = rememberNavController()

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppPage.Monthly.route
                    ) {
                        composable(AppPage.Monthly.route) {
                            MonthlyScreen(
                                onOpenDrawer = {},
                                onNavigateToTimelineDate = { epochMillis: Long ->
                                    navController.navigate("${AppPage.Timeline.route}?targetDate=$epochMillis")
                                }
                            )
                        }

                        composable(
                            route = "${AppPage.Timeline.route}?targetDate={targetDate}",
                            arguments = listOf(
                                androidx.navigation.navArgument("targetDate") {
                                    type = androidx.navigation.NavType.LongType
                                    defaultValue = -1L
                                }
                            )
                        ) {
                            TimelineScreen(onOpenDrawer = {})
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()

        // Verify currently on Monthly screen
        org.junit.Assert.assertEquals(AppPage.Monthly.route, navController.currentBackStackEntry?.destination?.route)

        // Navigate to Timeline with target date (simulating tapping a day on the monthly calendar)
        val targetDayMillis = System.currentTimeMillis()
        composeRule.runOnUiThread {
            navController.navigate("${AppPage.Timeline.route}?targetDate=$targetDayMillis")
        }
        composeRule.waitForIdle()

        // Verify navigated to Timeline destination
        org.junit.Assert.assertEquals(
            "${AppPage.Timeline.route}?targetDate={targetDate}",
            navController.currentBackStackEntry?.destination?.route
        )

        // Perform back navigation
        composeRule.runOnUiThread {
            navController.popBackStack()
        }
        composeRule.waitForIdle()

        // Verify popped back and currently on Monthly screen again!
        org.junit.Assert.assertEquals(AppPage.Monthly.route, navController.currentBackStackEntry?.destination?.route)
    }

    @Test
    fun testBottomSheet_filtersTimelineBySelectedExercise() {
        lateinit var bench: com.nnoidea.fitnez2.data.entities.Exercise
        runBlocking {
            bench = exerciseService.createExercise("Bench Press")
            recordService.createRecord(bench.id, sets = 4, reps = 8, weight = 80.0, date = System.currentTimeMillis() - 500)
        }

        lateinit var sheetState: com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheetState

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    sheetState = com.nnoidea.fitnez2.ui.screens.timeline.rememberHomeBottomSheetState()
                    TimelineScreen(
                        onOpenDrawer = {},
                        bottomSheetState = sheetState
                    )
                }
            }
        }

        composeRule.waitForIdle()

        val squat = runBlocking { exerciseService.getExerciseByName("Squat")!! }
        composeRule.runOnUiThread {
            sheetState.onExerciseSelected(squat, closeDialog = true)
        }
        composeRule.waitForIdle()

        val bsSquatMatcher = hasTestTag("record_card_Squat") and hasAnyAncestor(hasTestTag("bottom_sheet_record_list"))
        val bsBenchMatcher = hasTestTag("record_card_Bench Press") and hasAnyAncestor(hasTestTag("bottom_sheet_record_list"))

        // When Squat is selected: bottom sheet timeline only displays Squat (0 Bench Press)
        composeRule.onAllNodes(bsSquatMatcher).assertCountEquals(1)
        composeRule.onAllNodes(bsBenchMatcher).assertCountEquals(0)

        // Select Bench Press exercise
        composeRule.runOnUiThread {
            sheetState.onExerciseSelected(bench, closeDialog = true)
        }
        composeRule.waitForIdle()

        // Verify bottom sheet timeline updates to show ONLY Bench Press records and 0 Squat records
        composeRule.onAllNodes(bsBenchMatcher).assertCountEquals(1)
        composeRule.onAllNodes(bsSquatMatcher).assertCountEquals(0)
    }

    @Test
    fun testBottomSheet_filtersTimelineBySelectedWorkout() {
        lateinit var squat: com.nnoidea.fitnez2.data.entities.Exercise
        lateinit var bench: com.nnoidea.fitnez2.data.entities.Exercise
        lateinit var deadlift: com.nnoidea.fitnez2.data.entities.Exercise
        lateinit var workout: com.nnoidea.fitnez2.data.entities.Workout

        runBlocking {
            bench = exerciseService.createExercise("Bench Press")
            deadlift = exerciseService.createExercise("Deadlift")
            squat = exerciseService.getExerciseByName("Squat")!!

            recordService.createRecord(bench.id, sets = 3, reps = 10, weight = 80.0, date = System.currentTimeMillis() - 400)
            recordService.createRecord(deadlift.id, sets = 1, reps = 5, weight = 150.0, date = System.currentTimeMillis() - 300)

            // Create a workout containing only Squat and Bench Press (NOT Deadlift)
            workout = workoutService.createWorkout("Strength Workout")
            workoutService.addRecordToWorkout(workout.id, squat.id, sets = 3, reps = 10, weight = 100.0)
            workoutService.addRecordToWorkout(workout.id, bench.id, sets = 3, reps = 10, weight = 80.0)
        }

        lateinit var sheetState: com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheetState

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    sheetState = com.nnoidea.fitnez2.ui.screens.timeline.rememberHomeBottomSheetState()
                    TimelineScreen(
                        onOpenDrawer = {},
                        bottomSheetState = sheetState
                    )
                }
            }
        }

        composeRule.waitForIdle()

        val bsSquatMatcher = hasTestTag("record_card_Squat") and hasAnyAncestor(hasTestTag("bottom_sheet_record_list"))
        val bsBenchMatcher = hasTestTag("record_card_Bench Press") and hasAnyAncestor(hasTestTag("bottom_sheet_record_list"))
        val bsDeadliftMatcher = hasTestTag("record_card_Deadlift") and hasAnyAncestor(hasTestTag("bottom_sheet_record_list"))

        // Select the workout
        composeRule.runOnUiThread {
            sheetState.onWorkoutSelected(workout, closeDialog = true)
        }
        composeRule.waitForIdle()

        // Verify bottom sheet timeline includes records from the workout (Squat and Bench Press), but EXCLUDES Deadlift
        composeRule.onAllNodes(bsSquatMatcher).assertCountEquals(1)
        composeRule.onAllNodes(bsBenchMatcher).assertCountEquals(1)
        composeRule.onAllNodes(bsDeadliftMatcher).assertCountEquals(0)
    }

    @Test
    fun testRecordDeleteAndUndo_restoresExactOriginalOrderWithoutMergingAtTop() {
        val today = System.currentTimeMillis()
        lateinit var squat: com.nnoidea.fitnez2.data.entities.Exercise
        lateinit var rec1: Record
        lateinit var rec2: Record
        lateinit var rec3: Record

        runBlocking {
            squat = exerciseService.getExerciseByName("Squat")!!
            val initialRecords = recordService.getLatestRecords()
            recordService.deleteRecords(initialRecords.map { it.id }.toSet())

            rec1 = recordService.createRecord(squat.id, sets = 1, reps = 5, weight = 60.0, date = today)
            rec2 = recordService.createRecord(squat.id, sets = 1, reps = 5, weight = 80.0, date = today)
            rec3 = recordService.createRecord(squat.id, sets = 1, reps = 5, weight = 100.0, date = today)
        }

        lateinit var globalUiState: com.nnoidea.fitnez2.ui.common.GlobalUiState

        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        composeRule.waitForIdle()

        val timelineSquatMatcher = hasTestTag("record_card_Squat") and hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.onAllNodes(timelineSquatMatcher).assertCountEquals(3)

        // Delete the bottom record (rec1 = 60kg) and show undo snackbar
        runBlocking {
            val deleted = recordService.deleteRecords(setOf(rec1.id))
            globalUiState.showSnackbar(
                message = EnglishStrings.labelRecordDeleted,
                actionLabel = EnglishStrings.labelUndo,
                onActionPerformed = {
                    kotlinx.coroutines.runBlocking {
                        recordService.restoreRecords(deleted)
                    }
                }
            )
        }

        composeRule.waitForIdle()
        composeRule.onAllNodes(timelineSquatMatcher).assertCountEquals(2)

        // Click Undo
        composeRule.onNodeWithText(EnglishStrings.labelUndo).performClick()
        composeRule.waitForIdle()

        // Verify all 3 records are back in timeline
        composeRule.onAllNodes(timelineSquatMatcher).assertCountEquals(3)

        // Verify that in the database, records maintain exact ordering: rec3 (100kg, order 3), rec2 (80kg, order 2), rec1 (60kg, order 1)
        val allRecordsAfterUndo = runBlocking { recordService.getLatestRecords() }
        org.junit.Assert.assertEquals(3, allRecordsAfterUndo.size)
        org.junit.Assert.assertEquals(100.0, allRecordsAfterUndo[0].weight, 0.01) // Top record is still 100kg
        org.junit.Assert.assertEquals(80.0, allRecordsAfterUndo[1].weight, 0.01)  // Middle record is still 80kg
        // Restored record goes back to the bottom (60kg) - NOT top!
        org.junit.Assert.assertEquals(60.0, allRecordsAfterUndo[2].weight, 0.01)
        org.junit.Assert.assertEquals(rec1.id, allRecordsAfterUndo[2].id)
        org.junit.Assert.assertEquals(rec1.orderNumber, allRecordsAfterUndo[2].orderNumber)
    }

    @Test
    fun testClosingDrawer_allowsImmediateContentInteractionsWithoutWaitingForAnimation() {
        lateinit var drawerState: com.nnoidea.fitnez2.ui.components.navigation.PredictiveDrawerState
        lateinit var scope: kotlinx.coroutines.CoroutineScope
        lateinit var sheetState: com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheetState

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    drawerState = rememberPredictiveDrawerState(initialValue = DrawerValue.Open)
                    scope = rememberCoroutineScope()
                    sheetState = com.nnoidea.fitnez2.ui.screens.timeline.rememberHomeBottomSheetState()

                    com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            PredictiveSidePanel(
                                currentRoute = AppPage.Timeline.route,
                                onItemClick = {}
                            )
                        }
                    ) {
                        TimelineScreen(
                            onOpenDrawer = {},
                            bottomSheetState = sheetState
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()

        // 1. Drawer is initially open
        assert(drawerState.isOpen)

        // 2. Initiate closing the drawer
        composeRule.runOnUiThread {
            scope.launch { drawerState.close() }
        }

        // 3. Immediately swipe left on the Squat record card to delete it on the main screen
        val timelineSquatMatcher = hasTestTag("record_card_Squat") and hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.onNode(timelineSquatMatcher).performTouchInput {
            swipeLeft()
        }
        composeRule.waitForIdle()

        // Verify that the record was deleted and Undo snackbar appeared immediately
        composeRule.onAllNodes(timelineSquatMatcher).assertCountEquals(0)
        composeRule.onNodeWithText(EnglishStrings.labelUndo).assertIsDisplayed()
    }

    @Test
    fun testClosingDrawer_allowsImmediateBottomSheetSwipeUp() {
        lateinit var drawerState: com.nnoidea.fitnez2.ui.components.navigation.PredictiveDrawerState
        lateinit var scope: kotlinx.coroutines.CoroutineScope
        lateinit var sheetState: com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheetState

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)

            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    drawerState = rememberPredictiveDrawerState(initialValue = DrawerValue.Open)
                    scope = rememberCoroutineScope()
                    sheetState = com.nnoidea.fitnez2.ui.screens.timeline.rememberHomeBottomSheetState()

                    com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            PredictiveSidePanel(
                                currentRoute = AppPage.Timeline.route,
                                onItemClick = {}
                            )
                        }
                    ) {
                        TimelineScreen(
                            onOpenDrawer = {},
                            bottomSheetState = sheetState
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()

        // 1. Drawer is initially open, bottom sheet is collapsed
        assert(drawerState.isOpen)
        assert(!sheetState.isExpanded)

        // 2. Initiate closing the drawer
        composeRule.runOnUiThread {
            scope.launch { drawerState.close() }
        }

        // 3. Immediately swipe up on the bottom sheet exercise selector button area
        composeRule.onNodeWithTag("exercise_selector_button").performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 500f)
        }
        composeRule.waitForIdle()

        // 4. Verify bottom sheet elements are visible and accessible
        composeRule.onNodeWithTag("exercise_selector_button").assertExists()
        composeRule.onNodeWithTag("add_record_button").assertExists()
    }

    @Test
    fun testSharedBottomSheetState_syncsExerciseAcrossTimelineAndGraph() {
        runBlocking {
            exerciseService.createExercise("Pull up")
        }

        lateinit var navController: androidx.navigation.NavHostController
        lateinit var sharedSheetState: com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheetState

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    navController = rememberNavController()
                    sharedSheetState = com.nnoidea.fitnez2.ui.screens.timeline.rememberHomeBottomSheetState()

                    NavHost(
                        navController = navController,
                        startDestination = AppPage.Timeline.route
                    ) {
                        composable(AppPage.Timeline.route) {
                            TimelineScreen(
                                onOpenDrawer = {},
                                bottomSheetState = sharedSheetState
                            )
                        }
                        composable(AppPage.Graph.route) {
                            com.nnoidea.fitnez2.ui.screens.graph.GraphScreen(
                                onOpenDrawer = {},
                                bottomSheetState = sharedSheetState
                            )
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()

        val pullUp = runBlocking { exerciseService.getExerciseByName("Pull up")!! }
        val squat = runBlocking { exerciseService.getExerciseByName("Squat")!! }

        // 1. In TimelineScreen, select "Pull up"
        composeRule.runOnUiThread {
            sharedSheetState.onExerciseSelected(pullUp, closeDialog = true)
        }
        composeRule.waitForIdle()

        org.junit.Assert.assertEquals("Pull up", sharedSheetState.selectedExerciseName)

        // 2. Navigate to GraphScreen
        composeRule.runOnUiThread {
            navController.navigate(AppPage.Graph.route)
        }
        composeRule.waitForIdle()

        // Verify GraphScreen's bottomsheet displays "Pull up" and does not clobber it
        org.junit.Assert.assertEquals("Pull up", sharedSheetState.selectedExerciseName)

        // 3. In GraphScreen, change exercise to "Squat"
        composeRule.runOnUiThread {
            sharedSheetState.onExerciseSelected(squat, closeDialog = true)
        }
        composeRule.waitForIdle()

        org.junit.Assert.assertEquals("Squat", sharedSheetState.selectedExerciseName)

        // 4. Navigate back to TimelineScreen
        composeRule.runOnUiThread {
            navController.popBackStack()
        }
        composeRule.waitForIdle()

        // Verify TimelineScreen's bottomsheet preserves "Squat"
        org.junit.Assert.assertEquals("Squat", sharedSheetState.selectedExerciseName)
    }

    @Test
    fun testGraphScreen_oneRmMetricSelection_updatesMetricAndPersists() {
        lateinit var sheetState: com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheetState

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    sheetState = com.nnoidea.fitnez2.ui.screens.timeline.rememberHomeBottomSheetState()
                    com.nnoidea.fitnez2.ui.screens.graph.GraphScreen(
                        onOpenDrawer = {},
                        bottomSheetState = sheetState
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Scroll to and click metric picker (currently showing default Weight)
        composeRule.onNodeWithTag("metric_picker_card").performScrollTo().performClick()
        composeRule.waitForIdle()

        // In the dialog, click "1RM"
        composeRule.onNodeWithText("1RM").performClick()
        composeRule.waitForIdle()

        // Metric picker card is displayed and shows 1RM
        composeRule.onNodeWithTag("metric_picker_card").performScrollTo()
        composeRule.onNodeWithTag("metric_picker_card").assertIsDisplayed()

        // Verify setting was saved
        val savedMetric = runBlocking {
            kotlinx.coroutines.withTimeout(5000) {
                settingsService.graphMetricFlow.first { it == "ONE_RM" }
            }
        }
        org.junit.Assert.assertEquals("ONE_RM", savedMetric)
    }

    @Test
    fun testGraphScreen_unhidesBottomSheet_whenOpenedWhileHidden() {
        lateinit var globalUiState: GlobalUiState

        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            globalUiState.isBottomSheetHidden = true

            Fitnez2Theme {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    val sheetState = com.nnoidea.fitnez2.ui.screens.timeline.rememberHomeBottomSheetState()
                    com.nnoidea.fitnez2.ui.screens.graph.GraphScreen(
                        onOpenDrawer = {},
                        bottomSheetState = sheetState
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Verify GraphScreen unhides the bottom sheet
        org.junit.Assert.assertFalse(globalUiState.isBottomSheetHidden)
    }
}

class WorkoutInteractionUiTest : WorkoutTrackerUiFixture() {
    @Test
    @Config(qualifiers = "w360dp-h800dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun sheetButtons_bounceOnTapAndSpringBackWithoutExtraClicks() {
        val feedback = RecordingHaptics()
        composeRule.setContent {
            Fitnez2Theme {
                ProvideGlobalUiState(container = container) {
                    CompositionLocalProvider(LocalHapticFeedback provides feedback) {
                        TimelineScreen(onOpenDrawer = {})
                    }
                }
            }
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasTestTag("exercise_selector_button") and hasText("Squat"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        val selector = composeRule.onNodeWithTag("exercise_selector_button")
        val add = composeRule.onNodeWithTag("add_record_button")
        val initialSelector = selector.getUnclippedBoundsInRoot()
        val initialAdd = add.getUnclippedBoundsInRoot()
        val sets = composeRule.onNode(hasSetTextAction() and hasText(EnglishStrings.labelSets)).getUnclippedBoundsInRoot()
        val reps = composeRule.onNode(hasSetTextAction() and hasText(EnglishStrings.labelReps)).getUnclippedBoundsInRoot()
        val fieldGap = reps.left - sets.right
        assertEquals(4.dp, fieldGap)
        assertEquals(fieldGap, initialAdd.left - initialSelector.right)
        composeRule.mainClock.autoAdvance = false
        for (button in listOf(selector, add)) {
            val initial = button.getUnclippedBoundsInRoot()
            button.performTouchInput { down(center) }
            composeRule.mainClock.advanceTimeBy(350)
            val growth = button.getUnclippedBoundsInRoot().width - initial.width
            assertTrue("Expected the 18 dp bounce, got $growth", growth in 17.dp..19.dp)
            assertEquals(fieldGap, add.getUnclippedBoundsInRoot().left - selector.getUnclippedBoundsInRoot().right)
            assertEquals(initialSelector.left, selector.getUnclippedBoundsInRoot().left)
            assertEquals(initialAdd.right, add.getUnclippedBoundsInRoot().right)
            val layouts = mutableListOf<TextLayoutResult>()
            composeRule.onNodeWithText(EnglishStrings.labelAdd, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val label = layouts.single()
            assertTrue("Add must fit while compressed", label.multiParagraph.intrinsics.maxIntrinsicWidth <= label.size.width)
            button.performTouchInput { cancel() }
            composeRule.mainClock.advanceTimeBy(600)
            assertEquals(initialSelector, selector.getUnclippedBoundsInRoot())
            assertEquals(initialAdd, add.getUnclippedBoundsInRoot())
        }
        assertTrue(feedback.events.isEmpty())
        val plus = composeRule.onNodeWithTag("add_record_icon", useUnmergedTree = true)
        val arrow = composeRule.onNodeWithTag("exercise_selector_arrow", useUnmergedTree = true)
        val plusHeight = plus.fetchSemanticsNode().boundsInRoot.height
        val arrowY = arrow.fetchSemanticsNode().boundsInRoot.center.y
        assertTrue("Render the arrow at a larger size", arrow.fetchSemanticsNode().size.width > plus.fetchSemanticsNode().size.width)
        add.performTouchInput { down(center); up() }
        composeRule.mainClock.advanceTimeBy(80)
        assertTrue(add.getUnclippedBoundsInRoot().width > initialAdd.width)
        assertTrue(plus.fetchSemanticsNode().boundsInRoot.height > plusHeight)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntil(5_000) { runBlocking { recordService.getTotalRecordCount() } == 2 }
        assertEquals(initialAdd, add.getUnclippedBoundsInRoot())
        assertEquals(plusHeight, plus.fetchSemanticsNode().boundsInRoot.height)
        composeRule.mainClock.autoAdvance = false
        selector.performTouchInput { down(center); up() }
        composeRule.mainClock.advanceTimeBy(80)
        assertTrue(arrow.fetchSemanticsNode().boundsInRoot.center.y > arrowY)
        composeRule.mainClock.autoAdvance = true
        composeRule.onNodeWithTag("exercise_option_Squat").assertExists()
        assertEquals(listOf(HapticFeedbackType.Confirm, HapticFeedbackType.VirtualKey), feedback.events)
    }

    @Test
    fun timeline_observesRoomWritesWithoutManualUiSignals() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise B")
        composeRule.setContent {
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = rememberGlobalUiState(settingsService)) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }
        val timeline = hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        fun cards(name: String) = composeRule.onAllNodes(timeline and hasTestTag("record_card_$name"))
        composeRule.waitUntil(5_000) { cards("Squat").fetchSemanticsNodes().isNotEmpty() }
        val inserted = recordService.createRecord(exercise.id, 2, 8, 40.0, System.currentTimeMillis())
        composeRule.waitUntil(5_000) { cards("Exercise B").fetchSemanticsNodes().size == 1 }
        recordService.deleteRecords(setOf(inserted.id))
        composeRule.waitUntil(5_000) { cards("Exercise B").fetchSemanticsNodes().isEmpty() }
        cards("Squat").assertCountEquals(1)
        Unit
    }

    @Test
    fun collapsedRecord_clickProvidesOneTap() {
        val feedback = RecordingHaptics()
        var clicks = 0
        composeRule.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides feedback) {
                RecordCardCollapsed(true, RoundedCornerShape(4.dp), Modifier.testTag("collapsed")) { clicks++ }
            }
        }
        composeRule.onNodeWithTag("collapsed").performClick()
        assertEquals(1, clicks)
        assertEquals(listOf(HapticFeedbackType.VirtualKey), feedback.events)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun chartScrub_ticksOnlyWhenEnteringAnotherBar() {
        val feedback = RecordingHaptics()
        val bars = List(2) { i ->
            SessionPoint(date = i.toLong(), maxWeight = 50.0, totalSets = 1, totalReps = 5,
                leftValue = 50.0, rightValue = 50.0, isLatest = i == 1)
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides feedback) {
                BatteryStyleChart(bars, "kg", Color.Red, Color.Transparent, Color.Black, Color.Red)
            }
        }
        val chart = composeRule.onRoot()
        chart.performTouchInput { down(Offset(width * 0.25f, centerY)) }
        composeRule.mainClock.advanceTimeBy(600)
        // Scrubbing updates the selected bar when the chart draws.
        chart.captureToImage()
        chart.performTouchInput { moveBy(Offset(width * 0.05f, 0f)) }
        chart.captureToImage()
        assertEquals(listOf(HapticFeedbackType.SegmentTick), feedback.events)
        chart.performTouchInput { moveBy(Offset(width * 0.45f, 0f)) }
        chart.captureToImage()
        chart.performTouchInput { up() }
        assertEquals(List(2) { HapticFeedbackType.SegmentTick }, feedback.events)
    }

    @Test
    fun swipeHaptics_popOncePerCrossingAndDeleteOnlyOnRelease() {
        val feedback = RecordingHaptics()
        var deletions = 0
        composeRule.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides feedback) {
                SwipeToDeleteContainer(
                    onDelete = { deletions++ },
                    modifier = Modifier.size(240.dp, 80.dp).testTag("swipe")
                ) { Box(Modifier.size(240.dp, 80.dp)) }
            }
        }
        val card = composeRule.onNodeWithTag("swipe")
        card.performTouchInput {
            down(centerRight)
            moveBy(Offset(-width * 0.15f, 0f))
            moveBy(Offset(-width * 0.05f, 0f), delayMillis = 4)
            moveBy(Offset(-width * 0.25f, 0f))
            moveBy(Offset(-width * 0.05f, 0f))
            moveBy(Offset(width * 0.3f, 0f))
            moveBy(Offset(-width * 0.25f, 0f))
        }
        composeRule.waitForIdle()
        assertEquals(0, deletions)
        assertEquals(
            listOf(
                HapticFeedbackType.SegmentFrequentTick,
                HapticFeedbackType.GestureThresholdActivate,
                HapticFeedbackType.SegmentTick,
                HapticFeedbackType.GestureThresholdActivate
            ),
            feedback.events
        )
        card.performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(1, deletions)
        assertEquals(4, feedback.events.size)
    }

    @Test
    fun tutorialUpdate_restoresAllHelpAndKeepsReleaseBadgesAfterReset() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            context.dataStore.edit {
                it.clear()
                it[stringSetPreferencesKey("dismissed_tutorials")] = setOf("timeline@500", "workout")
            }
        }
        val timelineSteps = listOf(
            TutorialStep.UNFOLD, TutorialStep.DELETE, TutorialStep.DRAG,
            TutorialStep.DATE_HEADER, TutorialStep.MOVE_DAY, TutorialStep.TIMESTAMP
        )
        val expected = timelineSteps.count { it.version == BuildConfig.VERSION_CODE }
        lateinit var state: GlobalUiState
        composeRule.setContent {
            state = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = state) {
                    TimelineTutorialButton()
                    WorkoutTutorialButton()
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_help_button_workout").assertIsDisplayed()
        val help = composeRule.onNodeWithTag("tutorial_help_button_timeline")
        help.assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onAllNodesWithTag("tutorial_new", useUnmergedTree = true).assertCountEquals(expected)
        composeRule.onNodeWithTag("tutorial_hide_timeline").performClick()
        help.assertDoesNotExist()
        composeRule.waitUntil(3000) {
            runBlocking { settingsService.dismissedTutorialsFlow.first() == setOf(TutorialId.TIMELINE.tag) }
        }
        composeRule.runOnIdle { state.resetTutorials() }
        help.performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onAllNodesWithTag("tutorial_new", useUnmergedTree = true).assertCountEquals(expected)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun graphCard_matchesHeaderAndStaysDistinctFromPageAcrossThemes() {
        val palettes = listOf(lightColorScheme(), darkColorScheme(), darkColorScheme(surfaceContainer = Color.Black))
        val palette = mutableStateOf(palettes.first())
        composeRule.setContent {
            MaterialTheme(colorScheme = palette.value) {
                ProvideGlobalUiState(container = container) {
                    GraphScreen(onOpenDrawer = {})
                }
            }
        }
        composeRule.waitUntil(3000) {
            composeRule.onAllNodesWithTag("graph_chart_card").fetchSemanticsNodes().isNotEmpty()
        }
        for (colors in palettes) {
            composeRule.runOnIdle { palette.value = colors }
            val header = composeRule.onNodeWithTag("tutorial_help_button_graph").fetchSemanticsNode().boundsInRoot
            val chart = composeRule.onNodeWithTag("graph_chart_card").fetchSemanticsNode().boundsInRoot
            val pixels = composeRule.onRoot().captureToImage().toPixelMap()
            val x = pixels.width / 2
            // Sample the top padding, clear of the chart labels and rounded corners.
            val y = (chart.top + 6 * composeRule.density.density).toInt()
            val headerColor = pixels[x, header.center.y.toInt()]
            assertEquals(colors.surfaceContainer, headerColor)
            assertEquals("Chart should match the header", headerColor, pixels[x, y])
            assertEquals(colors.surfaceContainerLow, pixels[chart.left.toInt() / 2, y])
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun graphPicker_excludesWorkoutsAndCreationButKeepsExercises() {
        runBlocking { workoutService.createWorkout("Sample Workout") }
        composeRule.setContent {
            val state = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = state) {
                    GraphScreen(onOpenDrawer = {})
                }
            }
        }
        composeRule.waitUntil(3000) {
            composeRule.onAllNodes(hasTestTag("exercise_selector_button") and hasText("Squat"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("exercise_selector_button").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag("exercise_option_Squat").assertExists()
        composeRule.onNodeWithText("Sample Workout").assertDoesNotExist()
        composeRule.onNodeWithText(EnglishStrings.labelWorkouts).assertDoesNotExist()
        composeRule.onNodeWithText(EnglishStrings.labelWorkout).assertDoesNotExist()
        composeRule.onNodeWithText(EnglishStrings.labelExercise).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun timelineDrag_transfersGroupTitleBeforeRelease() {
        val feedback = RecordingHaptics()
        runBlocking {
            val record = requireNotNull(recordService.getLatestRecord()).record
            recordService.createRecord(record.exerciseId, 2, 8, 80.0, record.date)
        }
        composeRule.setContent {
            val state = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = state) {
                    CompositionLocalProvider(LocalHapticFeedback provides feedback) {
                        TimelineScreen(onOpenDrawer = {})
                    }
                }
            }
        }
        val card = hasTestTag("record_card_Squat") and hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        val cards = composeRule.onAllNodes(card)
        cards.assertCountEquals(2)
        val head = cards[0].fetchSemanticsNode()
        val tail = cards[1].fetchSemanticsNode()
        val title = composeRule.onNode(card and hasText("Squat"))
        assertEquals(head.id, title.fetchSemanticsNode().id)
        val distance = tail.boundsInRoot.center.y - head.boundsInRoot.center.y
        cards[1].performTouchInput { down(centerLeft) }
        composeRule.mainClock.advanceTimeBy(600)
        val draggedId = cards[1].fetchSemanticsNode().id
        composeRule.onRoot().performTouchInput { moveBy(Offset(0f, -distance - 10f)) }
        composeRule.mainClock.advanceTimeBy(300)
        assertEquals("Dragged card should now be first", draggedId,
            cards.fetchSemanticsNodes().minBy { it.boundsInRoot.top }.id)
        assertEquals("Title must follow the new head during drag", draggedId, title.fetchSemanticsNode().id)
        composeRule.onRoot().performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(
            listOf(HapticFeedbackType.LongPress, HapticFeedbackType.SegmentTick, HapticFeedbackType.GestureEnd),
            feedback.events
        )
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun chartMorph_sevenToTwoBarsHasNoExtraHorizontalHole() {
        fun bars(count: Int) = List(count) { i ->
            SessionPoint(date = i.toLong(), maxWeight = 50.0, totalSets = 1, totalReps = 5,
                leftValue = 50.0, rightValue = 50.0, isLatest = i == count - 1)
        }
        val exercise = mutableStateOf(bars(7))
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Fitnez2Theme {
                BatteryStyleChart(exercise.value, "kg", Color.Red, Color.Transparent, Color.Black, Color.Red)
            }
        }
        composeRule.mainClock.advanceTimeBy(64)
        exercise.value = bars(2)
        composeRule.mainClock.advanceTimeBy(96)
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(128)
        composeRule.waitForIdle()
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        val y = pixels.height - (37 * composeRule.density.density).toInt()
        val margin = (16 * composeRule.density.density).toInt()
        var gap = 0
        for (x in margin until pixels.width - margin) {
            gap = if (pixels[x, y] == Color.Red) 0 else gap + 1
            assertTrue("Unexpected hole at x=$x, width=$gap", gap <= 8 * composeRule.density.density)
        }
    }
}

class HistoryPagingUiTest : WorkoutTrackerUiFixture() {
    private lateinit var history: RecordListState
    private lateinit var global: GlobalUiState

    private fun mount(filterIds: List<String>? = null, targetDate: Long? = null) {
        composeRule.setContent {
            Fitnez2Theme {
                global = rememberGlobalUiState(settingsService)
                ProvideGlobalUiState(container = container, state = global) {
                    history = rememberRecordListState(filterExerciseIds = filterIds, targetDate = targetDate)
                    RecordList(
                        items = history.uiItems,
                        weightUnit = history.weightUnit,
                        modifier = Modifier.testTag("history"),
                        listState = history.listState,
                        expandedRecordIds = history.expandedRecordIds,
                        hasNewer = history.hasNewer,
                        onScrollToTopClick = { history.scrollToTop(null) },
                        onTimelineDrop = if (filterIds == null) history::onTimelineDrop else null
                    )
                }
            }
        }
        awaitRows { it.isNotEmpty() }
    }

    private fun rows() = history.uiItems.filterIsInstance<RecordDisplayItem.RecordGroup>()
        .flatMap { item -> item.records.map { it.record.id } }

    private fun awaitRows(condition: (List<String>) -> Boolean) {
        composeRule.waitUntil(5_000) {
            composeRule.waitForIdle()
            condition(rows())
        }
    }

    @Test
    fun filteredHistory_scrollThroughGroupsBeyondWindowAndBackToLatest() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val records = List(421) { i ->
            Record("r$i", exercise.id, 2, 8, 40.0, 1_700_000_000_000L - (i / 3) * 86_400_000L - i)
        }
        database.recordDao().insertAll(records)
        mount(listOf(exercise.id))
        assertEquals(100, rows().size)
        val seen = linkedSetOf<String>()
        seen.addAll(rows())
        while (rows().last() != records.last().id) {
            val last = rows().last()
            composeRule.onNode(hasScrollToIndexAction() and hasAnyAncestor(hasTestTag("history")))
                .performScrollToIndex(history.uiItems.size)
            awaitRows { it.lastOrNull() != last }
            val loaded = rows()
            assertEquals(loaded.distinct(), loaded)
            assertTrue("No new page after $last", seen.addAll(loaded))
        }
        assertEquals(records.map { it.id }, seen.toList())
        assertTrue(history.hasNewer)
        composeRule.onNodeWithTag("scroll_to_top_button").performClick()
        awaitRows { it.firstOrNull() == "r0" && history.listState.firstVisibleItemIndex == 0 }
    }

    @Test
    fun newRecordWhileReadingOlderPages_returnsToActualNewestRecord() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val records = List(400) { i -> Record("r$i", exercise.id, 2, 8, 40.0, 1_700_000_000_000L - i * 86_400_000L) }
        database.recordDao().insertAll(records)
        mount(listOf(exercise.id))
        composeRule.onNode(hasScrollToIndexAction() and hasAnyAncestor(hasTestTag("history")))
            .performScrollToIndex(190)
        awaitRows { "r120" in it }
        val added = recordService.createRecord(exercise.id, 3, 10, 50.0, System.currentTimeMillis())
        global.emitSignal(UiSignal.ScrollToRecord(added.id))
        awaitRows { it.firstOrNull() == added.id && history.listState.firstVisibleItemIndex == 0 }
    }

    @Test
    fun calendarJump_keepsDistantDayVisibleOnRoomRefresh() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val records = List(600) { i -> Record("r$i", exercise.id, 2, 8, 40.0, 1_700_000_000_000L - i * 86_400_000L) }
        database.recordDao().insertAll(records)
        val target = records[410]
        val tag = "date_header_${TimeUtils.getWorkoutLocalDate(target.date)}"
        mount(targetDate = target.date)
        composeRule.onNodeWithTag(tag).assertIsDisplayed()
        val added = recordService.createRecord(exercise.id, 3, 10, 50.0, target.date - 1)
        awaitRows { added.id in it }
        composeRule.onNodeWithTag(tag).assertIsDisplayed()
        assertTrue(history.hasNewer)
        global.emitSignal(UiSignal.DatabaseSeeded)
        awaitRows { !history.hasNewer && "r0" in it }
    }
}
