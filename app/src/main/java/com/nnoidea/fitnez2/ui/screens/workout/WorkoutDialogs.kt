package com.nnoidea.fitnez2.ui.screens.workout

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.dialog.DialogAction
import com.nnoidea.fitnez2.ui.components.dialog.PredictiveAlertDialog
import com.nnoidea.fitnez2.ui.components.dialog.PredictiveConfirmationDialog

@Composable
fun NoNameDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onDiscard: () -> Unit
) {
    PredictiveAlertDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = globalLocalization.titleNoName,
        text = globalLocalization.msgNoName,
        confirmAction = DialogAction(
            label = globalLocalization.labelEditAction,
            onClick = onDismiss
        ),
        dismissAction = DialogAction(
            label = globalLocalization.labelDiscard,
            destructive = true,
            onClick = onDiscard
        )
    )
}

@Composable
fun UnsavedWorkDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onDiscard: () -> Unit,
    onSave: () -> Unit
) {
    PredictiveAlertDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = globalLocalization.titleUnsavedWork,
        text = globalLocalization.msgUnsavedWork,
        neutralAction = DialogAction(
            label = globalLocalization.labelDiscard,
            destructive = true,
            onClick = onDiscard
        ),
        dismissAction = DialogAction(
            label = globalLocalization.labelEditAction,
            onClick = onDismiss
        ),
        confirmAction = DialogAction(
            label = globalLocalization.labelSave,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
            ),
            onClick = onSave
        )
    )
}

@Composable
fun DeleteWorkoutDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    PredictiveConfirmationDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = globalLocalization.labelDelete,
        message = globalLocalization.labelDeleteWorkoutWarning,
        confirmLabel = globalLocalization.labelDelete,
        cancelLabel = globalLocalization.labelCancel,
        isDestructive = true,
        onConfirm = onConfirm
    )
}
