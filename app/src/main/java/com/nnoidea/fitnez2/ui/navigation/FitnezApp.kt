package com.nnoidea.fitnez2.ui.navigation

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.ui.common.GlobalSnackbarHost
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.common.ProvideGlobalUiState
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.navigation.PredictiveNavigationDrawer
import com.nnoidea.fitnez2.ui.components.navigation.PredictiveSidePanel
import com.nnoidea.fitnez2.ui.components.navigation.rememberPredictiveDrawerState
import com.nnoidea.fitnez2.ui.screens.developer.DeveloperOptionsScreen
import com.nnoidea.fitnez2.ui.screens.graph.GraphScreen
import com.nnoidea.fitnez2.ui.screens.monthly.MonthlyScreen
import com.nnoidea.fitnez2.ui.screens.settings.SettingsScreen
import com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheetState
import com.nnoidea.fitnez2.ui.screens.timeline.TimelineScreen
import com.nnoidea.fitnez2.ui.screens.timeline.rememberHomeBottomSheetState
import com.nnoidea.fitnez2.ui.screens.workout.WorkoutScreen
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val DRAWER_ENABLED_ROUTES = setOf(
    AppPage.Timeline.route,
    AppPage.Monthly.route,
    AppPage.Graph.route,
    AppPage.Settings.route
)

