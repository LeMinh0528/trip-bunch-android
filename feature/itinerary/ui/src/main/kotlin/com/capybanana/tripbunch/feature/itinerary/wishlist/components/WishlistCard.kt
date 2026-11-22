package com.capybanana.tripbunch.feature.itinerary.wishlist.components

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarStack
import com.capybanana.tripbunch.designsystem.component.CategoryThumb
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SelectedPanel
import com.capybanana.tripbunch.designsystem.component.SyncBadge
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.labelRes
import com.capybanana.tripbunch.feature.itinerary.common.durationText
import com.capybanana.tripbunch.feature.itinerary.common.joinDot
import com.capybanana.tripbunch.feature.itinerary.placedetail.components.costText
import com.capybanana.tripbunch.itinerary.domain.model.Place

/** How a wishlist card behaves: normal (vote button), selection (checkbox, static count) or scheduled (read-only). */
internal enum class WishlistCardMode { NORMAL, SELECTING, SCHEDULED }

/**
 * Wishlist item (SCR-029): category, name, "Đồ ăn · 2 giờ · 150.000đ/người", "Lan, 2 ngày trước",
 * then "Muốn đi · n" + voter avatars. In selection mode the whole card toggles.
 */
@Composable
internal fun WishlistCard(
    place: Place,
    mode: WishlistCardMode,
    voters: List<Pair<String, String>>,
    votedByMe: Boolean,
    canVote: Boolean,
    onClick: () -> Unit,
    onVote: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    scheduledLabel: String? = null,
) {
    val content: @Composable () -> Unit = { CardBody(place, mode, voters, votedByMe, canVote, onVote, selected, scheduledLabel) }
    if (selected) SelectedPanel(modifier, onClick = onClick) { content() } else Panel(modifier, onClick = onClick) { content() }
}

@Composable
private fun CardBody(
    place: Place,
    mode: WishlistCardMode,
    voters: List<Pair<String, String>>,
    votedByMe: Boolean,
    canVote: Boolean,
    onVote: () -> Unit,
    selected: Boolean,
    scheduledLabel: String?,
) {
    val details = listOfNotNull(
        place.durationMin?.let { durationText(it) },
        place.estimatedCosts.firstOrNull()?.let { costText(it) },
    ).fold(stringResource(place.category.labelRes())) { acc, part -> joinDot(acc, part) }
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
        if (mode == WishlistCardMode.SELECTING) {
            Checkbox(
                checked = selected,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(checkedColor = TripTheme.colors.primary),
                modifier = Modifier.size(20.dp),
            )
        }
        CategoryThumb(place.category)
        Column(Modifier.weight(1f)) {
            Text(place.name, style = TripTheme.typography.bodyStrong, maxLines = 2)
            Text(scheduledLabel ?: details, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
        }
    }
    val created = DateUtils.getRelativeTimeSpanString(place.createdAt.toEpochMilliseconds(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        Text(
            stringResource(R.string.wsh_created_by, place.createdByName, created),
            style = TripTheme.typography.caption,
            color = TripTheme.colors.onSurfaceMuted,
            modifier = Modifier.weight(1f),
        )
        if (place.syncStatus != SyncStatus.SYNCED) SyncBadge(place.syncStatus)
    }
    when (mode) {
        WishlistCardMode.NORMAL -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            TripButton(
                text = joinDot(stringResource(R.string.wsh_want), voters.size.toString()),
                onClick = onVote,
                enabled = canVote,
                icon = if (votedByMe) TripIcons.HeartFilled else TripIcons.Heart,
                style = if (votedByMe) TripButtonStyle.Secondary else TripButtonStyle.Ghost,
                size = TripButtonSize.Small,
            )
            AvatarStack(voters)
        }
        // Selection: the vote is a static count so the Owner can pick by popularity (wireframe).
        WishlistCardMode.SELECTING -> if (voters.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                Icon(TripIcons.HeartFilled, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted, modifier = Modifier.size(14.dp))
                Text(voters.size.toString(), style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
            }
        }
        WishlistCardMode.SCHEDULED -> Unit
    }
}

@TripPreviews
@Composable
private fun WishlistCardPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        WishlistCard(PreviewData.pending[0], WishlistCardMode.NORMAL, listOf("dl-minh" to "Minh", "dl-huy" to "Huy"), votedByMe = true, canVote = true, onClick = {}, onVote = {})
        WishlistCard(PreviewData.pending[1], WishlistCardMode.SELECTING, emptyList(), votedByMe = false, canVote = false, onClick = {}, onVote = {}, selected = true)
    }
}

