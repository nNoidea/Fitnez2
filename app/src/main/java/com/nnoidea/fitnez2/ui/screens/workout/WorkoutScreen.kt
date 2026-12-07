package com.nnoidea.fitnez2.ui.screens.workout

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.components.TopHeader
import com.nnoidea.fitnez2.ui.components.bottomsheet.PREDICTIVE_BOTTOM_SHEET_PEEK_HEIGHT_DP
import com.nnoidea.fitnez2.ui.components.recordlist.RecordList
import com.nnoidea.fitnez2.ui.components.tutorial.WorkoutTutorialButton

@Composable
fun WorkoutScreen(
    workoutId: String? = null,
    onBack: () -> Unit,
) {
    val globalUiState = LocalGlobalUiState.current
    val state = rememberWorkoutState(workoutId = workoutId, onBack = onBack)
    val bottomSheetState = rememberWorkoutBottomSheetState(workoutId = workoutId) { newRecord ->
        state.addRecord(newRecord)
    }

    DisposableEffect(globalUiState) {
        globalUiState.isBottomSheetHidden = false
        onDispose { globalUiState.isBottomSheetHidden = false }
    }

    BackHandler(enabled = state.hasUnsavedChanges && !(state.hasName && !state.hasRecords)) {
        state.handleBack()
    }

    NoNameDialog(
        show = state.dialogVariant == false,
        onDismiss = { state.dismissDialog() },
        onDiscard = onBack
    )
    UnsavedWorkDialog(
        show = state.dialogVariant == true,
        onDismiss = { state.dismissDialog() },
        onDiscard = onBack,
        onSave = { state.saveWorkoutAndExit() }
    )
    DeleteWorkoutDialog(
        show = state.showDeleteDialog,
        onDismiss = { state.dismissDeleteDialog() },
        onConfirm = { state.confirmDeleteWorkout() }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            WorkoutHeader(
                workoutName = state.workoutName,
                showDelete = state.isEditingExisting,
                onWorkoutNameChange = { state.workoutName = it },
                onBackClick = { state.handleBack() },
                onDeleteClick = { state.requestDeleteWorkout() },
                onSaveClick = { state.onSaveClick() }
            )

            val historyItems = remember(state.workoutItems.toList()) {
                state.displayItems
            }
            RecordList(
                items = historyItems,
                listState = state.listState,
                weightUnit = bottomSheetState.weightUnit,
                modifier = Modifier
                    .weight(1f)
                    .testTag("workout_record_list"),
                extraTopPadding = 20.dp,
                extraBottomPadding = PREDICTIVE_BOTTOM_SHEET_PEEK_HEIGHT_DP.dp,
                enableAutoHide = true,
                showHeaders = false,
                showCollapse = false,
                showTimestamps = false,
                onDeleteRequest = { record -> state.deleteRecord(record.id) },
                onUpdateRequest = { record -> state.updateRecord(record) },
                onReorderRequest = { from, to -> state.moveRecord(from, to) }
            )
        }

        WorkoutBottomSheet(
            state = bottomSheetState,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun WorkoutHeader(
    workoutName: String,
    showDelete: Boolean,
    onWorkoutNameChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onSaveClick: () -> Unit
) {
    TopHeader {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = globalLocalization.labelBack
            )
        }

        TextField(
            value = workoutName,
            onValueChange = onWorkoutNameChange,
            placeholder = {
                Text(
                    globalLocalization.labelWorkoutName,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            },
            modifier = Modifier
                .weight(1f)
                .testTag("workout_name_input"),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
        )

        WorkoutTutorialButton()

        if (showDelete) {
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("delete_workout_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = globalLocalization.labelDelete,
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        Button(
            onClick = onSaveClick,
            modifier = Modifier
                .padding(end = 16.dp)
                .height(40.dp)
                .testTag("save_workout_button"),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text(
                text = globalLocalization.labelSave,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
