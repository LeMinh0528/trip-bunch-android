package com.capybanana.tripbunch.feature.itinerary.placeform

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.component.SheetFooter
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.Wheel
import com.capybanana.tripbunch.designsystem.component.WheelLabel
import com.capybanana.tripbunch.designsystem.component.WheelRow
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.common.minuteOfDay
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator
import kotlinx.datetime.LocalTime
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CategoryPickerSheet
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.CurrencyPickerSheet
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.feature.itinerary.common.dayWithDate
import com.capybanana.tripbunch.feature.itinerary.common.durationText
import com.capybanana.tripbunch.itinerary.domain.PlaceRules

@Composable
internal fun PlaceFormSheets(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
    val dismiss = { onIntent(PlaceFormIntent.DismissSheet) }
    when (val sheet = state.sheet) {
        null -> Unit
        PlaceFormSheet.Category ->
            CategoryPickerSheet(selected = state.category, onSelect = { it?.let { c -> onIntent(PlaceFormIntent.CategorySelected(c)) } }, onDismiss = dismiss)
        PlaceFormSheet.StartTime -> StartTimeSheet(
            initial = state.startTime ?: state.suggestedStart,
            duration = state.durationMin ?: TimelineCalculator.DEFAULT_DURATION_MIN,
            canClear = state.startTime != null,
            onSelect = { onIntent(PlaceFormIntent.StartTimeSelected(it)) },
            onDismiss = dismiss,
        )
        PlaceFormSheet.Duration -> DurationSheet(state, onIntent)
        PlaceFormSheet.Target -> TripBottomSheet(onDismiss = dismiss, title = stringResource(R.string.psr_title)) {
            GroupedList(listOf(null) + state.days) { day ->
                RadioRow(
                    selected = state.targetDayId == day?.id,
                    onClick = { onIntent(PlaceFormIntent.TargetSelected(day?.id)) },
                    title = day?.let { dayWithDate(it) } ?: stringResource(R.string.psr_target_wishlist),
                )
            }
        }
        is PlaceFormSheet.Currency -> CurrencyPickerSheet(
            selected = if (sheet.key == BUDGET_KEY) state.budgetCost.currency else state.costs.firstOrNull { it.key == sheet.key }?.currency,
            onSelect = { onIntent(PlaceFormIntent.CostCurrencySelected(sheet.key, it)) },
            frequent = state.frequentCurrencies,
            onDismiss = dismiss,
        )
    }
    if (state.confirmDelete) {
        ConfirmDialog(
            title = stringResource(R.string.psr_delete_budget_item),
            text = stringResource(R.string.psr_delete_budget_confirm),
            confirmText = stringResource(R.string.psr_delete_budget_item),
            onConfirm = { onIntent(PlaceFormIntent.ConfirmDelete) },
            onDismiss = { onIntent(PlaceFormIntent.DismissDelete) },
            destructive = true,
        )
    }
}

/**
 * "Giờ bắt đầu" wheel sheet (SCR-007, also "Đặt giờ…" on SCR-005): HH : mm, 24 h, minutes in 5s, both cyclic. Opens at
 * [initial] (current value, slot, or TimelineCalculator.suggestedStart). Footer shows the resulting range; × / swipe
 * down keeps the old value; "Bỏ" ([canClear]) selects null.
 */
@Composable
internal fun StartTimeSheet(initial: LocalTime, duration: Int, canClear: Boolean, onSelect: (LocalTime?) -> Unit, onDismiss: () -> Unit) {
    var hour by remember { mutableIntStateOf(initial.hour) }
    var minuteStep by remember { mutableIntStateOf(initial.minute / START_STEP) }
    val start = LocalTime(hour, minuteStep * START_STEP)
    TripBottomSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.psr_field_start_time),
        onClose = onDismiss,
        trailing = if (canClear) {
            {
                TripButton(
                    stringResource(R.string.psr_start_sheet_clear),
                    { onSelect(null) },
                    style = TripButtonStyle.Text,
                    size = TripButtonSize.Small,
                )
            }
        } else {
            null
        },
        footer = {
            PickerFooter(
                title = timeRange(start, duration),
                subtitle = stringResource(R.string.psr_picker_duration_line, durationText(duration)),
                onDone = { onSelect(start) },
            )
        },
    ) {
        WheelRow {
            Wheel(HOURS, initial.hour, { hour = it }, ::twoDigits, cyclic = true, contentDescription = stringResource(R.string.psr_picker_unit_hours))
            WheelLabel(":")
            Wheel(
                MINUTE_STEPS, initial.minute / START_STEP, { minuteStep = it }, { twoDigits(it * START_STEP) },
                cyclic = true, contentDescription = stringResource(R.string.psr_picker_unit_minutes),
            )
        }
    }
}

