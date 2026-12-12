package com.nnoidea.fitnez2.ui.components.dialog

import android.view.View
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine

/**
 * Single source of truth (SSOT) tokens for the Fitnez2 dialog subsystem.
 *
 * Implements Material 3 Expressive dialog specifications.
 */
object DialogDefaults {
    /** Maximum width of any dialog on tablets, landscape, or large windows. */
    val MaxWidth: Dp = 560.dp

    /** Horizontal margin between the dialog edges and the screen boundaries on mobile displays. */
    val ScreenMarginHorizontal: Dp = 24.dp

    /** Vertical margin between the dialog edges and system bars (status bar / nav bar). */
    val ScreenMarginVertical: Dp = 24.dp

    /** Maximum height percentage of the window that any dialog may occupy (70%). */
    const val MaxHeightRatio: Float = 0.70f

    /** Backward-compatible alias for [MaxHeightRatio]. */
    const val MaxContentHeightRatio: Float = MaxHeightRatio

    /** Outer corner radius for standard dialog containers (28dp). */
    val CornerRadius: Dp = 28.dp

    /** Shape applied to the dialog container surface. */
    val Shape: Shape = RoundedCornerShape(CornerRadius)

    /** Standard inner content padding applied to dialogs. */
    val ContentPadding: Dp = 24.dp

    /** Spacing between vertical content elements (e.g. title to body, body to input). */
    val ContentSpacing: Dp = 16.dp

    /** Spacing between horizontal action buttons in the dialog footer. */
    val ButtonSpacing: Dp = 8.dp

    /** Default tonal elevation of the dialog container surface. */
    val Elevation: Dp = 6.dp

    /** Default background container color for dialogs. */
    val ContainerColor: Color
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.surfaceContainerHigh

    /** Default scrim color and opacity (32% dim) overlaying the background content. */
    val ScrimColor: Color
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)

    /** Scale reduction factor during predictive back gesture. */
    const val PredictiveScaleFactor: Float = 0.20f

    // ── Haptic Feedback Tokens ──────────────────────────────────────────

    /** Haptic feedback on dialog affirmative/confirm action. */
    fun performConfirmHaptic(view: View? = null) {
        HapticEngine.performConfirm(view)
    }

    /** Haptic feedback on dialog cancel/dismiss action. */
    fun performDismissHaptic(view: View? = null) {
        view?.let { HapticEngine.performClick(it.context, scale = 0.35f) }
    }

    /** Haptic feedback on dialog item/chip selection. */
    fun performItemClickHaptic(view: View? = null) {
        view?.let { HapticEngine.performClick(it.context, scale = 0.5f) }
    }
}

/**
 * Descriptor for a dialog footer action button. Passing [DialogAction] to
 * [PredictiveAlertDialog] or [PredictiveContentDialog] guarantees consistent
 * Material 3 styling and default haptic feedback across every dialog in the app.
 */
@Immutable
data class DialogAction(
    val label: String,
    val onClick: () -> Unit,
    val modifier: Modifier = Modifier,
    val enabled: Boolean = true,
    val muted: Boolean = false,
    val destructive: Boolean = false,
    val colors: ButtonColors? = null
)

/**
 * Shared footer button row for [PredictiveAlertDialog] and [PredictiveContentDialog].
 * Renders [neutralAction] at the start and [dismissAction] + [confirmAction] at the end,
 * all backed by haptic-enabled dialog buttons.
 */
@Composable
internal fun DialogActionRow(
    confirmAction: DialogAction?,
    dismissAction: DialogAction?,
    neutralAction: DialogAction?,
    modifier: Modifier = Modifier
) {
    if (confirmAction == null && dismissAction == null && neutralAction == null) return

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (neutralAction != null) {
            DialogSecondaryActionButton(neutralAction)
        }
        Spacer(modifier = Modifier.weight(1f))
        if (dismissAction != null) {
            DialogSecondaryActionButton(dismissAction)
            if (confirmAction != null) {
                Spacer(modifier = Modifier.width(DialogDefaults.ButtonSpacing))
            }
        }
        if (confirmAction != null) {
            DialogConfirmButton(
                label = confirmAction.label,
                modifier = confirmAction.modifier,
                enabled = confirmAction.enabled,
                muted = confirmAction.muted,
                destructive = confirmAction.destructive,
                colors = confirmAction.colors,
                onConfirm = confirmAction.onClick
            )
        }
    }
}

@Composable
private fun DialogSecondaryActionButton(action: DialogAction) {
    if (action.destructive) {
        DialogDestructiveButton(
            label = action.label,
            modifier = action.modifier,
            enabled = action.enabled,
            onClick = action.onClick
        )
    } else {
        DialogDismissButton(
            label = action.label,
            modifier = action.modifier,
            enabled = action.enabled,
            onDismiss = action.onClick
        )
    }
}

/**
 * The confirm/cancel/destructive button primitives shared across all dialogs.
 * Lives here so dialog button haptics are defined once instead of per screen.
 */
@Composable
internal fun DialogConfirmButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    muted: Boolean = false,
    destructive: Boolean = false,
    colors: ButtonColors? = null,
    onConfirm: () -> Unit
) {
    val view = LocalView.current
    val resolvedColors = colors ?: when {
        muted -> ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        )
        destructive -> ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        )
        else -> ButtonDefaults.buttonColors()
    }
    Button(
        onClick = {
            if (!muted) DialogDefaults.performConfirmHaptic(view)
            onConfirm()
        },
        modifier = modifier,
        enabled = enabled,
        colors = resolvedColors
    ) {
        Text(label)
    }
}

@Composable
internal fun DialogDismissButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    TextButton(
        onClick = {
            DialogDefaults.performDismissHaptic(view)
            onDismiss()
        },
        modifier = modifier,
        enabled = enabled
    ) {
        Text(label)
    }
}

@Composable
internal fun DialogDestructiveButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val view = LocalView.current
    TextButton(
        onClick = {
            DialogDefaults.performDismissHaptic(view)
            onClick()
        },
        modifier = modifier,
        enabled = enabled
    ) {
        Text(label, color = MaterialTheme.colorScheme.error)
    }
}
