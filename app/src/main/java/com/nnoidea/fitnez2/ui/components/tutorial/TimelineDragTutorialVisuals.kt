package com.nnoidea.fitnez2.ui.components.tutorial

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.dialog.DialogDefaults
import com.nnoidea.fitnez2.ui.components.recordlist.recordCardShape
import com.nnoidea.fitnez2.ui.theme.ColorRecordColoredContainer
import com.nnoidea.fitnez2.ui.theme.ColorRecordColoredContent
import com.nnoidea.fitnez2.ui.theme.ColorRecordNeutralContainer
import com.nnoidea.fitnez2.ui.theme.ColorRecordNeutralContent
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme

private data class TimelineDragDemoAnim(
    val liftProgress: Float,
    val moveProgress: Float,
    val headerSwapProgress: Float,
    val loopAlpha: Float
)

@Composable
private fun rememberTimelineDragDemoAnim(): TimelineDragDemoAnim {
    val transition = rememberInfiniteTransition(label = "TimelineDragAcrossDaysDemo")
    val liftProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4_200
                0f at 0
                0f at 300
                1f at 700
                1f at 2_300
                0f at 2_650
                0f at 4_200
            }
        ),
        label = "TimelineDragLift"
    )
    val moveProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4_200
                0f at 0
                0f at 800
                1f at 2_000 using FastOutSlowInEasing
                1f at 3_600
                0f at 3_601
                0f at 4_200
            }
        ),
        label = "TimelineDragMove"
    )
    val headerSwapProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4_200
                0f at 0
                0f at 1_300
                1f at 1_650 using FastOutSlowInEasing
                1f at 3_600
                0f at 3_601
                0f at 4_200
            }
        ),
        label = "TimelineHeaderSwap"
    )
    val loopAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4_200
                1f at 0
                1f at 3_350
                0f at 3_590
                0f at 3_650
                1f at 3_950
                1f at 4_200
            }
        ),
        label = "TimelineDragLoopAlpha"
    )
    return TimelineDragDemoAnim(liftProgress, moveProgress, headerSwapProgress, loopAlpha)
}

@Composable
internal fun TimelineDragAcrossDaysVisualDemo() {
    val anim = rememberTimelineDragDemoAnim()
    val (todayDateShort, yesterdayDateShort) = rememberTutorialTodayYesterdayDates()
    val density = LocalDensity.current
    val cardSlidePx = with(density) { 40.dp.toPx() }
    val headerSlidePx = with(density) { -72.dp.toPx() }
    val cardScale = lerp(1f, 1.035f, anim.liftProgress)
    val cardElevationPx = with(density) { lerp(0f, 10f, anim.liftProgress).dp.toPx() }
    val cardShape = recordCardShape(prevSame = false, nextSame = false)

    TutorialStage(
        height = 180.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tutorial_stage_timeline_drag")
                .graphicsLayer { alpha = anim.loopAlpha },
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TutorialDateHeader(
                dayLabel = globalLocalization.labelToday,
                dateShort = todayDateShort
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(2f)
                    .graphicsLayer {
                        translationY = cardSlidePx * anim.moveProgress
                        scaleX = cardScale
                        scaleY = cardScale
                        shadowElevation = cardElevationPx
                        shape = cardShape
                        clip = false
                    }
            ) {
                MiniRecordPrimaryRow(
                    exerciseName = globalLocalization.tutorialSampleSquat,
                    containerColor = ColorRecordNeutralContainer,
                    contentColor = ColorRecordNeutralContent,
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
                        .padding(start = 36.dp)
                )
            }
            TutorialDateHeader(
                dayLabel = globalLocalization.labelYesterday,
                dateShort = yesterdayDateShort,
                isPlaceholder = anim.headerSwapProgress < 0.85f,
                modifier = Modifier
                    .zIndex(1f)
                    .graphicsLayer {
                        alpha = lerp(0.45f, 1f, maxOf(anim.liftProgress, anim.headerSwapProgress))
                        translationY = headerSlidePx * anim.headerSwapProgress
                    }
            )
        }
    }
}

private data class DateHeaderDemoAnim(
    val todayExtra: Float,
    val yesterdayHold: Float,
    val yesterdayActive: Float,
    val yesterdayExtra1: Float,
    val yesterdayExtra2: Float,
    val loopAlpha: Float
)

