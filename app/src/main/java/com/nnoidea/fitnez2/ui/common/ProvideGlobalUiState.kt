package com.nnoidea.fitnez2.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
                val lang = if (code != null) LocalizationManager.getLanguageByCode(code) else null
                if (LocalizationManager.selectedLanguage != lang) {
                    LocalizationManager.setLanguage(lang)
                }
            }
        }
        launch {
            settingsService.weightUnitFlow.collect { unit ->
                state.weightUnit = unit
            }
        }
        launch {
            settingsService.rotationModeFlow.collect { mode ->
                state.rotationMode = mode
            }
        }
        launch {
            settingsService.fontModeFlow.collect { mode ->
                state.fontMode = mode
            }
        }
        launch {
            settingsService.nightModeHourFlow.collect { hour ->
                state.nightModeHour = hour
            }
        }
        launch {
            settingsService.dismissedTutorialsFlow.collect { dismissed ->
                state.dismissedTutorials = dismissed
            }
        }
        launch {
            settingsService.developerOptionsEnabledFlow.collect { enabled ->
                state.developerOptionsEnabled = enabled
            }
        }
    }

    return state
}

@Composable
fun ProvideGlobalUiState(
    container: AppContainer,
    state: GlobalUiState = rememberGlobalUiState(container.settingsService),
    content: @Composable () -> Unit
) {
    ProvideAppServices(container = container) {
        val tutorialState = remember(state) {
            TutorialState(
                isDismissed = state::isTutorialDismissed,
                onDismiss = state::dismissTutorial
            )
        }
        CompositionLocalProvider(
            LocalGlobalUiState provides state,
            LocalTutorialState provides tutorialState
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                content()
                if (state.snackbarHostState.currentSnackbarData != null) {
                    val snackbarModifier = if (state.isOverlayOpen) {
                        Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 16.dp)
                    } else if (state.snackbarBottomInset > 0.dp) {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = state.snackbarBottomInset)
                    } else {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp)
                    }
                    SnackbarHost(
                        hostState = state.snackbarHostState,
                        modifier = snackbarModifier
                    )
                }
            }
        }
    }
}