/**
 * "Thời lượng" wheel sheet (SCR-007): hours 0–24 and 00/15/30/45, not cyclic. "Xong" is off at 0 h 00 and past 24 h
 * (PlaceRules.DURATION_RANGE), so the form can no longer hold an invalid duration.
 */
@Composable
private fun DurationSheet(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
    val initial = state.durationMin ?: TimelineCalculator.DEFAULT_DURATION_MIN
    var hours by remember { mutableIntStateOf(initial / HOUR) }
    var quarter by remember { mutableIntStateOf(initial % HOUR / PlaceRules.DURATION_STEP) }
    val total = hours * HOUR + quarter * PlaceRules.DURATION_STEP
    val start = state.startTime
    val dismiss = { onIntent(PlaceFormIntent.DismissSheet) }
    TripBottomSheet(
        onDismiss = dismiss,
        title = stringResource(R.string.psr_field_duration),
        subtitle = stringResource(R.string.psr_duration_sheet_range),
        onClose = dismiss,
        footer = {
            PickerFooter(
                title = durationText(total),
                subtitle = start?.let { timeRange(it, total) } ?: stringResource(R.string.psr_picker_no_start),
                enabled = total in PlaceRules.DURATION_RANGE,
                onDone = { onIntent(PlaceFormIntent.DurationSelected(total)) },
            )
        },
    ) {
        WheelRow {
            // Narrower than HH : mm so the unit sits next to its number (wireframe `.wunit`).
            Wheel(
                MAX_HOURS + 1, initial / HOUR, { hours = it }, { it.toString() }, Modifier.width(UNIT_WHEEL),
                contentDescription = stringResource(R.string.psr_picker_unit_hours),
            )
            WheelLabel(stringResource(R.string.psr_picker_unit_hours), unit = true)
            Wheel(
                HOUR / PlaceRules.DURATION_STEP, initial % HOUR / PlaceRules.DURATION_STEP, { quarter = it },
                { twoDigits(it * PlaceRules.DURATION_STEP) }, Modifier.width(UNIT_WHEEL),
                contentDescription = stringResource(R.string.psr_picker_unit_minutes),
            )
            WheelLabel(stringResource(R.string.psr_picker_unit_minutes), unit = true)
        }
    }
}

/** Sheet foot of both wheels: bold summary + muted line on the left, "Xong" (regular, ≥ 112dp) on the right. */
@Composable
private fun PickerFooter(title: String, subtitle: String, onDone: () -> Unit, enabled: Boolean = true) {
    SheetFooter {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text(title, style = TripTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = TripTheme.colors.onSurface)
            Text(subtitle, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
        }
        TripButton(stringResource(R.string.psr_picker_done), onDone, Modifier.widthIn(min = DONE_MIN_WIDTH), enabled = enabled)
    }
}

@Composable
private fun timeRange(start: LocalTime, minutes: Int): String =
    stringResource(R.string.psr_time_range, start.formatTime(), minuteToTime(start.minuteOfDay() + minutes).formatTime())

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

private const val START_STEP = 5
private const val HOURS = 24
private const val MINUTE_STEPS = 60 / START_STEP
private const val HOUR = 60
private const val MAX_HOURS = 24
private val DONE_MIN_WIDTH = 112.dp
private val UNIT_WHEEL = 56.dp
