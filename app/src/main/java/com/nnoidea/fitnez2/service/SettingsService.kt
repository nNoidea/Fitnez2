package com.nnoidea.fitnez2.service

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.nnoidea.fitnez2.data.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SettingsService private constructor(
    private val repository: SettingsRepository
) {
    constructor(context: Context) : this(SettingsRepository(context))

    internal constructor(dataStore: DataStore<Preferences>) : this(SettingsRepository(dataStore))

    val languageCodeFlow: Flow<String?> = repository.languageCodeFlow

    val weightUnitFlow: Flow<String> = repository.weightUnitFlow

    val defaultSetsFlow: Flow<String> = repository.defaultSetsFlow

    val defaultRepsFlow: Flow<String> = repository.defaultRepsFlow

    val defaultWeightFlow: Flow<String> = repository.defaultWeightFlow

    val rotationModeFlow: Flow<String> = repository.rotationModeFlow

    val fontModeFlow: Flow<String> = repository.fontModeFlow

    val graphRangeFlow: Flow<String> = repository.graphRangeFlow

    val graphMetricFlow: Flow<String> = repository.graphMetricFlow

    val nightModeHourFlow: Flow<Int> = repository.nightModeHourFlow

    val autoBackupUriFlow: Flow<String?> = repository.autoBackupUriFlow

    val autoBackupLastTimeFlow: Flow<Long?> = repository.autoBackupLastTimeFlow

    val autoBackupLastErrorFlow: Flow<String?> = repository.autoBackupLastErrorFlow

    val dismissedTutorialsFlow: Flow<Set<String>> = repository.dismissedTutorialsFlow

    val developerOptionsEnabledFlow: Flow<Boolean> = repository.developerOptionsEnabledFlow

    suspend fun setLanguageCode(code: String?) {
        repository.setLanguageCode(code)
    }

    suspend fun setWeightUnit(unit: String) {
        repository.setWeightUnit(unit)
    }

    suspend fun setDefaultSets(value: String) {
        repository.setDefaultSets(value)
    }

    suspend fun setDefaultReps(value: String) {
        repository.setDefaultReps(value)
    }

    suspend fun setDefaultWeight(value: String) {
        repository.setDefaultWeight(value)
    }

    suspend fun setRotationMode(mode: String) {
        repository.setRotationMode(mode)
    }

    suspend fun setFontMode(mode: String) {
        repository.setFontMode(mode)
    }

    suspend fun setGraphRange(range: String) {
        repository.setGraphRange(range)
    }

    suspend fun setGraphMetric(metric: String) {
        repository.setGraphMetric(metric)
    }

    suspend fun setNightModeHour(hour: Int) {
        repository.setNightModeHour(hour)
    }

    suspend fun setAutoBackupUri(uri: String?) {
        repository.setAutoBackupUri(uri)
    }

    suspend fun setAutoBackupLastTime(epochMillis: Long?) {
        repository.setAutoBackupLastTime(epochMillis)
    }

    suspend fun setAutoBackupLastError(error: String?) {
        repository.setAutoBackupLastError(error)
    }

    suspend fun dismissTutorial(id: String) {
        repository.dismissTutorial(id)
    }

    suspend fun resetTutorials() {
        repository.resetTutorials()
    }

    suspend fun setDeveloperOptionsEnabled(enabled: Boolean) {
        repository.setDeveloperOptionsEnabled(enabled)
    }
}
