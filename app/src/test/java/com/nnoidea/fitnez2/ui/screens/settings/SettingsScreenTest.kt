package com.nnoidea.fitnez2.ui.screens.settings

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.dataStore
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.components.SettingsGroup
import com.nnoidea.fitnez2.ui.components.SettingsPageScaffold
import com.nnoidea.fitnez2.ui.components.navigation.PredictiveSidePanel
import com.nnoidea.fitnez2.ui.navigation.AppPage
import com.nnoidea.fitnez2.ui.navigation.FitnezApp
import com.nnoidea.fitnez2.ui.screens.developer.DeveloperOptionsScreen
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.flow.first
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
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSettingsItem_renderAndClick() {
        var clicked = false

        composeTestRule.setContent {
            Fitnez2Theme {
                SettingsGroup {
                    item(
                        label = "Language",
                        value = "English",
                        icon = Icons.Default.Language,
                        onClick = { clicked = true }
                    )
                    item(
                        label = "Auto-rotate",
                        value = "Off",
                        onClick = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Language").assertIsDisplayed()
        composeTestRule.onNodeWithText("English").assertIsDisplayed()
        composeTestRule.onNodeWithText("Auto-rotate").assertIsDisplayed()
        composeTestRule.onNodeWithText("Off").assertIsDisplayed()

        composeTestRule.onNodeWithText("Language").performClick()
        assertTrue(clicked)
    }

    @Test
    fun testSettingsPageScaffold_andSettingsGroupDsl_rendersAllItems() {
        var switchChecked by mutableStateOf(false)
        var actionClicked = false

        composeTestRule.setContent {
            Fitnez2Theme {
                SettingsPageScaffold(
                    title = "Developer Options",
                    onBack = {}
                ) {
                    SettingsGroup(title = "General") {
                        item(
                            label = "Color Palette",
                            value = "View theme colors",
                            icon = Icons.Default.Palette,
                            onClick = { actionClicked = true }
                        )
                        switchItem(
                            label = "Dark Mode Override",
                            checked = switchChecked,
                            onCheckedChange = { switchChecked = it }
                        )
                    }

                    SettingsGroup(title = "Custom Section") {
                        custom {
                            Text("Custom Slider Content")
                        }
                    }
                }
            }
        }

        composeTestRule.onNodeWithText("Developer Options").assertIsDisplayed()
        composeTestRule.onNodeWithText("General").assertIsDisplayed()
        composeTestRule.onNodeWithText("Color Palette").assertIsDisplayed()
        composeTestRule.onNodeWithText("View theme colors").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dark Mode Override").assertIsDisplayed()
        composeTestRule.onNodeWithText("Custom Section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Custom Slider Content").assertIsDisplayed()

        composeTestRule.onNodeWithText("Color Palette").performClick()
        assertTrue(actionClicked)

        composeTestRule.onNodeWithText("Dark Mode Override").performClick()
        assertTrue(switchChecked)
    }

    @Test
    fun testSettingsGroup_radioItem_opensDialogAndSelects() {
        var selectedWeight by mutableStateOf("kg")

        composeTestRule.setContent {
            Fitnez2Theme {
                SettingsGroup {
                    radioItem(
                        label = "Weight Unit",
                        value = selectedWeight,
                        options = listOf("kg", "lb"),
                        selected = selectedWeight,
                        onSelected = { selectedWeight = it }
                    )
                }
            }
        }

        // Verify initial render
        composeTestRule.onNodeWithText("Weight Unit").assertIsDisplayed()
        composeTestRule.onNodeWithText("kg").assertIsDisplayed()

        // Click to open dialog
        composeTestRule.onNodeWithText("Weight Unit").performClick()

        // Verify dialog options displayed
        composeTestRule.onNodeWithText("lb").assertIsDisplayed()

        // Select lb
        composeTestRule.onNodeWithText("lb").performClick()
        assertEquals("lb", selectedWeight)
    }

    @Test
    fun testSettingsGroup_expressiveStyling_rendersAndFunctions() {
        var clicked = false

        composeTestRule.setContent {
            Fitnez2Theme {
                SettingsGroup(
                    title = "Expressive Group"
                ) {
                    item(
                        label = "Item One",
                        value = "Value One",
                        icon = Icons.Default.Language,
                        iconContainerColor = androidx.compose.ui.graphics.Color.Cyan,
                        onClick = { clicked = true }
                    )
                    item(
                        label = "Item Two",
                        value = "Value Two",
                        showChevron = true,
                        onClick = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Expressive Group").assertIsDisplayed()
        composeTestRule.onNodeWithText("Item One").assertIsDisplayed()
        composeTestRule.onNodeWithText("Value One").assertIsDisplayed()
        composeTestRule.onNodeWithText("Item Two").assertIsDisplayed()
        composeTestRule.onNodeWithText("Value Two").assertIsDisplayed()

        composeTestRule.onNodeWithText("Item One").performClick()
        assertTrue(clicked)
    }

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var settingsService: SettingsService
    private lateinit var container: AppContainer

    @Before
    fun setUp(): Unit = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.dataStore.edit { it.clear() }
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsService = SettingsService(context)
        container = AppContainer(context, database, settingsService)
        LocalizationManager.setLanguage(null)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testSettingsGroup_nightModeRadioItem_rendersAndSelects() {
        var selectedHour by mutableIntStateOf(0)

        composeTestRule.setContent {
            Fitnez2Theme {
                SettingsGroup {
                    radioItem(
                        label = "Night Owl Mode",
                        value = if (selectedHour == 0) "Off (00:00)" else String.format(java.util.Locale.US, "%02d:00", selectedHour),
                        options = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12),
                        selected = selectedHour,
                        onSelected = { selectedHour = it },
                        labelProvider = { if (it == 0) "Off (00:00)" else String.format(java.util.Locale.US, "%02d:00", it) }
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Night Owl Mode").assertIsDisplayed()
        composeTestRule.onNodeWithText("Off (00:00)").assertIsDisplayed()

        // Click to open dialog
        composeTestRule.onNodeWithText("Night Owl Mode").performClick()

        // Select 01:00
        composeTestRule.onNodeWithText("01:00").assertIsDisplayed()
        composeTestRule.onNodeWithText("01:00").performClick()
        assertEquals(1, selectedHour)
    }

    @Test
    fun testSettingsScreen_rendersInExpectedGroupsAndOrder() {
        composeTestRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    SettingsScreen(onOpenDrawer = {})
                }
            }
        }

        // Group 1: Language, In-App Fonts, Auto-rotate
        composeTestRule.onNodeWithText("Language").assertIsDisplayed()
        composeTestRule.onNodeWithText("In-App Font").assertIsDisplayed()
        composeTestRule.onNodeWithText("Auto-rotate").assertIsDisplayed()

        // Group 2: Weight Unit, Default Exercise Values, Night Owl Mode
        composeTestRule.onNodeWithText("Weight Unit").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Default Exercise Values").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Night Owl Mode").performScrollTo().assertIsDisplayed()

        // Group 3: Export Data, Import Data
        composeTestRule.onNodeWithText("Export Data").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Import Data").performScrollTo().assertIsDisplayed()

        // Group 4: Reset tutorials visible, Developer Options hidden by default
        composeTestRule.onNodeWithText(EnglishStrings.labelResetTutorials).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptions).assertDoesNotExist()
    }

    @Test
    fun testSettingsScreen_developerOptionsClicked_whenEnabled_invokesCallback(): Unit = runBlocking {
        settingsService.setDeveloperOptionsEnabled(true)
        var developerNavigated = false
        composeTestRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    SettingsScreen(
                        onOpenDrawer = {},
                        onNavigateToDeveloper = { developerNavigated = true }
                    )
                }
            }
        }

        composeTestRule.waitUntil(3_000) {
            composeTestRule.onAllNodes(
                androidx.compose.ui.test.hasText(EnglishStrings.labelDeveloperOptions)
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptions).performScrollTo().performClick()
        assertTrue(developerNavigated)
    }

    @Test
    fun testDeveloperOptions_versionTenTapsUnlockAndHideButtonRehides(): Unit = runBlocking {
        lateinit var globalUiState: GlobalUiState
        var showDrawer by mutableStateOf(false)
        var showDeveloperScreen by mutableStateOf(false)
        var developerBackCalled = false

        composeTestRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            androidx.compose.runtime.LaunchedEffect(globalUiState, showDrawer) {
                globalUiState.isOverlayOpen = showDrawer
            }
            Fitnez2Theme(fontMode = globalUiState.fontMode) {
                ProvideGlobalUiState(
                    container = container,
                    state = globalUiState
                ) {
                    when {
                        showDeveloperScreen -> DeveloperOptionsScreen(
                            onBack = {
                                developerBackCalled = true
                                showDeveloperScreen = false
                            }
                        )
                        showDrawer -> PredictiveSidePanel(
                            currentRoute = AppPage.Settings.route,
                            onItemClick = {},
                            onVersionClick = { globalUiState.onVersionButtonTapped() }
                        )
                        else -> SettingsScreen(
                            onOpenDrawer = { showDrawer = true },
                            onNavigateToDeveloper = { showDeveloperScreen = true }
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(false, globalUiState.developerOptionsEnabled)
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptions).assertDoesNotExist()

        // Open drawer and tap version 9 times -> countdown shows "1 taps away"
        showDrawer = true
        composeTestRule.waitForIdle()
        repeat(9) {
            composeTestRule.onNodeWithTag("drawer_version_button").performClick()
            composeTestRule.waitForIdle()
        }
        assertEquals(false, globalUiState.developerOptionsEnabled)
        assertEquals(
            EnglishStrings.labelDeveloperOptionsStepsAway(1),
            globalUiState.snackbarHostState.currentSnackbarData?.visuals?.message
        )
        composeTestRule.waitUntil(3_000) {
            composeTestRule.onAllNodes(
                androidx.compose.ui.test.hasText(EnglishStrings.labelDeveloperOptionsStepsAway(1))
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptionsStepsAway(1)).assertIsDisplayed()

        // 10th tap unlocks and persists
        composeTestRule.onNodeWithTag("drawer_version_button").performClick()
        composeTestRule.waitUntil(3_000) {
            globalUiState.developerOptionsEnabled &&
                composeTestRule.onAllNodes(
                    androidx.compose.ui.test.hasText(EnglishStrings.labelDeveloperOptionsEnabled)
                ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptionsEnabled).assertIsDisplayed()
        composeTestRule.waitUntil(3_000) {
            runBlocking { settingsService.developerOptionsEnabledFlow.first() }
        }

        // Extra tap when already enabled reports already enabled
        composeTestRule.onNodeWithTag("drawer_version_button").performClick()
        composeTestRule.waitUntil(3_000) {
            composeTestRule.onAllNodes(
                androidx.compose.ui.test.hasText(EnglishStrings.labelDeveloperOptionsAlreadyEnabled)
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptionsAlreadyEnabled).assertIsDisplayed()

        // Dismiss active toast/snackbar, close drawer -> Developer Options now visible and opens DeveloperOptionsScreen
        globalUiState.snackbarHostState.currentSnackbarData?.dismiss()
        showDrawer = false
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptions).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(showDeveloperScreen)

        // Tap "Hide Developer Options" at the end -> hides, persists, shows feedback, and navigates back
        composeTestRule.onNodeWithText(EnglishStrings.devHideDeveloperOptions).performScrollTo().performClick()
        composeTestRule.waitUntil(3_000) {
            developerBackCalled &&
                composeTestRule.onAllNodes(
                    androidx.compose.ui.test.hasText(EnglishStrings.labelDeveloperOptionsHidden)
                ).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(false, globalUiState.developerOptionsEnabled)
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptionsHidden).assertIsDisplayed()
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptions).assertDoesNotExist()
        composeTestRule.waitUntil(3_000) {
            runBlocking { !settingsService.developerOptionsEnabledFlow.first() }
        }

        // Clear the settings snackbar before tapping the drawer footer underneath it.
        globalUiState.snackbarHostState.currentSnackbarData?.dismiss()
        composeTestRule.waitForIdle()
        // Reopen drawer and tap version 10 times again -> re-enables Developer Options
        showDrawer = true
        composeTestRule.waitForIdle()
        repeat(10) {
            composeTestRule.onNodeWithTag("drawer_version_button").performClick()
            composeTestRule.waitForIdle()
        }
        showDrawer = false
        composeTestRule.waitUntil(3_000) {
            globalUiState.developerOptionsEnabled && runBlocking { settingsService.developerOptionsEnabledFlow.first() }
        }
        assertTrue(globalUiState.developerOptionsEnabled)
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptions).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun resetVersionTapCount_clearsPartialTapProgress() {
        lateinit var globalUiState: GlobalUiState
        composeTestRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
        }
        composeTestRule.waitForIdle()

        repeat(6) { globalUiState.onVersionButtonTapped() }
        globalUiState.resetVersionTapCount()
        repeat(9) { globalUiState.onVersionButtonTapped() }
        assertEquals(false, globalUiState.developerOptionsEnabled)

        assertTrue(globalUiState.onVersionButtonTapped())
        assertTrue(globalUiState.developerOptionsEnabled)
    }

    @Test
    fun fitnezApp_drawerVersionTapsResetOnCloseAndHideButtonFlow(): Unit = runBlocking {
        lateinit var globalUiState: GlobalUiState
        composeTestRule.setContent {
            globalUiState = rememberGlobalUiState(settingsService)
            FitnezApp(
                container = container,
                globalUiState = globalUiState,
                initialRoute = AppPage.Settings.route
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptions).assertDoesNotExist()

        // Open real PredictiveNavigationDrawer, tap version 5 times, then close drawer via Settings item
        composeTestRule.onNodeWithContentDescription(EnglishStrings.labelOpenDrawer).performClick()
        composeTestRule.waitUntil(3_000) {
            composeTestRule.onAllNodes(hasText(EnglishStrings.labelAppName)).fetchSemanticsNodes().isNotEmpty()
        }
        repeat(5) {
            composeTestRule.onNodeWithTag("drawer_version_button").performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNode(hasText(EnglishStrings.labelSettings) and hasClickAction()).performClick()
        composeTestRule.waitUntil(3_000) { !globalUiState.isOverlayOpen }

        // Reopen drawer: partial tap count reset, so 9 taps gives "1 taps away" instead of unlocking
        composeTestRule.onNodeWithContentDescription(EnglishStrings.labelOpenDrawer).performClick()
        composeTestRule.waitUntil(3_000) { globalUiState.isOverlayOpen }
        repeat(9) {
            composeTestRule.onNodeWithTag("drawer_version_button").performClick()
            composeTestRule.waitForIdle()
        }
        assertEquals(false, globalUiState.developerOptionsEnabled)
        composeTestRule.waitUntil(3_000) {
            composeTestRule.onAllNodes(hasText(EnglishStrings.labelDeveloperOptionsStepsAway(1)))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // 10th tap unlocks Developer Options; dismiss snackbar and close drawer
        composeTestRule.onNodeWithTag("drawer_version_button").performClick()
        composeTestRule.waitUntil(3_000) { globalUiState.developerOptionsEnabled }
        globalUiState.snackbarHostState.currentSnackbarData?.dismiss()
        composeTestRule.onNode(hasText(EnglishStrings.labelSettings) and hasClickAction()).performClick()
        composeTestRule.waitUntil(3_000) { !globalUiState.isOverlayOpen }

        // Navigate into Developer Options from Settings and re-hide via bottom button
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptions).performScrollTo().performClick()
        composeTestRule.waitUntil(3_000) {
            composeTestRule.onAllNodes(hasText(EnglishStrings.devHideDeveloperOptions))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(EnglishStrings.devHideDeveloperOptions).performScrollTo().performClick()
        composeTestRule.waitUntil(3_000) {
            !globalUiState.developerOptionsEnabled &&
                composeTestRule.onAllNodes(hasText(EnglishStrings.labelSettings)).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(EnglishStrings.labelDeveloperOptions).assertDoesNotExist()
        assertEquals(false, settingsService.developerOptionsEnabledFlow.first())
    }
}
