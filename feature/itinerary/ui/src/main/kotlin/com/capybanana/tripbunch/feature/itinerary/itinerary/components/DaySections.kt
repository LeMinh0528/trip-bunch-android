package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SoftPanel
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.icon.icon
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.common.dayTitle
import com.capybanana.tripbunch.feature.itinerary.common.durationText
import com.capybanana.tripbunch.itinerary.domain.ItineraryDay
import com.capybanana.tripbunch.itinerary.domain.model.Place

/** Dashed "Wishlist · n mục" entry card, with the trip budget on the right in day view. */
@Composable
internal fun WishlistEntryCard(count: Int, total: Money?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SoftPanel(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.iti_wishlist_card, count), style = TripTheme.typography.body, modifier = Modifier.weight(1f))
            total?.let { Text(it.format(), style = TripTheme.typography.money, color = TripTheme.colors.onSurfaceMuted) }
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
        }
    }
}

/** Trip without dates: no day strip / hour axis; Owner can set dates, Participant just reads why. */
@Composable
internal fun NoDatesCard(isOwner: Boolean, onSetDates: () -> Unit, modifier: Modifier = Modifier) {
    Panel(modifier) {
        Text(stringResource(R.string.iti_no_date_title), style = TripTheme.typography.bodyStrong)
        if (isOwner) {
            TripButton(stringResource(R.string.iti_set_date), onSetDates, icon = TripIcons.Calendar, style = TripButtonStyle.Ghost)
        } else {
            Text(stringResource(R.string.iti_no_date_participant), style = TripTheme.typography.body, color = TripTheme.colors.onSurfaceMuted)
        }
    }
}

/** "Langbiang · 5 điểm · 7 giờ đã xếp" + the day's planned money chip (→ "Khoản dự kiến" of that day). */
@Composable
internal fun DayHeader(day: ItineraryDay, onOpenBudget: () -> Unit, modifier: Modifier = Modifier) {
    val budgetText = day.budget.format()
    val a11y = stringResource(R.string.iti_day_budget_a11y, budgetText)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(dayTitle(day.day), style = TripTheme.typography.title, color = TripTheme.colors.onSurface)
            Text(
                stringResource(R.string.iti_day_summary, day.timeline.placeCount, durationText(day.timeline.scheduledMinutes)),
                style = TripTheme.typography.caption,
                color = TripTheme.colors.onSurfaceMuted,
            )
        }
        Row(
            Modifier
                .heightIn(min = 36.dp)
                .clip(CircleShape)
                .border(1.dp, TripTheme.colors.outline, CircleShape)
                .background(TripTheme.colors.surface)
                .clickable(role = Role.Button, onClick = onOpenBudget)
                .semantics { contentDescription = a11y }
                .padding(horizontal = TripTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(budgetText, style = TripTheme.typography.moneyStrong, color = TripTheme.colors.onSurface)
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * "Chưa xếp giờ" tray: day items without a start time, like all-day events. Tap opens the item;
 * long press gives the Owner "Đặt giờ… / Chuyển sang ngày…".
 * ponytail: no drag-and-drop onto the axis yet; "Đặt giờ…" covers it. Add drag when users ask for it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UntimedTray(places: List<Place>, onOpen: (Place) -> Unit, onLongPress: (Place) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TripTheme.radius.md))
            .background(TripTheme.colors.primaryContainer)
            .padding(TripTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        Text(stringResource(R.string.iti_untimed_group), style = TripTheme.typography.label, color = TripTheme.colors.onPrimaryContainer)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            places.forEach { place -> TrayPill(place, { onOpen(place) }, { onLongPress(place) }) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrayPill(place: Place, onClick: () -> Unit, onLongClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .background(TripTheme.colors.surface)
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = TripTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
    ) {
        Icon(place.category.icon(), contentDescription = null, tint = TripTheme.colors.onPrimaryContainer, modifier = Modifier.size(16.dp))
        Text(place.name, style = TripTheme.typography.caption, color = TripTheme.colors.onSurface, maxLines = 1)
    }
}

@TripPreviews
@Composable
private fun DaySectionsPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        WishlistEntryCard(3, PreviewData.itinerary.budget.total, {})
        DayHeader(PreviewData.itinerary.days[1], {})
        UntimedTray(PreviewData.itinerary.days[1].timeline.untimed, {}, {})
        NoDatesCard(isOwner = true, onSetDates = {})
    }
}
