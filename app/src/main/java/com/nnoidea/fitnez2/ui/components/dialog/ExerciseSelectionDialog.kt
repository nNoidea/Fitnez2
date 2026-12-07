package com.nnoidea.fitnez2.ui.components.dialog

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.os.VibrationEffect
import androidx.compose.ui.platform.LocalContext
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Exercise
import com.nnoidea.fitnez2.data.entities.Workout
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.tutorial.ExercisePickerTutorialButton
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ExerciseSelectionDialog(
    show: Boolean,
    exercises: List<Exercise>,
    workouts: List<Workout> = emptyList(),
    emptyWorkoutIds: Set<String> = emptySet(),
    selectedExerciseId: String?,
    selectedWorkoutId: String? = null,
    exerciseService: ExerciseService,
    onDismissRequest: () -> Unit,
    onExerciseSelected: (Exercise) -> Unit,
    onWorkoutSelected: (Workout) -> Unit = {},
    onWorkoutEdit: ((Workout) -> Unit)? = null,
    onExerciseCreated: (Exercise) -> Unit = {},
    showCreateWorkout: Boolean = true,
    onNavigateToWorkout: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()

    var exerciseToDelete by remember { mutableStateOf<Exercise?>(null) }
    var exerciseToEdit by remember { mutableStateOf<Exercise?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var createErrorMessage by remember { mutableStateOf<String?>(null) }

    val sortedWorkouts = remember(workouts) {
        workouts.sortedBy { it.name.lowercase() }
    }

    val sortedExercises = remember(exercises) {
        exercises.sortedBy { it.name.lowercase() }
    }

    SelectionDialog(
        show = show,
        onDismissRequest = onDismissRequest
    ) {
        SelectionDialogCreateHeader(
            showCreateWorkout = showCreateWorkout,
            onCreateWorkoutClick = {
                onDismissRequest()
                onNavigateToWorkout?.invoke()
            },
            onCreateExerciseClick = {
                createErrorMessage = null
                showCreateDialog = true
            }
        )

        // Workouts section
        if (sortedWorkouts.isNotEmpty()) {
            LabeledSectionDivider(label = globalLocalization.labelWorkouts)
            sortedWorkouts.forEach { workout ->
                SelectionItemRow(
                    name = workout.name,
                    isSelected = workout.id == selectedWorkoutId,
                    hasWarning = workout.id in emptyWorkoutIds,
                    warningContentDescription = globalLocalization.errorWorkoutEmpty,
                    onSelect = { onWorkoutSelected(workout) },
                    onEdit = onWorkoutEdit?.let { edit -> { edit(workout) } }
                )
            }
        }

        // Exercises section
        ExerciseListSection(
            exercises = sortedExercises,
            selectedExerciseId = selectedExerciseId,
            onExerciseSelected = onExerciseSelected,
            onEdit = { exerciseToEdit = it }
        )
    }

    ExerciseSelectionDialogs(
        exerciseToDelete = exerciseToDelete,
        exerciseToEdit = exerciseToEdit,
        showCreateDialog = showCreateDialog,
        createErrorMessage = createErrorMessage,
        onDismissDeleteExercise = { exerciseToDelete = null },
        onConfirmDeleteExercise = { exercise ->
            scope.launch {
                exerciseService.deleteExercise(exercise.id)
                exerciseToDelete = null
            }
        },
        onDismissEditExercise = { exerciseToEdit = null },
        onRequestDeleteFromEdit = { toDelete ->
            exerciseToEdit = null
            exerciseToDelete = toDelete
        },
        onConfirmEditExercise = { exercise, newName ->
            scope.launch {
                try {
                    exerciseService.updateExercise(exercise.id, newName)
                    exerciseToEdit = null
                } catch (_: Exception) { }
            }
        },
        onDismissCreateExercise = {
            createErrorMessage = null
            showCreateDialog = false
        },
        onCreateInputChanged = { createErrorMessage = null },
        onConfirmCreateExercise = { newName ->
            scope.launch {
                try {
                    val newExercise = exerciseService.createExercise(newName)
                    createErrorMessage = null
                    onExerciseCreated(newExercise)
                    showCreateDialog = false
                } catch (e: Exception) {
                    createErrorMessage = e.message
                }
            }
        }
    )
}

@Composable
private fun ExerciseSelectionDialogs(
    exerciseToDelete: Exercise?,
    exerciseToEdit: Exercise?,
    showCreateDialog: Boolean,
    createErrorMessage: String?,
    onDismissDeleteExercise: () -> Unit,
    onConfirmDeleteExercise: (Exercise) -> Unit,
    onDismissEditExercise: () -> Unit,
    onRequestDeleteFromEdit: (Exercise) -> Unit,
    onConfirmEditExercise: (Exercise, String) -> Unit,
    onDismissCreateExercise: () -> Unit,
    onCreateInputChanged: (String) -> Unit,
    onConfirmCreateExercise: (String) -> Unit
) {
    PredictiveConfirmationDialog(
        show = exerciseToDelete != null,
        onDismissRequest = onDismissDeleteExercise,
        title = globalLocalization.labelDelete,
        message = globalLocalization.labelDeleteExerciseWarning,
        confirmLabel = globalLocalization.labelDelete,
        cancelLabel = globalLocalization.labelCancel,
        isDestructive = true,
        onConfirm = { exerciseToDelete?.let(onConfirmDeleteExercise) }
    )

    PredictiveInputDialog(
        show = exerciseToEdit != null,
        title = globalLocalization.labelEditExercise,
        initialValue = exerciseToEdit?.name ?: "",
        label = globalLocalization.labelExerciseName,
        confirmLabel = globalLocalization.labelSave,
        cancelLabel = globalLocalization.labelCancel,
        deleteLabel = globalLocalization.labelDelete,
        onDelete = { exerciseToEdit?.let(onRequestDeleteFromEdit) },
        onDismissRequest = onDismissEditExercise,
        onConfirm = { newName -> exerciseToEdit?.let { onConfirmEditExercise(it, newName) } }
    )

    PredictiveInputDialog(
        show = showCreateDialog,
        title = globalLocalization.labelCreateExercise,
        initialValue = "",
        label = globalLocalization.labelExerciseName,
        confirmLabel = globalLocalization.labelAdd,
        cancelLabel = globalLocalization.labelCancel,
        placeholder = globalLocalization.labelExerciseNamePlaceholder,
        errorMessage = createErrorMessage,
        onValueChanged = onCreateInputChanged,
        onDismissRequest = onDismissCreateExercise,
        onConfirm = onConfirmCreateExercise
    )
}

@Composable
internal fun WarningExclamationBadge(
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.error),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PriorityHigh,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onError,
            modifier = Modifier.size(14.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SelectionItemRow(
    name: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    hasWarning: Boolean = false,
    warningContentDescription: String? = null,
    onEdit: (() -> Unit)? = null,
    testTag: String? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(interactionSource, onEdit) {
        var chargeupJob: Job? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    if (onEdit != null) {
                        chargeupJob?.cancel()
                        chargeupJob = scope.launch {
                            delay(100)
                            HapticEngine.playPrimitive(
                                context,
                                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                                0.7f
                            )
                        }
                    }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    chargeupJob?.cancel()
                    chargeupJob = null
                }
            }
        }
    }

    val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    DialogDefaults.performItemClickHaptic(view)
                    onSelect()
                },
                onLongClick = if (onEdit != null) {
                    {
                        HapticEngine.performSpringSnap(context)
                        HapticEngine.performConfirm(view)
                        onEdit()
                    }
                } else null,
                onLongClickLabel = if (onEdit != null) globalLocalization.labelEdit(name) else null
            )
            .padding(vertical = 12.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (hasWarning) {
            WarningExclamationBadge(
                contentDescription = warningContentDescription,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .testTag("empty_workout_badge_$name")
            )
        }
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            ),
            color = contentColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SelectionDialogCreateHeader(
    showCreateWorkout: Boolean,
    onCreateWorkoutClick: () -> Unit,
    onCreateExerciseClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CreateActionRow(
                label = if (showCreateWorkout) globalLocalization.labelWorkout else globalLocalization.labelExercise,
                tint = if (showCreateWorkout) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
                onClick = if (showCreateWorkout) onCreateWorkoutClick else onCreateExerciseClick
            )
            ExercisePickerTutorialButton()
        }
        if (showCreateWorkout) {
            CreateActionRow(
                label = globalLocalization.labelExercise,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.fillMaxWidth(),
                onClick = onCreateExerciseClick
            )
        }
    }
}

