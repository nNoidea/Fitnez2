package com.nnoidea.fitnez2.ui.screens.developer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalStressTestService
import com.nnoidea.fitnez2.ui.components.SettingsGroup
import com.nnoidea.fitnez2.ui.components.SettingsPageScaffold
import com.nnoidea.fitnez2.ui.components.dialog.LoadingDialog
import com.nnoidea.fitnez2.ui.components.dialog.PredictiveConfirmationDialog
import kotlinx.coroutines.launch

@Composable
fun DeveloperOptionsScreen(onBack: () -> Unit) {
    val globalUiState = LocalGlobalUiState.current
    val stressTestService = LocalStressTestService.current
    val scope = rememberCoroutineScope()
    var showColorPalette by remember { mutableStateOf(false) }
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
        showStressTestDialog = showStressTestDialog,
        isStressTestRunning = isStressTestRunning,
        stressTestProgressValue = stressTestProgressValue,
        stressTestProgressMessage = stressTestProgressMessage,
        showLoadingShowcase = showLoadingShowcase,
        onDismissColorPalette = { showColorPalette = false },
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
    showStressTestDialog: Boolean,
    isStressTestRunning: Boolean,
    stressTestProgressValue: Float,
    stressTestProgressMessage: String,
    showLoadingShowcase: Boolean,
    onDismissColorPalette: () -> Unit,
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