@Composable
fun FitnezApp(
    container: AppContainer,
    globalUiState: GlobalUiState,
    initialRoute: String
) {
    val scope = rememberCoroutineScope()

    LaunchedEffect(container.autoBackupService) {
        container.autoBackupService.observeDatabaseChanges()
    }

    Fitnez2Theme(fontMode = globalUiState.fontMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            val navController = rememberNavController()
            val drawerState = rememberPredictiveDrawerState(initialValue = DrawerValue.Closed)
            var drawerPredictiveProgress by remember { mutableFloatStateOf(0f) }

            val view = LocalView.current
            val isDrawerOpen = drawerState.isOpen && drawerState.targetValue == DrawerValue.Open
            LaunchedEffect(isDrawerOpen) {
                globalUiState.isOverlayOpen = isDrawerOpen
                if (!isDrawerOpen) {
                    globalUiState.resetVersionTapCount()
                }
            }

            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination?.route?.substringBefore("?") ?: AppPage.Timeline.route

            ProvideGlobalUiState(
                container = container,
                state = globalUiState,
                renderSnackbarHost = false
            ) {
                val homeBottomSheetState = rememberHomeBottomSheetState()

                Box(modifier = Modifier.fillMaxSize()) {
                    PredictiveNavigationDrawer(
                        drawerState = drawerState,
                        gesturesEnabled = currentDestination in DRAWER_ENABLED_ROUTES,
                        isDragBlocked = { globalUiState.isDragReorderActive },
                        edgeOnly = currentDestination == AppPage.Monthly.route,
                        drawerContent = {
                            PredictiveSidePanel(
                                currentRoute = currentDestination,
                                predictiveProgress = drawerPredictiveProgress,
                                onVersionClick = {
                                    val unlocked = globalUiState.onVersionButtonTapped()
                                    if (unlocked) {
                                        HapticEngine.performConfirm(view)
                                    } else {
                                        HapticEngine.performClockTick(view)
                                    }
                                },
                                onItemClick = { clickedRoute ->
                                    scope.launch { drawerState.close() }
                                    if (clickedRoute != currentDestination) {
                                        homeBottomSheetState.collapse()
                                        if (clickedRoute != AppPage.Timeline.route) {
                                            homeBottomSheetState.exitDayEditMode()
                                        }
                                        navController.navigate(clickedRoute) {
                                            popUpTo(AppPage.TIMELINE_ROUTE_PATTERN) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            )
                        }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AppNavHost(
                                navController = navController,
                                initialRoute = initialRoute,
                                homeBottomSheetState = homeBottomSheetState,
                                onOpenDrawer = { scope.launch { drawerState.open() } }
                            )
                            if (!globalUiState.isSnackbarOverDrawer) {
                                GlobalSnackbarHost(state = globalUiState, overDrawer = false)
                            }
                        }
                    }

                    if (globalUiState.isSnackbarOverDrawer) {
                        GlobalSnackbarHost(state = globalUiState, overDrawer = true)
                    }
                }

                // Registered AFTER PredictiveNavigationDrawer / AppNavHost so the side panel
                // takes precedence over NavHost on NavigationEventDispatcher (LIFO).
                // Screen-level BottomSheets disable their own back handler while isOverlayOpen is true.
                PredictiveBackHandler(enabled = isDrawerOpen) { progress ->
                    try {
                        progress.collect { backEvent ->
                            drawerPredictiveProgress = backEvent.progress
                        }
                        scope.launch {
                            drawerState.close()
                            drawerPredictiveProgress = 0f
                        }
                    } catch (_: CancellationException) {
                        drawerPredictiveProgress = 0f
                    }
                }
            }
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    initialRoute: String,
    homeBottomSheetState: HomeBottomSheetState,
    onOpenDrawer: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = initialRoute,
        enterTransition = { slideInHorizontally { it / 3 } + fadeIn() },
        exitTransition = { slideOutHorizontally { -it / 3 } + fadeOut() },
        popEnterTransition = { slideInHorizontally { -it / 3 } + fadeIn() },
        popExitTransition = { slideOutHorizontally { it / 3 } + fadeOut() },
        predictivePopEnterTransition = { slideInHorizontally { -it / 3 } + fadeIn() },
        predictivePopExitTransition = { slideOutHorizontally { it / 3 } + fadeOut() }
    ) {
        composable(
            route = AppPage.TIMELINE_ROUTE_PATTERN,
            arguments = listOf(
                navArgument(AppPage.ARG_TARGET_DATE) {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument(AppPage.ARG_EDIT_MODE) {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val targetDate = backStackEntry.arguments?.getLong(AppPage.ARG_TARGET_DATE)?.takeIf { it != -1L }
            val editMode = backStackEntry.arguments?.getBoolean(AppPage.ARG_EDIT_MODE) ?: false
            TimelineScreen(
                targetDate = targetDate,
                editMode = editMode,
                onOpenDrawer = onOpenDrawer,
                onNavigateToWorkout = { workoutId -> navController.navigate(AppPage.workoutRoute(workoutId)) },
                bottomSheetState = homeBottomSheetState
            )
        }

        composable(AppPage.Monthly.route) {
            MonthlyScreen(
                onOpenDrawer = onOpenDrawer,
                onNavigateToTimelineDate = { epochMillis ->
                    homeBottomSheetState.collapse()
                    navController.navigate(AppPage.timelineRoute(epochMillis)) {
                        popUpTo(AppPage.TIMELINE_ROUTE_PATTERN) { inclusive = true }
                    }
                },
                onEditTimelineDate = { epochMillis ->
                    homeBottomSheetState.collapse()
                    navController.navigate(AppPage.timelineRoute(epochMillis, editMode = true)) {
                        popUpTo(AppPage.TIMELINE_ROUTE_PATTERN) { inclusive = true }
                    }
                }
            )
        }

        composable(AppPage.Graph.route) {
            GraphScreen(
                onOpenDrawer = onOpenDrawer,
                bottomSheetState = homeBottomSheetState
            )
        }

        composable(AppPage.Settings.route) {
            SettingsScreen(
                onOpenDrawer = onOpenDrawer,
                onNavigateToDeveloper = { navController.navigate(AppPage.Developer.route) }
            )
        }

        composable(
            route = AppPage.WORKOUT_ROUTE_PATTERN,
            arguments = listOf(
                navArgument(AppPage.ARG_WORKOUT_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val workoutId = backStackEntry.arguments?.getString(AppPage.ARG_WORKOUT_ID)
            WorkoutScreen(
                workoutId = workoutId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppPage.Developer.route) {
            DeveloperOptionsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
