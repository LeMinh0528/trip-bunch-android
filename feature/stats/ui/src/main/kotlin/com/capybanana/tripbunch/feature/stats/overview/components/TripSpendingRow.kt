package com.capybanana.tripbunch.feature.stats.overview.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FavoriteStar
import com.capybanana.tripbunch.designsystem.component.TripRow
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.model.TripSpending

/**
 * "Hội An · 08/11 – 10/11 · 3 ngày · Hội An", then "Đã thanh toán …" and "Phần phải chịu …" in the trip's currency.
 * TODO(api): the star is read-only here; toggling (SRS-SCR-026-FR-09) needs SetTripFavoriteUseCase in StatsDeps.
 */
@Composable
internal fun TripSpendingRow(trip: TripSpending, modifier: Modifier = Modifier) {
    val locale = appLocale()
    val dates = trip.startDate?.let { TripDateFormat.range(it, trip.endDate, locale, currentYear = it.year) }
    val summary = listOfNotNull(dates, stringResource(R.string.spo_days_in_period, trip.daysInPeriod), trip.destinationName)
        .joinToString(" · ")
    TripRow(
        title = trip.title,
        icon = trip.icon,
        color = trip.color,
        lines = listOf(
            summary,
            stringResource(R.string.spo_row_paid, trip.myPaid.format()),
            stringResource(R.string.spo_row_share, trip.myShare.format()),
        ),
        modifier = modifier.padding(vertical = TripTheme.spacing.sm),
        trailing = { FavoriteStar(isFavorite = trip.isFavorite, onToggle = {}, enabled = false) },
    )
}

@TripPreviews
@Composable
private fun TripSpendingRowPreview() = TripPreview { TripSpendingRow(PreviewData.trip) }
