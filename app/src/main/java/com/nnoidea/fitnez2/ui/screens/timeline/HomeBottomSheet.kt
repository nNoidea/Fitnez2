package com.nnoidea.fitnez2.ui.screens.timeline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.bottomsheet.PredictiveBottomSheet
import com.nnoidea.fitnez2.ui.components.bottomsheet.SheetFormRow

import com.nnoidea.fitnez2.ui.common.LocalExerciseService
import com.nnoidea.fitnez2.ui.components.dialog.ExerciseSelectionDialog
import com.nnoidea.fitnez2.ui.components.recordlist.RecordList

/**
 * Home screen bottom sheet — pre-wired with:
 * - Exercise selector + sets/reps/weight form
 * - Exercise history list (expanded view)
 * - DB persistence via [rememberHomeBottomSheetState]
 * - Workout selection and creation on the timeline
 */
@Composable
fun HomeBottomSheet(
    modifier: Modifier = Modifier,
    state: HomeBottomSheetState = rememberHomeBottomSheetState(),
    showWorkouts: Boolean = true,
    onNavigateToWorkout: ((String?) -> Unit)? = null
) {
    PredictiveBottomSheet(state = state, modifier = modifier) {
        SheetFormRow(
            state = state,
            showInputs = state.selectedWorkout == null
        )

        // Expanded: exercise history for selected exercise or workout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 12.dp)
                .graphicsLayer {
                    val progress = (state.offsetY.value - state.minOffset) / (state.maxOffset - state.minOffset)
                    alpha = (1f - progress).coerceIn(0f, 1f)
                }
        ) {
            when {
                state.selectedExerciseId == null && state.selectedWorkout == null -> {
                    // Placeholder when no exercise or workout is selected
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = globalLocalization.labelSelectExercise,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    val selectedExerciseId = state.selectedExerciseId
                    val filterIds = if (state.selectedWorkout != null) {
                        state.selectedWorkoutRecords.map { it.workoutRecord.exerciseId }.distinct()
                    } else if (selectedExerciseId != null) {
                        listOf(selectedExerciseId)
                    } else null
                    val recordListState = rememberRecordListState(filterIds, state.selectedWorkout != null)
                    RecordList(
                        items = recordListState.uiItems,
                        weightUnit = recordListState.weightUnit,
                        listState = recordListState.listState,
                        hasNewer = recordListState.hasNewer,
                        onScrollToTopClick = { recordListState.scrollToTop(null) },
                        expandedRecordIds = recordListState.expandedRecordIds,
                        timestampTokens = recordListState.timestampTokens,
                        onShowTimestamp = { recordListState.showTimestampFor(it) },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("bottom_sheet_record_list"),
                        onUpdateRequest = { recordListState.onUpdateRequest(it) },
                        onDeleteRequest = { recordListState.onDeleteRequest(it) },
                        onDeleteGroupRequest = { recordListState.onDeleteGroupRequest(it) }
                    )
                }
            }
        }
    }

    ExerciseSelectionDialog(
        show = state.showExerciseSelection,
        exercises = state.exercises,
        workouts = if (showWorkouts) state.workouts else emptyList(),
        emptyWorkoutIds = state.emptyWorkoutIds,
        selectedExerciseId = state.selectedExerciseId,
        selectedWorkoutId = state.selectedWorkout?.id,
        exerciseService = LocalExerciseService.current,
        onDismissRequest = { state.toggleExerciseSelection(false) },
        onExerciseSelected = { state.onExerciseSelected(it, closeDialog = true) },
        onExerciseCreated = { state.onExerciseSelected(it, closeDialog = false) },
        onWorkoutSelected = { 
            state.onWorkoutSelected(it, closeDialog = true)
        },
        onWorkoutEdit = { workout ->
            state.toggleExerciseSelection(false)
            onNavigateToWorkout?.invoke(workout.id)
        },
        showCreateWorkout = showWorkouts,
        onNavigateToWorkout = { onNavigateToWorkout?.invoke(null) }
    )
}
