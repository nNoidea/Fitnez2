package com.nnoidea.fitnez2.ui.components.navigation

import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.ui.WorkoutTrackerUiFixture
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.navigation.AppPage
import com.nnoidea.fitnez2.ui.screens.monthly.MonthlyScreen
import com.nnoidea.fitnez2.ui.screens.timeline.TimelineScreen
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DrawerNavigationUiTest : WorkoutTrackerUiFixture() {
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
}
