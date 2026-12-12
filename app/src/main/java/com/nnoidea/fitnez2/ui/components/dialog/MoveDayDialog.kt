package com.nnoidea.fitnez2.ui.components.dialog

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.screens.timeline.DayMergePlacement
import com.nnoidea.fitnez2.ui.theme.ColorRecordColoredContainer
import com.nnoidea.fitnez2.ui.theme.ColorRecordColoredContent
import com.nnoidea.fitnez2.ui.theme.ColorRecordNeutralContainer
import com.nnoidea.fitnez2.ui.theme.ColorRecordNeutralContent
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle

@Composable
fun MoveDayDialog(
    show: Boolean,
    sourceDay: LocalDate,
    rolloverHour: Int,
    onDismiss: () -> Unit,
    onConfirm: (destinationDay: LocalDate, placement: DayMergePlacement) -> Unit,
    hasDestinationRecords: suspend (LocalDate) -> Boolean = { true }
) {
    if (!show) return

    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val maxDate = remember(rolloverHour) {
        TimeUtils.getWorkoutLocalDate(System.currentTimeMillis(), rolloverHour)
    }
    var selectedDate by remember(sourceDay) { mutableStateOf(sourceDay) }
    var placement by remember(sourceDay) { mutableStateOf(DayMergePlacement.TOP) }
    var showDatePicker by remember(sourceDay) { mutableStateOf(false) }
    var destinationHasRecords by remember(sourceDay) { mutableStateOf(false) }
    val latestHasDestinationRecords by rememberUpdatedState(hasDestinationRecords)

    LaunchedEffect(selectedDate, sourceDay, rolloverHour) {
        destinationHasRecords = if (selectedDate == sourceDay) {
            false
        } else {
            latestHasDestinationRecords(selectedDate)
        }
    }

    val isSameDay = selectedDate == sourceDay
    val canSave = !selectedDate.isAfter(maxDate)

    PredictiveContentDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = globalLocalization.titleMoveDay,
        snackbarHostState = snackbarHostState,
        confirmAction = DialogAction(
            label = globalLocalization.labelSave,
            enabled = canSave,
            muted = isSameDay,
            modifier = Modifier.testTag("move_day_save_button"),
            onClick = {
                if (isSameDay) {
                    HapticEngine.performViewFeedback(view, HapticFeedbackConstants.REJECT)
                    val msg = globalLocalization.errorCannotExtendSameDay
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
                    }
                } else if (!TimeUtils.isFutureWorkoutDay(selectedDate, rolloverHour)) {
                    onConfirm(selectedDate, placement)
                }
            }
        ),
        dismissAction = DialogAction(
            label = globalLocalization.labelCancel,
            modifier = Modifier.testTag("move_day_cancel_button"),
            onClick = onDismiss
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DateStepperRow(
                selectedDate = selectedDate,
                maxDate = maxDate,
                onPreviousDay = {
                    HapticEngine.performClockTick(view)
                    selectedDate = selectedDate.minusDays(1)
                    snackbarHostState.currentSnackbarData?.dismiss()
                },
                onNextDay = {
                    if (selectedDate.isBefore(maxDate)) {
                        HapticEngine.performClockTick(view)
                        selectedDate = selectedDate.plusDays(1)
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                },
                onOpenCalendar = { showDatePicker = true }
            )

            MoveDayExtendSection(
                visible = destinationHasRecords,
                selectedDate = selectedDate,
                placement = placement,
                onSelect = { chosen ->
                    HapticEngine.performClockTick(view)
                    placement = chosen
                }
            )
        }
    }

    if (showDatePicker) {
        PastOnlyDatePickerModal(
            selectedDate = selectedDate,
            maxDate = maxDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = { picked ->
                selectedDate = picked
                snackbarHostState.currentSnackbarData?.dismiss()
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun MoveDayExtendSection(
    visible: Boolean,
    selectedDate: LocalDate,
    placement: DayMergePlacement,
    onSelect: (DayMergePlacement) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(200)),
        exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(160))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("move_day_extend_section"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = globalLocalization.labelExtendFrom,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
            )

            MoveDayPlacementRow(
                selectedDate = selectedDate,
                placement = placement,
                onSelect = onSelect
            )
        }
    }
}

