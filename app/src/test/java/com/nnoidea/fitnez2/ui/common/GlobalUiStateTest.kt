package com.nnoidea.fitnez2.ui.common

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import com.nnoidea.fitnez2.InMemoryPreferencesDataStore
import com.nnoidea.fitnez2.createDeterministicComposeRule
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.runDeterministic
import com.nnoidea.fitnez2.core.TutorialId
import com.nnoidea.fitnez2.service.SettingsService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GlobalUiStateTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val composeRule = createDeterministicComposeRule(testDispatcher)

    private lateinit var dataStore: InMemoryPreferencesDataStore
    private lateinit var settingsService: SettingsService

    @Before
    fun setUp() {
        dataStore = InMemoryPreferencesDataStore()
        settingsService = createTestSettingsService(dataStore)
    }

    @Test
    fun resetTutorials_doesNotRevertToStaleDataStoreEmission() {
        runDeterministic(testDispatcher) {
            settingsService.dismissTutorial(TutorialId.EXERCISE_PICKER.tag)
        }
        lateinit var globalUiState: GlobalUiState
        val observedAfterReset = mutableListOf<Set<String>>()
        var tracking = false

        composeRule.setContent {
            val state = rememberGlobalUiState(settingsService)
            globalUiState = state
            LaunchedEffect(state) {
                snapshotFlow { state.dismissedTutorials }.collect {
                    if (tracking) observedAfterReset.add(it)
                }
            }
        }

        // Trigger reset before/while DataStore's initial dismissed set is being collected on Main.
        composeRule.runOnUiThread {
            tracking = true
            globalUiState.resetTutorials()
        }
        composeRule.waitForIdle()
        testDispatcher.scheduler.runCurrent()
        composeRule.waitForIdle()

        assertEquals(emptySet<String>(), runDeterministic(testDispatcher) { settingsService.dismissedTutorialsFlow.first() })
        assertEquals(emptySet<String>(), globalUiState.dismissedTutorials)
        assertFalse(
            "Stale DataStore emission overwrote resetTutorials(): $observedAfterReset",
            observedAfterReset.any { TutorialId.EXERCISE_PICKER.tag in it }
        )
    }

    @Test
    fun switchNightModeHour_doesNotRevertToStaleDataStoreEmission() {
        runDeterministic(testDispatcher) {
            settingsService.setNightModeHour(4)
        }
        lateinit var globalUiState: GlobalUiState
        val observedAfterSwitch = mutableListOf<Int>()
        var tracking = false

        composeRule.setContent {
            val state = rememberGlobalUiState(settingsService)
            globalUiState = state
            LaunchedEffect(state) {
                snapshotFlow { state.nightModeHour }.collect {
                    if (tracking) observedAfterSwitch.add(it)
                }
            }
        }

        composeRule.runOnUiThread {
            tracking = true
            globalUiState.switchNightModeHour(0)
        }
        composeRule.waitForIdle()
        testDispatcher.scheduler.runCurrent()
        composeRule.waitForIdle()

        assertEquals(0, runDeterministic(testDispatcher) { settingsService.nightModeHourFlow.first() })
        assertEquals(0, globalUiState.nightModeHour)
        assertFalse(
            "Stale DataStore emission overwrote switchNightModeHour(0): $observedAfterSwitch",
            observedAfterSwitch.any { it == 4 }
        )
    }

    @Test
    fun applyPersisted_ignoresStaleEmissionWhileOptimisticWriteIsInFlight() = runTest {
        val scheduler = TestCoroutineScheduler()
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(scheduler))
        try {
            val state = GlobalUiState(scope, settingsService)
            state.dismissTutorial(TutorialId.EXERCISE_PICKER)
            state.resetTutorials()

            // Before the queued DataStore writes finish, a stale emission must be ignored.
            var appliedWhilePending = false
            state.applyPersisted(GlobalUiState.KEY_DISMISSED_TUTORIALS) {
                appliedWhilePending = true
                state.dismissedTutorials = setOf(TutorialId.EXERCISE_PICKER.tag)
            }
            assertFalse(appliedWhilePending)
            assertEquals(emptySet<String>(), state.dismissedTutorials)

            // Drain both queued writes deterministically; external persisted updates then apply normally.
            scheduler.runCurrent()
            var appliedAfterSettled = false
            state.applyPersisted(GlobalUiState.KEY_DISMISSED_TUTORIALS) {
                appliedAfterSettled = true
            }
            assertTrue(appliedAfterSettled)
            assertEquals(emptySet<String>(), settingsService.dismissedTutorialsFlow.first())
        } finally {
            scope.cancel()
        }
    }
}
