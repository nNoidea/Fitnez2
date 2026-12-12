package com.nnoidea.fitnez2.ui.screens.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalView
import com.nnoidea.fitnez2.ui.common.LocalExerciseService
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalRecordService
import com.nnoidea.fitnez2.ui.common.LocalSettingsService
import com.nnoidea.fitnez2.ui.common.UiSignal
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import java.time.LocalDate

@Composable
fun rememberRecordListState(
    filterExerciseIds: List<String>? = null,
    useAlternatingColors: Boolean = true,
    targetDate: Long? = null,
    editingDay: LocalDate? = null
): RecordListState {
    val scope = rememberCoroutineScope()
    val recordService = LocalRecordService.current
    val exerciseService = LocalExerciseService.current
    val settingsService = LocalSettingsService.current
    val globalUiState = LocalGlobalUiState.current
    val view = LocalView.current

    val weightUnit by settingsService.weightUnitFlow.collectAsState(initial = "kg")
    val exercisesList by exerciseService.getAllExercisesFlow().collectAsState(initial = null)
    val exercisesLoaded = exercisesList != null
    val exerciseMap = remember(exercisesList) {
        exercisesList.orEmpty().associate { it.id to it.name }
    }

    val state = remember(filterExerciseIds, useAlternatingColors) {
        RecordListStateImpl(
            scope = scope,
            recordService = recordService,
            globalUiState = globalUiState,
            onHapticFeedback = { HapticEngine.performViewFeedback(view, it) },
            filterExerciseIds = filterExerciseIds,
            useAlternatingColors = useAlternatingColors
        )
    }

    LaunchedEffect(state, editingDay) {
        state.setEditingDay(editingDay)
    }

    var routeTargetDateConsumed by rememberSaveable(targetDate) { mutableStateOf(false) }

    LaunchedEffect(state, exerciseMap, exercisesLoaded, targetDate) {
        state.updateExerciseMap(exerciseMap)
        if (!exercisesLoaded) return@LaunchedEffect
        if (targetDate != null && !routeTargetDateConsumed) {
            routeTargetDateConsumed = true
            state.setEditingDay(editingDay)
            state.loadUntilDate(targetDate)
        } else if (!state.initialLoadDone && (exerciseMap.isNotEmpty() || editingDay != null)) {
            state.loadInitial()
        }
    }

    LaunchedEffect(state, weightUnit) { (state as RecordListStateImpl).updateWeightUnit(weightUnit) }

    LaunchedEffect(state, globalUiState) {
        snapshotFlow { globalUiState.nightModeHour }.collect {
            state.rebuildItems()
        }
    }

    LaunchedEffect(state.listState) {
        snapshotFlow {
            val layout = state.listState.layoutInfo
            Triple(
                layout.visibleItemsInfo.firstOrNull()?.index ?: 0,
                layout.visibleItemsInfo.lastOrNull()?.index ?: 0,
                layout.totalItemsCount
            )
        }.collect { (firstVisible, lastVisible, total) ->
            if (total > 0 && state.uiItems.isNotEmpty() && state.listState.isScrollInProgress) {
                val impl = state as RecordListStateImpl
                if (firstVisible <= 3) impl.loadNewer()
                if (lastVisible >= total - 5) impl.loadMore()
            }
        }
    }

    LaunchedEffect(state, globalUiState) {
        val impl = state as RecordListStateImpl
        globalUiState.signalFlow.collect { signal ->
            handleRecordListSignal(impl, signal)
        }
    }

    return state
}

private suspend fun handleRecordListSignal(
    state: RecordListStateImpl,
    signal: UiSignal
) {
    when (signal) {
        is UiSignal.ScrollToRecord -> state.scrollToTop(signal.recordId)
        is UiSignal.RecordInserted -> state.handleSignalInsert(signal.recordId)
        is UiSignal.RecordUpdated -> state.handleSignalUpdate(signal.record)
        is UiSignal.RecordsUpdated -> state.handleSignalBatchUpdate(signal.records)
        is UiSignal.RecordDeleted -> state.handleSignalDelete(signal.recordId)
        is UiSignal.DatabaseSeeded -> state.loadInitial()
    }
}
