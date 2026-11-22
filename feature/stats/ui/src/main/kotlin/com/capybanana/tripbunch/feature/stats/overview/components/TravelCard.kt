package com.capybanana.tripbunch.feature.stats.overview.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.model.TravelStats

/** "Chuyến đã đi": trips / days / destinations of the period + favourite count (FR-TRIP-17). */
@Composable
internal fun TravelCard(travel: TravelStats, modifier: Modifier = Modifier) {
    Panel(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.spo_travel_title), style = TripTheme.typography.bodyStrong, color = TripTheme.colors.onSurface, modifier = Modifier.weight(1f))
            if (travel.favoriteCount > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                    Icon(TripIcons.StarFilled, contentDescription = null, tint = TripTheme.colors.primary, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.spo_favorites, travel.favoriteCount), style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Tile(travel.tripCount, stringResource(R.string.spo_trips), Modifier.weight(1f))
            Tile(travel.dayCount, stringResource(R.string.spo_days), Modifier.weight(1f))
            Tile(travel.destinationCount, stringResource(R.string.spo_destinations), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Tile(value: Int, label: String, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), style = TripTheme.typography.amount, color = TripTheme.colors.onSurface)
        Text(label, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
    }
}

@TripPreviews
@Composable
private fun TravelCardPreview() = TripPreview { TravelCard(TravelStats(2, 5, 2, 1)) }
