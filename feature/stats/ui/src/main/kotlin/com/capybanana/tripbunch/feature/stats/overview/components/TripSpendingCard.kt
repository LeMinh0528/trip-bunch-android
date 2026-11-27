package com.capybanana.tripbunch.feature.stats.overview.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FavoriteStar
import com.capybanana.tripbunch.designsystem.component.TripThumb
import com.capybanana.tripbunch.designsystem.component.TripThumbSize
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import com.capybanana.tripbunch.expense.domain.model.TripSpending
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.Color
import com.capybanana.tripbunch.designsystem.component.cardSurface

/**
 * "Theo chuyến đi" card (FR-02, wireframe 02, 2026-11-27): one card per trip — 48 thumb, name 17/22 + dates under it
 * (week adds "· n ngày trong tuần"), star top-right; a divider; then two equal columns: wallet + Đã thanh toán
 * (on-surface), scale + Phần phải chịu (primary), in the trip's currency. Screen readers hear the labels.
 * TODO(api): the star is read-only here; toggling (SRS-SCR-026-FR-09) needs SetTripFavoriteUseCase in StatsDeps.
 */
@Composable
internal fun TripSpendingCard(trip: TripSpending, period: StatsPeriod, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val locale = appLocale()
    val c = TripComponents.TripStat
    val dates = trip.startDate?.let { TripDateFormat.range(it, trip.endDate, locale, currentYear = it.year) }
    val dateLine = listOfNotNull(
        dates,
        pluralStringResource(R.plurals.spo_days_in_period, trip.daysInPeriod, trip.daysInPeriod).takeIf { period == StatsPeriod.WEEK },
    ).joinToString(" · ")
    Column(modifier.fillMaxWidth().cardSurface(onClick = onClick).padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = TripTheme.spacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TripThumb(trip.icon, trip.color, size = TripThumbSize.Hero)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    trip.title,
                    style = TripTheme.typography.titleMedium.copy(fontSize = c.cardNameSize, lineHeight = c.cardNameLine, fontWeight = FontWeight.SemiBold),
                    color = TripTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (dateLine.isNotEmpty()) {
                    Text(dateLine, style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            FavoriteStar(isFavorite = trip.isFavorite, onToggle = {}, enabled = false, modifier = Modifier.align(Alignment.Top).size(c.starTarget))
        }
        HorizontalDivider(Modifier.padding(top = c.cardDividerGap, bottom = TripTheme.spacing.md), color = TripTheme.colors.outlineVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            Figure(TripIcons.Wallet, stringResource(R.string.spo_row_paid, trip.myPaid.format()), trip.myPaid.format(), TripTheme.colors.onSurface, Modifier.weight(1f))
            Figure(TripIcons.Scale, stringResource(R.string.spo_row_share, trip.myShare.format()), trip.myShare.format(), TripTheme.colors.primary, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Figure(icon: ImageVector, spoken: String, amount: String, tint: Color, modifier: Modifier) {
    Row(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(TripComponents.TripStat.cardFigureIcon))
        Text(
            amount,
            style = TripTheme.typography.moneyStrong.copy(fontSize = TripComponents.TripStat.cardFigureSize, lineHeight = TripComponents.TripStat.cardFigureLine, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


@TripPreviews
@Composable
private fun TripSpendingCardPreview() = TripPreview { TripSpendingCard(PreviewData.trip, StatsPeriod.WEEK, {}) }
