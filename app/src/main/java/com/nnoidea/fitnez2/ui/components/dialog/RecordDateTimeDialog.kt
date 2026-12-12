package com.nnoidea.fitnez2.ui.components.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

internal fun combineLocalDateAndTime(
    date: LocalDate,
    hour: Int,
    minute: Int,
    second: Int,
    zoneId: ZoneId = ZoneId.systemDefault()
): Long = date.atTime(hour, minute, second).atZone(zoneId).toInstant().toEpochMilli()

internal fun isTimestampInFuture(candidateMillis: Long, nowMillis: Long): Boolean =
    candidateMillis > nowMillis

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordDateTimeDialog(
    show: Boolean,
    initialTimestampMillis: Long,
    recordCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    if (!show) return

    val view = LocalView.current
    val zone = remember { ZoneId.systemDefault() }
    val initialZoned = remember(initialTimestampMillis) {
        Instant.ofEpochMilli(initialTimestampMillis).atZone(zone)
    }
    val initialSecond = remember(initialZoned) { initialZoned.second }
    var selectedDate by remember(initialTimestampMillis) { mutableStateOf(initialZoned.toLocalDate()) }
    var showDatePicker by remember(initialTimestampMillis) { mutableStateOf(false) }

    val timeState = rememberTimePickerState(
        initialHour = initialZoned.hour,
        initialMinute = initialZoned.minute,
        is24Hour = true
    )

    val nowMillis = System.currentTimeMillis()
    val maxDate = remember(nowMillis) { Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate() }
    val candidateMillis = combineLocalDateAndTime(
        date = selectedDate,
        hour = timeState.hour,
        minute = timeState.minute,
        second = initialSecond,
        zoneId = zone
    )
    val isFuture = isTimestampInFuture(candidateMillis, nowMillis)

    val title = globalLocalization.titleMoveSetsTo(recordCount)

    PredictiveContentDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = title,
        confirmAction = DialogAction(
            label = globalLocalization.labelSave,
            enabled = !isFuture,
            modifier = Modifier.testTag("timestamp_dialog_save_button"),
            onClick = {
                val safeNow = System.currentTimeMillis()
                val finalMillis = combineLocalDateAndTime(
                    date = selectedDate,
                    hour = timeState.hour,
                    minute = timeState.minute,
                    second = initialSecond,
                    zoneId = zone
                )
                if (!isTimestampInFuture(finalMillis, safeNow)) {
                    onConfirm(finalMillis)
                }
            }
        ),
        dismissAction = DialogAction(
            label = globalLocalization.labelCancel,
            modifier = Modifier.testTag("timestamp_dialog_cancel_button"),
            onClick = onDismiss
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DateStepperRow(
                selectedDate = selectedDate,
                maxDate = maxDate,
                onPreviousDay = {
                    HapticEngine.performClockTick(view)
                    selectedDate = selectedDate.minusDays(1)
                },
                onNextDay = {
                    if (selectedDate.isBefore(maxDate)) {
                        HapticEngine.performClockTick(view)
                        selectedDate = selectedDate.plusDays(1)
                    }
                },
                onOpenCalendar = { showDatePicker = true }
            )

            TimePicker(
                state = timeState,
                modifier = Modifier.testTag("timestamp_dialog_time_picker")
            )

            if (isFuture) {
                Text(
                    text = globalLocalization.errorFutureTimestamp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .testTag("timestamp_dialog_future_error")
                )
            }
        }
    }

    if (showDatePicker) {
        PastOnlyDatePickerModal(
            selectedDate = selectedDate,
            maxDate = maxDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = { picked ->
                selectedDate = picked
                showDatePicker = false
            }
        )
    }
}

@Composable
internal fun DateStepperRow(
    selectedDate: LocalDate,
    maxDate: LocalDate,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    val dateMillis = remember(selectedDate) {
        selectedDate.atStartOfDay(zone).toInstant().toEpochMilli()
    }
    val formattedDate = remember(dateMillis, globalLocalization.appLocale) {
        globalLocalization.formatDateShort(dateMillis)
    }
    val canGoNext = selectedDate.isBefore(maxDate)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onPreviousDay,
            modifier = Modifier.testTag("timestamp_dialog_prev_day")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = globalLocalization.labelPreviousDay
            )
        }

        FilledTonalButton(
            onClick = onOpenCalendar,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .testTag("timestamp_dialog_date_button")
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formattedDate,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1
            )
        }

        IconButton(
            onClick = onNextDay,
            enabled = canGoNext,
            modifier = Modifier.testTag("timestamp_dialog_next_day")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = globalLocalization.labelNextDay
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PastOnlyDatePickerModal(
    selectedDate: LocalDate,
    maxDate: LocalDate,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val initialUtcMillis = remember(selectedDate) {
        selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val selectableDates = remember(maxDate) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val date = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                return !date.isAfter(maxDate)
            }

            override fun isSelectableYear(year: Int): Boolean = year <= maxDate.year
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis,
        selectableDates = selectableDates
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        if (!picked.isAfter(maxDate)) {
                            onDateSelected(picked)
                        }
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text(globalLocalization.labelConfirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(globalLocalization.labelCancel)
            }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@Preview(showBackground = true)
@Composable
internal fun RecordDateTimeDialogPreview() {
    Fitnez2Theme {
        RecordDateTimeDialog(
            show = true,
            initialTimestampMillis = System.currentTimeMillis() - 86_400_000L,
            recordCount = 1,
            onDismiss = {},
            onConfirm = {}
        )
    }
}
