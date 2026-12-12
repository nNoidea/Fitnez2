package com.nnoidea.fitnez2.ui.components.tutorial

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.nnoidea.fitnez2.core.TutorialId
import com.nnoidea.fitnez2.core.TutorialStep
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.SwipeHapticsConfig
import com.nnoidea.fitnez2.ui.components.dialog.DialogDefaults
import com.nnoidea.fitnez2.ui.components.heightDependentCornerShape
import com.nnoidea.fitnez2.ui.components.recordlist.recordCardShape
import com.nnoidea.fitnez2.ui.theme.ColorRecordColoredContainer
import com.nnoidea.fitnez2.ui.theme.ColorRecordColoredContent
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import com.nnoidea.fitnez2.ui.theme.OnSwipeDeleteContainer
import com.nnoidea.fitnez2.ui.theme.SwipeDeleteContainer
import kotlin.math.roundToInt

@Composable
fun TimelineTutorialButton(modifier: Modifier = Modifier) {
    TutorialHelpButton(
        tutorialId = TutorialId.TIMELINE,
        title = globalLocalization.titleTimelineTutorial,
        modifier = modifier
    ) {
        TutorialStepSection(TutorialStep.UNFOLD, globalLocalization.tutorialTimelineTapHint) {
            TapToUnfoldVisualDemo()
        }
        TutorialStepSection(TutorialStep.DELETE, globalLocalization.tutorialTimelineSwipeHint) {
            SwipeToDeleteVisualDemo()
        }
        TutorialStepSection(TutorialStep.DRAG, globalLocalization.tutorialTimelineDragHint) {
            TimelineDragAcrossDaysVisualDemo()
        }
        TutorialStepSection(TutorialStep.DATE_HEADER, globalLocalization.tutorialTimelineDateHeaderHint) {
            TimelineDateHeaderVisualDemo()
        }
        TutorialStepSection(TutorialStep.MOVE_DAY, globalLocalization.tutorialTimelineMoveDayHint) {
            TimelineMoveDayVisualDemo()
        }
        TutorialStepSection(TutorialStep.TIMESTAMP, globalLocalization.tutorialTimelineTimestampHint) {
            TimelineTimestampVisualDemo()
        }
    }
}

@Composable
fun ExercisePickerTutorialButton(modifier: Modifier = Modifier) {
    TutorialHelpButton(
        tutorialId = TutorialId.EXERCISE_PICKER,
        title = globalLocalization.titleExercisePickerTutorial,
        modifier = modifier
    ) {
        TutorialStepSection(TutorialStep.EDIT_EXERCISE, globalLocalization.tutorialExerciseHoldHint) {
            HoldToEditExerciseVisualDemo()
        }
    }
}

@Composable
fun GraphTutorialButton(modifier: Modifier = Modifier) {
    TutorialHelpButton(
        tutorialId = TutorialId.GRAPH,
        title = globalLocalization.labelCompareBy,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GraphCompareModeRow(
                step = TutorialStep.MAX_WEIGHT,
                modeName = globalLocalization.labelGraphMaxWeight,
                description = globalLocalization.tutorialGraphWeightHint
            )
            GraphCompareModeRow(
                step = TutorialStep.VOLUME,
                modeName = globalLocalization.labelGraphVolume,
                description = globalLocalization.tutorialGraphVolumeHint
            )
            GraphCompareModeRow(
                step = TutorialStep.ONE_RM,
                modeName = globalLocalization.labelGraphOneRm,
                description = globalLocalization.tutorialGraphOneRmHint
            )
        }
    }
}

