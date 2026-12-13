package com.nnoidea.fitnez2.ui.screens.developer

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.createDeterministicComposeRule
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.After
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
class DeveloperOptionsScreenTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val composeRule = createDeterministicComposeRule(testDispatcher)

    private lateinit var database: AppDatabase
    private lateinit var settingsService: SettingsService
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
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
    fun seasonalTitlesShowcase_displaysAllFourSeasonsAndClosesCleanly() {
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    DeveloperOptionsScreen(onBack = {})
                }
            }
        }

        composeRule.onNodeWithText(EnglishStrings.devSeasonalTitles).assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(EnglishStrings.devSeasonWinter).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.devSeasonSpring).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.devSeasonSummer).assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.devSeasonAutumn).assertIsDisplayed()
        composeRule.onAllNodesWithTag("drawer_season", useUnmergedTree = true).assertCountEquals(4)

        composeRule.onNodeWithText(EnglishStrings.labelClose).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("drawer_season", useUnmergedTree = true).assertCountEquals(0)
    }
}
