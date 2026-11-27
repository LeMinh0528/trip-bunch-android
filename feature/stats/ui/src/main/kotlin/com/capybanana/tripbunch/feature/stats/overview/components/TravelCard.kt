package com.capybanana.tripbunch.feature.stats.overview.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.TicketStat
import com.capybanana.tripbunch.designsystem.component.TripTicket
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.color
import com.capybanana.tripbunch.expense.domain.model.TravelStats

/** "Chuyến đã đi" as the boarding-pass ticket: trips of the period, days + destinations on the stub, favourites (FR-TRIP-17). */
@Composable
internal fun TravelCard(travel: TravelStats, modifier: Modifier = Modifier) {
    TripTicket(
        count = travel.tripCount.toString(),
        label = stringResource(R.string.spo_trips),
        stats = listOf(
            TicketStat(travel.dayCount.toString(), stringResource(R.string.spo_days)),
            TicketStat(travel.destinationCount.toString(), stringResource(R.string.spo_destinations)),
        ),
        modifier = modifier,
        badge = if (travel.favoriteCount > 0) {
            @Composable {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                    Icon(TripIcons.StarFilled, contentDescription = null, tint = TripColor.AMBER.color(), modifier = Modifier.size(FAV_ICON))
                    Text(pluralStringResource(R.plurals.spo_favorites, travel.favoriteCount, travel.favoriteCount), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSecondaryContainer)
                }
            }
        } else {
            null
        },
    )
}

private val FAV_ICON = 14.dp

@TripPreviews
@Composable
private fun TravelCardPreview() = TripPreview { TravelCard(TravelStats(2, 5, 2, 1)) }