@Composable
private fun GraphCompareModeRow(
    step: TutorialStep,
    modeName: String,
    description: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NewStepBadge(step)
            Text(
                text = modeName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NewStepBadge(step: TutorialStep) {
    val dismissed = LocalTutorialState.current?.dismissedVersion(step.tutorial) ?: return
    if (step.version > dismissed) {
        Badge(modifier = Modifier.testTag("tutorial_new")) {
            Text(globalLocalization.labelTutorialNew)
        }
    }
}

@Composable
fun TutorialStepSection(
    step: TutorialStep,
    caption: String,
    visual: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NewStepBadge(step)
        Text(
            text = caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        visual()
    }
}

internal const val TUTORIAL_STAGE_TAG = "tutorial_stage"
internal const val TUTORIAL_TOUCH_INDICATOR_TAG = "tutorial_touch_indicator"

@Composable
fun TutorialStage(
    height: Dp,
    containerColor: Color,
    contentAlignment: Alignment = Alignment.Center,
    padding: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val stageShape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .testTag(TUTORIAL_STAGE_TAG)
            .clip(stageShape)
            .background(containerColor)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                shape = stageShape
            )
            .padding(padding),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
internal fun TapToUnfoldVisualDemo() {
    val transition = rememberInfiniteTransition(label = "TapToUnfoldDemo")
    val expandProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_800
                0f at 0
                0f at 850
                1f at 1_300
                1f at 2_900
                0f at 3_350
                0f at 3_800
            }
        ),
        label = "UnfoldExpandProgress"
    )
    val tapPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_800
                0f at 0
                0.25f at 550
                1f at 850
                0f at 1_250
                0f at 3_800
            }
        ),
        label = "UnfoldTapPulse"
    )

    val expandedRowAlpha = ((expandProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val subRowHeight = lerp(10f, 38f, expandProgress).dp
    val middleShape = RoundedCornerShape(lerp(2f, 4f, expandProgress).dp)
    val bottomShape = RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 4.dp,
        bottomStart = lerp(56f, 28f, expandProgress).dp,
        bottomEnd = lerp(56f, 28f, expandProgress).dp
    )

    TutorialStage(
        height = 176.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentAlignment = Alignment.TopCenter
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                MiniRecordPrimaryRow(
                    exerciseName = globalLocalization.tutorialSampleSquat,
                    containerColor = ColorRecordColoredContainer,
                    contentColor = ColorRecordColoredContent,
                    shape = recordCardShape(prevSame = false, nextSame = true),
                    timestamp = "01:13:44",
                    timestampAlpha = expandProgress,
                    sets = "3",
                    reps = "10",
                    weight = "80"
                )
                MiniRecordSubRow(
                    containerColor = ColorRecordColoredContainer,
                    contentColor = ColorRecordColoredContent,
                    shape = middleShape,
                    height = subRowHeight,
                    contentAlpha = expandedRowAlpha,
                    sets = "3",
                    reps = "10",
                    weight = "80"
                )
                MiniRecordSubRow(
                    containerColor = ColorRecordColoredContainer,
                    contentColor = ColorRecordColoredContent,
                    shape = bottomShape,
                    height = subRowHeight,
                    contentAlpha = expandedRowAlpha,
                    sets = "3",
                    reps = "8",
                    weight = "85"
                )
            }

            TouchIndicator(
                pressedProgress = tapPulse,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 42.dp, top = 20.dp)
            )
        }
    }
}

private data class SwipeDemoAnimState(
    val swipeFraction: Float,
    val touchVisible: Float,
    val itemAlpha: Float
)

@Composable
private fun rememberSwipeDemoAnimState(): SwipeDemoAnimState {
    val transition = rememberInfiniteTransition(label = "SwipeDeleteDemo")
    val swipeFraction by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_600
                0f at 0
                0f at 450
                0.45f at 1_450
                0.45f at 2_050
                1f at 2_280 using FastOutSlowInEasing
                1f at 2_950
                0f at 2_951
                0f at 3_600
            }
        ),
        label = "SwipeFraction"
    )
    val touchVisible by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_600
                0f at 0
                1f at 350
                1f at 1_950
                0f at 2_100
                0f at 3_600
            }
        ),
        label = "SwipeTouchVisible"
    )
    val itemAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_600
                1f at 0
                1f at 2_280
                0f at 2_520
                0f at 3_050
                1f at 3_400
                1f at 3_600
            }
        ),
        label = "SwipeItemAlpha"
    )
    return SwipeDemoAnimState(swipeFraction, touchVisible, itemAlpha)
}

