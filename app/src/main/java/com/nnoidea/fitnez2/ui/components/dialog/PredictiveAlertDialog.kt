package com.nnoidea.fitnez2.ui.components.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Standard Material 3 Alert Dialog (Level 2A).
 *
 * Provides a structured layout:
 * - Title ([MaterialTheme.typography.headlineSmall])
 * - Supporting text ([MaterialTheme.typography.bodyLarge])
 * - Custom content body slot
 * - Haptic-enabled action buttons via [DialogAction]:
 *   - Standard 2-button: [confirmAction] + optional [dismissAction]
 *   - 3-button: [neutralAction] (e.g. Discard) aligned to start, [dismissAction] + [confirmAction] aligned to end
 */
@Composable
fun PredictiveAlertDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    confirmAction: DialogAction? = null,
    dismissAction: DialogAction? = null,
    neutralAction: DialogAction? = null,
    dismissOnClickOutside: Boolean = true,
    dismissOnBackPress: Boolean = true,
    content: (@Composable () -> Unit)? = null
) {
    CorePredictiveDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        dismissOnClickOutside = dismissOnClickOutside,
        dismissOnBackPress = dismissOnBackPress
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(DialogDefaults.ContentSpacing)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall
            )

            if (text != null) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            content?.invoke()

            DialogActionRow(
                confirmAction = confirmAction,
                dismissAction = dismissAction,
                neutralAction = neutralAction
            )
        }
    }
}
