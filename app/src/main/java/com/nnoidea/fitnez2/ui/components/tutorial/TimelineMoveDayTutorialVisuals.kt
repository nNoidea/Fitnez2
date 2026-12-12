package com.nnoidea.fitnez2.ui.components.tutorial

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private data class MoveDayDemoAnim(
    val headerHoldPulse: Float,
    val todayEditActive: Float,
    val dialogAlpha: Float,
    val pickedYesterday: Boolean,
    val tapPrevDayPulse: Float,
    val bottomSelected: Boolean,
    val tapBottomPulse: Float,
    val tapSavePulse: Float,
    val moveProgress: Float,
    val loopAlpha: Float
)

@Composable
private fun rememberMoveDayDemoAnim(): MoveDayDemoAnim {
    val transition = rememberInfiniteTransition(label = "TimelineMoveDayDemo")
    val headerHoldPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7_600
                0f at 0
                0f at 350
                1f at 1_050
                0f at 1_250
                0f at 1_500
                1f at 2_200
                0f at 2_380
                0f at 7_600
            }
        ),
        label = "MoveDayHeaderHold"
    )
    val todayEditActive by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7_600
                0f at 0
                0f at 950
                1f at 1_200
                1f at 4_550
                0f at 4_800
                0f at 7_600
            }
        ),
        label = "MoveDayEditHighlight"
    )
    val dialogAlpha by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7_600
                0f at 0
                0f at 2_250
                1f at 2_500
                1f at 4_250
                0f at 4_500
                0f at 7_600
            }
        ),
        label = "MoveDayDialogAlpha"
    )
    val stepFlags = rememberMoveDayStepFlags(transition)
    val moveProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7_600
                0f at 0
                0f at 4_600
                1f at 5_400 using FastOutSlowInEasing
                1f at 7_000
                0f at 7_020
                0f at 7_600
            }
        ),
        label = "MoveDaySlide"
    )
    val loopAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7_600
                1f at 0
                1f at 6_750
                0f at 7_000
                0f at 7_150
                1f at 7_450
                1f at 7_600
            }
        ),
        label = "MoveDayLoopAlpha"
    )
    return MoveDayDemoAnim(
        headerHoldPulse = headerHoldPulse,
        todayEditActive = todayEditActive,
        dialogAlpha = dialogAlpha,
        pickedYesterday = stepFlags.pickedYesterday,
        tapPrevDayPulse = stepFlags.tapPrevDayPulse,
        bottomSelected = stepFlags.bottomSelected,
        tapBottomPulse = stepFlags.tapBottomPulse,
        tapSavePulse = stepFlags.tapSavePulse,
        moveProgress = moveProgress,
        loopAlpha = loopAlpha
    )
}

private data class MoveDayStepFlags(
    val pickedYesterday: Boolean,
    val tapPrevDayPulse: Float,
    val bottomSelected: Boolean,
    val tapBottomPulse: Float,
    val tapSavePulse: Float
)

@Composable
private fun rememberMoveDayStepFlags(
    transition: androidx.compose.animation.core.InfiniteTransition
): MoveDayStepFlags {
    val pickedDay by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7_600
                0f at 0
                0f at 2_800
                1f at 2_900
                1f at 7_000
                0f at 7_020
                0f at 7_600
            }
        ),
        label = "MoveDayPickedYesterday"
    )
    val tapPrevDayPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7_600
                0f at 0
                0f at 2_580
                1f at 2_820
                0f at 3_080
                0f at 7_600
            }
        ),
        label = "MoveDayTapPrevDay"
    )
    val pickedBottom by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7_600
                0f at 0
                0f at 3_350
                1f at 3_450
                1f at 7_000
                0f at 7_020
                0f at 7_600
            }
        ),
        label = "MoveDayPickedBottom"
    )
    val tapBottomPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7_600
                0f at 0
                0f at 3_200
                1f at 3_450
                0f at 3_700
                0f at 7_600
            }
        ),
        label = "MoveDayTapBottom"
    )
    val tapSavePulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7_600
                0f at 0
                0f at 3_850
                1f at 4_100
                0f at 4_300
                0f at 7_600
            }
        ),
        label = "MoveDayTapSave"
    )
    return MoveDayStepFlags(
        pickedYesterday = pickedDay >= 0.5f,
        tapPrevDayPulse = tapPrevDayPulse,
        bottomSelected = pickedBottom >= 0.5f,
        tapBottomPulse = tapBottomPulse,
        tapSavePulse = tapSavePulse
    )
}

