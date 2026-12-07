package com.nnoidea.fitnez2.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.nnoidea.fitnez2.core.FontMode
import com.nnoidea.fitnez2.core.RotationMode
import com.nnoidea.fitnez2.core.localization.EnStrings
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.components.SettingsGroup
import com.nnoidea.fitnez2.ui.components.SettingsGroupScope
import com.nnoidea.fitnez2.ui.components.SettingsPageScaffold
import com.nnoidea.fitnez2.ui.components.dialog.LoadingDialog

@Composable
fun SettingsScreen(
    onOpenDrawer: () -> Unit,
    onNavigateToDeveloper: (() -> Unit)? = null
) {
    val globalState = LocalGlobalUiState.current
    val state = rememberSettingsState()
    val colorScheme = MaterialTheme.colorScheme

    val exportLauncher = rememberLauncherForActivityResult(
        contract = CreateDocumentInDocumentsFolder("application/json")
    ) { uri -> state.exportData(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = OpenDocumentInDocumentsFolder()
    ) { uri -> state.requestImport(uri) }

    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri -> state.onAutoBackupFolderSelected(uri) }

    SettingsPageScaffold(
        title = globalLocalization.labelSettings,
        onOpenDrawer = onOpenDrawer
    ) {
        SettingsGroup {
            appearanceSettingsItems(colorScheme, globalState)
        }

        SettingsGroup {
            workoutSettingsItems(colorScheme, globalState, state)
        }

        SettingsGroup {
            dataManagementItems(
                colorScheme = colorScheme,
                autoBackupSummary = state.autoBackupSummary(),
                onAutoBackupClick = {
                    if (state.isAutoBackupEnabled) {
                        state.showAutoBackupDialog = true
                    } else {
                        state.enableDefaultAutoBackup()
                    }
                },
                onExportClick = { exportLauncher.launch(state.generateExportFileName()) },
                onImportClick = { importLauncher.launch(arrayOf("application/json")) }
            )
        }

        SettingsGroup {
            item(
                label = globalLocalization.labelResetTutorials,
                value = "",
                icon = Icons.Default.RestartAlt,
                iconContainerColor = colorScheme.tertiaryContainer,
                iconTint = colorScheme.onTertiaryContainer,
                onClick = { state.resetTutorials() }
            )

            if (globalState.developerOptionsEnabled) {
                item(
                    label = globalLocalization.labelDeveloperOptions,
                    value = "",
                    icon = Icons.Default.Build,
                    iconContainerColor = colorScheme.surfaceVariant,
                    iconTint = colorScheme.onSurfaceVariant,
                    showChevron = true,
                    onClick = { onNavigateToDeveloper?.invoke() }
                )
            }
        }
    }

    SettingsDialogsOverlay(
        state = state,
        onChangeAutoBackupFolder = {
            state.showAutoBackupDialog = false
            autoBackupFolderLauncher.launch(documentsInitialUri())
        }
    )
}

private fun SettingsGroupScope.appearanceSettingsItems(
    colorScheme: ColorScheme,
    globalState: GlobalUiState
) {
    val languageOptions = listOf<EnStrings?>(null) + LocalizationManager.supportedLanguages
    radioItem(
        label = globalLocalization.labelLanguage,
        value = globalState.selectedLanguage?.languageName ?: globalLocalization.labelSystemLanguage,
        icon = Icons.Default.Language,
        iconContainerColor = colorScheme.primaryContainer,
        iconTint = colorScheme.onPrimaryContainer,
        options = languageOptions,
        selected = globalState.selectedLanguage,
        onSelected = { globalState.switchLanguage(it) },
        labelProvider = { it?.languageName ?: globalLocalization.labelSystemLanguage },
        bodyText = globalLocalization.labelAiTranslationsDisclaimer
    )

    radioItem(
        label = globalLocalization.labelInAppFont,
        value = fontModeLabel(globalState.fontMode),
        icon = Icons.Default.Edit,
        iconContainerColor = colorScheme.tertiaryContainer,
        iconTint = colorScheme.onTertiaryContainer,
        options = FontMode.ALL,
        selected = globalState.fontMode,
        onSelected = { globalState.switchFontMode(it) },
        labelProvider = ::fontModeLabel
    )

    radioItem(
        label = globalLocalization.labelRotation,
        value = rotationModeLabel(globalState.rotationMode),
        icon = Icons.Default.ScreenRotation,
        iconContainerColor = colorScheme.secondaryContainer,
        iconTint = colorScheme.onSecondaryContainer,
        options = RotationMode.ALL,
        selected = globalState.rotationMode,
        onSelected = { globalState.switchRotationMode(it) },
        labelProvider = ::rotationModeLabel
    )
}

