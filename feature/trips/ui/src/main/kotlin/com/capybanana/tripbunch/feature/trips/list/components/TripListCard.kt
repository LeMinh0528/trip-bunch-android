package com.capybanana.tripbunch.feature.trips.list.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FavoriteStar
import com.capybanana.tripbunch.designsystem.component.TripCard
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.common.dateDestinationLine
import com.capybanana.tripbunch.feature.trips.common.labelRes
import com.capybanana.tripbunch.feature.trips.list.TripListItem
import com.capybanana.tripbunch.feature.trips.list.TripListSegment
import kotlinx.datetime.toLocalDateTime

/**
 * Trip card of SCR-003. Second line depends on the tab: role (Tất cả), role · phase (Yêu thích, plus an
 * "Đã lưu trữ" tag), archive date (Đã lưu trữ).
 */
@Composable
internal fun TripListCard(
    item: TripListItem,
    segment: TripListSegment,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trip = item.trip
    val role = stringResource(trip.myRole.labelRes())
    val second = when (segment) {
        TripListSegment.ALL -> role
        TripListSegment.FAVORITES -> if (trip.isArchived) role else "$role · ${stringResource(item.status.labelRes())}"
        TripListSegment.ARCHIVED -> trip.archivedAt
            ?.let { stringResource(R.string.trl_archived_on, TripDateFormat.fullDate(it.toLocalDateTime(trip.timeZone).date, appLocale())) }
            .orEmpty()
    }
    val archivedTag: @Composable ColumnScope.() -> Unit = {
        TripTag(stringResource(R.string.trl_tab_archived), icon = TripIcons.Archive)
    }
    TripCard(
        title = trip.title,
        icon = trip.icon,
        color = trip.color,
        lines = listOf(trip.dateDestinationLine(item.today), second),
        onClick = onClick,
        modifier = modifier,
        extra = archivedTag.takeIf { segment == TripListSegment.FAVORITES && trip.isArchived },
        trailing = { FavoriteStar(isFavorite = trip.isFavorite, onToggle = onToggleFavorite) },
    )
}

@TripPreviews
@Composable
private fun TripListCardPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg)) {
        TripListCard(PreviewData.ongoing, TripListSegment.ALL, {}, {})
        TripListCard(PreviewData.archived, TripListSegment.FAVORITES, {}, {})
        TripListCard(PreviewData.archived, TripListSegment.ARCHIVED, {}, {})
    }
}
