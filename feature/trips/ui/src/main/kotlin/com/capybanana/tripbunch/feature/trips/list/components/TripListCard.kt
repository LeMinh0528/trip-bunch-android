package com.capybanana.tripbunch.feature.trips.list.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import com.capybanana.tripbunch.trip.domain.model.TripStatusLabel
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.InfoItem
import com.capybanana.tripbunch.designsystem.component.TripCard
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.common.dateText
import com.capybanana.tripbunch.feature.trips.common.labelRes
import com.capybanana.tripbunch.feature.trips.list.TripListItem
import com.capybanana.tripbunch.feature.trips.list.TripListSegment
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.daysUntil

/**
 * Trip card of SCR-003: line 1 = dates + destination; line 2 = role (shield = Trưởng nhóm, person = Thành viên),
 * or the archive box + date on Đã lưu trữ (read as "Lưu trữ ngày …"). On Yêu thích a small status tag sits next
 * to the name. Star top-right; members bottom-right. [ongoing] (section Đang diễn ra of Tất cả): warm card + "Ngày n/N"
 * chip (FR-19: n = today − start + 1, N = end − start + 1 in the trip time zone; no end → "Ngày n"; no start → none).
 */
@Composable
internal fun TripListCard(
    item: TripListItem,
    segment: TripListSegment,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    ongoing: Boolean = false,
) {
    val trip = item.trip
    val dayLabel = trip.startDate?.takeIf { ongoing }?.let { start ->
        val day = (start.daysUntil(item.today) + 1).toString()
        trip.endDate?.let { stringResource(R.string.trl_day_progress, day, (start.daysUntil(it) + 1).toString()) }
            ?: stringResource(R.string.trl_day_only, day)
    }
    val first = listOfNotNull(
        InfoItem(TripIcons.Calendar, trip.dateText(item.today)),
        trip.destinationName?.takeIf { it.isNotBlank() }?.let { InfoItem(TripIcons.MapPin, it) },
    )
    val second = when (segment) {
        TripListSegment.ARCHIVED -> trip.archivedAt?.let { archivedAt ->
            val date = TripDateFormat.fullDate(archivedAt.toLocalDateTime(trip.timeZone).date, appLocale())
            val a11y = stringResource(R.string.trl_archived_on_a11y, date)
            listOf(InfoItem(TripIcons.Archive, date)) to a11y
        }
        else -> listOf(InfoItem(if (trip.myRole == MemberRole.OWNER) TripIcons.Shield else TripIcons.User, stringResource(trip.myRole.labelRes()))) to null
    }
    val status = when {
        segment != TripListSegment.FAVORITES -> null
        trip.isArchived -> stringResource(R.string.trl_tab_archived)
        // SRS / wireframe: the Favorites tag is the phase — Sắp tới / Đang diễn ra / Đã kết thúc.
        item.status == TripStatusLabel.ENDED || item.status == TripStatusLabel.SETTLING || item.status == TripStatusLabel.SETTLED ->
            stringResource(R.string.trl_section_past)
        else -> stringResource(item.status.labelRes())
    }
    TripCard(
        title = trip.title,
        icon = trip.icon,
        color = trip.color,
        info = listOfNotNull(first, second?.first),
        onClick = onClick,
        modifier = second?.second?.let { label -> modifier.semantics { stateDescription = label } } ?: modifier,
        statusTag = status,
        statusIcon = if (trip.isArchived) TripIcons.Archive else null,
        isFavorite = trip.isFavorite,
        onToggleFavorite = onToggleFavorite,
        people = item.people,
        memberCount = item.trip.memberCount,
        placeholders = item.placeholders,
        ongoing = ongoing,
        dayLabel = dayLabel,
    )
}

@TripPreviews
@Composable
private fun TripListCardPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        TripListCard(PreviewData.ongoing, TripListSegment.ALL, {}, {}, ongoing = true)
        TripListCard(PreviewData.archived, TripListSegment.FAVORITES, {}, {})
        TripListCard(PreviewData.archived, TripListSegment.ARCHIVED, {}, {})
    }
}
