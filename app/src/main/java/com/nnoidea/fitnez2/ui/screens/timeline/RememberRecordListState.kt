package com.nnoidea.fitnez2.ui.screens.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.nnoidea.fitnez2.ui.common.LocalExerciseService
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalRecordService
import com.nnoidea.fitnez2.ui.common.LocalSettingsService
import com.nnoidea.fitnez2.ui.common.UiSignal
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.recordlist.RecordDisplayItem
import com.nnoidea.fitnez2.ui.components.recordlist.TIMELINE_ROW_KEY_PREFIX
import java.time.LocalDate
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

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
    val haptics = HapticEngine.current

    val weightUnit by settingsService.weightUnitFlow.collectAsState(initial = "kg")
    val exercisesList by exerciseService.getAllExercisesFlow().collectAsState(initial = null)
    val exerciseMap = remember(exercisesList) {
        exercisesList?.associate { it.id to it.name }
    }

    var routeTargetDateConsumed by rememberSaveable(targetDate) { mutableStateOf(false) }
    val state = remember(filterExerciseIds, useAlternatingColors, haptics, targetDate) {
        RecordListStateImpl(
            scope = scope,
            recordService = recordService,
            globalUiState = globalUiState,
            haptics = haptics,
            filterExerciseIds = filterExerciseIds,
            targetDate = targetDate.takeUnless { routeTargetDateConsumed },
            useAlternatingColors = useAlternatingColors
        )
    }

    LaunchedEffect(state) { state.collectHistory() }
    SideEffect {
        state.exerciseMap = exerciseMap
        state.activeEditingDay = editingDay
        state.weightUnit = weightUnit
    }

    LaunchedEffect(state) {
        if (state.targetDay != null && !routeTargetDateConsumed) {
            snapshotFlow { state.initialLoadDone }.first { it }
            state.scrollToDate(state.targetDay)
            routeTargetDateConsumed = true
        }

        snapshotFlow {
            if (globalUiState.isDragReorderActive) null else state.visibleRecordIndex()
        }.collect { index ->
            if (index != null) state.accessRecord(index)
        }
    }

    LaunchedEffect(state, globalUiState) {
        globalUiState.signalFlow.collectLatest { signal ->
            when (signal) {
                is UiSignal.ScrollToRecord -> state.scrollToTop(signal.recordId)
                is UiSignal.DatabaseSeeded -> state.resetToLatest()
            }
        }
    }
    return state
}

// Headers and collapsed groups break the one-to-one mapping between lazy rows and records.
// Match keys so a previous layout (including the loading indicator) cannot fetch the next page.
private fun RecordListStateImpl.visibleRecordIndex(): Int? {
    val layout = listState.layoutInfo
    val visible = layout.visibleItemsInfo
    val keys = visible.mapNotNull {
        val key = it.key as? String
        key?.takeIf { id -> id.startsWith(TIMELINE_ROW_KEY_PREFIX) }?.removePrefix(TIMELINE_ROW_KEY_PREFIX)
    }
    if (keys.isEmpty()) return null
    val rows = pages.items
    val first = rows.indexOfFirst { it.id == keys.first() }
    val last = rows.indexOfLast { it.id == keys.last() }
    if (first < 0 || last < 0) return null
    val lastGroup = uiItems.lastOrNull { it is RecordDisplayItem.RecordGroup } as? RecordDisplayItem.RecordGroup
    val atEnd = visible.last().index == layout.totalItemsCount - 1 &&
        (last == rows.lastIndex || keys.last() == lastGroup?.records?.first()?.record?.id)
    val index = when {
        atEnd -> rows.lastIndex
        listState.lastScrolledBackward -> first
        else -> last
    }
    return pages.placeholdersBefore + index
}
