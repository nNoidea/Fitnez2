package com.nnoidea.fitnez2.service

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.nnoidea.fitnez2.InMemoryPreferencesDataStore
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.core.TutorialStep
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsServiceTest {

    private lateinit var dataStore: InMemoryPreferencesDataStore
    private lateinit var settingsService: SettingsService

    @Before
    fun setUp() {
        dataStore = InMemoryPreferencesDataStore()
        settingsService = createTestSettingsService(dataStore)
    }

    @Test
    fun tutorialUpdate_clearsAllHiddenIdsOnceEvenAfterSkippedReleases() = runTest {
        val version = intPreferencesKey("tutorial_version")
        val hidden = stringSetPreferencesKey("dismissed_tutorials")
        val latest = TutorialStep.entries.maxOf { it.version }
        dataStore.edit {
            it[version] = 400
            it[hidden] = setOf("workout", "timeline", "graph")
        }
        settingsService.setWeightUnit("lbs")

        assertEquals(emptySet<String>(), settingsService.dismissedTutorialsFlow.first())
        assertEquals("lbs", settingsService.weightUnitFlow.first())

        settingsService.dismissTutorial("timeline")
        assertEquals(latest, dataStore.data.first()[version])
        settingsService.dismissTutorial("workout")
        val restarted = createTestSettingsService(dataStore)
        assertEquals(setOf("timeline", "workout"), restarted.dismissedTutorialsFlow.first())
    }

    @Test
    fun tutorialUpdate_discardsOldKeysEvenWhenHidePrecedesFirstRead() = runTest {
        dataStore.edit {
            it[stringSetPreferencesKey("dismissed_tutorials")] = setOf("timeline@500", "workout")
        }
        settingsService.dismissTutorial("graph")
        assertEquals(setOf("graph"), settingsService.dismissedTutorialsFlow.first())
    }

    @Test
    fun setAndGetLanguageCode() = runTest {
        settingsService.setLanguageCode("de")
        assertEquals("de", settingsService.languageCodeFlow.first())

        settingsService.setLanguageCode(null)
        assertEquals(null, settingsService.languageCodeFlow.first())
    }

    @Test
    fun setAndGetWeightUnit() = runTest {
        settingsService.setWeightUnit("lbs")
        assertEquals("lbs", settingsService.weightUnitFlow.first())

        settingsService.setWeightUnit("kg")
        assertEquals("kg", settingsService.weightUnitFlow.first())
    }

    @Test
    fun setAndGetDefaultSetsRepsWeight() = runTest {
        settingsService.setDefaultSets("4")
        assertEquals("4", settingsService.defaultSetsFlow.first())

        settingsService.setDefaultReps("12")
        assertEquals("12", settingsService.defaultRepsFlow.first())

        settingsService.setDefaultWeight("85.5")
        assertEquals("85.5", settingsService.defaultWeightFlow.first())
    }

    @Test
    fun setAndGetRotationAndFontMode() = runTest {
        settingsService.setRotationMode("ON")
        assertEquals("ON", settingsService.rotationModeFlow.first())

        settingsService.setFontMode("LARGE")
        assertEquals("LARGE", settingsService.fontModeFlow.first())
    }

    @Test
    fun setAndGetGraphRangeAndMetric() = runTest {
        assertEquals("SEVEN", settingsService.graphRangeFlow.first())
        assertEquals("MAX_WEIGHT", settingsService.graphMetricFlow.first())

        settingsService.setGraphRange("THIRTY")
        assertEquals("THIRTY", settingsService.graphRangeFlow.first())

        settingsService.setGraphMetric("VOLUME")
        assertEquals("VOLUME", settingsService.graphMetricFlow.first())
    }

    @Test
    fun setAndGetNightModeHour() = runTest {
        assertEquals(0, settingsService.nightModeHourFlow.first())

        settingsService.setNightModeHour(4)
        assertEquals(4, settingsService.nightModeHourFlow.first())

        settingsService.setNightModeHour(12)
        assertEquals(12, settingsService.nightModeHourFlow.first())
    }

    @Test
    fun setAndGetDeveloperOptionsEnabled() = runTest {
        assertEquals(false, settingsService.developerOptionsEnabledFlow.first())

        settingsService.setDeveloperOptionsEnabled(true)
        assertEquals(true, settingsService.developerOptionsEnabledFlow.first())

        settingsService.setDeveloperOptionsEnabled(false)
        assertEquals(false, settingsService.developerOptionsEnabledFlow.first())
    }

    @Test
    fun autoBackupUri_defaultsToDocumentsFolderAndPersistsOffState() = runTest {
        assertEquals(AutoBackupService.DEFAULT_DOCUMENTS_LOCATION, settingsService.autoBackupUriFlow.first())

        settingsService.setAutoBackupUri(null)
        assertEquals(null, settingsService.autoBackupUriFlow.first())

        settingsService.setAutoBackupUri(AutoBackupService.DEFAULT_DOCUMENTS_LOCATION)
        assertEquals(AutoBackupService.DEFAULT_DOCUMENTS_LOCATION, settingsService.autoBackupUriFlow.first())
    }
}