@Composable
private fun rememberDateHeaderDemoAnim(): DateHeaderDemoAnim {
    val transition = rememberInfiniteTransition(label = "TimelineDateHeaderDemo")
    val todayExtra by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 500
                1f at 950 using FastOutSlowInEasing
                1f at 5_850
                0f at 5_860
                0f at 6_400
            }
        ),
        label = "TodayExtra"
    )
    val yesterdayHold by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 1_550
                1f at 2_350
                0f at 2_550
                0f at 6_400
            }
        ),
        label = "YesterdayHold"
    )
    val yesterdayActive by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 2_150
                1f at 2_450
                1f at 5_850
                0f at 5_860
                0f at 6_400
            }
        ),
        label = "YesterdayActive"
    )
    val yesterdayExtra1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 2_900
                1f at 3_350 using FastOutSlowInEasing
                1f at 5_850
                0f at 5_860
                0f at 6_400
            }
        ),
        label = "YesterdayExtra1"
    )
    val yesterdayExtra2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 3_850
                1f at 4_300 using FastOutSlowInEasing
                1f at 5_850
                0f at 5_860
                0f at 6_400
            }
        ),
        label = "YesterdayExtra2"
    )
    val loopAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                1f at 0
                1f at 5_550
                0f at 5_840
                0f at 5_950
                1f at 6_250
                1f at 6_400
            }
        ),
        label = "DateHeaderLoopAlpha"
    )
    return DateHeaderDemoAnim(todayExtra, yesterdayHold, yesterdayActive, yesterdayExtra1, yesterdayExtra2, loopAlpha)
}

@Composable
internal fun TimelineDateHeaderVisualDemo() {
    val anim = rememberDateHeaderDemoAnim()
    val (todayDateShort, yesterdayDateShort) = rememberTutorialTodayYesterdayDates()

    TutorialStage(
        height = 460.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tutorial_stage_timeline_date_header")
                .graphicsLayer { alpha = anim.loopAlpha },
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TutorialDateHeader(
                dayLabel = globalLocalization.labelToday,
                dateShort = todayDateShort
            )
            AnimatedDemoRecordCard(
                exerciseName = globalLocalization.tutorialSamplePullUp,
                sets = "3",
                reps = "8",
                weight = "0",
                isLight = false,
                progress = anim.todayExtra
            )
            DemoRecordCard(
                exerciseName = globalLocalization.tutorialSampleSquat,
                sets = "3",
                reps = "10",
                weight = "80",
                isLight = true
            )
            Spacer(modifier = Modifier.height(6.dp))
            TutorialDateHeader(
                dayLabel = globalLocalization.labelYesterday,
                dateShort = yesterdayDateShort,
                editHighlight = anim.yesterdayActive,
                holdTouchProgress = anim.yesterdayHold
            )
            AnimatedDemoRecordCard(
                exerciseName = globalLocalization.tutorialSamplePullUp,
                sets = "3",
                reps = "10",
                weight = "0",
                isLight = true,
                progress = anim.yesterdayExtra2
            )
            AnimatedDemoRecordCard(
                exerciseName = globalLocalization.tutorialSampleSquat,
                sets = "4",
                reps = "8",
                weight = "85",
                isLight = false,
                progress = anim.yesterdayExtra1
            )
            DemoRecordCard(
                exerciseName = globalLocalization.tutorialSampleBenchPress,
                sets = "3",
                reps = "8",
                weight = "75",
                isLight = true
            )
        }
    }
}

@Composable
private fun AnimatedDemoRecordCard(
    exerciseName: String,
    sets: String,
    reps: String,
    weight: String,
    isLight: Boolean,
    progress: Float
) {
    if (progress <= 0.02f) return
    val cardShape = recordCardShape(prevSame = false, nextSame = false)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height((66f * progress).dp)
            .clip(cardShape)
            .graphicsLayer {
                alpha = progress
                scaleY = lerp(0.9f, 1f, progress)
            }
    ) {
        DemoRecordCard(
            exerciseName = exerciseName,
            sets = sets,
            reps = reps,
            weight = weight,
            isLight = isLight
        )
    }
}

