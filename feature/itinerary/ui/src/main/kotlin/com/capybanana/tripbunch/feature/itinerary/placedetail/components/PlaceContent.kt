package com.capybanana.tripbunch.feature.itinerary.placedetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarStack
import com.capybanana.tripbunch.designsystem.component.CategoryThumb
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SyncBadge
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.labelRes
import com.capybanana.tripbunch.feature.itinerary.common.durationText
import com.capybanana.tripbunch.feature.itinerary.common.joinDot
import com.capybanana.tripbunch.feature.itinerary.common.minuteOfDay
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.feature.itinerary.placedetail.PlaceDetailIntent
import com.capybanana.tripbunch.feature.itinerary.placedetail.PlaceDetailUiState
import com.capybanana.tripbunch.feature.itinerary.placedetail.components.CostCard
import com.capybanana.tripbunch.itinerary.domain.model.Place
import kotlinx.datetime.toLocalDateTime

@Composable
internal fun PlaceContent(state: PlaceDetailUiState, place: Place, onIntent: (PlaceDetailIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            CategoryThumb(place.category)
            TripTag(stringResource(place.category.labelRes()))
            if (place.isInWishlist) TripTag(stringResource(R.string.plc_wishlist), icon = TripIcons.Heart)
            if (place.syncStatus != SyncStatus.SYNCED) SyncBadge(place.syncStatus)
        }
        WhenWhereSection(state, place, onOpenMap = { onIntent(PlaceDetailIntent.OpenMap) })
        if (place.estimatedCosts.isNotEmpty()) CostCard(place.estimatedCosts, state.costSummary, state.activeMembers, place.isInWishlist)
        // Wishlist item: "Muốn đi · n" + avatars right under the cost card (wireframe).
        if (state.canVote) VoteRow(state, onToggle = { onIntent(PlaceDetailIntent.ToggleVote) })
        // Note and link are separate cards.
        place.note?.let { Panel { Text(it, style = TripTheme.typography.bodyMedium) } }
        place.url?.let {
            // Link card (2026-12-07): link icon, underlined domain, open-external icon.
            Panel(onClick = { onIntent(PlaceDetailIntent.OpenUrl) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    Icon(TripIcons.Link, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant)
                    Text(
                        it.removePrefix("https://").removePrefix("http://").removeSuffix("/"),
                        style = TripTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                        color = TripTheme.colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(TripIcons.ArrowUpRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant)
                }
            }
        }
        if (place.fromWishlist && !place.isInWishlist) {
            Text(
                pluralStringResource(R.plurals.plc_from_wishlist, place.voterIds.size, place.voterIds.size, place.createdByName),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
            )
        }
        val created = place.createdAt.toLocalDateTime(state.timeZone)
        // Wireframe: 40dp avatar + one muted 12/16 line.
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            MemberAvatar(place.createdByName, place.createdBy.value)
            Text(
                stringResource(R.string.plc_added_by, place.createdByName, joinDot(created.time.formatTime(), created.date.formatDayMonth())),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun WhenWhereSection(state: PlaceDetailUiState, place: Place, onOpenMap: () -> Unit) {
    val duration = place.durationMin?.let { durationText(it) }
    val start = place.plannedStart
    val wishlistEnd = start?.let { minuteToTime(it.minuteOfDay() + (place.durationMin ?: 0)).formatTime() }
    val whenText = when {
        state.day != null && start != null -> {
            val dayLabel = stringResource(R.string.iti_day_label, state.day.index)
            val from = start.formatTime()
            val to = minuteToTime(start.minuteOfDay() + (place.durationMin ?: 0)).formatTime()
            // "Ngày 2 · 09:00 – 12:00 (3 giờ)" — plc_time_range takes day, start, end, duration.
            if (duration != null) {
                stringResource(R.string.plc_time_range, dayLabel, from, to, duration)
            } else {
                joinDot(dayLabel, stringResource(R.string.iti_overlap_title, from, to))
            }
        }
        state.day != null -> joinDot(stringResource(R.string.iti_day_label, state.day.index), stringResource(R.string.iti_untimed_group))
        // Wishlist: "18:00 – 20:00 (2 giờ)" / "Chưa có giờ · 2 giờ", then "Chưa có ngày".
        start != null && duration != null -> stringResource(R.string.plc_time_range_no_day, start.formatTime(), wishlistEnd.orEmpty(), duration)
        start != null -> start.formatTime()
        duration != null -> stringResource(R.string.plc_time_untimed_no_day, duration)
        else -> stringResource(R.string.plc_no_day)
    }
    val noDay = stringResource(R.string.plc_no_day).takeIf { state.day == null && whenText != it }
    GroupedSection {
        ListRow(title = whenText, subtitle = noDay, leading = { Icon(TripIcons.Clock, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant) })
        place.address?.let { address ->
            ListDivider()
            // Wireframe: "Mở bản đồ" sits under the address, 6dp below it.
            ListRow(
                title = address,
                leading = { Icon(TripIcons.MapPin, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant) },
                below = {
                    TripButton(
                        stringResource(R.string.plc_open_maps),
                        onOpenMap,
                        Modifier.padding(top = 6.dp),
                        style = TripButtonStyle.Ghost,
                        size = TripButtonSize.Small,
                        icon = TripIcons.Map,
                    )
                },
            )
        }
    }
}

@Composable
internal fun VoteRow(state: PlaceDetailUiState, onToggle: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        TripButton(
            text = joinDot(stringResource(R.string.plc_vote), state.voters.size.toString()),
            onClick = onToggle,
            icon = if (state.votedByMe) TripIcons.HeartFilled else TripIcons.Heart,
            style = if (state.votedByMe) TripButtonStyle.Primary else TripButtonStyle.Ghost,
            size = TripButtonSize.Small,
        )
        AvatarStack(state.voters.map { it.key to it.name })
    }
}
