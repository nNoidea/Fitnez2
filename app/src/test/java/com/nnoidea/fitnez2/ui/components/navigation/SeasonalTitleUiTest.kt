package com.nnoidea.fitnez2.ui.components.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.ui.WorkoutTrackerUiFixture
import com.nnoidea.fitnez2.ui.navigation.AppPage
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import java.time.LocalDate
import java.time.Month
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SeasonalTitleUiTest : WorkoutTrackerUiFixture() {

    @Test
    fun seasonalThemeFor_onlyShowsForOneMonthWindowsAndStaysPlainOtherwise() {
        // Winter: Dec 15 – Jan 14
        assertNull(seasonalThemeFor(LocalDate.of(2026, Month.DECEMBER, 14)))
        assertEquals(SeasonalTheme.Winter, seasonalThemeFor(LocalDate.of(2026, Month.DECEMBER, 15)))
        assertEquals(SeasonalTheme.Winter, seasonalThemeFor(LocalDate.of(2027, Month.JANUARY, 1)))
        assertEquals(SeasonalTheme.Winter, seasonalThemeFor(LocalDate.of(2027, Month.JANUARY, 14)))
        assertNull(seasonalThemeFor(LocalDate.of(2027, Month.JANUARY, 15)))

        // Spring: Apr 1 – Apr 30
        assertNull(seasonalThemeFor(LocalDate.of(2026, Month.MARCH, 31)))
        assertEquals(SeasonalTheme.Spring, seasonalThemeFor(LocalDate.of(2026, Month.APRIL, 1)))
        assertEquals(SeasonalTheme.Spring, seasonalThemeFor(LocalDate.of(2026, Month.APRIL, 30)))
        assertNull(seasonalThemeFor(LocalDate.of(2026, Month.MAY, 1)))

        // Summer: Jul 1 – Jul 31
        assertNull(seasonalThemeFor(LocalDate.of(2026, Month.JUNE, 30)))
        assertEquals(SeasonalTheme.Summer, seasonalThemeFor(LocalDate.of(2026, Month.JULY, 1)))
        assertEquals(SeasonalTheme.Summer, seasonalThemeFor(LocalDate.of(2026, Month.JULY, 31)))
        assertNull(seasonalThemeFor(LocalDate.of(2026, Month.AUGUST, 1)))

        // Autumn: Oct 1 – Oct 31
        assertNull(seasonalThemeFor(LocalDate.of(2026, Month.SEPTEMBER, 30)))
        assertEquals(SeasonalTheme.Autumn, seasonalThemeFor(LocalDate.of(2026, Month.OCTOBER, 1)))
        assertEquals(SeasonalTheme.Autumn, seasonalThemeFor(LocalDate.of(2026, Month.OCTOBER, 31)))
        assertNull(seasonalThemeFor(LocalDate.of(2026, Month.NOVEMBER, 1)))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun seasonalTitle_eachSeasonHasDistinctMotionAndKeepsTheAppName() {
        val seasons = SeasonalTheme.entries
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Fitnez2Theme {
                Column { seasons.forEach { DrawerBrandHeader(it) } }
            }
        }
        composeRule.mainClock.advanceTimeBy(128)
        composeRule.onAllNodes(hasText(EnglishStrings.labelAppName)).assertCountEquals(4)
        val scenes = composeRule.onAllNodesWithTag("drawer_season").assertCountEquals(4)
        fun frames() = seasons.indices.map { index ->
            val image = scenes[index].captureToImage()
            IntArray(image.width * image.height).also { image.readPixels(it) }
        }
        val initial = frames()
        composeRule.mainClock.advanceTimeBy(800)
        val later = frames()
        seasons.indices.forEach { index ->
            assertTrue("Static title in ${seasons[index]}", !initial[index].contentEquals(later[index]))
            assertTrue((0 until index).none { initial[it].contentEquals(initial[index]) })
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun seasonalTitle_animatesOnlyInTheVisibleDrawerDuringActiveWindow() {
        lateinit var drawer: PredictiveDrawerState
        lateinit var scope: CoroutineScope
        val activeDate = LocalDate.of(2026, Month.DECEMBER, 25)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Fitnez2Theme {
                drawer = rememberPredictiveDrawerState(initialValue = DrawerValue.Closed)
                scope = rememberCoroutineScope()
                PredictiveNavigationDrawer(
                    drawerState = drawer,
                    drawerContent = {
                        PredictiveSidePanel(AppPage.Timeline.route, onItemClick = {}, today = activeDate)
                    }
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
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun seasonalTitle_staysPlainOutsideSeasonalWindows() {
        val offSeasonDate = LocalDate.of(2026, Month.FEBRUARY, 15)
        composeRule.setContent {
            Fitnez2Theme {
                val drawer = rememberPredictiveDrawerState(initialValue = DrawerValue.Open)
                PredictiveNavigationDrawer(
                    drawerState = drawer,
                    drawerContent = {
                        PredictiveSidePanel(AppPage.Timeline.route, onItemClick = {}, today = offSeasonDate)
                    }
                ) {}
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.labelAppName).assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_season").assertDoesNotExist()
    }
}
