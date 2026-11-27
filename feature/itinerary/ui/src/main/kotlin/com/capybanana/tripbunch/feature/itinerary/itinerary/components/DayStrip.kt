package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.DayChip
import com.capybanana.tripbunch.designsystem.component.DayChipRow
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.itinerary.domain.model.TripDay

/** Day chips ("Ngày n" + weekday dd/mm), one row that scrolls and fades at the right edge (DESIGN "Chip ngày"). */
@Composable
internal fun DayStrip(days: List<TripDay>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val locale = appLocale()
    DayChipRow(
        chips = days.map { day ->
            DayChip(
                stringResource(R.string.iti_day_label, day.index),
                "${TripDateFormat.weekdayShort(day.date, locale)} ${TripDateFormat.dayMonth(day.date, locale)}",
            )
        },
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
    )
}

@TripPreviews
@Composable
private fun DayStripPreview() = TripPreview {
    DayStrip(PreviewData.days, selectedIndex = 1, onSelect = {})
}
