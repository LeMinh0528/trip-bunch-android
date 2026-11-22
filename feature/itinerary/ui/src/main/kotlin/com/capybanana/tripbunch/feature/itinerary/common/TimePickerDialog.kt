package com.capybanana.tripbunch.feature.itinerary.common

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.format.is24HourClock
import kotlinx.datetime.LocalTime

/** "Đặt giờ…": M3 time picker in a dialog; 12/24 h follows the device. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimePickerDialog(title: String, initial: LocalTime?, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initial?.hour ?: DEFAULT_HOUR, initial?.minute ?: 0, is24HourClock())
    TripDialog(
        title = title,
        onDismiss = onDismiss,
        confirm = StateAction(stringResource(R.string.iti_time_confirm), { onConfirm(LocalTime(state.hour, state.minute)) }),
        dismiss = StateAction(stringResource(R.string.action_cancel), onDismiss),
    ) {
        TimePicker(state)
    }
}

private const val DEFAULT_HOUR = 9
