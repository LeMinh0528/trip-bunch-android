package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SoftPanel
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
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
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/** Dashed "Wishlist · n mục" entry card, with the trip budget on the right in day view. */
@Composable
internal fun WishlistEntryCard(count: Int, total: Money?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SoftPanel(modifier, onClick = onClick) {
        // Wireframe: "Muốn đi · 5 mục" left, "Cả chuyến 4.200.000đ" 12/16 muted right (day view); chevron otherwise.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(pluralStringResource(R.plurals.iti_wishlist_card, count, count), style = TripTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.weight(1f))
            if (total != null) {
                Text(stringResource(R.string.iti_wishlist_trip_total, total.format()), style = TripTheme.typography.moneySmall, color = TripTheme.colors.onSurfaceVariant, maxLines = 1)
            } else {
                Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/**
 * Trip without dates, in place of the day strip (wireframe `.card.nodate`): one row, art | title + body | Owner's
 * tonal "Đặt ngày" (→ SCR-004 date sheet). Art 44dp, 40dp next to the button; the mint tile is baked into the image.
 */
@Composable
internal fun NoDatesCard(isOwner: Boolean, onSetDates: () -> Unit, modifier: Modifier = Modifier) {
    Panel(modifier, contentPadding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(
                painterResource(if (isOwner) R.drawable.illo_no_dates_owner else R.drawable.illo_no_dates_member),
                contentDescription = null,
                modifier = Modifier.size(if (isOwner) 40.dp else 44.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(if (isOwner) R.string.iti_no_date_title else R.string.iti_no_date_participant),
                    style = TripTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TripTheme.colors.onSurface,
                )
                Text(
                    stringResource(if (isOwner) R.string.iti_no_date_body else R.string.iti_no_date_participant_body),
                    style = TripTheme.typography.bodySmall,
                    color = TripTheme.colors.onSurfaceVariant,
                )
            }
            if (isOwner) {
                TripButton(stringResource(R.string.iti_set_date), onSetDates, style = TripButtonStyle.Ghost, size = TripButtonSize.Small)
            }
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
            Text(dayTitle(day.day), style = TripTheme.typography.titleMedium, color = TripTheme.colors.onSurface)
            Text(
                pluralStringResource(
                    R.plurals.iti_day_summary, day.timeline.placeCount, day.timeline.placeCount,
                    durationText(day.timeline.scheduledMinutes),
                ),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
            )
        }
        Row(
            // `.chip.money`: 32dp pill, secondary container, on-primary-container 14/500, 14dp chevron 2dp after.
            Modifier
                .heightIn(min = TripTheme.sizes.chip)
                .clip(CircleShape)
                .background(TripTheme.colors.secondaryContainer)
                .clickable(role = Role.Button, onClick = onOpenBudget)
                .semantics { contentDescription = a11y }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(budgetText, style = TripTheme.typography.moneyStrong, color = TripTheme.colors.onPrimaryContainer)
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onPrimaryContainer, modifier = Modifier.size(14.dp))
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
    // Wireframe `.tray`: 1.5dp dashed outline-variant, 12dp corners, 8/10/10 padding, 6dp gaps; heading is a `.k`.
    val dash = TripTheme.colors.outlineVariant
    val radius = TripTheme.radius.md
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    dash,
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .padding(start = 10.dp, end = 10.dp, top = TripTheme.spacing.sm, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(TripComponents.UntimedTray.gap),
    ) {
        Text(stringResource(R.string.iti_untimed_group), style = TripTheme.typography.titleSmall, color = TripTheme.colors.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(TripComponents.UntimedTray.gap), verticalArrangement = Arrangement.spacedBy(TripComponents.UntimedTray.gap)) {
            places.forEach { place -> TrayPill(place, { onOpen(place) }, { onLongPress(place) }) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrayPill(place: Place, onClick: () -> Unit, onLongClick: () -> Unit) {
    // `.pill`: white, 8dp corners, 6/10/6/6 padding, 14dp icon + 12/500.
    Row(
        Modifier
            .clip(RoundedCornerShape(TripTheme.radius.sm))
            .background(TripTheme.colors.surfaceContainerLowest)
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick)
            .padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripComponents.UntimedTray.gap),
    ) {
        Icon(place.category.icon(), contentDescription = null, tint = TripTheme.colors.onPrimaryContainer, modifier = Modifier.size(14.dp))
        Text(place.name, style = TripTheme.typography.labelMedium.copy(letterSpacing = 0.sp), color = TripTheme.colors.onSurface, maxLines = 1)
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
        NoDatesCard(isOwner = false, onSetDates = {})
    }
}
