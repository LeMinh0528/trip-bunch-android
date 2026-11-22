package com.capybanana.tripbunch.feature.expense.form.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.is24HourClock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

/** "Ngày chi": M3 date picker, then time picker (dates are trip-zone local; the picker works in UTC millis). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpentAtPicker(
    date: LocalDate,
    time: LocalTime,
    onDate: (LocalDate) -> Unit,
    onTime: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(STEP_DATE) }
    val ok = stringResource(R.string.action_ok)
    val cancel = stringResource(R.string.action_cancel)
    if (step == STEP_DATE) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds())
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDate(Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date) }
                    step = STEP_TIME
                }) { Text(ok) }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(cancel) } },
        ) { DatePicker(state) }
    } else {
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = is24HourClock())
        AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = {
                    onTime(LocalTime(state.hour, state.minute))
                    onDismiss()
                }) { Text(ok) }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(cancel) } },
            text = { TimePicker(state) },
        )
    }
}

private const val STEP_DATE = 0
private const val STEP_TIME = 1
