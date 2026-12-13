package com.nnoidea.fitnez2.ui.screens.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.nnoidea.fitnez2.data.entities.Exercise
import com.nnoidea.fitnez2.data.entities.WorkoutRecord
import com.nnoidea.fitnez2.data.models.WorkoutRecordWithExercise
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.RecordService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.WorkoutService
import com.nnoidea.fitnez2.ui.common.LocalExerciseService
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalRecordService
import com.nnoidea.fitnez2.ui.common.LocalSettingsService
import com.nnoidea.fitnez2.ui.common.LocalWorkoutService
import com.nnoidea.fitnez2.ui.components.bottomsheet.PredictiveBottomSheetState
import com.nnoidea.fitnez2.ui.components.bottomsheet.rememberBottomSheetLayoutParams
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * BottomSheet state for the Workout screen: does NOT persist records.
 * Instead, it calls [onRecordCreated] to add to the in-memory workout list.
 */
@Stable
class WorkoutBottomSheetState(
    scope: kotlinx.coroutines.CoroutineScope,
    exerciseService: ExerciseService,
    private val recordService: RecordService,
    private val workoutService: WorkoutService,
    settingsService: SettingsService,
    keyboardController: androidx.compose.ui.platform.SoftwareKeyboardController?,
    focusManager: androidx.compose.ui.focus.FocusManager,
    maxOffset: Float,
    minOffset: Float,
    private val workoutId: String?,
    haptics: HapticEngine,
    private val onShowMessage: (String) -> Unit = {},
    var onRecordCreated: (WorkoutRecordWithExercise) -> Unit
) : PredictiveBottomSheetState(
    scope = scope,
    exerciseService = exerciseService,
    settingsService = settingsService,
    keyboardController = keyboardController,
    focusManager = focusManager,
    maxOffset = maxOffset,
    minOffset = minOffset,
    haptics = haptics
) {

    init {
        scope.launch {
            if (workoutId != null) {
                val records = workoutService.getRecordsForWorkout(workoutId)
                if (hasUserSelection) return@launch
                if (records.isNotEmpty()) {
                    val latestRecord = records.last()
                    selectedExerciseId = latestRecord.workoutRecord.exerciseId
                    selectedExerciseName = latestRecord.exerciseName
                    loadInputsForExercise(latestRecord.workoutRecord.exerciseId, recordService::getLatestRecordByExerciseId)
                } else {
                    initializeLatestSession(recordService)
                }
            } else {
                initializeLatestSession(recordService)
            }
        }
    }

    override fun onExerciseSelected(exercise: Exercise, closeDialog: Boolean) {
        super.onExerciseSelected(exercise, closeDialog)
        scope.launch { loadInputsForExercise(exercise.id, recordService::getLatestRecordByExerciseId) }
    }

    override fun onFallbackExerciseSelected(exercise: Exercise) {
        scope.launch { loadInputsForExercise(exercise.id, recordService::getLatestRecordByExerciseId) }
    }

    override fun onAddClick() {
        scope.launch {
            try {
                var exerciseId = selectedExerciseId
                var exerciseName = selectedExerciseName
                if (exerciseId == null || exerciseName == null) {
                    val fallback = exerciseService.getAllExercises().firstOrNull()
                    if (fallback != null) {
                        exerciseId = fallback.id
                        exerciseName = fallback.name
                        selectedExerciseId = fallback.id
                        overrideExerciseName = fallback.name
                    }
                }

                if (exerciseId == null || exerciseName == null) {
                    promptExerciseSelection(onShowMessage)
                    return@launch
                }

                val inputs = validateAndDismissInput() ?: return@launch

                val record = WorkoutRecordWithExercise(
                    workoutRecord = WorkoutRecord(
                        workoutId = "", // Placeholder
                        exerciseId = exerciseId,
                        sets = inputs.sets,
                        reps = inputs.reps,
                        weight = inputs.weight
                    ),
                    exerciseName = exerciseName
                )

                onRecordCreated(record)

                haptics.confirm()

            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) { }
        }
    }
}

@Composable
fun rememberWorkoutBottomSheetState(
    workoutId: String? = null,
    onRecordCreated: (WorkoutRecordWithExercise) -> Unit
): PredictiveBottomSheetState {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val exerciseService = LocalExerciseService.current
    val recordService = LocalRecordService.current
    val workoutService = LocalWorkoutService.current
    val settingsService = LocalSettingsService.current
    val globalUiState = LocalGlobalUiState.current
    val scope = rememberCoroutineScope()
    val layoutParams = rememberBottomSheetLayoutParams()
    val haptics = HapticEngine.current

    val state = remember(layoutParams, workoutId, globalUiState, haptics) {
        WorkoutBottomSheetState(
            scope = scope,
            exerciseService = exerciseService,
            recordService = recordService,
            workoutService = workoutService,
            settingsService = settingsService,
            keyboardController = keyboardController,
            focusManager = focusManager,
            maxOffset = layoutParams.maxOffset,
            minOffset = layoutParams.minOffset,
            workoutId = workoutId,
            haptics = haptics,
            onShowMessage = { globalUiState.showSnackbar(it) },
            onRecordCreated = onRecordCreated
        )
    }

    LaunchedEffect(onRecordCreated) {
        (state as WorkoutBottomSheetState).onRecordCreated = onRecordCreated
    }

    return state
}
