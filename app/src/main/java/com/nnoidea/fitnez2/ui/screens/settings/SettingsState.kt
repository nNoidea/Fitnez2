package com.nnoidea.fitnez2.ui.screens.settings

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.nnoidea.fitnez2.BuildConfig
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.service.AutoBackupService
import com.nnoidea.fitnez2.service.BackupService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.ui.common.LocalAutoBackupService
import com.nnoidea.fitnez2.ui.common.LocalBackupService
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalSettingsService
import com.nnoidea.fitnez2.ui.common.UiSignal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Stable
class SettingsState(
    private val settingsService: SettingsService,
    private val backupService: BackupService,
    private val autoBackupService: AutoBackupService,
    private val scope: CoroutineScope,
    private val onShowMessage: (String) -> Unit,
    private val onDatabaseSeeded: suspend () -> Unit,
    private val onResetTutorials: () -> Unit = {}
) {
    var defaultSets by mutableStateOf("3")
    var defaultReps by mutableStateOf("10")
    var defaultWeight by mutableStateOf("20")

    var autoBackupUri by mutableStateOf<String?>(AutoBackupService.DEFAULT_DOCUMENTS_LOCATION)
    var autoBackupLastTime by mutableStateOf<Long?>(null)
    var autoBackupLastError by mutableStateOf<String?>(null)
    var showAutoBackupDialog by mutableStateOf(false)

    val isAutoBackupEnabled: Boolean get() = autoBackupUri != null

    val autoBackupFolderPath: String
        get() = autoBackupUri?.let(AutoBackupService::extractFolderDisplayPath).orEmpty()

    var showDefaultsDialog by mutableStateOf(false)
    var showImportConfirmation by mutableStateOf(false)
    private var pendingImportUri by mutableStateOf<Uri?>(null)
    var isExporting by mutableStateOf(false)
    var isImporting by mutableStateOf(false)
    var importingTitle by mutableStateOf("")

    fun generateExportFileName(
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        versionName: String = BuildConfig.VERSION_NAME
    ): String = AutoBackupService.manualFileName(
        date = now.atZone(zoneId).toLocalDate(),
        versionName = versionName
    )

    fun exportData(uri: Uri?) {
        if (uri == null) return
        isExporting = true
        scope.launch {
            val result = backupService.exportData(uri)
            isExporting = false
            val message = if (result.isSuccess) {
                globalLocalization.labelExportSuccess
            } else {
                globalLocalization.labelExportFailed
            }
            onShowMessage(message)
        }
    }

    fun requestImport(uri: Uri?) {
        if (uri == null) return
        pendingImportUri = uri
        showImportConfirmation = true
    }

    fun dismissImport() {
        showImportConfirmation = false
        pendingImportUri = null
    }

    fun confirmImport() {
        showImportConfirmation = false
        val uri = pendingImportUri ?: return
        pendingImportUri = null
        isImporting = true
        importingTitle = globalLocalization.labelClearingDatabase
        scope.launch {
            val result = backupService.importData(uri)
            isImporting = false
            if (result.isSuccess) {
                onDatabaseSeeded()
                onShowMessage(globalLocalization.labelImportSuccess)
            } else {
                onShowMessage(globalLocalization.labelImportFailed)
            }
        }
    }

    fun formatLastBackupTime(
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String? {
        val lastMillis = autoBackupLastTime ?: return null
        val savedDateTime = Instant.ofEpochMilli(lastMillis).atZone(zoneId)
        val pattern = if (savedDateTime.toLocalDate() == now.atZone(zoneId).toLocalDate()) {
            "HH:mm"
        } else {
            "yyyy-MM-dd HH:mm"
        }
        return DateTimeFormatter.ofPattern(pattern, Locale.getDefault()).format(savedDateTime)
    }

    fun autoBackupSummary(
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        if (!isAutoBackupEnabled) return globalLocalization.labelAutoBackupOff
        if (autoBackupLastError != null) return globalLocalization.labelAutoBackupFolderError
        val locationLabel = autoBackupFolderPath.trimEnd('/')
        val formattedTime = formatLastBackupTime(now, zoneId)
        return if (formattedTime != null) {
            "$locationLabel · $formattedTime"
        } else {
            locationLabel
        }
    }

    fun enableDefaultAutoBackup() {
        scope.launch {
            val result = autoBackupService.enableDefault()
            val message = if (result.isSuccess) {
                globalLocalization.labelAutoBackupEnabled
            } else {
                globalLocalization.labelAutoBackupFailed
            }
            onShowMessage(message)
        }
    }

    fun onAutoBackupFolderSelected(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val result = autoBackupService.enable(uri)
            val message = if (result.isSuccess) {
                globalLocalization.labelAutoBackupEnabled
            } else {
                globalLocalization.labelAutoBackupFailed
            }
            onShowMessage(message)
        }
    }

    fun disableAutoBackup() {
        showAutoBackupDialog = false
        scope.launch {
            autoBackupService.disable()
            onShowMessage(globalLocalization.labelAutoBackupDisabled)
        }
    }

    fun saveDefaults(validSets: Int, validReps: Int, validWeight: Double) {
        scope.launch {
            settingsService.setDefaultSets(validSets.toString())
            settingsService.setDefaultReps(validReps.toString())
            settingsService.setDefaultWeight(validWeight.toString())
            showDefaultsDialog = false
        }
    }

    fun resetTutorials() {
        onResetTutorials()
        onShowMessage(globalLocalization.labelTutorialsReset)
    }
}

@Composable
fun rememberSettingsState(): SettingsState {
    val settingsService = LocalSettingsService.current
    val backupService = LocalBackupService.current
    val autoBackupService = LocalAutoBackupService.current
    val globalUiState = LocalGlobalUiState.current
    val scope = rememberCoroutineScope()

    val state = remember(settingsService, backupService, autoBackupService, globalUiState) {
        SettingsState(
            settingsService = settingsService,
            backupService = backupService,
            autoBackupService = autoBackupService,
            scope = scope,
            onShowMessage = { globalUiState.showSnackbar(it) },
            onDatabaseSeeded = { globalUiState.emitSignal(UiSignal.DatabaseSeeded) },
            onResetTutorials = { globalUiState.resetTutorials() }
        )
    }

    val defaultSets by settingsService.defaultSetsFlow.collectAsState(initial = "3")
    val defaultReps by settingsService.defaultRepsFlow.collectAsState(initial = "10")
    val defaultWeight by settingsService.defaultWeightFlow.collectAsState(initial = "20")
    val autoBackupUri by settingsService.autoBackupUriFlow.collectAsState(
        initial = AutoBackupService.DEFAULT_DOCUMENTS_LOCATION
    )
    val autoBackupLastTime by settingsService.autoBackupLastTimeFlow.collectAsState(initial = null)
    val autoBackupLastError by settingsService.autoBackupLastErrorFlow.collectAsState(initial = null)
    state.defaultSets = defaultSets
    state.defaultReps = defaultReps
    state.defaultWeight = defaultWeight
    state.autoBackupUri = autoBackupUri
    state.autoBackupLastTime = autoBackupLastTime
    state.autoBackupLastError = autoBackupLastError

    return state
}
