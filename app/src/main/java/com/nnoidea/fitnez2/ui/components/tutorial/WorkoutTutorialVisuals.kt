package com.nnoidea.fitnez2.ui.components.tutorial

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.nnoidea.fitnez2.core.TutorialId
import com.nnoidea.fitnez2.core.TutorialStep
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.recordlist.recordCardShape
import com.nnoidea.fitnez2.ui.theme.ColorRecordColoredContainer
import com.nnoidea.fitnez2.ui.theme.ColorRecordColoredContent
import com.nnoidea.fitnez2.ui.theme.ColorRecordNeutralContainer
import com.nnoidea.fitnez2.ui.theme.ColorRecordNeutralContent
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import androidx.compose.ui.graphics.lerp as lerpColor

private data class DragReorderAnimState(
    val liftProgress: Float,
    val dragProgress: Float,
    val neighborSwapProgress: Float,
    val colorFlip: Float,
    val loopAlpha: Float
)

@Composable
fun WorkoutTutorialButton(modifier: Modifier = Modifier) {
    TutorialHelpButton(
        tutorialId = TutorialId.WORKOUT,
        title = globalLocalization.titleWorkoutTutorial,
        bodyText = globalLocalization.tutorialWorkoutIntro,
        modifier = modifier
    ) {
        TutorialStepSection(TutorialStep.WORKOUT_REORDER, globalLocalization.tutorialWorkoutReorderHint) {
            DragToReorderVisualDemo()
        }
        TutorialStepSection(TutorialStep.WORKOUT_DELETE, globalLocalization.tutorialTimelineSwipeHint) {
            SwipeToDeleteVisualDemo()
        }
    }
}

@Composable
private fun rememberDragReorderAnimState(): DragReorderAnimState {
    val transition = rememberInfiniteTransition(label = "DragReorderDemo")
    val liftProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4_200
                0f at 0
                0f at 300
                1f at 650
                1f at 2_050
                0f at 2_350
                0f at 4_200
            }
        ),
        label = "DragLiftProgress"
    )
    val dragProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4_200
                0f at 0
                0f at 700
                1f at 1_850
                1f at 3_650
                0f at 3_651
                0f at 4_200
            }
        ),
        label = "DragCardProgress"
    )
    // Stationary neighbor waits until the dragged card crosses its midpoint, then slides into the vacated slot.
    val neighborSwapProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4_200
                0f at 0
                0f at 1_250
                1f at 1_530 using FastOutSlowInEasing
                1f at 3_650
                0f at 3_651
                0f at 4_200
            }
        ),
        label = "DragNeighborSwapProgress"
    )
    val colorFlip by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4_200
                0f at 0
                0f at 2_350
                1f at 2_610
                1f at 3_650
                0f at 3_651
                0f at 4_200
            }
        ),
        label = "DragPostDropColorFlip"
    )
    val loopAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4_200
                1f at 0
                1f at 3_350
                0f at 3_620
                0f at 3_700
                1f at 4_000
                1f at 4_200
            }
        ),
        label = "DragLoopAlpha"
    )
    return DragReorderAnimState(liftProgress, dragProgress, neighborSwapProgress, colorFlip, loopAlpha)
}

@Composable
internal fun DragToReorderVisualDemo() {
    val anim = rememberDragReorderAnimState()
    val density = LocalDensity.current
    val slotPitchPx = with(density) { 70.dp.toPx() }
    val cardShape = recordCardShape(prevSame = false, nextSame = false)

    // Keep original colors while lifted/dragging; crossfade to new alternating parity after release.
    val benchContainer = lerpColor(ColorRecordColoredContainer, ColorRecordNeutralContainer, anim.colorFlip)
    val benchContent = lerpColor(ColorRecordColoredContent, ColorRecordNeutralContent, anim.colorFlip)
    val squatContainer = lerpColor(ColorRecordNeutralContainer, ColorRecordColoredContainer, anim.colorFlip)
    val squatContent = lerpColor(ColorRecordNeutralContent, ColorRecordColoredContent, anim.colorFlip)

    val benchTranslationY = slotPitchPx * anim.dragProgress
    val squatTranslationY = -slotPitchPx * anim.neighborSwapProgress
    val liftScale = lerp(1f, 1.03f, anim.liftProgress)
    val liftElevationPx = with(density) { lerp(0f, 12f, anim.liftProgress).dp.toPx() }

    TutorialStage(
        height = 160.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = anim.loopAlpha }
        ) {
            MiniRecordPrimaryRow(
                exerciseName = globalLocalization.tutorialSampleSquat,
                containerColor = squatContainer,
                contentColor = squatContent,
                shape = cardShape,
                timestamp = "",
                timestampAlpha = 0f,
                sets = "4",
                reps = "6",
                weight = "100",
                modifier = Modifier
                    .padding(top = 70.dp)
                    .zIndex(0f)
                    .graphicsLayer { translationY = squatTranslationY }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (anim.liftProgress > 0.02f) 2f else 1f)
                    .graphicsLayer {
                        translationY = benchTranslationY
                        scaleX = liftScale
                        scaleY = liftScale
                        shadowElevation = liftElevationPx
                        shape = cardShape
                        clip = false
                    }
            ) {
                MiniRecordPrimaryRow(
                    exerciseName = globalLocalization.tutorialSampleBenchPress,
                    containerColor = benchContainer,
                    contentColor = benchContent,
                    shape = cardShape,
                    timestamp = "",
                    timestampAlpha = 0f,
                    sets = "3",
                    reps = "10",
                    weight = "80"
                )
                TouchIndicator(
                    pressedProgress = anim.liftProgress,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 52.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun WorkoutTutorialVisualsPreview() {
    Fitnez2Theme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TutorialStepSection(TutorialStep.WORKOUT_REORDER, globalLocalization.tutorialWorkoutReorderHint) {
                    DragToReorderVisualDemo()
                }
                TutorialStepSection(TutorialStep.WORKOUT_DELETE, globalLocalization.tutorialTimelineSwipeHint) {
                    SwipeToDeleteVisualDemo()
                }
            }
        }
    }
}
