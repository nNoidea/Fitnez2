package com.nnoidea.fitnez2.ui.components.dialog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Foundation dialog container for rich, scrollable, or list content (Level 2B).
 *
 * Enforces:
 * - Dynamic vertical height clamping bounded to [DialogDefaults.MaxContentHeightRatio] of the screen.
 * - Consistent header layout (Title + Optional supporting text).
 * - Scrollable viewport containment with single-padding ownership.
 * - Haptic-enabled bottom action button row via [DialogAction].
 */
@Composable
fun PredictiveContentDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    bodyText: String? = null,
    dismissOnClickOutside: Boolean = true,
    dismissOnBackPress: Boolean = true,
    confirmAction: DialogAction? = null,
    dismissAction: DialogAction? = null,
    neutralAction: DialogAction? = null,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!show) return

    CorePredictiveDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        dismissOnClickOutside = dismissOnClickOutside,
        dismissOnBackPress = dismissOnBackPress,
        snackbarHostState = snackbarHostState,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            if (!title.isNullOrEmpty()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = if (bodyText != null) 8.dp else DialogDefaults.ContentSpacing)
                )
            }

            if (!bodyText.isNullOrEmpty()) {
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = DialogDefaults.ContentSpacing)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    content = content
                )
            }

            if (confirmAction != null || dismissAction != null || neutralAction != null) {
                Spacer(modifier = Modifier.height(DialogDefaults.ContentSpacing))
                DialogActionRow(
                    confirmAction = confirmAction,
                    dismissAction = dismissAction,
                    neutralAction = neutralAction
                )
            }
        }
    }
}
