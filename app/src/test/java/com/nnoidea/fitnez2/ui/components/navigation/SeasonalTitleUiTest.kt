package com.nnoidea.fitnez2.ui.components.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.graphics.toPixelMap
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.ui.WorkoutTrackerUiFixture
import com.nnoidea.fitnez2.ui.navigation.AppPage
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import java.time.Month
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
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
        lateinit var drawer: PredictiveDrawerState
        lateinit var scope: CoroutineScope
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Fitnez2Theme {
                drawer = rememberPredictiveDrawerState(initialValue = DrawerValue.Closed)
                scope = rememberCoroutineScope()
                PredictiveNavigationDrawer(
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
}