@Composable
private fun CreateActionRow(
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val view = LocalView.current
    Row(
        modifier = modifier
            .clickable {
                DialogDefaults.performItemClickHaptic(view)
                onClick()
            }
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Add,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = tint,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun LabeledSectionDivider(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
private fun ExerciseListSection(
    exercises: List<Exercise>,
    selectedExerciseId: String?,
    onExerciseSelected: (Exercise) -> Unit,
    onEdit: (Exercise) -> Unit
) {
    if (exercises.isEmpty()) return
    LabeledSectionDivider(label = globalLocalization.labelExercises)
    exercises.forEachIndexed { index, exercise ->
        val prevName = if (index > 0) exercises[index - 1].name else null
        if (shouldInsertLetterDivider(index, exercise.name, prevName)) {
            val charTag = exercise.name.trim().firstOrNull()?.uppercaseChar() ?: ' '
            LetterSectionDivider(charTag = charTag)
        }
        SelectionItemRow(
            name = exercise.name,
            isSelected = exercise.id == selectedExerciseId,
            testTag = "exercise_option_${exercise.name}",
            onSelect = { onExerciseSelected(exercise) },
            onEdit = { onEdit(exercise) }
        )
    }
}

@Composable
private fun LetterSectionDivider(charTag: Char) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("exercise_letter_divider_$charTag"),
        contentAlignment = Alignment.Center
    ) {
        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .testTag("exercise_letter_divider_line_$charTag"),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    }
}

private fun shouldInsertLetterDivider(index: Int, currentName: String, prevName: String?): Boolean {
    if (index == 0 || prevName == null) return false
    val curr = currentName.trim().firstOrNull()?.uppercaseChar() ?: return false
    val prev = prevName.trim().firstOrNull()?.uppercaseChar() ?: return false
    return curr != prev
}

