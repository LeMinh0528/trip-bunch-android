package com.capybanana.tripbunch.feature.itinerary.placeform.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.common.durationText
import com.capybanana.tripbunch.feature.itinerary.common.minuteOfDay
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormIntent
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormSheet
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormUiState
import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator

/**
 * Wireframe `.group.timeset`: "Giờ bắt đầu" and "Thời lượng" in one card, always shown (Wishlist too). Each row is
 * a button that opens its wheel sheet; the value chip turns primary container while that sheet is open.
 */
@Composable
internal fun TimeCard(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
    val shape = RoundedCornerShape(TripTheme.radius.textField)
    val start = state.startTime
    val duration = state.durationMin ?: TimelineCalculator.DEFAULT_DURATION_MIN
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(TripTheme.colors.surfaceContainerLowest)
            .border(1.dp, TripTheme.colors.outlineVariant, shape),
    ) {
        TimeRow(
            icon = TripIcons.Clock,
            label = stringResource(R.string.psr_field_start_time),
            value = start?.formatTime() ?: stringResource(R.string.psr_time_unset),
            isSet = start != null,
            isOpen = state.sheet == PlaceFormSheet.StartTime,
            onClick = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.StartTime)) },
        )
        ListDivider(Modifier.padding(horizontal = TripTheme.spacing.lg))
        TimeRow(
            icon = TripIcons.Hourglass,
            label = stringResource(R.string.psr_field_duration),
            subtitle = start?.let { stringResource(R.string.psr_time_ends_at, minuteToTime(it.minuteOfDay() + duration).formatTime()) },
            value = durationText(duration),
            isSet = true,
            isOpen = state.sheet == PlaceFormSheet.Duration,
            onClick = { onIntent(PlaceFormIntent.OpenSheet(PlaceFormSheet.Duration)) },
        )
    }
}

@Composable
internal fun TimeRow(
    icon: ImageVector,
    label: String,
    value: String,
    isSet: Boolean,
    isOpen: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    val colors = TripTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = TripTheme.sizes.listItemOneLine)
            // Label + value read as one button ("Giờ bắt đầu, 12:00").
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(label, style = TripTheme.typography.bodyMedium, color = colors.onSurface)
            subtitle?.let { Text(it, style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
        }
        // Wireframe `.tchip`: 8dp pill, 16/500 tabular, min 64dp; "Chưa đặt" regular and muted.
        Text(
            value,
            style = TripTheme.typography.bodyLarge.copy(
                fontWeight = if (isSet) FontWeight.Medium else FontWeight.Normal,
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.Center,
            ),
            color = when {
                isOpen -> colors.onPrimaryContainer
                isSet -> colors.onSurface
                else -> colors.onSurfaceVariant
            },
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(TripTheme.radius.sm))
                .background(if (isOpen) colors.primaryContainer else colors.surfaceContainerHigh)
                .widthIn(min = TIME_CHIP_MIN)
                .padding(horizontal = TripTheme.spacing.md, vertical = 6.dp),
        )
    }
}

internal val TIME_CHIP_MIN = 64.dp