private fun SettingsGroupScope.workoutSettingsItems(
    colorScheme: ColorScheme,
    globalState: GlobalUiState,
    state: SettingsState
) {
    radioItem(
        label = globalLocalization.labelWeightUnit,
        value = globalState.weightUnit,
        icon = Icons.Default.FitnessCenter,
        iconContainerColor = colorScheme.tertiaryContainer,
        iconTint = colorScheme.onTertiaryContainer,
        options = listOf(globalLocalization.unitKg, globalLocalization.unitLb),
        selected = globalState.weightUnit,
        onSelected = { globalState.switchWeightUnit(it) },
        labelProvider = { it }
    )

    item(
        label = globalLocalization.labelDefaultExerciseValues,
        value = "${state.defaultSets} x ${state.defaultReps} @ ${state.defaultWeight}",
        icon = Icons.Default.Star,
        iconContainerColor = colorScheme.primaryContainer.copy(alpha = 0.6f),
        iconTint = colorScheme.primary,
        onClick = { state.showDefaultsDialog = true }
    )

    val nightModeOptions = (0..12).toList()
    radioItem(
        label = globalLocalization.labelNightMode,
        value = globalLocalization.labelNightModeHour(globalState.nightModeHour),
        icon = Icons.Default.Bedtime,
        iconContainerColor = colorScheme.primaryContainer.copy(alpha = 0.8f),
        iconTint = colorScheme.onPrimaryContainer,
        options = nightModeOptions,
        selected = globalState.nightModeHour,
        onSelected = { globalState.switchNightModeHour(it) },
        labelProvider = { globalLocalization.labelNightModeHour(it) },
        bodyText = globalLocalization.labelNightModeDescription
    )
}

private fun SettingsGroupScope.dataManagementItems(
    colorScheme: ColorScheme,
    autoBackupSummary: String,
    onAutoBackupClick: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit
) {
    item(
        label = globalLocalization.labelAutoBackup,
        value = autoBackupSummary,
        icon = Icons.Default.Folder,
        iconContainerColor = colorScheme.primaryContainer,
        iconTint = colorScheme.onPrimaryContainer,
        onClick = onAutoBackupClick
    )

    item(
        label = globalLocalization.labelExportData,
        value = "",
        icon = Icons.Default.Share,
        iconContainerColor = colorScheme.secondaryContainer,
        iconTint = colorScheme.onSecondaryContainer,
        onClick = onExportClick
    )

    item(
        label = globalLocalization.labelImportData,
        value = "",
        icon = Icons.Default.ArrowDownward,
        iconContainerColor = colorScheme.tertiaryContainer,
        iconTint = colorScheme.onTertiaryContainer,
        onClick = onImportClick
    )
}

@Composable
private fun SettingsDialogsOverlay(
    state: SettingsState,
    onChangeAutoBackupFolder: () -> Unit
) {
    DefaultValuesEditorDialog(
        show = state.showDefaultsDialog,
        currentDefaults = Defaults(state.defaultSets, state.defaultReps, state.defaultWeight),
        onSave = { validSets, validReps, validWeight ->
            state.saveDefaults(validSets, validReps, validWeight)
        },
        onDismiss = { state.showDefaultsDialog = false }
    )

    ImportConfirmationDialog(
        show = state.showImportConfirmation,
        onConfirm = { state.confirmImport() },
        onDismiss = { state.dismissImport() }
    )

    AutoBackupDialog(
        show = state.showAutoBackupDialog,
        folderPath = state.autoBackupFolderPath,
        lastSavedText = state.formatLastBackupTime(),
        hasError = state.autoBackupLastError != null,
        onChangeFolder = onChangeAutoBackupFolder,
        onTurnOff = { state.disableAutoBackup() },
        onDismiss = { state.showAutoBackupDialog = false }
    )

    LoadingDialog(
        show = state.isExporting,
        title = globalLocalization.labelExportingData,
        progress = null
    )

    LoadingDialog(
        show = state.isImporting,
        title = state.importingTitle,
        progress = null
    )
}

private fun fontModeLabel(mode: String): String = when (mode) {
    FontMode.ROUNDED -> globalLocalization.labelFontGoogleSansFlexRounded
    FontMode.SYSTEM -> globalLocalization.labelFontSystemDefault
    else -> globalLocalization.labelFontSystemDefault
}

private fun rotationModeLabel(mode: String): String = when (mode) {
    RotationMode.SYSTEM -> globalLocalization.labelRotationSystem
    RotationMode.ON -> globalLocalization.labelRotationOn
    RotationMode.OFF -> globalLocalization.labelRotationOff
    else -> globalLocalization.labelRotationSystem
}

internal fun documentsInitialUri(): Uri =
    DocumentsContract.buildDocumentUri(
        "com.android.externalstorage.documents",
        "primary:Documents"
    )

internal class CreateDocumentInDocumentsFolder(
    mimeType: String
) : ActivityResultContracts.CreateDocument(mimeType) {
    override fun createIntent(context: Context, input: String): Intent {
        return super.createIntent(context, input).apply {
            putExtra(DocumentsContract.EXTRA_INITIAL_URI, documentsInitialUri())
        }
    }
}

internal class OpenDocumentInDocumentsFolder : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent {
        return super.createIntent(context, input).apply {
            putExtra(DocumentsContract.EXTRA_INITIAL_URI, documentsInitialUri())
        }
    }
}
