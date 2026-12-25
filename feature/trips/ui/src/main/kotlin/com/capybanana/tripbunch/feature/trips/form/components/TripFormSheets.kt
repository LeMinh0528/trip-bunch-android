package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CurrencyPickerSheet
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.DialogArt
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.feature.trips.form.TripFormIntent
import com.capybanana.tripbunch.feature.trips.form.TripFormSheet
import com.capybanana.tripbunch.feature.trips.form.TripFormUiState
import com.capybanana.tripbunch.feature.trips.form.components.DateRangeSheet
import com.capybanana.tripbunch.feature.trips.form.components.IconPickerSheet
import com.capybanana.tripbunch.feature.trips.form.components.TimeZonePickerSheet
import com.capybanana.tripbunch.trip.domain.model.DateChangeImpact
import kotlinx.datetime.TimeZone

/** SCR-004: new dates drop trailing days that hold places; those places go to the Wishlist on "Lưu". */
@Composable
internal fun DateChangeDialog(impact: DateChangeImpact, onIntent: (TripFormIntent) -> Unit) {
    val count = impact.placesToWishlist
    val cleared = impact.newDayCount == 0
    TripDialog(
        title = if (cleared) {
            stringResource(R.string.trf_clear_dates_title)
        } else {
            pluralStringResource(R.plurals.trf_shrink_title, impact.newDayCount, impact.newDayCount)
        },
        text = if (cleared) {
            pluralStringResource(R.plurals.trf_clear_dates_body, count, count)
        } else {
            pluralStringResource(
                R.plurals.trf_shrink_body, count, count,
                pluralStringResource(R.plurals.trf_shrink_body_dropped, impact.droppedDays, impact.droppedDays),
            )
        },
        art = DialogArt.Shrink, // calendar losing its last day, the pin flies to Muốn đi (2026-12-24)
        onDismiss = { onIntent(TripFormIntent.CancelDateChange) },
        confirm = StateAction(stringResource(R.string.action_save), { onIntent(TripFormIntent.ConfirmDateChange) }),
        dismiss = StateAction(stringResource(R.string.action_cancel), { onIntent(TripFormIntent.CancelDateChange) }),
    )
}

/** SCR-004 FR-06: after saving shorter dates, the places now in the Wishlist (`trf_moved_to_wishlist` + names). */
@Composable
internal fun MovedToWishlistDialog(names: List<String>, onIntent: (TripFormIntent) -> Unit) {
    TripDialog(
        title = pluralStringResource(R.plurals.trf_moved_to_wishlist, names.size, names.size),
        text = names.joinToString("\n") { "• $it" },
        icon = TripIcons.Heart,
        iconTone = IconTileTone.Neutral,
        onDismiss = { onIntent(TripFormIntent.DismissMoved) },
        confirm = StateAction(stringResource(R.string.action_ok), { onIntent(TripFormIntent.DismissMoved) }),
    )
}

@Composable
internal fun FormSheets(state: TripFormUiState, onIntent: (TripFormIntent) -> Unit) {
    val close = { onIntent(TripFormIntent.CloseSheet) }
    when (state.sheet) {
        TripFormSheet.ICON -> IconPickerSheet(state.icon, state.color, { onIntent(TripFormIntent.IconSelected(it)) }, close)
        TripFormSheet.CURRENCY -> CurrencyPickerSheet(
            selected = state.baseCurrency,
            onSelect = { onIntent(TripFormIntent.CurrencySelected(it)) },
            onDismiss = close,
            title = stringResource(R.string.trf_field_currency),
            frequent = state.frequentCurrencies,
        )
        TripFormSheet.DATES -> {
            val today = state.today ?: return
            DateRangeSheet(
                initialStart = state.startDate,
                initialEnd = state.endDate,
                minDate = state.minPickDate ?: today,
                today = today,
                weekStart = state.weekStart,
                onDone = { start, end -> onIntent(TripFormIntent.DatesSelected(start, end)) },
                onDismiss = close,
            )
        }
        TripFormSheet.TIME_ZONE -> TimeZonePickerSheet(
            selected = state.timeZone,
            device = TimeZone.currentSystemDefault(),
            onSelect = { onIntent(TripFormIntent.TimeZoneSelected(it)) },
            onDismiss = close,
        )
        null -> Unit
    }
}
