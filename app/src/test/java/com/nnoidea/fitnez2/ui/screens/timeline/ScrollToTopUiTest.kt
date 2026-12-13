package com.nnoidea.fitnez2.ui.screens.timeline

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.createDeterministicComposeRule
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.runDeterministic
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.components.recordlist.RecordList
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScrollToTopUiTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val composeRule = createDeterministicComposeRule(testDispatcher)

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var container: AppContainer
    private lateinit var exerciseService: ExerciseService
    private lateinit var settingsService: SettingsService

    private fun <T> runDb(block: suspend () -> T): T = runDeterministic(testDispatcher, block)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = createTestDatabase(context, testDispatcher)
        settingsService = createTestSettingsService()
        container = AppContainer(context, database, settingsService, testDispatcher)
        exerciseService = container.exerciseService
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun scrollToTop_withTallExpandedTopGroup_scrollsInSingleSmoothPassWithoutStallBump() {
        runDb {
            val squat = exerciseService.createExercise("Squat")
            val bench = exerciseService.createExercise("Bench Press")
            val dayMs = 86_400_000L
            val now = System.currentTimeMillis()

            // Top day (yesterday): 5 sets of Squat -> tall uncollapsed top group (isTopGroup = true)
            val yesterday = now - dayMs
            repeat(5) { idx ->
                container.recordService.createRecord(
                    exerciseId = squat.id,
                    sets = 3,
                    reps = 8,
                    weight = 100.0 + idx,
                    date = yesterday - idx * 60_000L
                )
            }

            // Older days: collapsed multi-set groups + alternating exercises
            for (dayOffset in 2..12) {
                val dayTime = now - dayOffset * dayMs
                repeat(3) { idx ->
                    container.recordService.createRecord(
                        exerciseId = bench.id,
                        sets = 3,
                        reps = 10,
                        weight = 80.0,
                        date = dayTime - idx * 60_000L
                    )
                }
                repeat(3) { idx ->
                    container.recordService.createRecord(
                        exerciseId = squat.id,
                        sets = 3,
                        reps = 10,
                        weight = 90.0,
                        date = dayTime - (idx + 5) * 60_000L
                    )
                }
            }
        }

        lateinit var recordListState: RecordListState
        lateinit var uiScope: CoroutineScope

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            uiScope = rememberCoroutineScope()
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    recordListState = rememberRecordListState()
                    RecordList(
                        items = recordListState.uiItems,
                        weightUnit = recordListState.weightUnit,
                        listState = recordListState.listState,
                        hasNewer = recordListState.hasNewer,
                        expandedRecordIds = recordListState.expandedRecordIds,
                        timestampTokens = recordListState.timestampTokens,
                        onShowTimestamp = { recordListState.showTimestampFor(it) },
                        modifier = Modifier.fillMaxSize(),
                        onScrollToTopClick = {
                            uiScope.launch { recordListState.scrollToTop(null) }
                        }
                    )
                }
            }
        }

        composeRule.waitUntil(3_000) { recordListState.uiItems.size > 15 }
        composeRule.waitForIdle()

        // Scroll down into the collapsed older days
        composeRule.runOnUiThread {
            uiScope.launch { recordListState.listState.scrollToItem(12) }
        }
        composeRule.waitForIdle()
        assertTrue(recordListState.listState.firstVisibleItemIndex >= 10)

        // Advance frame-by-frame during scrollToTop and measure per-frame upward motion
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            uiScope.launch { recordListState.scrollToTop(null) }
        }
        val (stallReaccelerations, trace) = measureStallReaccelerations(recordListState)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(0, recordListState.listState.firstVisibleItemIndex)
        assertEquals(0, recordListState.listState.firstVisibleItemScrollOffset)
        assertEquals(
            "Expected smooth single-pass scroll without stall-and-bump. Trace: $trace",
            0,
            stallReaccelerations
        )
    }

    private fun measureStallReaccelerations(recordListState: RecordListState): Pair<Int, String> {
        var prevIndex = recordListState.listState.firstVisibleItemIndex
        var prevOffset = recordListState.listState.firstVisibleItemScrollOffset
        var prevFirstTop = recordListState.listState.layoutInfo.visibleItemsInfo.firstOrNull()?.offset ?: 0
        var prevFirstKey = recordListState.listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key
        var stallReaccelerations = 0
        var slowedDown = false
        var peakSpeed = 0.0
        val trace = StringBuilder()

        for (frame in 1..150) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()

            val state = recordListState.listState
            val visible = state.layoutInfo.visibleItemsInfo
            val currIndex = state.firstVisibleItemIndex
            val currOffset = state.firstVisibleItemScrollOffset
            val stepPx = computeFrameStepPx(prevIndex, prevOffset, currIndex, currOffset, prevFirstKey, prevFirstTop, visible)

            if (stepPx > peakSpeed) peakSpeed = stepPx
            if (frame <= 80) trace.append("f$frame:idx=$currIndex,off=$currOffset,d=${stepPx.toInt()} ")

            val notAtTopYet = currIndex > 0 || currOffset > 5
            if (peakSpeed > 20.0 && stepPx < 5.0 && notAtTopYet) slowedDown = true
            if (slowedDown && stepPx > 15.0) {
                stallReaccelerations++
                slowedDown = false
            }

            prevIndex = currIndex
            prevOffset = currOffset
            prevFirstTop = visible.firstOrNull()?.offset ?: 0
            prevFirstKey = visible.firstOrNull()?.key

            if (currIndex == 0 && currOffset == 0 && !state.isScrollInProgress) break
        }
        return stallReaccelerations to trace.toString()
    }

    private fun computeFrameStepPx(
        prevIndex: Int,
        prevOffset: Int,
        currIndex: Int,
        currOffset: Int,
        prevFirstKey: Any?,
        prevFirstTop: Int,
        visible: List<androidx.compose.foundation.lazy.LazyListItemInfo>
    ): Double {
        if (currIndex == prevIndex) return (prevOffset - currOffset).toDouble()
        val anchor = visible.firstOrNull { it.key == prevFirstKey }
        return anchor?.let { (it.offset - prevFirstTop).toDouble() } ?: ((prevIndex - currIndex) * 200.0)
    }

    @Test
    fun scrollToTop_fromFarDownAndWhenAlreadyAtTop_reachesExactTopCleanly() {
        runDb {
            val squat = exerciseService.createExercise("Squat")
            val bench = exerciseService.createExercise("Bench Press")
            val dayMs = 86_400_000L
            val now = System.currentTimeMillis()

            for (dayOffset in 1..20) {
                val dayTime = now - dayOffset * dayMs
                container.recordService.createRecord(squat.id, sets = 3, reps = 8, weight = 100.0, date = dayTime)
                container.recordService.createRecord(bench.id, sets = 3, reps = 10, weight = 80.0, date = dayTime - 60_000L)
            }
        }

        lateinit var recordListState: RecordListState
        lateinit var uiScope: CoroutineScope

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            uiScope = rememberCoroutineScope()
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    recordListState = rememberRecordListState()
                    RecordList(
                        items = recordListState.uiItems,
                        weightUnit = recordListState.weightUnit,
                        listState = recordListState.listState,
                        hasNewer = recordListState.hasNewer,
                        expandedRecordIds = recordListState.expandedRecordIds,
                        timestampTokens = recordListState.timestampTokens,
                        onShowTimestamp = { recordListState.showTimestampFor(it) },
                        modifier = Modifier.fillMaxSize(),
                        onScrollToTopClick = {
                            uiScope.launch { recordListState.scrollToTop(null) }
                        }
                    )
                }
            }
        }

        composeRule.waitUntil(3_000) {
            composeRule.waitForIdle()
            recordListState.uiItems.size > 30
        }
        composeRule.waitForIdle()

        // Already at top: no-op
        composeRule.runOnUiThread {
            uiScope.launch { recordListState.scrollToTop(null) }
        }
        composeRule.waitForIdle()
        assertEquals(0, recordListState.listState.firstVisibleItemIndex)
        assertEquals(0, recordListState.listState.firstVisibleItemScrollOffset)

        // Scroll far down (> 15 items) and smoothly return to exact top
        composeRule.runOnUiThread {
            uiScope.launch { recordListState.listState.scrollToItem(25) }
        }
        composeRule.waitForIdle()
        assertTrue(recordListState.listState.firstVisibleItemIndex >= 20)

        composeRule.onNodeWithTag("scroll_to_top_button").performClick()
        composeRule.waitUntil(3_000) {
            recordListState.listState.firstVisibleItemIndex == 0 &&
                recordListState.listState.firstVisibleItemScrollOffset == 0
        }
        assertEquals(0, recordListState.listState.firstVisibleItemIndex)
        assertEquals(0, recordListState.listState.firstVisibleItemScrollOffset)
    }
}