@Composable
internal fun SwipeToDeleteVisualDemo() {
    val anim = rememberSwipeDemoAnimState()
    val density = LocalDensity.current
    var containerWidthPx by remember { mutableFloatStateOf(0f) }
    val effectiveWidthPx = if (containerWidthPx > 0f) containerWidthPx else with(density) { 240.dp.toPx() }
    val dragOffsetPx = -effectiveWidthPx * anim.swipeFraction
    val revealWidthDp = with(density) { (-dragOffsetPx).toDp() }

    val isPastThreshold = anim.swipeFraction >= SwipeHapticsConfig.thresholdFraction && anim.itemAlpha > 0.05f
    val upscaleCrispnessFactor = 2.0f
    val renderedIconSize = 20.dp * upscaleCrispnessFactor
    val targetGpuScale = (if (isPastThreshold) 2.0f else 1.25f) / upscaleCrispnessFactor
    val animatedGpuScale by animateFloatAsState(
        targetValue = targetGpuScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = if (isPastThreshold) Spring.StiffnessLow * 4f else Spring.StiffnessLow
        ),
        label = "TutorialSwipeDeleteIconScale"
    )

    TutorialStage(
        height = 92.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .onSizeChanged { containerWidthPx = it.width.toFloat() }
                .graphicsLayer { alpha = anim.itemAlpha }
        ) {
            SwipeBackdropPreview(
                revealWidthDp = revealWidthDp,
                renderedIconSize = renderedIconSize,
                animatedGpuScale = animatedGpuScale,
                modifier = Modifier.matchParentSize()
            )
            MiniRecordPrimaryRow(
                exerciseName = globalLocalization.tutorialSamplePullUp,
                containerColor = ColorRecordColoredContainer,
                contentColor = ColorRecordColoredContent,
                shape = recordCardShape(prevSame = false, nextSame = false),
                timestamp = "",
                timestampAlpha = 0f,
                sets = "3",
                reps = "10",
                weight = "80",
                modifier = Modifier.absoluteOffset { IntOffset(dragOffsetPx.roundToInt(), 0) }
            )
            TouchIndicator(
                pressedProgress = anim.touchVisible,
                modifier = Modifier
                    .align(AbsoluteAlignment.CenterRight)
                    .absolutePadding(right = 36.dp)
                    .absoluteOffset { IntOffset(dragOffsetPx.roundToInt(), 0) }
            )
        }
    }
}

@Composable
private fun SwipeBackdropPreview(
    revealWidthDp: Dp,
    renderedIconSize: Dp,
    animatedGpuScale: Float,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = AbsoluteAlignment.CenterRight) {
        if (revealWidthDp > 2.dp) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(revealWidthDp),
                shape = heightDependentCornerShape(28.dp),
                color = SwipeDeleteContainer
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val iconAlpha = (revealWidthDp / 48.dp).coerceIn(0f, 1f)
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = OnSwipeDeleteContainer,
                        modifier = Modifier
                            .size(renderedIconSize)
                            .graphicsLayer { alpha = iconAlpha }
                            .scale(animatedGpuScale)
                    )
                }
            }
        }
    }
}

@Composable
internal fun HoldToEditExerciseVisualDemo() {
    val transition = rememberInfiniteTransition(label = "HoldExerciseDemo")
    val holdProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_800
                0f at 0
                0f at 350
                1f at 1_250
                1f at 2_900
                0f at 3_350
                0f at 3_800
            }
        ),
        label = "HoldFillProgress"
    )
    val dialogReveal by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_800
                0f at 0
                0f at 1_250
                1f at 1_600
                1f at 2_900
                0f at 3_250
                0f at 3_800
            }
        ),
        label = "EditDialogReveal"
    )
    val touchPress = if (holdProgress > 0.05f && dialogReveal < 0.7f) 1f else 0f
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)

    TutorialStage(
        height = (172f * fontScale).dp,
        containerColor = DialogDefaults.ContainerColor,
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            MiniLabeledDivider(label = globalLocalization.labelExercises)
            PickerDemoRow(
                label = globalLocalization.tutorialSampleBenchPress,
                holdFraction = holdProgress,
                touchPress = touchPress,
                showTouch = true
            )
            HorizontalDivider(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .align(Alignment.CenterHorizontally),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            PickerDemoRow(
                label = globalLocalization.tutorialSampleSquat,
                holdFraction = 0f,
                touchPress = 0f,
                showTouch = false
            )
        }

        if (dialogReveal > 0.02f) {
            MiniEditExerciseDialogOverlay(reveal = dialogReveal)
        }
    }
}

