package com.nnoidea.fitnez2.ui.components.bottomsheet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.dialog.WarningExclamationBadge
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.input.SetsRepsWeightGroup

/**
 * Shared form row: exercise selector button + add button + sets/reps/weight fields.
 * Used by both Home and Workout bottom sheets.
 */
@Composable
internal fun SheetFormRow(
    state: PredictiveBottomSheetState,
    showInputs: Boolean
) {
    val buttonHeight = BUTTONHEIGHT.dp + 6.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row: Exercise Selector + Add Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExerciseSelectorButton(
                state = state,
                modifier = Modifier
                    .weight(2f)
                    .height(buttonHeight)
            )

            Button(
                onClick = { state.onAddClick() },
                modifier = Modifier
                    .weight(1f)
                    .height(buttonHeight)
                    .testTag("add_record_button"),
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(globalLocalization.labelAdd, maxLines = 1, fontWeight = FontWeight.Bold)
            }
        }

        // Row: Sets, Reps, Weight (Hide if workout is selected)
        if (showInputs) {
            SetsRepsWeightGroup(
                sets = state.committedSets,
                reps = state.committedReps,
                weight = state.committedWeight,
                weightUnit = state.weightUnit,
                showLabels = true,
                height = buttonHeight,
                onSetsChange = { state.onCommittedSetsChange(it.toString()) },
                onRepsChange = { state.onCommittedRepsChange(it.toString()) },
                onWeightChange = { state.onCommittedWeightChange(it.toString()) },
                onPendingSetsChange = { state.pendingSets = it },
                onPendingRepsChange = { state.pendingReps = it },
                onPendingWeightChange = { state.pendingWeight = it }
            )
        }
    }
}

@Composable
private fun ExerciseSelectorButton(
    state: PredictiveBottomSheetState,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isEmptyCatalog = state.selectedExerciseName == null && state.exercises.isEmpty()
    val promptScale = remember { Animatable(1f) }

    LaunchedEffect(state.selectorPromptTrigger) {
        if (state.selectorPromptTrigger > 0) {
            promptScale.animateTo(
                targetValue = 1.06f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            promptScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    val selectorContainerColor = if (isEmptyCatalog) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val selectorContentColor = if (isEmptyCatalog) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val selectedExerciseName = state.selectedExerciseName
    val selectorLabel = when {
        selectedExerciseName != null -> selectedExerciseName
        isEmptyCatalog -> globalLocalization.labelCreateExercise
        else -> globalLocalization.labelSelectExercise
    }

    FilledTonalButton(
        onClick = {
            HapticEngine.performClick(view.context)
            state.toggleExerciseSelection(true)
        },
        modifier = modifier
            .graphicsLayer {
                scaleX = promptScale.value
                scaleY = promptScale.value
            }
            .testTag("exercise_selector_button"),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = selectorContainerColor,
            contentColor = selectorContentColor
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isEmptyCatalog) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
            } else if (state.hasSelectionWarning) {
                WarningExclamationBadge(
                    contentDescription = globalLocalization.errorWorkoutEmpty,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("selector_warning_badge")
                )
            }
            Text(
                text = selectorLabel,
                style = MaterialTheme.typography.titleMedium,
                color = selectorContentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!isEmptyCatalog) {
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
        }
    }
}