@Composable
private fun DemoRecordCard(
    exerciseName: String,
    sets: String,
    reps: String,
    weight: String,
    isLight: Boolean
) {
    val container = if (isLight) ColorRecordNeutralContainer else ColorRecordColoredContainer
    val content = if (isLight) ColorRecordNeutralContent else ColorRecordColoredContent
    MiniRecordPrimaryRow(
        exerciseName = exerciseName,
        containerColor = container,
        contentColor = content,
        shape = recordCardShape(prevSame = false, nextSame = false),
        timestamp = "",
        timestampAlpha = 0f,
        sets = sets,
        reps = reps,
        weight = weight
    )
}

private data class TimestampDemoAnim(
    val tapCardPulse: Float,
    val timestampAlpha: Float,
    val holdTimeProgress: Float,
    val pickerAlpha: Float,
    val pickedYesterday: Boolean,
    val tapPrevDayPulse: Float,
    val tapSavePulse: Float,
    val moveToYesterday: Float,
    val loopAlpha: Float
)

private data class TimestampPickerTaps(
    val tapPrevDayPulse: Float,
    val tapSavePulse: Float
)

@Composable
private fun rememberTimestampPickerTaps(
    transition: androidx.compose.animation.core.InfiniteTransition
): TimestampPickerTaps {
    val tapPrevDayPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 2_700
                1f at 2_950
                0f at 3_200
                0f at 6_400
            }
        ),
        label = "TsTapPrevDay"
    )
    val tapSavePulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 3_320
                1f at 3_560
                0f at 3_800
                0f at 6_400
            }
        ),
        label = "TsTapSave"
    )
    return TimestampPickerTaps(tapPrevDayPulse = tapPrevDayPulse, tapSavePulse = tapSavePulse)
}

@Composable
private fun rememberTimestampDemoAnim(): TimestampDemoAnim {
    val transition = rememberInfiniteTransition(label = "TimelineTimestampDemo")
    val tapCardPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 350
                1f at 650
                0f at 900
                0f at 6_400
            }
        ),
        label = "TsTapCard"
    )
    val timestampAlpha by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 650
                1f at 950
                1f at 4_100
                0f at 4_400
                0f at 6_400
            }
        ),
        label = "TsRevealAlpha"
    )
    val holdTimeProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 1_250
                1f at 2_100
                0f at 2_300
                0f at 6_400
            }
        ),
        label = "TsHoldTime"
    )
    val pickerAlpha by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 2_150
                1f at 2_450
                1f at 3_750
                0f at 4_000
                0f at 6_400
            }
        ),
        label = "TsPickerAlpha"
    )
    val pickedDayProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 2_950
                1f at 3_050
                1f at 5_850
                0f at 5_860
                0f at 6_400
            }
        ),
        label = "TsPickedDay"
    )
    val moveToYesterday by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 6_400
                0f at 0
                0f at 4_050
                1f at 4_750 using FastOutSlowInEasing
                1f at 5_850
                0f at 5_860
                0f at 6_400
            }
        ),
        label = "TsMoveCard"
    )
    val pickerTaps = rememberTimestampPickerTaps(transition)
    val loopAlpha by rememberLoopFadeAlpha(transition)
    return TimestampDemoAnim(
        tapCardPulse = tapCardPulse,
        timestampAlpha = timestampAlpha,
        holdTimeProgress = holdTimeProgress,
        pickerAlpha = pickerAlpha,
        pickedYesterday = pickedDayProgress >= 0.5f,
        tapPrevDayPulse = pickerTaps.tapPrevDayPulse,
        tapSavePulse = pickerTaps.tapSavePulse,
        moveToYesterday = moveToYesterday,
        loopAlpha = loopAlpha
    )
}

@Composable
private fun rememberLoopFadeAlpha(
    transition: androidx.compose.animation.core.InfiniteTransition
) = transition.animateFloat(
    initialValue = 1f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
        animation = keyframes {
            durationMillis = 6_400
            1f at 0
            1f at 5_550
            0f at 5_840
            0f at 5_950
            1f at 6_250
            1f at 6_400
        }
    ),
    label = "TutorialDemoLoopAlpha"
)

