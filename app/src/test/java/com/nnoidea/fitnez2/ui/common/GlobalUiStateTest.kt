package com.nnoidea.fitnez2.ui.common

import android.content.Context
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.TutorialId
import com.nnoidea.fitnez2.data.dataStore
import com.nnoidea.fitnez2.service.SettingsService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GlobalUiStateTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var settingsService: SettingsService

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.dataStore.edit { it.clear() }
        settingsService = SettingsService(context)
    }

    @Test
    fun resetTutorials_doesNotRevertToStaleDataStoreEmission() = runBlocking {
        settingsService.dismissTutorial(TutorialId.EXERCISE_PICKER.tag)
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
        composeRule.waitUntil(3_000) {
            runBlocking { settingsService.dismissedTutorialsFlow.first().isEmpty() }
        }
        composeRule.waitForIdle()

        assertEquals(emptySet<String>(), globalUiState.dismissedTutorials)
        assertFalse(
            "Stale DataStore emission overwrote resetTutorials(): $observedAfterReset",
            observedAfterReset.any { TutorialId.EXERCISE_PICKER.tag in it }
        )
    }

    @Test
    fun switchNightModeHour_doesNotRevertToStaleDataStoreEmission() = runBlocking {
        settingsService.setNightModeHour(4)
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
        composeRule.waitUntil(3_000) {
            runBlocking { settingsService.nightModeHourFlow.first() == 0 }
        }
        composeRule.waitForIdle()

        assertEquals(0, globalUiState.nightModeHour)
        assertFalse(
            "Stale DataStore emission overwrote switchNightModeHour(0): $observedAfterSwitch",
            observedAfterSwitch.any { it == 4 }
        )
    }

    @Test
    fun applyPersisted_ignoresStaleEmissionWhileOptimisticWriteIsInFlight() = runBlocking {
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

            // Drain both queued writes; afterwards external persisted updates apply normally.
            var appliedAfterSettled = false
            withTimeout(3_000) {
                while (!appliedAfterSettled) {
                    scheduler.runCurrent()
                    state.applyPersisted(GlobalUiState.KEY_DISMISSED_TUTORIALS) {
                        appliedAfterSettled = true
                    }
                    if (!appliedAfterSettled) delay(10)
                }
            }
            assertTrue(appliedAfterSettled)
            assertEquals(emptySet<String>(), settingsService.dismissedTutorialsFlow.first())
        } finally {
            scope.cancel()
        }
    }
}