@Composable
private fun MiniLabeledDivider(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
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
            modifier = Modifier.padding(horizontal = 10.dp),
            maxLines = 1
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
private fun PickerDemoRow(
    label: String,
    holdFraction: Float,
    touchPress: Float,
    showTouch: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
    ) {
        if (holdFraction > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f * holdFraction))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 52.dp)
                    .size(56.dp)
                    .graphicsLayer {
                        val rippleScale = lerp(0.4f, 4.5f, holdFraction)
                        scaleX = rippleScale
                        scaleY = rippleScale
                        alpha = 0.16f * (1f - holdFraction * 0.3f)
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showTouch) {
            TouchIndicator(
                pressedProgress = touchPress,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 66.dp)
            )
        }
    }
}

@Composable
private fun MiniEditExerciseDialogOverlay(reveal: Float) {
    val dialogScale = lerp(0.88f, 1f, reveal)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f * reveal)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .graphicsLayer {
                    alpha = reveal
                    scaleX = dialogScale
                    scaleY = dialogScale
                },
            shape = RoundedCornerShape(22.dp),
            color = DialogDefaults.ContainerColor,
            tonalElevation = DialogDefaults.Elevation
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = globalLocalization.labelEditExercise,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MiniFilledTextField(
                    label = globalLocalization.labelExerciseName,
                    value = globalLocalization.tutorialSampleBenchPress
                )
                MiniDialogActionBar()
            }
        }
    }
}

@Composable
private fun MiniFilledTextField(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
internal fun MiniDialogActionBar(showDelete: Boolean = true) {
    val actionStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (showDelete) {
                Text(
                    text = globalLocalization.labelDelete,
                    style = actionStyle,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = globalLocalization.labelCancel,
            style = actionStyle,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = globalLocalization.labelSave,
                style = actionStyle,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal val TUTORIAL_DATE_HEADER_HEIGHT = 34.dp

/**
 * Single source of truth for date headers inside all Timeline tutorial animations, mirroring
 * [com.nnoidea.fitnez2.ui.components.recordlist.RecordDateHeader]: day name + animated leading
 * `EditCalendar` icon on the left, short locale-formatted date on the right, and fixed height so
 * idle, placeholder, and editing states never shift vertically.
 */
@Composable
internal fun TutorialDateHeader(
    dayLabel: String,
    dateShort: String,
    modifier: Modifier = Modifier,
    isPlaceholder: Boolean = false,
    editHighlight: Float = 0f,
    holdTouchProgress: Float = 0f
) {
    val baseBg = if (isPlaceholder) {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
    } else {
        Color.Transparent
    }
    val bgColor = lerpColor(baseBg, MaterialTheme.colorScheme.primaryContainer, editHighlight)
    val baseDayColor = if (isPlaceholder) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.primary
    }
    val dayColor = lerpColor(baseDayColor, MaterialTheme.colorScheme.onPrimaryContainer, editHighlight)
    val dateColor = lerpColor(
        MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
        editHighlight
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TUTORIAL_DATE_HEADER_HEIGHT)
            .testTag("tutorial_date_header")
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editHighlight > 0.02f) {
                    Box(
                        modifier = Modifier
                            .width((20f * editHighlight).dp)
                            .graphicsLayer { alpha = editHighlight },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditCalendar,
                            contentDescription = null,
                            tint = dayColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = dayColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = dateShort,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = dateColor,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (holdTouchProgress > 0.02f) {
            TouchIndicator(
                pressedProgress = holdTouchProgress,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 36.dp)
            )
        }
    }
}

@Composable
internal fun rememberTutorialTodayYesterdayDates(): Pair<String, String> {
    val locale = globalLocalization.appLocale
    val todayMillis = remember { System.currentTimeMillis() }
    return remember(todayMillis, locale) {
        val yesterdayMillis = todayMillis - 86_400_000L
        globalLocalization.formatDateShort(todayMillis) to globalLocalization.formatDateShort(yesterdayMillis)
    }
}

@Composable
internal fun MiniRecordPrimaryRow(
    exerciseName: String,
    containerColor: Color,
    contentColor: Color,
    shape: Shape,
    timestamp: String,
    timestampAlpha: Float,
    sets: String,
    reps: String,
    weight: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp),
        shape = shape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = exerciseName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (timestamp.isNotEmpty() && timestampAlpha > 0.02f) {
                        Text(
                            text = timestamp,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = contentColor.copy(alpha = 0.7f),
                            modifier = Modifier.graphicsLayer { alpha = timestampAlpha }
                        )
                    }
                }
                ConnectedMiniChipGroup(
                    sets = sets,
                    reps = reps,
                    weight = weight,
                    contentColor = contentColor,
                    modifier = Modifier.weight(3f)
                )
            }
        }
    }
}

