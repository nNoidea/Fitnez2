package com.nnoidea.fitnez2.ui.components.tutorial

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.TutorialId
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.dialog.DialogAction
import com.nnoidea.fitnez2.ui.components.dialog.PredictiveContentDialog
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme

@Stable
class TutorialState(
    val dismissedVersion: (TutorialId) -> Int?,
    val onDismiss: (TutorialId) -> Unit
)

val LocalTutorialState = staticCompositionLocalOf<TutorialState?> { null }

/**
 * Reusable Material 3 Expressive `?` badge button paired with a contextual [PredictiveContentDialog].
 * Tapping "OK" closes the dialog while keeping the `?` badge available to revisit; tapping "Hide"
 * hides [tutorialId] until a step changes or the user resets tutorials in Settings.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TutorialHelpButton(
    tutorialId: TutorialId,
    title: String,
    modifier: Modifier = Modifier,
    bodyText: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tutorialState = LocalTutorialState.current ?: return
    val isVisible = (tutorialState.dismissedVersion(tutorialId) ?: -1) < tutorialId.version
    var showDialog by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier,
        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
        exit = scaleOut(tween(durationMillis = 180)) + fadeOut(tween(durationMillis = 180))
    ) {
        ExpressiveHelpBadgeButton(
            tutorialId = tutorialId,
            onClick = { showDialog = true }
        )
    }

    PredictiveContentDialog(
        show = showDialog,
        onDismissRequest = { showDialog = false },
        title = title,
        bodyText = bodyText,
        neutralAction = DialogAction(
            label = globalLocalization.labelHide,
            modifier = Modifier.testTag("tutorial_hide_${tutorialId.tag}"),
            onClick = {
                showDialog = false
                tutorialState.onDismiss(tutorialId)
            }
        ),
        confirmAction = DialogAction(
            label = globalLocalization.labelOk,
            modifier = Modifier.testTag("tutorial_ok_${tutorialId.tag}"),
            onClick = { showDialog = false }
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(28.dp),
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveHelpBadgeButton(
    tutorialId: TutorialId,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "TutorialBadgePressScale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "TutorialBadgeIdle")
    val badgeRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "TutorialBadgeRotation"
    )
    val badgePulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2_800
                1.00f at 0
                1.09f at 700
                0.97f at 1_300
                1.00f at 1_900
                1.00f at 2_800
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "TutorialBadgePulse"
    )

    val badgeShape = MaterialShapes.Cookie9Sided.toShape()
    val helpDescription = globalLocalization.labelTutorialHelp

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .testTag("tutorial_help_button_${tutorialId.tag}")
            .semantics { contentDescription = helpDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp),
                role = Role.Button
            ) {
                HapticEngine.performClick(context)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .graphicsLayer {
                    val scale = pressScale * badgePulse
                    scaleX = scale
                    scaleY = scale
                    rotationZ = badgeRotation
                }
                .clip(badgeShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer)
        )
        Icon(
            imageVector = Icons.Rounded.QuestionMark,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun TutorialHelpButtonPreview() {
    Fitnez2Theme {
        CompositionLocalProvider(
            LocalTutorialState provides TutorialState(
                dismissedVersion = { null },
                onDismiss = {}
            )
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                TutorialHelpButton(
                    tutorialId = TutorialId.TIMELINE,
                    title = globalLocalization.titleTimelineTutorial
                ) {
                    Text(globalLocalization.tutorialTimelineTapHint)
                }
            }
        }
    }
}
