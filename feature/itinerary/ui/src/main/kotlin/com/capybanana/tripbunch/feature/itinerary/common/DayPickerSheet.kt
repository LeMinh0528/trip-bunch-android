package com.capybanana.tripbunch.feature.itinerary.common

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.SheetFooter
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.itinerary.domain.model.TripDay

/**
 * "Đưa vào ngày nào?" / "Chuyển sang ngày…" (SCR-029, SCR-005, SCR-006): full-screen sheet, one row per day with the
 * radio at the end, sticky "Đưa vào Ngày k" (off as "Chọn một ngày" until a day is picked). A trip without days shows
 * the empty-no-dates state; [onSetDates] (Owner) opens the trip dates, and the new days show here on return.
 */
@Composable
internal fun DayPickerSheet(
    title: String,
    days: List<TripDay>,
    placeCounts: Map<DayId, Int>,
    onConfirm: (DayId) -> Unit,
    onDismiss: () -> Unit,
    hint: String? = null,
    initial: DayId? = null,
    onSetDates: (() -> Unit)? = null,
) {
    var selectedId by rememberSaveable { mutableStateOf(initial?.value) }
    val selected = days.firstOrNull { it.id.value == selectedId }
    FullScreenSheet(
        title = title,
        subtitle = days.takeIf { it.isNotEmpty() }?.let {
            pluralStringResource(R.plurals.wsh_pick_day_range, it.size, it.size, it.first().date.formatDayMonth(), it.last().date.formatDayMonth())
        },
        onClose = onDismiss,
        scrollable = days.isNotEmpty(),
        footer = if (days.isEmpty()) {
            null
        } else {
            {
                SheetFooter {
                    TripButton(
                        text = selected?.let { stringResource(R.string.wsh_pick_day_confirm, it.index) } ?: stringResource(R.string.wsh_pick_day_none),
                        onClick = { selected?.let { onConfirm(it.id) } },
                        modifier = Modifier.weight(1f),
                        size = TripButtonSize.Medium,
                        enabled = selected != null,
                    )
                }
            }
        },
    ) {
        if (days.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    illustration = R.drawable.illo_empty_no_dates,
                    title = stringResource(R.string.wsh_no_dates_title),
                    body = stringResource(R.string.wsh_no_dates_body),
                    secondaryAction = onSetDates?.let { StateAction(stringResource(R.string.wsh_no_dates_action), it, TripIcons.Calendar) },
                )
            }
        } else {
            GroupedList(days) { day ->
                RadioRow(
                    selected = day.id.value == selectedId,
                    onClick = { selectedId = day.id.value },
                    title = dayWithDate(day),
                    subtitle = (placeCounts[day.id] ?: 0).let { pluralStringResource(R.plurals.wsh_pick_day_row_sub, it, it) },
                    radioAtEnd = true,
                )
            }
            hint?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant) }
        }
    }
}
