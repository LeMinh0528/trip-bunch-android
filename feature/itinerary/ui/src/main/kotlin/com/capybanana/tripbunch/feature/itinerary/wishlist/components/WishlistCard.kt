package com.capybanana.tripbunch.feature.itinerary.wishlist.components

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.capybanana.tripbunch.designsystem.theme.TripComponents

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
    onVoters: () -> Unit = {},
    selected: Boolean = false,
    scheduledLabel: String? = null,
) {
    val content: @Composable () -> Unit = { CardBody(place, mode, voters, votedByMe, canVote, onVote, onVoters, selected, scheduledLabel) }
    // Selection mode: the round mark is decorative, the card announces its selected state.
    val semantic = if (mode == WishlistCardMode.SELECTING) modifier.semantics { this.selected = selected } else modifier
    if (selected) SelectedPanel(semantic, onClick = onClick) { content() } else Panel(semantic, onClick = onClick) { content() }
}

@Composable
private fun CardBody(
    place: Place,
    mode: WishlistCardMode,
    voters: List<Pair<String, String>>,
    votedByMe: Boolean,
    canVote: Boolean,
    onVote: () -> Unit,
    onVoters: () -> Unit,
    selected: Boolean,
    scheduledLabel: String?,
) {
    val details = listOfNotNull(
        place.durationMin?.let { durationText(it) },
        place.estimatedCosts.firstOrNull()?.let { costText(it) },
    ).fold(stringResource(place.category.labelRes())) { acc, part -> joinDot(acc, part) }
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
        if (mode == WishlistCardMode.SELECTING) RoundCheck(selected)
        CategoryThumb(place.category)
        Column(Modifier.weight(1f)) {
            Text(place.name, style = TripTheme.typography.titleSmall, maxLines = 2)
            Text(scheduledLabel ?: details, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
        }
    }
    val created = DateUtils.getRelativeTimeSpanString(place.createdAt.toEpochMilliseconds(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        Text(
            stringResource(R.string.wsh_created_by, place.createdByName, created),
            style = TripTheme.typography.bodySmall,
            color = TripTheme.colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (place.syncStatus != SyncStatus.SYNCED) SyncBadge(place.syncStatus)
        // Selection: the vote is a static "♥ 4" (12/500, on-primary-container) at the end of this line (wireframe).
        if (mode == WishlistCardMode.SELECTING && voters.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                Icon(TripIcons.HeartFilled, contentDescription = null, tint = TripTheme.colors.onPrimaryContainer, modifier = Modifier.size(14.dp))
                Text(voters.size.toString(), style = TripTheme.typography.labelMedium.copy(letterSpacing = 0.sp), color = TripTheme.colors.onPrimaryContainer)
            }
        }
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
            // Avatars / "+n" → "Ai muốn đi" sheet with every name.
            if (voters.isNotEmpty()) {
                AvatarStack(
                    voters,
                    Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onVoters),
                    contentDescription = stringResource(R.string.wsh_voters_title),
                )
            }
        }
        WishlistCardMode.SELECTING -> Unit
        WishlistCardMode.SCHEDULED -> Unit
    }
}

/** Selection mode mark (wireframe `.card.sel > .check`): 22dp circle, 2dp on-surface-variant ring; on = primary + white ✓. */
@Composable
private fun RoundCheck(checked: Boolean) {
    val colors = TripTheme.colors
    Box(
        Modifier
            .size(TripComponents.SelectionCheck.size)
            .clip(CircleShape)
            .background(if (checked) colors.primary else Color.Transparent)
            .border(2.dp, if (checked) colors.primary else colors.onSurfaceVariant, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(TripIcons.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(TripComponents.SelectionCheck.tick))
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

