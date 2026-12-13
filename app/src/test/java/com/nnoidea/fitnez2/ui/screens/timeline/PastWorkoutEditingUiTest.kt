package com.nnoidea.fitnez2.ui.screens.timeline

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.DrawerValue
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.TutorialId
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.createDeterministicComposeRule
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.models.RecordWithExercise
import com.nnoidea.fitnez2.runDeterministic
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.getLatestRecords
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.components.navigation.PredictiveDrawerState
import com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer
import com.nnoidea.fitnez2.ui.components.navigation.rememberPredictiveDrawerState
import com.nnoidea.fitnez2.ui.components.ReorderItemBounds
import com.nnoidea.fitnez2.ui.components.findSwapTargetIndex
import com.nnoidea.fitnez2.ui.components.recordlist.RecordDisplayItem
import com.nnoidea.fitnez2.ui.components.recordlist.TimelineDragItem
import com.nnoidea.fitnez2.ui.components.recordlist.buildTimelineDragItems
import com.nnoidea.fitnez2.ui.components.recordlist.computeExactDragStartScrollTarget
import com.nnoidea.fitnez2.ui.components.recordlist.extractDroppedDayOrder
import com.nnoidea.fitnez2.ui.components.recordlist.injectAdjacentDragHeaders
import com.nnoidea.fitnez2.ui.components.recordlist.isGroupCollapsed
import com.nnoidea.fitnez2.ui.components.recordlist.isTimelineDraggableKey
import com.nnoidea.fitnez2.ui.components.recordlist.prepareRecordDisplayItems
import com.nnoidea.fitnez2.ui.components.recordlist.toggleGroupExpansion
import com.nnoidea.fitnez2.ui.screens.monthly.MonthlyScreen
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PastWorkoutEditingUiTest {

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
    fun topGroupCollapseAndDragModel_pureBehavior() {
        val zone = ZoneOffset.UTC
        val day1 = LocalDate.of(2026, 6, 15)
        val day3 = LocalDate.of(2026, 6, 13)
        val r1 = Record("r1", "e1", 3, 10, 80.0, day1.atTime(15, 0).atZone(zone).toInstant().toEpochMilli(), 0)
        val r2 = Record("r2", "e1", 3, 8, 85.0, day1.atTime(14, 0).atZone(zone).toInstant().toEpochMilli(), 0)
        val r3 = Record("r3", "e2", 4, 6, 100.0, day3.atTime(13, 0).atZone(zone).toInstant().toEpochMilli(), 0)
        val exMap = mapOf("e1" to "Squat", "e2" to "Bench")

        val expanded = mutableMapOf<String, Boolean>()
        val topGroupRecords = listOf(RecordWithExercise(r1, "Squat"), RecordWithExercise(r2, "Squat"))
        // Top group starts expanded by default
        assertFalse(isGroupCollapsed(topGroupRecords, isTopGroup = true, showCollapse = true, expandedRecordIds = expanded))
        // Toggling collapses it
        toggleGroupExpansion(topGroupRecords, isTopGroup = true, showCollapse = true, expandedRecordIds = expanded)
        assertTrue(isGroupCollapsed(topGroupRecords, isTopGroup = true, showCollapse = true, expandedRecordIds = expanded))
        // Toggling again expands it
        toggleGroupExpansion(topGroupRecords, isTopGroup = true, showCollapse = true, expandedRecordIds = expanded)
        assertFalse(isGroupCollapsed(topGroupRecords, isTopGroup = true, showCollapse = true, expandedRecordIds = expanded))

        // Placeholder extraDays merges cleanly in descending chronological order
        val items = prepareRecordDisplayItems(
            records = listOf(r1, r2, r3),
            exerciseMap = exMap,
            useAlternatingColors = true,
            rolloverHour = 0,
            extraDays = setOf(LocalDate.of(2026, 6, 14)),
            zoneId = zone
        )
        val headers = items.filterIsInstance<RecordDisplayItem.DateHeader>()
        assertEquals(3, headers.size)
        assertTrue(headers[1].isPlaceholder)

        // Collapse top group and build timeline drag items -> single CollapsedGroup item
        toggleGroupExpansion(topGroupRecords, isTopGroup = true, showCollapse = true, expandedRecordIds = expanded)
        val dragItems = buildTimelineDragItems(
            items = prepareRecordDisplayItems(listOf(r1, r2, r3), exMap, true, 0, zoneId = zone),
            showHeaders = true,
            showCollapse = true,
            expandedRecordIds = expanded,
            rolloverHour = 0,
            zoneId = zone
        )
        assertTrue(dragItems.any { it is TimelineDragItem.CollapsedGroup && it.records.size == 2 })

        // Inject ±2 adjacent drag headers and drop collapsed group under empty day 2026-06-14
        val injected = injectAdjacentDragHeaders(
            items = dragItems,
            adjacentDays = listOf(day1, LocalDate.of(2026, 6, 14), day3),
            rolloverHour = 0,
            zoneId = zone
        )
        val groupItem = injected.filterIsInstance<TimelineDragItem.CollapsedGroup>().first()
        val groupIdx = injected.indexOf(groupItem)
        val emptyHeaderIdx = injected.indexOfFirst {
            it is TimelineDragItem.DateHeader && it.workoutDate == LocalDate.of(2026, 6, 14)
        }
        val moved = injected.toMutableList()
        val picked = moved.removeAt(groupIdx)
        moved.add(emptyHeaderIdx, picked)

        val drop = extractDroppedDayOrder(moved, groupItem.itemKey)
        assertNotNull(drop)
        assertEquals(LocalDate.of(2026, 6, 14), drop!!.destinationDay)
        assertEquals(listOf("r1", "r2"), drop.movedRecords.map { it.id })

        // Swap target allows crossing non-top header, blocks crossing top header
        val bounds = listOf(
            ReorderItemBounds(key = "tl_header_2026-06-15", index = 1, offset = 0, size = 60),
            ReorderItemBounds(key = groupItem.itemKey, index = 2, offset = 60, size = 100),
            ReorderItemBounds(key = "tl_header_2026-06-14", index = 3, offset = 160, size = 60)
        )
        val swapDown = findSwapTargetIndex(
            draggedKey = groupItem.itemKey,
            draggedVisualTop = 155f,
            draggedSize = 100,
            dragDeltaY = 10f,
            visibleItems = bounds,
            isDraggableKey = ::isTimelineDraggableKey,
            isSwapTargetKey = { it != "tl_header_2026-06-15" }
        )
        assertEquals(3, swapDown)
        val swapUpBlocked = findSwapTargetIndex(
            draggedKey = groupItem.itemKey,
            draggedVisualTop = -20f,
            draggedSize = 100,
            dragDeltaY = -10f,
            visibleItems = bounds,
            isDraggableKey = ::isTimelineDraggableKey,
            isSwapTargetKey = { it != "tl_header_2026-06-15" }
        )
        assertNull(swapUpBlocked)
    }

    @Test
    fun timelineScreen_holdDateHeaderEntersDayEditMode_andLogsToPastDay() {
        val zone = ZoneId.systemDefault()
        val pastDay = LocalDate.now(zone).minusDays(3)
        val pastMillis = pastDay.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
        runDb {
            val ex = container.exerciseService.createExercise("Squat")
            container.recordService.createRecord(ex.id, 3, 10, 80.0, pastMillis)
        }

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val mainTimelineHeaderMatcher = hasTestTag("date_header_$pastDay") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(mainTimelineHeaderMatcher).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(mainTimelineHeaderMatcher).performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_edit_mode_banner").assertIsDisplayed()

        // Log a new set while in Day Edit Mode -> must land on pastDay, not today
        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitUntil(3_000) {
            runDb { container.recordService.getTotalRecordCount() == 2 }
        }

        val allRecords = runDb { container.recordService.getLatestRecords(10) }
        assertEquals(2, allRecords.size)
        allRecords.forEach { rec ->
            assertEquals(pastDay, TimeUtils.getWorkoutLocalDate(rec.date, 0, zone))
        }

        // Exit Day Edit Mode via close button
        composeRule.onNodeWithTag("exit_day_edit_mode_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("day_edit_mode_banner").assertDoesNotExist()
    }

    @Test
    fun timelineScreen_emptyDayEditMode_showsPlaceholderHeaderAndLogsToEmptyDay() {
        val zone = ZoneId.systemDefault()
        runDb { container.exerciseService.createExercise("Deadlift") }
        val emptyPastDay = LocalDate.now(zone).minusDays(5)
        val targetMillis = TimeUtils.getWorkoutDayStartEpochMillis(emptyPastDay, 0, zone)

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(
                        targetDate = targetMillis,
                        editMode = true,
                        onOpenDrawer = {}
                    )
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("day_edit_mode_banner").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("date_header_$emptyPastDay").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitUntil(3_000) {
            runDb { container.recordService.getTotalRecordCount() == 1 }
        }

        val created = runDb { container.recordService.getLatestRecords(5).first() }
        assertEquals(emptyPastDay, TimeUtils.getWorkoutLocalDate(created.date, 0, zone))
    }

    @Test
    fun timelineScreen_holdRevealedTimestamp_movesCollapsedGroupToPreviousDay() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val now = System.currentTimeMillis()
        val (r1, r2) = runDb {
            val ex = container.exerciseService.createExercise("Bench Press")
            val rec1 = container.recordService.createRecord(ex.id, 3, 10, 70.0, now - 60_000L)
            val rec2 = container.recordService.createRecord(ex.id, 3, 8, 75.0, now - 10_000L)
            rec1 to rec2
        }

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val mainCardMatcher = hasTestTag("record_card_Bench Press") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(mainCardMatcher).fetchSemanticsNodes().size == 2
        }

        // Pause autoAdvance so the 5s timestamp auto-hide timer stays active while we hold the timestamp
        composeRule.mainClock.autoAdvance = false
        // Tap top card once -> collapses top group & reveals timestamp for r2
        composeRule.onAllNodes(mainCardMatcher)[0].performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        val mainTimestampMatcher = hasTestTag("record_timestamp_${r2.id}") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.onNode(mainTimestampMatcher, useUnmergedTree = true).assertIsDisplayed()

        // Hold revealed timestamp while collapsed -> opens group date/time dialog
        composeRule.onNode(mainTimestampMatcher, useUnmergedTree = true).performTouchInput { longClick() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.titleMoveSetsTo(2)).assertIsDisplayed()
        // Next-day button must be disabled on today (no future dates allowed)
        composeRule.onNodeWithTag("timestamp_dialog_next_day").assertIsNotEnabled()

        // Return to today once to check the forward step and its upper bound.
        composeRule.onNodeWithTag("timestamp_dialog_prev_day").performClick()
        composeRule.onNodeWithTag("timestamp_dialog_next_day").performClick()
        composeRule.onNodeWithTag("timestamp_dialog_next_day").assertIsNotEnabled()

        // Step back 1 day and save -> both records move to yesterday
        composeRule.onNodeWithTag("timestamp_dialog_prev_day").performClick()
        composeRule.onNodeWithTag("timestamp_dialog_save_button").performClick()

        val yesterday = today.minusDays(1)
        composeRule.waitUntil(3_000) {
            runDb {
                val u1 = container.recordService.getRecordById(r1.id)
                val u2 = container.recordService.getRecordById(r2.id)
                u1 != null && u2 != null &&
                    TimeUtils.getWorkoutLocalDate(u1.date, 0, zone) == yesterday &&
                    TimeUtils.getWorkoutLocalDate(u2.date, 0, zone) == yesterday
            }
        }
        val u1 = runDb { container.recordService.getRecordById(r1.id)!! }
        val u2 = runDb { container.recordService.getRecordById(r2.id)!! }
        assertTrue("Group relative order preserved", u2.date > u1.date)
    }

    @Test
    fun monthlyScreen_holdPastDayTriggersEdit_futureDayBlocked_andTutorialWorks() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val pastDay = if (today.dayOfMonth > 1) today.minusDays(1) else today
        val futureDay = today.plusDays(1)
        var navigatedDate: Long? = null
        var editedDate: Long? = null

        runDb {
            val ex = container.exerciseService.createExercise("Squat")
            val loggedMillis = pastDay.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            container.recordService.createRecord(ex.id, 3, 10, 90.0, loggedMillis)
        }

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    MonthlyScreen(
                        onOpenDrawer = {},
                        onNavigateToTimelineDate = { navigatedDate = it },
                        onEditTimelineDate = { editedDate = it }
                    )
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("monthly_day_$pastDay").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Squat").fetchSemanticsNodes().isNotEmpty()
        }

        // Tap logged day -> jump to timeline
        composeRule.onNodeWithTag("monthly_day_$pastDay").performClick()
        composeRule.waitForIdle()
        assertNotNull(navigatedDate)

        // Hold past/today day -> edit mode
        composeRule.onNodeWithTag("monthly_day_$pastDay").performTouchInput { longClick() }
        composeRule.waitForIdle()
        assertNotNull(editedDate)

        // Hold future day -> strictly ignored
        editedDate = null
        if (composeRule.onAllNodesWithTag("monthly_day_$futureDay").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("monthly_day_$futureDay").performTouchInput { longClick() }
            composeRule.waitForIdle()
            assertNull("Future day must not trigger day edit mode", editedDate)
        }

        // Monthly tutorial button opens & dismisses cleanly
        composeRule.onNodeWithTag("tutorial_help_button_monthly").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_help_button_monthly").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.titleMonthlyTutorial).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.tutorialMonthlyHoldHint).assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_ok_monthly").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_help_button_monthly").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_help_button_monthly").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_hide_monthly").performClick()
        composeRule.waitUntil(3_000) {
            runDb { settingsService.dismissedTutorialsFlow.first().contains(TutorialId.MONTHLY.tag) }
        }
    }

    @Test
    fun timelineScreen_holdingRecordToDrag_hidesBottomSheetAndKeepsPositionStable() {
        val zone = ZoneId.systemDefault()
        val pastDay = LocalDate.now(zone).minusDays(4)
        val pastMillis = pastDay.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
        runDb {
            val ex = container.exerciseService.createExercise("Squat")
            container.recordService.createRecord(ex.id, 3, 10, 100.0, pastMillis)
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

        val headerMatcher = hasTestTag("date_header_$pastDay") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        val cardMatcher = hasTestTag("record_card_Squat") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(headerMatcher).fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(cardMatcher).fetchSemanticsNodes().isNotEmpty()
        }

        val initialHeaderTop = composeRule.onNode(headerMatcher).getUnclippedBoundsInRoot().top
        val initialCardTop = composeRule.onNode(cardMatcher).getUnclippedBoundsInRoot().top
        assertFalse(globalUiState.isBottomSheetHidden)

        // Press and hold without moving -> should hide bottom sheet and keep header/card stationary (no jump!)
        composeRule.onNode(cardMatcher).performTouchInput {
            down(centerLeft)
        }
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()

        assertTrue("Bottom sheet must hide while dragging", globalUiState.isBottomSheetHidden)
        val duringDragHeaderTop = composeRule.onNode(headerMatcher).getUnclippedBoundsInRoot().top
        val duringDragCardTop = composeRule.onNode(cardMatcher).getUnclippedBoundsInRoot().top
        val headerDrift = kotlin.math.abs((duringDragHeaderTop - initialHeaderTop).value)
        val cardDrift = kotlin.math.abs((duringDragCardTop - initialCardTop).value)
        assertTrue(
            "Date header jumped on hold (before=$initialHeaderTop, during=$duringDragHeaderTop)",
            headerDrift <= 4f
        )
        assertTrue(
            "Card jumped on hold (before=$initialCardTop, during=$duringDragCardTop)",
            cardDrift <= 4f
        )

        // Release -> bottom sheet restores
        composeRule.onNodeWithTag("main_timeline_record_list").performTouchInput { up() }
        composeRule.waitForIdle()
        assertFalse("Bottom sheet must restore after drag ends", globalUiState.isBottomSheetHidden)
    }

    @Test
    fun monthlyHoldToTimeline_emptyPastDayWayDownHistory_scrollsDirectlyToThatDay() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val emptyTargetDay = today.minusDays(15)
        // Populate 25 other days (excluding emptyTargetDay) so emptyTargetDay is far below viewport top
        runDb {
            val ex = container.exerciseService.createExercise("Squat")
            for (offset in 0L..25L) {
                val day = today.minusDays(offset)
                if (day != emptyTargetDay) {
                    val millis = day.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
                    container.recordService.createRecord(ex.id, 3, 10, 80.0, millis)
                }
            }
        }

        val targetMillis = TimeUtils.getWorkoutDayStartEpochMillis(emptyTargetDay, 0, zone)
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(
                        targetDate = targetMillis,
                        editMode = true,
                        onOpenDrawer = {}
                    )
                }
            }
        }

        val targetHeaderMatcher = hasTestTag("date_header_$emptyTargetDay") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(targetHeaderMatcher).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(targetHeaderMatcher).assertIsDisplayed()
        composeRule.onNodeWithTag("day_edit_mode_banner").assertIsDisplayed()
    }

    @Test
    fun timelineScreen_scrolledDownWithGapAbove_holdingRecordDoesNotJumpHeaderOrCard() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val targetDay = today.minusDays(16)
        val olderDay = today.minusDays(21)

        runDb {
            val squat = container.exerciseService.createExercise("Squat")
            val bench = container.exerciseService.createExercise("Bench Press")
            // 10 days above the gap so the user genuinely scrolls down (firstVisibleItemIndex > 0)
            for (offset in 0L..9L) {
                val day = today.minusDays(offset)
                container.recordService.createRecord(squat.id, 3, 10, 80.0, day.atTime(14, 0).atZone(zone).toInstant().toEpochMilli())
            }
            // Gap of 6 empty days -> target day is today-16 (so today-14 & today-15 inject ABOVE it on screen!)
            container.recordService.createRecord(bench.id, 4, 8, 90.0, targetDay.atTime(15, 0).atZone(zone).toInstant().toEpochMilli())
            // Older day below
            container.recordService.createRecord(squat.id, 3, 10, 75.0, olderDay.atTime(15, 0).atZone(zone).toInstant().toEpochMilli())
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

        val targetHeaderMatcher = hasTestTag("date_header_$targetDay") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        val benchCardMatcher = hasTestTag("record_card_Bench Press") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))

        // Scroll down gently until targetDay header and Bench Press card are visible mid-screen
        composeRule.waitForIdle()
        fun isTargetMidScreen(): Boolean {
            val hasBoth = composeRule.onAllNodes(benchCardMatcher).fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(targetHeaderMatcher).fetchSemanticsNodes().isNotEmpty()
            return hasBoth && composeRule.onNode(targetHeaderMatcher).getUnclippedBoundsInRoot().top <= 450.dp
        }
        var attempts = 0
        while (!isTargetMidScreen() && attempts < 25) {
            composeRule.onNodeWithTag("main_timeline_record_list").performTouchInput {
                swipeUp(startY = bottom * 0.65f, endY = bottom * 0.42f, durationMillis = 150L)
            }
            composeRule.waitForIdle()
            attempts++
        }

        val initialHeaderTop = composeRule.onNode(targetHeaderMatcher).getUnclippedBoundsInRoot().top
        val initialCardTop = composeRule.onNode(benchCardMatcher).getUnclippedBoundsInRoot().top
        assertTrue("Target header should be visible mid-screen, was $initialHeaderTop", initialHeaderTop > 120.dp)

        // Step frame-by-frame across the long-press threshold (0..700ms) so ANY 1-frame jump or slide is caught!
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(benchCardMatcher).performTouchInput { down(centerLeft) }
        var dragStarted = false
        repeat(45) { frameIdx ->
            composeRule.mainClock.advanceTimeBy(16L)
            if (globalUiState.isBottomSheetHidden) dragStarted = true
            val frameHeaderTop = composeRule.onNode(targetHeaderMatcher).getUnclippedBoundsInRoot().top
            val frameCardTop = composeRule.onNode(benchCardMatcher).getUnclippedBoundsInRoot().top
            assertTrue(
                "Frame $frameIdx (drag=$dragStarted): DateHeader jumped/slid (before=$initialHeaderTop, frame=$frameHeaderTop)",
                kotlin.math.abs((frameHeaderTop - initialHeaderTop).value) <= 4f
            )
            assertTrue(
                "Frame $frameIdx (drag=$dragStarted): Card jumped/slid (before=$initialCardTop, frame=$frameCardTop)",
                kotlin.math.abs((frameCardTop - initialCardTop).value) <= 4f
            )
        }
        assertTrue("Drag must have started during the 720ms hold", dragStarted)

        // Release -> still stays put without jumping
        composeRule.onNode(benchCardMatcher).performTouchInput { up() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val afterReleaseHeaderTop = composeRule.onNode(targetHeaderMatcher).getUnclippedBoundsInRoot().top
        assertTrue(
            "DateHeader jumped on release (before=$initialHeaderTop, after=$afterReleaseHeaderTop)",
            kotlin.math.abs((afterReleaseHeaderTop - initialHeaderTop).value) <= 4f
        )
    }

    @Test
    fun timelineScreen_dragAcrossHeaderAndDrop_destinationDayStaysAtExactPositionOnRelease() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val sourceDay = today.minusDays(16)
        val destDay = today.minusDays(17)

        runDb {
            val squat = container.exerciseService.createExercise("Squat")
            val bench = container.exerciseService.createExercise("Bench Press")
            // 10 recent days above so list is genuinely scrollable
            for (offset in 0L..9L) {
                val day = today.minusDays(offset)
                container.recordService.createRecord(squat.id, 3, 10, 80.0, day.atTime(14, 0).atZone(zone).toInstant().toEpochMilli())
            }
            // Gap of 6 empty days -> targetDay (today-16) has Bench Press; empty day below it is today-17
            container.recordService.createRecord(bench.id, 4, 8, 90.0, sourceDay.atTime(15, 0).atZone(zone).toInstant().toEpochMilli())
            // Older days below so destDay is surrounded by content
            for (offset in 20L..25L) {
                val day = today.minusDays(offset)
                container.recordService.createRecord(squat.id, 3, 10, 75.0, day.atTime(15, 0).atZone(zone).toInstant().toEpochMilli())
            }
        }

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        val sourceHeaderMatcher = hasTestTag("date_header_$sourceDay") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        val destHeaderMatcher = hasTestTag("date_header_$destDay") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        val benchCardMatcher = hasTestTag("record_card_Bench Press") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))

        composeRule.waitForIdle()
        fun isSourceMidScreen(): Boolean {
            val hasBoth = composeRule.onAllNodes(benchCardMatcher).fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(sourceHeaderMatcher).fetchSemanticsNodes().isNotEmpty()
            return hasBoth && composeRule.onNode(sourceHeaderMatcher).getUnclippedBoundsInRoot().top <= 420.dp
        }
        var attempts = 0
        while (!isSourceMidScreen() && attempts < 25) {
            composeRule.onNodeWithTag("main_timeline_record_list").performTouchInput {
                swipeUp(startY = bottom * 0.65f, endY = bottom * 0.42f, durationMillis = 150L)
            }
            composeRule.waitForIdle()
            attempts++
        }

        // Hold Bench Press -> ±2 empty headers inject (including destDay below)
        composeRule.onNode(benchCardMatcher).performTouchInput { down(centerLeft) }
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()

        // Drag Bench Press down past destDay header
        val destHeaderCenterY = composeRule.onNode(destHeaderMatcher).getUnclippedBoundsInRoot().let {
            (it.top + it.bottom) / 2
        }
        val benchCenterY = composeRule.onNode(benchCardMatcher).getUnclippedBoundsInRoot().let {
            (it.top + it.bottom) / 2
        }
        val dragDownPx = with(composeRule.density) { (destHeaderCenterY - benchCenterY + 48.dp).toPx() }
        repeat(8) {
            composeRule.onNode(benchCardMatcher).performTouchInput { moveBy(Offset(0f, dragDownPx / 8f)) }
            composeRule.waitForIdle()
        }

        // Record exact Y position of destination day's header RIGHT BEFORE letting go!
        val destHeaderTopBeforeDrop = composeRule.onNode(destHeaderMatcher).getUnclippedBoundsInRoot().top

        // Let go! Step frame-by-frame to verify destination day header NEVER jumps on release or after Room updates!
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(benchCardMatcher).performTouchInput { up() }
        repeat(20) { frameIdx ->
            composeRule.mainClock.advanceTimeBy(16L)
            val frameDestTop = composeRule.onNode(destHeaderMatcher).getUnclippedBoundsInRoot().top
            assertTrue(
                "Frame $frameIdx after drop: destination header jumped (beforeDrop=$destHeaderTopBeforeDrop, frame=$frameDestTop)",
                kotlin.math.abs((frameDestTop - destHeaderTopBeforeDrop).value) <= 6f
            )
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val finalDestTop = composeRule.onNode(destHeaderMatcher).getUnclippedBoundsInRoot().top
        assertTrue(
            "Final destination header jumped after drop (beforeDrop=$destHeaderTopBeforeDrop, final=$finalDestTop)",
            kotlin.math.abs((finalDestTop - destHeaderTopBeforeDrop).value) <= 6f
        )
    }

    @Test
    fun timelineScreen_holdingRecordAndSwipingRight_doesNotOpenDrawer_normalSwipeStillOpens() {
        val zone = ZoneId.systemDefault()
        val now = LocalDate.now(zone).atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
        runDb {
            val ex = container.exerciseService.createExercise("Squat")
            container.recordService.createRecord(ex.id, 3, 10, 100.0, now)
        }

        lateinit var drawerState: PredictiveDrawerState
        lateinit var globalUiState: GlobalUiState
        composeRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            drawerState = rememberPredictiveDrawerState(DrawerValue.Closed)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    PredictiveNavigationDrawer(
                        drawerState = drawerState,
                        gesturesEnabled = true,
                        isDragBlocked = { globalUiState.isDragReorderActive },
                        drawerContent = {}
                    ) {
                        TimelineScreen(onOpenDrawer = {})
                    }
                }
            }
        }

        val cardMatcher = hasTestTag("record_card_Squat") and
            hasAnyAncestor(hasTestTag("main_timeline_record_list"))
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodes(cardMatcher).fetchSemanticsNodes().isNotEmpty()
        }

        // Hold card to enter drag mode, then move the SAME pointer smoothly to the right -> drawer MUST stay closed!
        composeRule.onNode(cardMatcher).performTouchInput { down(centerLeft) }
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        assertTrue("Drag must be active after 600ms hold", globalUiState.isBottomSheetHidden)
        repeat(10) {
            composeRule.onNode(cardMatcher).performTouchInput { moveBy(Offset(28f, 0f)) }
            composeRule.waitForIdle()
        }
        assertEquals("Drawer must NOT move while dragging a record", 0f, drawerState.progress, 0.01f)
        composeRule.onNode(cardMatcher).performTouchInput { up() }
        composeRule.waitForIdle()
        assertTrue("Drawer must stay closed after hold+right-swipe", drawerState.isClosed)

        // Normal swipe right (without holding) -> drawer MUST still open!
        composeRule.onNodeWithTag("main_timeline_record_list").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertTrue("Normal swipe right must still open the drawer", drawerState.isOpen)
    }

    @Test
    fun computeExactDragStartScrollTarget_preservesZeroDriftForAllScrollPositions() {
        val zone = ZoneOffset.UTC
        val day15 = LocalDate.of(2026, 6, 15)
        val day10 = LocalDate.of(2026, 6, 10)
        val rTop = Record("rTop", "e1", 3, 10, 80.0, day15.atTime(14, 0).atZone(zone).toInstant().toEpochMilli(), 0)
        val rMid = Record("rMid", "e1", 3, 10, 80.0, day10.atTime(14, 0).atZone(zone).toInstant().toEpochMilli(), 0)
        val exMap = mapOf("e1" to "Squat")

        val base = buildTimelineDragItems(
            prepareRecordDisplayItems(listOf(rTop, rMid), exMap, true, 0, zoneId = zone),
            showHeaders = true,
            showCollapse = true,
            expandedRecordIds = emptyMap(),
            rolloverHour = 0,
            zoneId = zone
        )
        // base: [0: H(15), 1: rTop, 2: H(10), 3: rMid]
        val injected = injectAdjacentDragHeaders(
            base,
            listOf(LocalDate.of(2026, 6, 12), LocalDate.of(2026, 6, 11), day10, LocalDate.of(2026, 6, 9)),
            rolloverHour = 0,
            zoneId = zone
        )
        // injected: [0: H(15), 1: rTop, 2: H(12), 3: H(11), 4: H(10), 5: rMid, 6: H(9)]

        // Scrolled so rTop (lazyIdx=2) is at firstVis=2, scrollOffset=45 (size=100), and 2 headers (56px each) inject on-screen below it
        val target = computeExactDragStartScrollTarget(
            baseItems = base,
            injectedItems = injected,
            draggedKey = "tl_row_rMid",
            firstVisibleItemIndex = 2,
            firstVisibleItemScrollOffset = 45,
            visibleItemSizesByKey = mapOf("tl_row_rTop" to 100, "tl_header_2026-06-10" to 64, "tl_row_rMid" to 80),
            topSpacerHeightPx = 3,
            placeholderHeaderHeightPx = 56
        )
        // rem = 45 + 112 = 157 -> skip rTop (100, rem=57) -> skip H(12) (56, rem=1) -> land on H(11) (lazyIdx=4, offset=1)
        assertEquals(4 to 1, target)

        // Dragging rTop (no headers injected above it) -> null (zero scroll needed)
        assertNull(
            computeExactDragStartScrollTarget(
                baseItems = base,
                injectedItems = injected,
                draggedKey = "tl_row_rTop",
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
                visibleItemSizesByKey = emptyMap(),
                topSpacerHeightPx = 3,
                placeholderHeaderHeightPx = 56
            )
        )
    }
}
