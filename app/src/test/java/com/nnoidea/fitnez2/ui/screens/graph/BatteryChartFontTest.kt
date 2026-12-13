package com.nnoidea.fitnez2.ui.screens.graph

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.createDeterministicComposeRule
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.runDeterministic
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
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
class BatteryChartFontTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val composeRule = createDeterministicComposeRule(testDispatcher)

    private val sessions = listOf(
        SessionPoint(
            date = 1_700_000_000_000L,
            maxWeight = 67.5,
            totalSets = 3,
            totalReps = 15,
            leftValue = 67.5,
            rightValue = 67.5,
            startDate = 1_700_000_000_000L
        ),
        SessionPoint(
            date = 1_700_086_400_000L,
            maxWeight = 70.0,
            totalSets = 4,
            totalReps = 12,
            leftValue = 67.5,
            rightValue = 70.0,
            startDate = 1_700_000_000_000L,
            isLatest = true
        )
    )

    @Composable
    private fun ChartInTheme(fontMode: String) {
        Fitnez2Theme(fontMode = fontMode, dynamicColor = false) {
            BatteryStyleChart(
                sessions = sessions,
                weightUnit = "kg",
                primaryColor = MaterialTheme.colorScheme.primary,
                gridColor = Color.Gray,
                textColor = MaterialTheme.colorScheme.onSurface,
                barTonalColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }

    @Test
    fun chart_rendersYLabelsAndDates_inRoundedMode() {
        composeRule.setContent { ChartInTheme("rounded") }
        composeRule.waitForIdle()
        composeRule.onRoot().captureToImage()
    }

    @Test
    fun chart_rendersYLabelsAndDates_inSystemMode() {
        composeRule.setContent { ChartInTheme("system") }
        composeRule.waitForIdle()
        composeRule.onRoot().captureToImage()
    }

    @Test
    fun graphScreen_switchingRangesAnimatesHeroAndBarsCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = createTestDatabase(context, testDispatcher)
        try {
            val settings = createTestSettingsService()
            val container = AppContainer(context, db, settings, testDispatcher)
            LocalizationManager.setLanguage(null)

            runDeterministic(testDispatcher) {
                val squat = container.exerciseService.createExercise("Squat")
                val zone = ZoneId.systemDefault()
                val today = LocalDate.now(zone)
                val weights = listOf(8.25, 12.5, 45.0, 62.5, 80.0, 92.25, 95.0, 97.5, 100.0, 102.5)
                for (dayOffset in 9 downTo 0) {
                    val millis = today.minusDays(dayOffset.toLong()).atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
                    container.recordService.createRecord(squat.id, 3, 8, weights[9 - dayOffset], millis)
                }
            }

            composeRule.setContent {
                val globalUiState = rememberGlobalUiState(settings)
                Fitnez2Theme {
                    ProvideGlobalUiState(container = container, state = globalUiState) {
                        GraphScreen(onOpenDrawer = {})
                    }
                }
            }

            composeRule.waitUntil(3_000) {
                composeRule.onAllNodesWithTag("graph_hero_progress_card").fetchSemanticsNodes().isNotEmpty()
            }
            val initialHeight = composeRule.onNodeWithTag("graph_hero_progress_card")
                .getUnclippedBoundsInRoot()
                .let { it.bottom - it.top }
            for (range in SessionRange.entries) {
                composeRule.onNodeWithText(range.label).performClick()
                composeRule.mainClock.advanceTimeBy(160L)
                composeRule.waitForIdle()
                composeRule.mainClock.advanceTimeBy(220L)
                composeRule.waitForIdle()
                val height = composeRule.onNodeWithTag("graph_hero_progress_card")
                    .getUnclippedBoundsInRoot()
                    .let { it.bottom - it.top }
                assertTrue(
                    "Hero card height must stay fixed across ranges (initial=$initialHeight, ${range.label}=$height)",
                    kotlin.math.abs((height - initialHeight).value) <= 1f
                )
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun interpolateChartBars_morphsSmoothlyAcrossBarCountsWithoutJumping() {
        val singleBar = listOf(ChartBarGeometry(x0 = 10f, x1 = 310f, yL = 120f, yR = 60f, isLatest = true))
        val fourBars = listOf(
            ChartBarGeometry(x0 = 10f, x1 = 80f, yL = 180f, yR = 160f, isLatest = false),
            ChartBarGeometry(x0 = 85f, x1 = 155f, yL = 160f, yR = 140f, isLatest = false),
            ChartBarGeometry(x0 = 160f, x1 = 230f, yL = 140f, yR = 100f, isLatest = false),
            ChartBarGeometry(x0 = 235f, x1 = 310f, yL = 100f, yR = 40f, isLatest = true)
        )

        // 1 -> 4 bars: endpoints exact, midpoint smoothly interpolated with 4 segments
        assertEquals(1, interpolateChartBars(singleBar, fourBars, 0f).size)
        val midSplit = interpolateChartBars(singleBar, fourBars, 0.5f)
        assertEquals(4, midSplit.size)
        assertEquals(10f, midSplit.first().first.x0, 0.5f)
        assertEquals(310f, midSplit.last().first.x1, 0.5f)
        assertEquals(4, interpolateChartBars(singleBar, fourBars, 1f).size)

        // 4 -> 1 bar: smoothly merges back to 1 bar
        val midMerge = interpolateChartBars(fourBars, singleBar, 0.5f)
        assertEquals(4, midMerge.size)
        assertEquals(1, interpolateChartBars(fourBars, singleBar, 1f).size)
    }

    @Test
    fun chartFrameCache_reusesLayoutAcrossAnimationFramesAndInvalidatesOnChange() {
        val cache = ChartFrameCache()
        var buildCount = 0
        val first = cache.getOrBuild(sessions, width = 800f, height = 400f) {
            buildCount++
            ChartFrameLayout(
                sessions = sessions,
                corners = emptyList(),
                labelVals = emptyList(),
                yMap = emptyMap(),
                slotWidth = 100f,
                gap = 4f,
                bars = emptyList(),
                labelPills = emptyList(),
                dateTicks = emptyList()
            )
        }
        val second = cache.getOrBuild(sessions, width = 800f, height = 400f) {
            buildCount++
            error("Should hit cache on subsequent animation frames")
        }
        assertSame(first, second)
        assertEquals(1, buildCount)

        // Changing dimensions invalidates cache
        val resized = cache.getOrBuild(sessions, width = 900f, height = 400f) {
            buildCount++
            first.copy(slotWidth = 120f)
        }
        assertNotSame(first, resized)
        assertEquals(2, buildCount)

        // Changing sessions invalidates cache
        val updatedSessions = sessions.take(1)
        val changed = cache.getOrBuild(updatedSessions, width = 900f, height = 400f) {
            buildCount++
            resized.copy(sessions = updatedSessions)
        }
        assertNotSame(resized, changed)
        assertEquals(3, buildCount)
    }

    @Test
    fun batteryStyleChart_morphsMidAnimationAcrossFramesWithoutCrashing() {
        composeRule.mainClock.autoAdvance = false
        val singleDay = listOf(sessions.first())
        var activeSessions by mutableStateOf(singleDay)

        composeRule.setContent {
            Fitnez2Theme(fontMode = "rounded", dynamicColor = false) {
                BatteryStyleChart(
                    sessions = activeSessions,
                    weightUnit = "kg",
                    primaryColor = MaterialTheme.colorScheme.primary,
                    gridColor = Color.Gray,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    barTonalColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(320.dp, 240.dp)
                )
            }
        }

        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        composeRule.onRoot().captureToImage()

        // Switch sessions and step through mid-morph frames (0..320ms) to exercise cached from/to crossfade
        activeSessions = sessions
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(80L)
        composeRule.onRoot().captureToImage()
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onRoot().captureToImage()
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.waitForIdle()
        composeRule.onRoot().captureToImage()
    }
}
