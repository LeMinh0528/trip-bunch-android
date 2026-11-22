package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.itinerary.domain.ItineraryDay
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind

/** "Toàn chuyến" card of one day: first 3 items (time or "—"), "+n mục nữa", count and budget. Tap → day view. */
@Composable
internal fun DayOverviewCard(day: ItineraryDay, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val locale = appLocale()
    val places = (day.timeline.blocks.map { it.place } + day.timeline.overflows.flatMap { it.places } + day.timeline.untimed)
        .distinctBy { it.id }
        .filter { it.kind == PlaceKind.PLACE }
        .sortedWith(compareBy({ it.plannedStart == null }, { it.plannedStart }, { it.position }))
    val header = listOf(
        stringResource(R.string.iti_day_label, day.day.index),
        TripDateFormat.weekdayShort(day.day.date, locale) + " " + TripDateFormat.dayMonth(day.day.date, locale),
    ) + listOfNotNull(day.day.title)
    Panel(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(header.joinToString(SEPARATOR), style = TripTheme.typography.bodyStrong, modifier = Modifier.weight(1f))
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
        }
        places.take(PREVIEW_ITEMS).forEach { place ->
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                Text(
                    place.plannedStart?.formatTime() ?: DASH,
                    style = TripTheme.typography.money,
                    color = TripTheme.colors.onSurfaceMuted,
                    modifier = Modifier.width(48.dp),
                )
                Text(place.name, style = TripTheme.typography.body, maxLines = 1)
            }
        }
        if (places.size > PREVIEW_ITEMS) {
            Text(stringResource(R.string.iti_trip_more_items, places.size - PREVIEW_ITEMS), style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
        }
        Text(
            stringResource(R.string.iti_trip_row_summary, day.timeline.placeCount, day.budget.format()),
            style = TripTheme.typography.caption,
            color = TripTheme.colors.onSurfaceMuted,
        )
    }
}

// Typographic separators between already-localised parts, not copy.
private const val SEPARATOR = " · "
private const val DASH = "—"
private const val PREVIEW_ITEMS = 3

@TripPreviews
@Composable
private fun DayOverviewPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg)) {
        DayOverviewCard(PreviewData.itinerary.days[0], {})
    }
}
