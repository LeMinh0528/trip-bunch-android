package com.capybanana.tripbunch.feature.expense.form.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.expense.form.RemainStatus
import kotlin.math.absoluteValue

/** Always-visible status of a custom split: amber while unbalanced, green once it adds up (SRS-SCR-011-FR-05). */
@Composable
internal fun RemainBar(status: RemainStatus, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    val (left, right) = when (status) {
        is RemainStatus.Amount -> stringResource(R.string.exf_split_allocated, status.allocated.format()) to when {
            status.remaining.isPositive -> stringResource(R.string.exf_split_remaining_amount, status.remaining.format())
            status.remaining.isNegative -> stringResource(R.string.exf_split_over_amount, (-status.remaining).format())
            else -> stringResource(R.string.exf_split_done)
        }
        is RemainStatus.Percent -> when {
            status.remainingHundredths > 0 -> stringResource(R.string.exf_split_remaining_percent, percent(status.remainingHundredths)) to ""
            status.remainingHundredths < 0 -> stringResource(R.string.exf_split_over_percent, percent(status.remainingHundredths)) to ""
            else -> stringResource(R.string.exf_split_percent_done) to status.total.format()
        }
        is RemainStatus.Shares -> if (status.perShare == null) {
            stringResource(R.string.exf_err_split_shares) to ""
        } else {
            pluralStringResource(
                R.plurals.exf_split_shares_total, shareQuantity(status.totalHalves), halves(status.totalHalves),
            ) to
                stringResource(R.string.exf_split_share_value, status.perShare.format())
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TripTheme.radius.md))
            .background(if (status.isBalanced) colors.secondaryContainer else colors.warningContainer)
            .padding(TripTheme.spacing.md)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val ink = if (status.isBalanced) colors.onSecondaryContainer else colors.onWarningContainer
        Text(left, style = TripTheme.typography.labelLarge, color = ink)
        Text(right, style = TripTheme.typography.moneyStrong, color = ink)
    }
}

/** 2000 hundredths → "20", 250 → "2.5" style (display only). */
private fun percent(hundredths: Long): String {
    val abs = hundredths.absoluteValue
    val whole = abs / 100
    val frac = abs % 100
    return if (frac == 0L) whole.toString() else "$whole.${frac.toString().padStart(2, '0').trimEnd('0')}"
}

/** Plural quantity for a share total in halves: 1 only for exactly one share; "2.5" picks "other". */
private fun shareQuantity(count: Long): Int = if (count == 2L) 1 else 2

private fun halves(count: Long): String = if (count % 2 == 0L) (count / 2).toString() else "${count / 2}.5"

@TripPreviews
@Composable
private fun RemainBarPreview() = TripPreview {
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        RemainBar(RemainStatus.Amount(Money(1_000_000, CurrencyCode.VND), Money(200_000, CurrencyCode.VND)))
        RemainBar(RemainStatus.Percent(0, Money(1_200_000, CurrencyCode.VND)))
        RemainBar(RemainStatus.Shares(8, Money(300_000, CurrencyCode.VND)))
    }
}
