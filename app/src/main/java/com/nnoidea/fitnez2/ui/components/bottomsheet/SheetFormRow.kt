package com.nnoidea.fitnez2.ui.components.bottomsheet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.dialog.WarningExclamationBadge
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.input.LabeledFieldSpacing
import com.nnoidea.fitnez2.ui.components.input.SetsRepsWeightGroup
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance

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
        // Both weighted buttons stay visible, so neither needs an overflow item.
        val pressTravel = 18.dp
        ButtonGroup(
            overflowIndicator = {},
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LabeledFieldSpacing),
            expandedRatio = 0.25f
        ) {
            customItem(
                buttonGroupContent = {
                    val source = remember { MutableInteractionSource() }
                    ExerciseSelectorButton(
                        state = state,
                        interactionSource = source,
                        modifier = Modifier.weight(2f).animateWidth(source, pressTravel).height(buttonHeight)
                    )
                },
                menuContent = {}
            )
            customItem(
                buttonGroupContent = {
                    val source = remember { MutableInteractionSource() }
                    Button(
                        onClick = state::onAddClick,
                        interactionSource = source,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(source, pressTravel)
                            .height(buttonHeight)
                            .testTag("add_record_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        shapes = ButtonShapes(
                            ButtonGroupDefaults.connectedTrailingButtonShape,
                            ButtonGroupDefaults.connectedTrailingButtonPressShape
                        )
                    ) {
                        BouncingButtonIcon(source, isAdd = true)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            globalLocalization.labelAdd,
                            maxLines = 1,
                            fontWeight = FontWeight.Bold,
                            autoSize = TextAutoSize.StepBased(maxFontSize = MaterialTheme.typography.labelLarge.fontSize)
                        )
                    }
                },
                menuContent = {}
            )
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
private fun BouncingButtonIcon(source: InteractionSource, isAdd: Boolean) {
    val rebound = remember { Animatable(0f) }
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(source, spring) {
        source.interactions.filterIsInstance<PressInteraction.Release>().collectLatest {
            rebound.animateTo(0f, spring, initialVelocity = 55f)
        }
    }
    // Draw the padded rounded arrow at full resolution inside the original icon slot.
    val iconSize = if (isAdd) Modifier else Modifier.size(24.dp).requiredSize(40.dp)
    Icon(
        imageVector = if (isAdd) Icons.Default.Add else Icons.Rounded.ArrowDropDown,
        contentDescription = null,
        modifier = iconSize
            .graphicsLayer {
                if (isAdd) rotationZ = 90f * rebound.value else translationY = 7.dp.toPx() * rebound.value
                scaleX = 1f + 0.25f * rebound.value
                scaleY = scaleX
            }
            .testTag(if (isAdd) "add_record_icon" else "exercise_selector_arrow")
    )
}

@Composable
private fun ExerciseSelectorButton(
    state: PredictiveBottomSheetState,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier
) {
    val haptics = HapticEngine.current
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
        interactionSource = interactionSource,
        onClick = {
            haptics.tap()
            state.toggleExerciseSelection(true)
        },
        modifier = modifier
            .graphicsLayer { scaleY = promptScale.value }
            .testTag("exercise_selector_button"),
        shapes = ButtonShapes(
            ButtonGroupDefaults.connectedLeadingButtonShape,
            ButtonGroupDefaults.connectedLeadingButtonPressShape
        ),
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
                BouncingButtonIcon(interactionSource, isAdd = false)
            }
        }
    }
}
