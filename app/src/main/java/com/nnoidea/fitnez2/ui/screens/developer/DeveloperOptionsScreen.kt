package com.nnoidea.fitnez2.ui.screens.developer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalStressTestService
import com.nnoidea.fitnez2.ui.components.SettingsGroup
import com.nnoidea.fitnez2.ui.components.SettingsPageScaffold
import com.nnoidea.fitnez2.ui.components.dialog.DialogAction
import com.nnoidea.fitnez2.ui.components.dialog.LoadingDialog
import com.nnoidea.fitnez2.ui.components.dialog.PredictiveConfirmationDialog
import com.nnoidea.fitnez2.ui.components.dialog.PredictiveContentDialog
import com.nnoidea.fitnez2.ui.components.navigation.DrawerBrandHeader
import com.nnoidea.fitnez2.ui.components.navigation.SeasonalTheme
import kotlinx.coroutines.launch

@Composable
fun DeveloperOptionsScreen(onBack: () -> Unit) {
    val globalUiState = LocalGlobalUiState.current
    val stressTestService = LocalStressTestService.current
    val scope = rememberCoroutineScope()
    var showColorPalette by remember { mutableStateOf(false) }
    var showSeasonalTitles by remember { mutableStateOf(false) }
    var showStressTestDialog by remember { mutableStateOf(false) }
    var isStressTestRunning by remember { mutableStateOf(false) }
    var stressTestProgressMessage by remember { mutableStateOf("") }
    var stressTestProgressValue by remember { mutableFloatStateOf(0f) }
    var showLoadingShowcase by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme

    SettingsPageScaffold(
        title = globalLocalization.labelDeveloperOptions,
        onBack = onBack
    ) {
        SettingsGroup {
            item(
                label = globalLocalization.devColorPalette,
                value = globalLocalization.devViewColors,
                icon = Icons.Default.Palette,
                iconContainerColor = colorScheme.primaryContainer,
                iconTint = colorScheme.onPrimaryContainer,
                onClick = { showColorPalette = true }
            )
            item(
                label = globalLocalization.devSeasonalTitles,
                value = globalLocalization.devSeasonalTitlesDescription,
                icon = Icons.Default.AutoAwesome,
                iconContainerColor = colorScheme.secondaryContainer,
                iconTint = colorScheme.onSecondaryContainer,
                onClick = { showSeasonalTitles = true }
            )
        }

        SettingsGroup(title = globalLocalization.devDatabase) {
            item(
                label = globalLocalization.devRunStressTest,
                value = globalLocalization.devStressTestDescription,
                icon = Icons.Default.Storage,
                iconContainerColor = colorScheme.errorContainer,
                iconTint = colorScheme.onErrorContainer,
                onClick = { showStressTestDialog = true }
            )
            item(
                label = globalLocalization.devLoadingIndicators,
                value = globalLocalization.devLoadingIndicatorsDescription,
                icon = Icons.Default.Star,
                iconContainerColor = colorScheme.tertiaryContainer,
                iconTint = colorScheme.onTertiaryContainer,
                onClick = { showLoadingShowcase = true }
            )
        }

        SettingsGroup {
            item(
                label = globalLocalization.devHideDeveloperOptions,
                value = "",
                icon = Icons.Default.VisibilityOff,
                iconContainerColor = colorScheme.surfaceVariant,
                iconTint = colorScheme.onSurfaceVariant,
                onClick = {
                    globalUiState.switchDeveloperOptionsEnabled(false)
                    globalUiState.showSnackbar(globalLocalization.labelDeveloperOptionsHidden)
                    onBack()
                }
            )
        }
    }

    DeveloperDialogs(
        showColorPalette = showColorPalette,
        showSeasonalTitles = showSeasonalTitles,
        showStressTestDialog = showStressTestDialog,
        isStressTestRunning = isStressTestRunning,
        stressTestProgressValue = stressTestProgressValue,
        stressTestProgressMessage = stressTestProgressMessage,
        showLoadingShowcase = showLoadingShowcase,
        onDismissColorPalette = { showColorPalette = false },
        onDismissSeasonalTitles = { showSeasonalTitles = false },
        onDismissStressTest = { showStressTestDialog = false },
        onConfirmStressTest = {
            showStressTestDialog = false
            isStressTestRunning = true
            scope.launch {
                try {
                    stressTestService.runStressTest { progress, message ->
                        stressTestProgressValue = progress
                        stressTestProgressMessage = message
                    }
                } finally {
                    isStressTestRunning = false
                    stressTestProgressMessage = ""
                    stressTestProgressValue = 0f
                }
            }
        },
        onDismissLoadingShowcase = { showLoadingShowcase = false }
    )
}

@Composable
private fun DeveloperDialogs(
    showColorPalette: Boolean,
    showSeasonalTitles: Boolean,
    showStressTestDialog: Boolean,
    isStressTestRunning: Boolean,
    stressTestProgressValue: Float,
    stressTestProgressMessage: String,
    showLoadingShowcase: Boolean,
    onDismissColorPalette: () -> Unit,
    onDismissSeasonalTitles: () -> Unit,
    onDismissStressTest: () -> Unit,
    onConfirmStressTest: () -> Unit,
    onDismissLoadingShowcase: () -> Unit
) {
    if (showColorPalette) {
        ColorPaletteDialog(
            show = true,
            onDismissRequest = onDismissColorPalette
        )
    }

    if (showSeasonalTitles) {
        SeasonalTitlesDialog(
            show = true,
            onDismissRequest = onDismissSeasonalTitles
        )
    }

    if (showStressTestDialog) {
        PredictiveConfirmationDialog(
            show = true,
            onDismissRequest = onDismissStressTest,
            title = globalLocalization.devStressTestConfirmTitle,
            message = globalLocalization.devStressTestConfirmMessage,
            confirmLabel = globalLocalization.devWipeAndGenerate,
            isDestructive = true,
            onConfirm = onConfirmStressTest
        )
    }

    LoadingDialog(
        show = isStressTestRunning,
        title = globalLocalization.devGeneratingData,
        progress = stressTestProgressValue.takeIf { it > 0f },
        message = stressTestProgressMessage.ifEmpty { null }
    )

    if (showLoadingShowcase) {
        LoadingShowcaseDialog(
            show = true,
            onDismiss = onDismissLoadingShowcase
        )
    }
}

@Composable
private fun SeasonalTitlesDialog(
    show: Boolean,
    onDismissRequest: () -> Unit
) {
    val seasons = listOf(
        globalLocalization.devSeasonWinter to SeasonalTheme.Winter,
        globalLocalization.devSeasonSpring to SeasonalTheme.Spring,
        globalLocalization.devSeasonSummer to SeasonalTheme.Summer,
        globalLocalization.devSeasonAutumn to SeasonalTheme.Autumn
    )
    PredictiveContentDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        title = globalLocalization.devSeasonalTitles,
        dismissAction = DialogAction(
            label = globalLocalization.labelClose,
            onClick = onDismissRequest
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            seasons.forEach { (label, season) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = DrawerDefaults.modalContainerColor,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DrawerBrandHeader(season = season)
                    }
                }
            }
        }
    }
}
