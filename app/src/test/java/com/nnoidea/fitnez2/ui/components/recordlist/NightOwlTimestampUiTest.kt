package com.nnoidea.fitnez2.ui.components.recordlist

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.dataStore
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.models.RecordWithExercise
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.runBlocking
import org.junit.After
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
@Config(sdk = [34], qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NightOwlTimestampUiTest {

    @get:Rule
    val composeRule = createComposeRule()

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
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun rolledOverNightOwlTimestamp_showsMoonIconBeforeTimestamp(): Unit = runBlocking {
        settingsService.setNightModeHour(4)
        val zone = ZoneId.systemDefault()
        val earlyMorning = LocalDate.of(2026, 10, 6).atTime(1, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val item = RecordWithExercise(
            record = Record(id = "r1", exerciseId = "e1", sets = 3, reps = 10, weight = 80.0, date = earlyMorning),
            exerciseName = "Squat"
        )
        val expanded = mutableStateMapOf<String, Boolean>()
        val timestamps = mutableStateMapOf("r1" to 1L)

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    RecordListGroupCard(
                        groupRecords = listOf(item),
                        isLight = false,
                        isTopGroup = true,
                        showCollapse = false,
                        showSwipe = false,
                        showHeaders = false,
                        weightUnit = "kg",
                        expandedRecordIds = expanded,
                        timestampTokens = timestamps,
                        showTimestamp = {},
                        onUpdateRequest = null,
                        onDeleteRequest = null,
                        onDeleteGroupRequest = null,
                        prevRenderItem = null
                    )
                }
            }
        }

        composeRule.waitForIdle()
        val moonBounds = composeRule.onNodeWithTag("night_owl_timestamp_icon", useUnmergedTree = true)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val timeBounds = composeRule.onNodeWithText("01:00:00", useUnmergedTree = true)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Moon icon must render before timestamp (moonRight=${moonBounds.right}, timeLeft=${timeBounds.left})",
            moonBounds.right <= timeBounds.left
        )
    }

    @Test
    fun normalEveningTimestamp_doesNotShowMoonIcon(): Unit = runBlocking {
        settingsService.setNightModeHour(4)
        val zone = ZoneId.systemDefault()
        val evening = LocalDate.of(2026, 10, 5).atTime(23, 0, 0).atZone(zone).toInstant().toEpochMilli()
        val item = RecordWithExercise(
            record = Record(id = "r2", exerciseId = "e1", sets = 3, reps = 10, weight = 80.0, date = evening),
            exerciseName = "Squat"
        )
        val expanded = mutableStateMapOf<String, Boolean>()
        val timestamps = mutableStateMapOf("r2" to 1L)

        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(container = container, state = globalUiState) {
                    RecordListGroupCard(
                        groupRecords = listOf(item),
                        isLight = false,
                        isTopGroup = true,
                        showCollapse = false,
                        showSwipe = false,
                        showHeaders = false,
                        weightUnit = "kg",
                        expandedRecordIds = expanded,
                        timestampTokens = timestamps,
                        showTimestamp = {},
                        onUpdateRequest = null,
                        onDeleteRequest = null,
                        onDeleteGroupRequest = null,
                        prevRenderItem = null
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("23:00:00", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("night_owl_timestamp_icon", useUnmergedTree = true).assertDoesNotExist()
    }
}
