package com.nnoidea.fitnez2.ui.components.tutorial

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.nnoidea.fitnez2.core.TutorialId
import com.nnoidea.fitnez2.core.TutorialStep
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme

@Composable
fun MonthlyTutorialButton(modifier: Modifier = Modifier) {
    TutorialHelpButton(
        tutorialId = TutorialId.MONTHLY,
        title = globalLocalization.titleMonthlyTutorial,
        modifier = modifier
    ) {
        TutorialStepSection(TutorialStep.MONTHLY_TAP, globalLocalization.tutorialMonthlyTapHint) {
            MonthlyTapVisualDemo()
        }
        TutorialStepSection(TutorialStep.MONTHLY_HOLD, globalLocalization.tutorialMonthlyHoldHint) {
            MonthlyHoldVisualDemo()
        }
    }
}

@Composable
internal fun MonthlyTapVisualDemo() {
    val transition = rememberInfiniteTransition(label = "MonthlyTapDemo")
    val tapPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_000
                0f at 0
                0.2f at 450
                1f at 750
                0f at 1_150
                0f at 3_000
            }
        ),
        label = "MonthlyTapPulse"
    )

    TutorialStage(
        height = 96.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniCalendarCell(
                day = "12",
                pillLabel = globalLocalization.tutorialSampleSquat,
                highlighted = tapPulse > 0.3f,
                touchProgress = tapPulse,
                modifier = Modifier.weight(1f)
            )
            MiniCalendarCell(
                day = "13",
                pillLabel = null,
                highlighted = false,
                touchProgress = 0f,
                modifier = Modifier.weight(1f)
            )
            MiniCalendarCell(
                day = "14",
                pillLabel = globalLocalization.tutorialSampleBenchPress,
                highlighted = false,
                touchProgress = 0f,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun MonthlyHoldVisualDemo() {
    val transition = rememberInfiniteTransition(label = "MonthlyHoldDemo")
    val holdProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_400
                0f at 0
                0f at 350
                1f at 1_300
                1f at 2_600
                0f at 3_000
                0f at 3_400
            }
        ),
        label = "MonthlyHoldProgress"
    )
    val editActive = holdProgress >= 0.9f
    val touchPress = if (holdProgress in 0.05f..0.95f) 1f else 0f

    TutorialStage(
        height = 96.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniCalendarCell(
                day = "12",
                pillLabel = globalLocalization.tutorialSampleSquat,
                highlighted = false,
                touchProgress = 0f,
                modifier = Modifier.weight(1f)
            )
            MiniCalendarCell(
                day = "13",
                pillLabel = null,
                showSquarePlus = editActive,
                highlighted = editActive,
                touchProgress = touchPress,
                holdScale = lerp(1f, 0.94f, holdProgress),
                modifier = Modifier.weight(1f)
            )
            MiniCalendarCell(
                day = "14",
                pillLabel = globalLocalization.tutorialSampleBenchPress,
                highlighted = false,
                touchProgress = 0f,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MiniCalendarCell(
    day: String,
    pillLabel: String?,
    highlighted: Boolean,
    touchProgress: Float,
    modifier: Modifier = Modifier,
    showSquarePlus: Boolean = false,
    holdScale: Float = 1f
) {
    val containerColor: Color = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val textColor: Color = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Box(
        modifier = modifier
            .height(68.dp)
            .graphicsLayer {
                scaleX = holdScale
                scaleY = holdScale
            }
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    textAlign = TextAlign.Center,
                    color = textColor
                )
            }
            if (showSquarePlus) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .size(22.dp)
                        .testTag("monthly_tutorial_plus_square")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else if (pillLabel != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (touchProgress > 0.02f) {
            TouchIndicator(
                pressedProgress = touchProgress,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun MonthlyTutorialPreview() {
    Fitnez2Theme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonthlyTapVisualDemo()
            MonthlyHoldVisualDemo()
        }
    }
}
