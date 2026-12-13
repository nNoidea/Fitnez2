package com.nnoidea.fitnez2.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.ui.components.tutorial.LocalTutorialState
import com.nnoidea.fitnez2.ui.components.tutorial.TutorialState
import kotlinx.coroutines.launch

val LocalGlobalUiState = staticCompositionLocalOf<GlobalUiState> {
    error("No GlobalUiState provided")
}

@Composable
fun rememberGlobalUiState(settingsService: SettingsService): GlobalUiState {
    val scope = rememberCoroutineScope()

    val state = remember(settingsService, scope) {
        GlobalUiState(scope, settingsService)
    }

    // Sync persistence -> State / LocalizationManager
    LaunchedEffect(state) {
        launch {
            settingsService.languageCodeFlow.collect { code ->
                state.applyPersisted(GlobalUiState.KEY_LANGUAGE) {
                    val lang = if (code != null) LocalizationManager.getLanguageByCode(code) else null
                    if (LocalizationManager.selectedLanguage != lang) {
                        LocalizationManager.setLanguage(lang)
                    }
                }
            }
        }
        launch {
            settingsService.weightUnitFlow.collect { unit ->
                state.applyPersisted(GlobalUiState.KEY_WEIGHT_UNIT) { state.weightUnit = unit }
            }
        }
        launch {
            settingsService.rotationModeFlow.collect { mode ->
                state.applyPersisted(GlobalUiState.KEY_ROTATION_MODE) { state.rotationMode = mode }
            }
        }
        launch {
            settingsService.fontModeFlow.collect { mode ->
                state.applyPersisted(GlobalUiState.KEY_FONT_MODE) { state.fontMode = mode }
            }
        }
        launch {
            settingsService.nightModeHourFlow.collect { hour ->
                state.applyPersisted(GlobalUiState.KEY_NIGHT_MODE_HOUR) { state.nightModeHour = hour }
            }
        }
        launch {
            settingsService.dismissedTutorialsFlow.collect { dismissed ->
                state.applyPersisted(GlobalUiState.KEY_DISMISSED_TUTORIALS) { state.dismissedTutorials = dismissed }
            }
        }
        launch {
            settingsService.developerOptionsEnabledFlow.collect { enabled ->
                state.applyPersisted(GlobalUiState.KEY_DEVELOPER_OPTIONS) { state.developerOptionsEnabled = enabled }
            }
        }
    }

    return state
}

@Composable
fun ProvideGlobalUiState(
    container: AppContainer,
    state: GlobalUiState = rememberGlobalUiState(container.settingsService),
    renderSnackbarHost: Boolean = true,
    content: @Composable () -> Unit
) {
    ProvideAppServices(container = container) {
        val tutorialState = remember(state) {
            TutorialState(
                isHidden = { it.tag in state.dismissedTutorials },
                onDismiss = state::dismissTutorial
            )
        }
        CompositionLocalProvider(
            LocalGlobalUiState provides state,
            LocalTutorialState provides tutorialState
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                content()
                if (renderSnackbarHost) {
                    GlobalSnackbarHost(state = state, overDrawer = state.isSnackbarOverDrawer)
                }
            }
        }
    }
}

/**
 * Renders [GlobalUiState.snackbarHostState].
 * - Regular screen snackbars ([overDrawer] = false) stay anchored at the bottom of the screen
 *   so the side panel slides cleanly on top of them without moving them.
 * - Drawer-originated snackbars ([overDrawer] = true, e.g. version tap countdown) sit cleanly
 *   above the drawer's Settings/Version footer.
 */
@Composable
internal fun BoxScope.GlobalSnackbarHost(
    state: GlobalUiState,
    overDrawer: Boolean = false
) {
    if (state.snackbarHostState.currentSnackbarData == null) return
    val snackbarModifier = when {
        overDrawer -> Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 148.dp)
        state.snackbarBottomInset > 0.dp -> Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = state.snackbarBottomInset)
        else -> Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
    }
    SnackbarHost(
        hostState = state.snackbarHostState,
        modifier = snackbarModifier
    )
}