@Composable
private fun MiniRecordSubRow(
    containerColor: Color,
    contentColor: Color,
    shape: Shape,
    height: Dp,
    contentAlpha: Float,
    sets: String,
    reps: String,
    weight: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        shape = shape,
        color = containerColor,
        contentColor = contentColor
    ) {
        if (contentAlpha > 0.02f) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
                    .graphicsLayer { alpha = contentAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Spacer(modifier = Modifier.weight(1f))
                ConnectedMiniChipGroup(
                    sets = sets,
                    reps = reps,
                    weight = weight,
                    contentColor = contentColor,
                    modifier = Modifier.weight(3f)
                )
            }
        }
    }
}

@Composable
private fun ConnectedMiniChipGroup(
    sets: String,
    reps: String,
    weight: String,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val outer = 20.dp
    val inner = 6.dp
    val chipColors = contentColor.copy(alpha = 0.12f)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ConnectedMiniChip(
            value = sets,
            shape = RoundedCornerShape(topStart = outer, bottomStart = outer, topEnd = inner, bottomEnd = inner),
            containerColor = chipColors,
            contentColor = contentColor,
            modifier = Modifier.weight(1f)
        )
        ConnectedMiniChip(
            value = reps,
            shape = RoundedCornerShape(inner),
            containerColor = chipColors,
            contentColor = contentColor,
            modifier = Modifier.weight(1f)
        )
        ConnectedMiniChip(
            value = weight,
            shape = RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = outer, bottomEnd = outer),
            containerColor = chipColors,
            contentColor = contentColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ConnectedMiniChip(
    value: String,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(shape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = contentColor
        )
    }
}

@Composable
internal fun TouchIndicator(
    pressedProgress: Float,
    modifier: Modifier = Modifier
) {
    if (pressedProgress <= 0.02f) return
    val dotScale = lerp(1.1f, 0.82f, pressedProgress)
    val ringScale = lerp(0.8f, 1.5f, pressedProgress)
    val accent = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier.size(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                    alpha = (1f - pressedProgress * 0.4f).coerceIn(0f, 1f)
                }
                .border(width = 2.dp, color = accent.copy(alpha = 0.7f), shape = CircleShape)
        )
        Box(
            modifier = Modifier
                .size(14.dp)
                .testTag(TUTORIAL_TOUCH_INDICATOR_TAG)
                .graphicsLayer {
                    scaleX = dotScale
                    scaleY = dotScale
                }
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.9f))
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun TutorialVisualsPreview() {
    Fitnez2Theme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TapToUnfoldVisualDemo()
            SwipeToDeleteVisualDemo()
            HoldToEditExerciseVisualDemo()
        }
    }
}
