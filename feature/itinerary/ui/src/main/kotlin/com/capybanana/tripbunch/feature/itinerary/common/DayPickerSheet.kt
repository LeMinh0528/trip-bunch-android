package com.capybanana.tripbunch.feature.itinerary.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.itinerary.domain.model.TripDay

/** "Đưa vào ngày nào?" / "Chuyển sang ngày…": pick one day, then confirm (SCR-029, SCR-005, SCR-006). */
@Composable
internal fun DayPickerSheet(
    title: String,
    days: List<TripDay>,
    placeCounts: Map<DayId, Int>,
    onConfirm: (DayId) -> Unit,
    onDismiss: () -> Unit,
    hint: String? = null,
    initial: DayId? = null,
) {
    var selectedId by rememberSaveable { mutableStateOf((initial ?: days.firstOrNull()?.id)?.value) }
    val selected = days.firstOrNull { it.id.value == selectedId }
    TripBottomSheet(onDismiss = onDismiss, title = title) {
        GroupedList(days) { day ->
            RadioRow(
                selected = day.id.value == selectedId,
                onClick = { selectedId = day.id.value },
                title = dayWithDate(day),
                subtitle = stringResource(R.string.wsh_pick_day_row_sub, dayTitle(day), placeCounts[day.id] ?: 0),
            )
        }
        hint?.let { HelpText(it) }
        if (selected != null) {
            TripButton(
                text = stringResource(R.string.wsh_pick_day_confirm, selected.index),
                onClick = { onConfirm(selected.id) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
