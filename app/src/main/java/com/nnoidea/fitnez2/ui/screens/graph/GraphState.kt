package com.nnoidea.fitnez2.ui.screens.graph

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.nnoidea.fitnez2.data.entities.Exercise
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.ui.common.LocalExerciseService
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalRecordService
import com.nnoidea.fitnez2.ui.common.LocalSettingsService
import com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheetState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Stable
class GraphState(
    private val settingsService: SettingsService,
    private val scope: CoroutineScope
) {
    var selectedRangeOverride by mutableStateOf<SessionRange?>(null)
    var compareMetricOverride by mutableStateOf<CompareMetric?>(null)
    var showMetricDialog by mutableStateOf(false)

    var exercises by mutableStateOf<List<Exercise>>(emptyList())
    var weightUnit by mutableStateOf("kg")
    var savedRangeStr by mutableStateOf("SEVEN")
    var savedMetricStr by mutableStateOf("MAX_WEIGHT")
    var records by mutableStateOf<List<Record>>(emptyList())
    var nightModeHour by mutableIntStateOf(0)

    val selectedRange: SessionRange
        get() = selectedRangeOverride ?: SessionRange.entries.find { it.name == savedRangeStr } ?: SessionRange.ALL

    val compareMetric: CompareMetric
        get() = compareMetricOverride ?: CompareMetric.entries.find { it.name == savedMetricStr } ?: CompareMetric.MAX_WEIGHT

    val allDays: List<DaySession>
        get() = groupRecordsByDay(records, rolloverHour = nightModeHour)

    fun computeDisplayBars(days: List<DaySession>): List<SessionPoint> =
        markPrFlags(buildChartBars(days, selectedRange, compareMetric)) { it.rightValue }

    val displayBars: List<SessionPoint>
        get() = computeDisplayBars(allDays)

    fun computeComparison(bars: List<SessionPoint>, days: List<DaySession>): MetricComparison? {
        if (bars.isEmpty() || days.size <= 1) return null
        val initial = roundToTwoDecimals(bars.first().leftValue)
        val latest = roundToTwoDecimals(bars.last().rightValue)
        val delta = roundToTwoDecimals(latest - initial)
        val percent = if (initial == 0.0 || delta == 0.0) 0.0 else roundToTwoDecimals(delta / initial * 100.0)
        return MetricComparison(initial, latest, delta, percent)
    }

    fun selectRange(range: SessionRange) {
        selectedRangeOverride = range
        scope.launch { settingsService.setGraphRange(range.name) }
    }

    fun selectMetric(metric: CompareMetric) {
        compareMetricOverride = metric
        showMetricDialog = false
        scope.launch { settingsService.setGraphMetric(metric.name) }
    }
}

@Composable
fun rememberGraphState(bottomSheetState: HomeBottomSheetState): GraphState {
    val exerciseService = LocalExerciseService.current
    val recordService = LocalRecordService.current
    val settingsService = LocalSettingsService.current
    val globalUiState = LocalGlobalUiState.current
    val scope = rememberCoroutineScope()

    val state = remember(settingsService, scope) {
        GraphState(settingsService = settingsService, scope = scope)
    }

    val exercises by exerciseService.getAllExercisesFlow().collectAsState(initial = emptyList())
    val weightUnit by settingsService.weightUnitFlow.collectAsState(initial = "kg")
    val savedRangeStr by settingsService.graphRangeFlow.collectAsState(initial = "SEVEN")
    val savedMetricStr by settingsService.graphMetricFlow.collectAsState(initial = "MAX_WEIGHT")

    state.exercises = exercises
    state.weightUnit = weightUnit
    state.savedRangeStr = savedRangeStr
    state.savedMetricStr = savedMetricStr
    state.nightModeHour = globalUiState.nightModeHour

    LaunchedEffect(Unit) {
        globalUiState.isBottomSheetHidden = false
    }

    LaunchedEffect(exercises) {
        if (exercises.isEmpty()) return@LaunchedEffect
        val currentId = bottomSheetState.selectedExerciseId
        if (currentId == null || exercises.none { it.id == currentId }) {
            val targetId = resolveDefaultExerciseId(
                exercises = exercises,
                latestRecordExerciseId = recordService.getLatestRecord()?.record?.exerciseId
            )
            if (targetId != null && currentId != targetId) {
                exercises.find { it.id == targetId }?.let {
                    bottomSheetState.onExerciseSelected(it, closeDialog = false)
                }
            }
        }
    }

    val selectedExerciseId = bottomSheetState.selectedExerciseId
    val records by remember(selectedExerciseId) {
        selectedExerciseId?.let { recordService.getRecordsByExerciseIdFlow(it) } ?: flowOf(emptyList())
    }.collectAsState(initial = emptyList())
    state.records = records

    return state
}
