package com.capybanana.tripbunch.feature.itinerary.placeform

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CategoryPickerSheet
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.CurrencyPickerSheet
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.feature.itinerary.common.TimePickerDialog
import com.capybanana.tripbunch.feature.itinerary.common.dayWithDate
import com.capybanana.tripbunch.feature.itinerary.common.durationText
import com.capybanana.tripbunch.itinerary.domain.PlaceRules

/** 15 min steps up to 8 h, then hourly to 24 h (PlaceRules: 15–1440, step 15). */
private val DURATIONS: List<Int?> =
    listOf<Int?>(null) + (PlaceRules.DURATION_STEP..EIGHT_HOURS step PlaceRules.DURATION_STEP) + (EIGHT_HOURS + HOUR..PlaceRules.DURATION_RANGE.last step HOUR)

private const val HOUR = 60
private const val EIGHT_HOURS = 8 * HOUR

@Composable
internal fun PlaceFormSheets(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
    val dismiss = { onIntent(PlaceFormIntent.DismissSheet) }
    when (val sheet = state.sheet) {
        null -> Unit
        PlaceFormSheet.Category ->
            CategoryPickerSheet(selected = state.category, onSelect = { it?.let { c -> onIntent(PlaceFormIntent.CategorySelected(c)) } }, onDismiss = dismiss)
        PlaceFormSheet.StartTime -> TimePickerDialog(
            title = stringResource(R.string.psr_field_start_time),
            initial = state.startTime,
            onConfirm = { onIntent(PlaceFormIntent.StartTimeSelected(it)) },
            onDismiss = dismiss,
        )
        PlaceFormSheet.Duration -> TripBottomSheet(onDismiss = dismiss, title = stringResource(R.string.psr_field_duration)) {
            GroupedList(DURATIONS) { minutes ->
                RadioRow(
                    selected = state.durationMin == minutes,
                    onClick = { onIntent(PlaceFormIntent.DurationSelected(minutes)) },
                    title = minutes?.let { durationText(it) } ?: stringResource(R.string.psr_duration_none),
                )
            }
        }
        PlaceFormSheet.Target -> TripBottomSheet(onDismiss = dismiss, title = stringResource(R.string.psr_title)) {
            GroupedList(listOf(null) + state.days) { day ->
                RadioRow(
                    selected = state.targetDayId == day?.id,
                    onClick = { onIntent(PlaceFormIntent.TargetSelected(day?.id)) },
                    title = day?.let { dayWithDate(it) } ?: stringResource(R.string.psr_target_wishlist),
                    subtitle = day?.title,
                )
            }
        }
        is PlaceFormSheet.Currency -> CurrencyPickerSheet(
            selected = if (sheet.key == BUDGET_KEY) state.budgetCost.currency else state.costs.firstOrNull { it.key == sheet.key }?.currency,
            onSelect = { onIntent(PlaceFormIntent.CostCurrencySelected(sheet.key, it)) },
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