@Composable
internal fun TimelineTimestampVisualDemo() {
    val anim = rememberTimestampDemoAnim()
    val (todayDateShort, yesterdayDateShort) = rememberTutorialTodayYesterdayDates()
    val density = LocalDensity.current
    val yesterdayMoveUpPx = with(density) { -110.dp.toPx() }
    val benchMoveUpPx = with(density) { -39.dp.toPx() }
    val cardShape = recordCardShape(prevSame = false, nextSame = false)

    TutorialStage(
        height = 244.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tutorial_stage_timeline_timestamp")
                .graphicsLayer { alpha = anim.loopAlpha }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                TutorialDateHeader(
                    dayLabel = globalLocalization.labelToday,
                    dateShort = todayDateShort,
                    modifier = Modifier.graphicsLayer { alpha = 1f - anim.moveToYesterday }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(2f)
                ) {
                    MiniRecordPrimaryRow(
                        exerciseName = globalLocalization.tutorialSampleSquat,
                        containerColor = ColorRecordColoredContainer,
                        contentColor = ColorRecordColoredContent,
                        shape = cardShape,
                        timestamp = "14:20:00",
                        timestampAlpha = anim.timestampAlpha,
                        sets = "3",
                        reps = "10",
                        weight = "80"
                    )
                    if (anim.tapCardPulse > 0.02f) {
                        TouchIndicator(
                            pressedProgress = anim.tapCardPulse,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(end = 36.dp)
                        )
                    }
                    if (anim.holdTimeProgress > 0.02f) {
                        TouchIndicator(
                            pressedProgress = anim.holdTimeProgress,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 24.dp, bottom = 4.dp)
                        )
                    }
                }
                TutorialDateHeader(
                    dayLabel = globalLocalization.labelYesterday,
                    dateShort = yesterdayDateShort,
                    modifier = Modifier.graphicsLayer { translationY = yesterdayMoveUpPx * anim.moveToYesterday }
                )
                MiniRecordPrimaryRow(
                    exerciseName = globalLocalization.tutorialSampleBenchPress,
                    containerColor = ColorRecordNeutralContainer,
                    contentColor = ColorRecordNeutralContent,
                    shape = cardShape,
                    timestamp = "",
                    timestampAlpha = 0f,
                    sets = "3",
                    reps = "8",
                    weight = "75",
                    modifier = Modifier.graphicsLayer { translationY = benchMoveUpPx * anim.moveToYesterday }
                )
            }

            if (anim.pickerAlpha > 0.02f) {
                MiniTimestampPickerOverlay(
                    reveal = anim.pickerAlpha,
                    pickedYesterday = anim.pickedYesterday,
                    tapPrevDayPulse = anim.tapPrevDayPulse,
                    tapSavePulse = anim.tapSavePulse,
                    todayDateShort = todayDateShort,
                    yesterdayDateShort = yesterdayDateShort
                )
            }
        }
    }
}

@Composable
private fun MiniTimestampPickerOverlay(
    reveal: Float,
    pickedYesterday: Boolean,
    tapPrevDayPulse: Float,
    tapSavePulse: Float,
    todayDateShort: String,
    yesterdayDateShort: String
) {
    val scale = lerp(0.9f, 1f, reveal)
    val pickedDateShort = if (pickedYesterday) yesterdayDateShort else todayDateShort

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f * reveal)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .graphicsLayer {
                    alpha = reveal
                    scaleX = scale
                    scaleY = scale
                },
            shape = RoundedCornerShape(22.dp),
            color = DialogDefaults.ContainerColor,
            tonalElevation = DialogDefaults.Elevation
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = globalLocalization.titleMoveSetsTo(1),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                MiniTutorialDateStepperRow(
                    dateLabel = "$pickedDateShort · 14:20",
                    tapPrevDayPulse = tapPrevDayPulse,
                    prevTapTestTag = "tutorial_timestamp_prev_tap"
                )
                MiniTutorialActionBarWithTap(
                    tapSavePulse = tapSavePulse,
                    saveTapTestTag = "tutorial_timestamp_save_tap"
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun TimelineDragTutorialPreview() {
    Fitnez2Theme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TimelineDragAcrossDaysVisualDemo()
            TimelineDateHeaderVisualDemo()
            TimelineTimestampVisualDemo()
        }
    }
}
