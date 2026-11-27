package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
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

/** "Toàn chuyến" card of one day: first 3 items (time or "—"), "+n mục nữa", count and budget. Tap → day sheet. */
@Composable
internal fun DayOverviewCard(day: ItineraryDay, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val places = (day.timeline.blocks.map { it.place } + day.timeline.overflows.flatMap { it.places } + day.timeline.untimed)
        .distinctBy { it.id }
        .filter { it.kind == PlaceKind.PLACE }
        .sortedWith(compareBy({ it.plannedStart == null }, { it.plannedStart }, { it.position }))
    Panel(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(dayRowTitle(day), style = TripTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
        // Wireframe `.day-li`: 13px on 20dp lines, 3dp apart, 38dp muted time column, 8dp gap.
        val line = TripTheme.typography.bodyMedium.copy(fontSize = 14.sp, letterSpacing = 0.sp)
        places.take(PREVIEW_ITEMS).forEach { place ->
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                Text(
                    place.plannedStart?.formatTime() ?: DASH,
                    style = line.copy(fontFeatureSettings = "tnum"),
                    color = TripTheme.colors.onSurfaceVariant,
                    modifier = Modifier.width(38.dp),
                )
                Text(place.name, style = line, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (places.size > PREVIEW_ITEMS) {
            Text(stringResource(R.string.iti_trip_more_items, places.size - PREVIEW_ITEMS), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
        }
        Text(
            pluralStringResource(R.plurals.iti_trip_row_summary, day.timeline.placeCount, day.timeline.placeCount, day.budget.format()),
            style = TripTheme.typography.bodySmall,
            color = TripTheme.colors.onSurfaceVariant,
        )
    }
}

/** "Ngày n · T7 12/12". */
@Composable
internal fun dayRowTitle(day: ItineraryDay): String {
    val locale = appLocale()
    return listOf(
        stringResource(R.string.iti_day_label, day.day.index),
        TripDateFormat.weekdayShort(day.day.date, locale) + " " + TripDateFormat.dayMonth(day.day.date, locale),
    ).joinToString(SEPARATOR)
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
