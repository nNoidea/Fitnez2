package com.nnoidea.fitnez2.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.ValidateAndCorrect
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.dialog.DialogAction
import com.nnoidea.fitnez2.ui.components.dialog.PredictiveAlertDialog
import com.nnoidea.fitnez2.ui.components.dialog.PredictiveConfirmationDialog

data class Defaults(val sets: String, val reps: String, val weight: String)

@Composable
fun DefaultValuesEditorDialog(
    show: Boolean,
    currentDefaults: Defaults,
    onSave: (Int, Int, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var sets by remember { mutableStateOf(currentDefaults.sets) }
    var reps by remember { mutableStateOf(currentDefaults.reps) }
    var weight by remember { mutableStateOf(currentDefaults.weight) }

    LaunchedEffect(show) {
        if (show) {
            sets = currentDefaults.sets
            reps = currentDefaults.reps
            weight = currentDefaults.weight
        }
    }

    PredictiveAlertDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = globalLocalization.labelDefaultExerciseValues,
        confirmAction = DialogAction(
            label = globalLocalization.labelSave,
            onClick = {
                val validSets = ValidateAndCorrect.sets(sets)
                val validReps = ValidateAndCorrect.reps(reps)
                val validWeight = ValidateAndCorrect.weight(weight)

                if (validSets != null && validReps != null && validWeight != null) {
                    onSave(validSets, validReps, validWeight)
                }
            }
        ),
        dismissAction = DialogAction(
            label = globalLocalization.labelCancel,
            onClick = onDismiss
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = sets,
                onValueChange = { sets = it },
                label = { Text(globalLocalization.labelDefaultSets) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = reps,
                onValueChange = { reps = it },
                label = { Text(globalLocalization.labelDefaultReps) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = weight,
                onValueChange = { weight = it },
                label = { Text(globalLocalization.labelDefaultWeight) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        }
    }
}

@Composable
fun ImportConfirmationDialog(
    show: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    PredictiveConfirmationDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = globalLocalization.titleImportWarning,
        message = globalLocalization.msgImportWarning,
        confirmLabel = globalLocalization.labelConfirm,
        cancelLabel = globalLocalization.labelCancel,
        onConfirm = onConfirm
    )
}

@Composable
fun AutoBackupDialog(
    show: Boolean,
    folderPath: String,
    lastSavedText: String?,
    hasError: Boolean,
    onChangeFolder: () -> Unit,
    onTurnOff: () -> Unit,
    onDismiss: () -> Unit
) {
    PredictiveAlertDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = globalLocalization.labelAutoBackup,
        neutralAction = DialogAction(
            label = globalLocalization.labelTurnOff,
            destructive = true,
            onClick = onTurnOff
        ),
        dismissAction = DialogAction(
            label = globalLocalization.labelCancel,
            onClick = onDismiss
        ),
        confirmAction = DialogAction(
            label = globalLocalization.labelChangeFolder,
            onClick = onChangeFolder
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = globalLocalization.labelAutoBackupFolder(folderPath),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = globalLocalization.msgAutoBackupDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (hasError) {
                Text(
                    text = globalLocalization.labelAutoBackupFolderError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (lastSavedText != null) {
                Text(
                    text = globalLocalization.labelAutoBackupLastSaved(lastSavedText),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