@Composable
internal fun TimelineMoveDayVisualDemo() {
    val anim = rememberMoveDayDemoAnim()
    val (todayDateShort, yesterdayDateShort) = rememberTutorialTodayYesterdayDates()
    val density = LocalDensity.current
    val yesterdayShiftUpPx = with(density) { -140.dp.toPx() }
    val squatsShiftDownPx = with(density) { 108.dp.toPx() }

    TutorialStage(
        height = 310.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tutorial_stage_timeline_move_day")
                .graphicsLayer { alpha = anim.loopAlpha }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TutorialDateHeader(
                    dayLabel = globalLocalization.labelToday,
                    dateShort = todayDateShort,
                    editHighlight = anim.todayEditActive,
                    holdTouchProgress = anim.headerHoldPulse
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(2f)
                        .graphicsLayer { translationY = squatsShiftDownPx * anim.moveProgress },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MiniRecordPrimaryRow(
                        exerciseName = globalLocalization.tutorialSampleSquat,
                        containerColor = ColorRecordColoredContainer,
                        contentColor = ColorRecordColoredContent,
                        shape = recordCardShape(prevSame = false, nextSame = true),
                        timestamp = "",
                        timestampAlpha = 0f,
                        sets = "3",
                        reps = "10",
                        weight = "80"
                    )
                    MiniRecordPrimaryRow(
                        exerciseName = globalLocalization.tutorialSampleSquat,
                        containerColor = ColorRecordColoredContainer,
                        contentColor = ColorRecordColoredContent,
                        shape = recordCardShape(prevSame = true, nextSame = false),
                        timestamp = "",
                        timestampAlpha = 0f,
                        sets = "3",
                        reps = "8",
                        weight = "85"
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
                        .graphicsLayer { translationY = yesterdayShiftUpPx * anim.moveProgress },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TutorialDateHeader(
                        dayLabel = globalLocalization.labelYesterday,
                        dateShort = yesterdayDateShort
                    )
                    MiniRecordPrimaryRow(
                        exerciseName = globalLocalization.tutorialSampleBenchPress,
                        containerColor = ColorRecordNeutralContainer,
                        contentColor = ColorRecordNeutralContent,
                        shape = recordCardShape(prevSame = false, nextSame = false),
                        timestamp = "",
                        timestampAlpha = 0f,
                        sets = "3",
                        reps = "8",
                        weight = "75"
                    )
                }
            }

            if (anim.dialogAlpha > 0.02f) {
                MiniMoveDayDialogOverlay(
                    reveal = anim.dialogAlpha,
                    pickedDateShort = if (anim.pickedYesterday) yesterdayDateShort else todayDateShort,
                    tapPrevDayPulse = anim.tapPrevDayPulse,
                    bottomSelected = anim.bottomSelected,
                    tapBottomPulse = anim.tapBottomPulse,
                    tapSavePulse = anim.tapSavePulse
                )
            }
        }
    }
}

@Composable
private fun MiniMoveDayDialogOverlay(
    reveal: Float,
    pickedDateShort: String,
    tapPrevDayPulse: Float,
    bottomSelected: Boolean,
    tapBottomPulse: Float,
    tapSavePulse: Float
) {
    val scale = lerp(0.9f, 1f, reveal)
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = globalLocalization.titleMoveDay,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MiniTutorialDateStepperRow(
                    dateLabel = pickedDateShort,
                    tapPrevDayPulse = tapPrevDayPulse,
                    prevTapTestTag = "tutorial_move_day_prev_tap"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MiniPlacementOptionChip(
                        label = globalLocalization.labelPlaceAtTop,
                        selected = !bottomSelected,
                        touchPulse = 0f,
                        modifier = Modifier.weight(1f)
                    )
                    MiniPlacementOptionChip(
                        label = globalLocalization.labelPlaceAtBottom,
                        selected = bottomSelected,
                        touchPulse = tapBottomPulse,
                        modifier = Modifier.weight(1f)
                    )
                }
                MiniTutorialActionBarWithTap(
                    tapSavePulse = tapSavePulse,
                    saveTapTestTag = "tutorial_move_day_save_tap"
                )
            }
        }
    }
}

@Composable
internal fun MiniTutorialDateStepperRow(
    dateLabel: String,
    tapPrevDayPulse: Float,
    prevTapTestTag: String
) {
    val prevArrowTint = lerpColor(
        MaterialTheme.colorScheme.onSurface,
        MaterialTheme.colorScheme.primary,
        tapPrevDayPulse
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = prevArrowTint,
                modifier = Modifier.size(18.dp)
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(18.dp)
            )
        }
        if (tapPrevDayPulse > 0.02f) {
            TouchIndicator(
                pressedProgress = tapPrevDayPulse,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-5).dp)
                    .testTag(prevTapTestTag)
            )
        }
    }
}

@Composable
internal fun MiniTutorialActionBarWithTap(
    tapSavePulse: Float,
    saveTapTestTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        contentAlignment = Alignment.Center
    ) {
        MiniDialogActionBar(showDelete = false)
        if (tapSavePulse > 0.02f) {
            TouchIndicator(
                pressedProgress = tapSavePulse,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .testTag(saveTapTestTag)
            )
        }
    }
}

@Composable
private fun MiniPlacementOptionChip(
    label: String,
    selected: Boolean,
    touchPulse: Float,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    Box(modifier = modifier) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = bg,
            border = BorderStroke(if (selected) 1.5.dp else 1.dp, border)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (touchPulse > 0.02f) {
            TouchIndicator(
                pressedProgress = touchPulse,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun TimelineMoveDayTutorialPreview() {
    Fitnez2Theme {
        TimelineMoveDayVisualDemo()
    }
}