@Composable
private fun MoveDayPlacementRow(
    selectedDate: LocalDate,
    placement: DayMergePlacement,
    onSelect: (DayMergePlacement) -> Unit
) {
    val locale = globalLocalization.appLocale
    val previewDayHeader = remember(selectedDate, locale) {
        selectedDate.dayOfWeek
            .getDisplayName(TextStyle.FULL, locale)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MoveDayPlacementCard(
            placement = DayMergePlacement.TOP,
            dayHeaderLabel = previewDayHeader,
            label = globalLocalization.labelPlaceAtTop,
            selected = placement == DayMergePlacement.TOP,
            onClick = { onSelect(DayMergePlacement.TOP) },
            modifier = Modifier
                .weight(1f)
                .testTag("move_day_placement_top")
        )
        MoveDayPlacementCard(
            placement = DayMergePlacement.BOTTOM,
            dayHeaderLabel = previewDayHeader,
            label = globalLocalization.labelPlaceAtBottom,
            selected = placement == DayMergePlacement.BOTTOM,
            onClick = { onSelect(DayMergePlacement.BOTTOM) },
            modifier = Modifier
                .weight(1f)
                .testTag("move_day_placement_bottom")
        )
    }
}

@Composable
private fun MoveDayPlacementCard(
    placement: DayMergePlacement,
    dayHeaderLabel: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(durationMillis = 180),
        label = "MoveDayCardContainer"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "MoveDayCardBorder"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 180),
        label = "MoveDayCardLabel"
    )

    val cardShape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .clip(cardShape)
            .clickable(onClick = onClick),
        shape = cardShape,
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MoveDayPlacementVisual(
                placement = placement,
                dayHeaderLabel = dayHeaderLabel,
                active = selected
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MoveDayPlacementVisual(
    placement: DayMergePlacement,
    dayHeaderLabel: String,
    active: Boolean
) {
    val transition = rememberInfiniteTransition(label = "MoveDayPlacement_${placement.name}")
    val insertProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3_200
                0f at 0
                0f at 450
                1f at 1_150 using FastOutSlowInEasing
                1f at 2_450
                0f at 2_850 using FastOutSlowInEasing
                0f at 3_200
            }
        ),
        label = "MoveDayInsertProgress"
    )

    val density = LocalDensity.current
    val slideOffsetPx = with(density) { (if (placement == DayMergePlacement.TOP) -16.dp else 16.dp).toPx() }
    val movedBg = if (active) ColorRecordNeutralContainer else ColorRecordNeutralContainer.copy(alpha = 0.72f)
    val movedFg = if (active) ColorRecordNeutralContent else ColorRecordNeutralContent.copy(alpha = 0.85f)

    // Day header and existing records stay stationary; only the moved records animate in at top or bottom.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(114.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = dayHeaderLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 1.dp)
                    .testTag("move_day_preview_header_${placement.name.lowercase()}")
            )
            if (placement == DayMergePlacement.TOP) {
                MovedMiniRecordsPair(
                    containerColor = movedBg,
                    contentColor = movedFg,
                    progress = insertProgress,
                    slideOffsetPx = slideOffsetPx
                )
                ExistingMiniRecordsPair()
            } else {
                ExistingMiniRecordsPair()
                MovedMiniRecordsPair(
                    containerColor = movedBg,
                    contentColor = movedFg,
                    progress = insertProgress,
                    slideOffsetPx = slideOffsetPx
                )
            }
        }
    }
}

@Composable
private fun MovedMiniRecordsPair(
    containerColor: Color,
    contentColor: Color,
    progress: Float,
    slideOffsetPx: Float
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = progress
                translationY = slideOffsetPx * (1f - progress)
                val s = lerp(0.92f, 1f, progress)
                scaleX = s
                scaleY = s
            },
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        MiniExerciseLabelRow(
            name = globalLocalization.tutorialSampleSquat,
            containerColor = containerColor,
            contentColor = contentColor
        )
        MiniExerciseLabelRow(
            name = globalLocalization.tutorialSamplePullUp,
            containerColor = containerColor,
            contentColor = contentColor
        )
    }
}

@Composable
private fun ExistingMiniRecordsPair() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        MiniExerciseLabelRow(
            name = globalLocalization.tutorialSampleBenchPress,
            containerColor = ColorRecordColoredContainer,
            contentColor = ColorRecordColoredContent.copy(alpha = 0.82f)
        )
        MiniExerciseLabelRow(
            name = globalLocalization.tutorialSampleSquat,
            containerColor = ColorRecordColoredContainer,
            contentColor = ColorRecordColoredContent.copy(alpha = 0.82f)
        )
    }
}

@Composable
private fun MiniExerciseLabelRow(
    name: String,
    containerColor: Color,
    contentColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun MoveDayDialogPreview() {
    Fitnez2Theme {
        MoveDayDialog(
            show = true,
            sourceDay = LocalDate.of(2026, 6, 15),
            rolloverHour = 0,
            onDismiss = {},
            onConfirm = { _, _ -> }
        )
    }
}
