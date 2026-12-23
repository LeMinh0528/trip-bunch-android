package com.capybanana.tripbunch.feature.stats.overview.components

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BarChart
import com.capybanana.tripbunch.designsystem.component.BarEntry
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.TripFilterChip
import com.capybanana.tripbunch.designsystem.component.TripMenu
import com.capybanana.tripbunch.designsystem.component.TripMenuItem
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.model.CurrencySpending
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import kotlinx.datetime.LocalDate
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * "Đã thanh toán" card: big amount of the selected currency, bars per day / month, then my share and group total.
 * The currency chip appears only when the period has ≥ 2 base currencies (no conversion, FR-EXP-26).
 */
@Composable
internal fun PaidCard(
    period: StatsPeriod,
    spending: CurrencySpending,
    currencies: List<CurrencyCode>,
    selectedBar: Int?,
    today: LocalDate?,
    onCurrencySelected: (CurrencyCode) -> Unit,
    onBarSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isEmpty: Boolean = false,
) {
    Panel(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(TripComponents.PaidCard.iconTile).clip(RoundedCornerShape(TripTheme.radius.icon)).background(TripTheme.colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(TripIcons.Wallet, contentDescription = null, tint = TripTheme.colors.onPrimary, modifier = Modifier.size(TripComponents.PaidCard.icon))
            }
            Text(stringResource(R.string.spo_my_paid), style = TripTheme.typography.titleCard, color = TripTheme.colors.onSurface, modifier = Modifier.weight(1f))
            if (currencies.size > 1) CurrencyChip(spending.currency, currencies, onCurrencySelected)
        }
        MoneyText(
            spending.myPaid,
            style = TripTheme.typography.displaySmall,
            color = if (isEmpty) TripTheme.colors.outline else TripTheme.colors.onSurface,
            modifier = Modifier.padding(top = TripTheme.spacing.xs),
        )
        val entries = barEntries(period, spending, today)
        BarChart(
            entries = entries,
            description = entries.filter { it.value > 0 }.joinToString { it.valueLabel },
            selectedIndex = selectedBar,
            onSelect = onBarSelected,
        )
        // 200% font: the two figures stack (wireframe 11).
        if (TripTheme.isLargeFont) {
            Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
                SplitFigure(TripIcons.Scale, stringResource(R.string.spo_my_share), spending.myShare, Modifier)
                SplitFigure(TripIcons.Users, stringResource(R.string.spo_trip_total), spending.tripTotal, Modifier)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
                SplitFigure(TripIcons.Scale, stringResource(R.string.spo_my_share), spending.myShare, Modifier.weight(1f))
                SplitFigure(TripIcons.Users, stringResource(R.string.spo_trip_total), spending.tripTotal, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CurrencyChip(selected: CurrencyCode, options: List<CurrencyCode>, onSelect: (CurrencyCode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TripFilterChip(selected.code, selected = false, onClick = { expanded = true }, trailingIcon = TripIcons.ChevronDown)
        TripMenu(expanded = expanded, onDismiss = { expanded = false }) {
            options.forEach { code ->
                TripMenuItem(TripIcons.Wallet, code.code, {
                    expanded = false
                    onSelect(code)
                })
            }
        }
    }
}

@Composable
private fun SplitFigure(icon: ImageVector, label: String, money: Money, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
            Icon(icon, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(TripComponents.PaidCard.legendIcon))
            Text(label, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant, maxLines = 1)
        }
        MoneyText(money, style = TripTheme.typography.amountSmall)
    }
}


/**
 * Axis (FR-10): week → weekday only; month → only days 1, 5, 10, 15, 20, 25, 30, each under its own column;
 * year → 1…12. The selected / peak bar label carries the date ("22/11 · 1.200.000đ", "T2 09/11 · …",
 * "T7/2026 · …"). Days / months after [today] get no bar.
 */
@Composable
private fun barEntries(period: StatsPeriod, spending: CurrencySpending, today: LocalDate?): List<BarEntry> {
    val locale = appLocale()
    return spending.buckets.map { bucket ->
        val amount = bucket.myPaid.format()
        val date = TripDateFormat.dayMonth(bucket.start, locale)
        val isFuture = today != null && bucket.start > today
        when (period) {
            StatsPeriod.WEEK -> {
                val weekday = TripDateFormat.weekdayShort(bucket.start, locale)
                BarEntry(bucket.myPaid.amount, weekday, stringResource(R.string.spo_bar_label_weekday, weekday, date, amount), isFuture)
            }
            StatsPeriod.MONTH -> {
                val day = bucket.start.dayOfMonth
                BarEntry(bucket.myPaid.amount, day.takeIf { it == 1 || it % 5 == 0 && it <= 30 }?.toString(), stringResource(R.string.spo_bar_label_day, date, amount), isFuture)
            }
            StatsPeriod.YEAR -> BarEntry(
                bucket.myPaid.amount,
                bucket.start.monthNumber.toString(),
                stringResource(R.string.spo_bar_label_month, bucket.start.monthNumber.toString(), bucket.start.year.toString(), amount),
                isFuture,
            )
        }
    }
}

@TripPreviews
@Composable
private fun PaidCardPreview() = TripPreview {
    PaidCard(
        period = StatsPeriod.MONTH,
        spending = PreviewData.vnd,
        currencies = listOf(CurrencyCode.VND, CurrencyCode("THB")),
        selectedBar = null,
        today = null,
        onCurrencySelected = {},
        onBarSelected = {},
    )
}
