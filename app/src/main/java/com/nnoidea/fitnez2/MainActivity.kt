package com.nnoidea.fitnez2

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.nnoidea.fitnez2.core.RotationMode
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.ui.common.UiSignal
import com.nnoidea.fitnez2.ui.common.rememberGlobalUiState
import com.nnoidea.fitnez2.ui.navigation.AppPage
import com.nnoidea.fitnez2.ui.navigation.FitnezApp

/**
 * Resolves the NavHost start destination from an incoming intent extra.
 */
internal fun resolveInitialRoute(requestedRoute: String?): String {
    if (requestedRoute != null && AppPage.entries.any { it.route == requestedRoute }) {
        return requestedRoute
    }
    return AppPage.Timeline.route
}

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_PAGE_ROUTE = "extra_page_route"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val scope = rememberCoroutineScope()
            val settingsService = remember { SettingsService(applicationContext) }
            val globalUiState = rememberGlobalUiState(settingsService)
            val database = remember {
                AppDatabase.getDatabase(applicationContext, scope) {
                    globalUiState.emitSignal(UiSignal.DatabaseSeeded)
                }
            }
            val container = remember { AppContainer(applicationContext, database, settingsService) }

            val rotationMode = globalUiState.rotationMode
            LaunchedEffect(rotationMode) {
                requestedOrientation = when (rotationMode) {
                    RotationMode.ON -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                    RotationMode.OFF -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }

            val initialRoute = remember {
                resolveInitialRoute(intent.getStringExtra(EXTRA_PAGE_ROUTE))
            }

            FitnezApp(
                container = container,
                globalUiState = globalUiState,
                initialRoute = initialRoute
            )
        }
    }
}
