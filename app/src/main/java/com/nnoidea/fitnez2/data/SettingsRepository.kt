package com.nnoidea.fitnez2.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nnoidea.fitnez2.core.TutorialStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private val LANGUAGE_KEY = stringPreferencesKey("language_code")

    val languageCodeFlow: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[LANGUAGE_KEY]
        }

    private val WEIGHT_UNIT_KEY = stringPreferencesKey("weight_unit")

    val weightUnitFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[WEIGHT_UNIT_KEY] ?: "kg"
        }

    suspend fun setWeightUnit(unit: String) {
        context.dataStore.edit { preferences ->
            preferences[WEIGHT_UNIT_KEY] = unit
        }
    }

    suspend fun setLanguageCode(code: String?) {
        context.dataStore.edit { preferences ->
            if (code == null) {
                preferences.remove(LANGUAGE_KEY)
            } else {
                preferences[LANGUAGE_KEY] = code
            }
        }
    }

    private val DEFAULT_SETS_KEY = stringPreferencesKey("default_sets")
    private val DEFAULT_REPS_KEY = stringPreferencesKey("default_reps")
    private val DEFAULT_WEIGHT_KEY = stringPreferencesKey("default_weight")

    val defaultSetsFlow: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[DEFAULT_SETS_KEY] ?: "3" }

    val defaultRepsFlow: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[DEFAULT_REPS_KEY] ?: "10" }

    val defaultWeightFlow: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[DEFAULT_WEIGHT_KEY] ?: "20" }

    suspend fun setDefaultSets(value: String) {
        context.dataStore.edit { it[DEFAULT_SETS_KEY] = value }
    }

    suspend fun setDefaultReps(value: String) {
        context.dataStore.edit { it[DEFAULT_REPS_KEY] = value }
    }

    suspend fun setDefaultWeight(value: String) {
        context.dataStore.edit { it[DEFAULT_WEIGHT_KEY] = value }
    }

    private val ROTATION_MODE_KEY = stringPreferencesKey("rotation_mode")

    val rotationModeFlow: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[ROTATION_MODE_KEY] ?: com.nnoidea.fitnez2.core.RotationMode.SYSTEM }

    suspend fun setRotationMode(mode: String) {
        context.dataStore.edit { it[ROTATION_MODE_KEY] = mode }
    }

    private val FONT_MODE_KEY = stringPreferencesKey("in_app_font")

    val fontModeFlow: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[FONT_MODE_KEY] ?: com.nnoidea.fitnez2.core.FontMode.ROUNDED }

    suspend fun setFontMode(mode: String) {
        context.dataStore.edit { it[FONT_MODE_KEY] = mode }
    }

    private val GRAPH_RANGE_KEY = stringPreferencesKey("graph_range")

    val graphRangeFlow: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[GRAPH_RANGE_KEY] ?: "SEVEN" }

    suspend fun setGraphRange(range: String) {
        context.dataStore.edit { it[GRAPH_RANGE_KEY] = range }
    }

    private val GRAPH_METRIC_KEY = stringPreferencesKey("graph_metric")

    val graphMetricFlow: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[GRAPH_METRIC_KEY] ?: "MAX_WEIGHT" }

    suspend fun setGraphMetric(metric: String) {
        context.dataStore.edit { it[GRAPH_METRIC_KEY] = metric }
    }

    private val NIGHT_MODE_HOUR_KEY = intPreferencesKey("night_mode_rollover_hour")

    val nightModeHourFlow: Flow<Int> = context.dataStore.data
        .map { preferences -> preferences[NIGHT_MODE_HOUR_KEY] ?: 0 }

    suspend fun setNightModeHour(hour: Int) {
        context.dataStore.edit { it[NIGHT_MODE_HOUR_KEY] = hour }
    }

    private val AUTO_BACKUP_URI_KEY = stringPreferencesKey("auto_backup_uri")
    private val AUTO_BACKUP_LAST_TIME_KEY = longPreferencesKey("auto_backup_last_time")
    private val AUTO_BACKUP_LAST_ERROR_KEY = stringPreferencesKey("auto_backup_last_error")

    val autoBackupUriFlow: Flow<String?> = context.dataStore.data
        .map { preferences ->
            when (val stored = preferences[AUTO_BACKUP_URI_KEY]) {
                null -> DEFAULT_AUTO_BACKUP_LOCATION
                AUTO_BACKUP_DISABLED_SENTINEL -> null
                else -> stored
            }
        }

    val autoBackupLastTimeFlow: Flow<Long?> = context.dataStore.data
        .map { preferences -> preferences[AUTO_BACKUP_LAST_TIME_KEY] }

    val autoBackupLastErrorFlow: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[AUTO_BACKUP_LAST_ERROR_KEY] }

    suspend fun setAutoBackupUri(uri: String?) {
        context.dataStore.edit { preferences ->
            preferences[AUTO_BACKUP_URI_KEY] = uri ?: AUTO_BACKUP_DISABLED_SENTINEL
        }
    }

    suspend fun setAutoBackupLastTime(epochMillis: Long?) {
        context.dataStore.edit { preferences ->
            if (epochMillis == null) {
                preferences.remove(AUTO_BACKUP_LAST_TIME_KEY)
            } else {
                preferences[AUTO_BACKUP_LAST_TIME_KEY] = epochMillis
            }
        }
    }

    suspend fun setAutoBackupLastError(error: String?) {
        context.dataStore.edit { preferences ->
            if (error == null) {
                preferences.remove(AUTO_BACKUP_LAST_ERROR_KEY)
            } else {
                preferences[AUTO_BACKUP_LAST_ERROR_KEY] = error
            }
        }
    }

    private val DISMISSED_TUTORIALS_KEY = stringSetPreferencesKey("dismissed_tutorials")
    private val TUTORIAL_VERSION_KEY = intPreferencesKey("tutorial_version")
    private val latestTutorialVersion = TutorialStep.entries.maxOf { it.version }

    // All hides expire together. The first Hide after an update replaces the old set.
    private fun Preferences.hiddenTutorials(): Set<String> =
        if (this[TUTORIAL_VERSION_KEY] == latestTutorialVersion) this[DISMISSED_TUTORIALS_KEY].orEmpty() else emptySet()

    val dismissedTutorialsFlow: Flow<Set<String>> = context.dataStore.data.map { it.hiddenTutorials() }

    suspend fun dismissTutorial(id: String) {
        context.dataStore.edit { preferences ->
            preferences[DISMISSED_TUTORIALS_KEY] = preferences.hiddenTutorials() + id
            preferences[TUTORIAL_VERSION_KEY] = latestTutorialVersion
        }
    }

    suspend fun resetTutorials() {
        context.dataStore.edit { preferences ->
            preferences.remove(DISMISSED_TUTORIALS_KEY)
        }
    }

    private val DEVELOPER_OPTIONS_ENABLED_KEY = booleanPreferencesKey("developer_options_enabled")

    val developerOptionsEnabledFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[DEVELOPER_OPTIONS_ENABLED_KEY] ?: false }

    suspend fun setDeveloperOptionsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DEVELOPER_OPTIONS_ENABLED_KEY] = enabled
        }
    }

    companion object {
        const val DEFAULT_AUTO_BACKUP_RELATIVE_DIR = "Documents/Fitnez2"
        const val DEFAULT_AUTO_BACKUP_LOCATION = "mediastore:$DEFAULT_AUTO_BACKUP_RELATIVE_DIR"
        const val AUTO_BACKUP_DISABLED_SENTINEL = "off"
    }
}
