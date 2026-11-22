package com.capybanana.tripbunch.feature.stats.overview.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BarChart
import com.capybanana.tripbunch.designsystem.component.BarEntry
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.TripFilterChip
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.model.CurrencySpending
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod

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
    onCurrencySelected: (CurrencyCode) -> Unit,
    onBarSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Panel(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.spo_my_paid), style = TripTheme.typography.body, color = TripTheme.colors.onSurfaceMuted, modifier = Modifier.weight(1f))
            if (currencies.size > 1) CurrencyChip(spending.currency, currencies, onCurrencySelected)
        }
        MoneyText(spending.myPaid, style = TripTheme.typography.amount)
        val entries = barEntries(period, spending)
        BarChart(
            entries = entries,
            description = entries.filter { it.value > 0 }.joinToString { it.valueLabel },
            selectedIndex = selectedBar,
            onSelect = onBarSelected,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
            SplitFigure(stringResource(R.string.spo_my_share), spending.myShare, Modifier.weight(1f))
            SplitFigure(stringResource(R.string.spo_trip_total), spending.tripTotal, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CurrencyChip(selected: CurrencyCode, options: List<CurrencyCode>, onSelect: (CurrencyCode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TripFilterChip(selected.code, selected = false, onClick = { expanded = true }, trailingIcon = TripIcons.ChevronDown)
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { code ->
                DropdownMenuItem(text = { Text(code.code) }, onClick = {
                    expanded = false
                    onSelect(code)
                })
            }
        }
    }
}

@Composable
private fun SplitFigure(label: String, money: Money, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
        MoneyText(money, style = TripTheme.typography.moneyStrong)
    }
}

/**
 * Axis: week → weekday only, month → dd/MM every 7th day + last, year → T1…T12. The value label of the
 * selected / peak bar carries the full date ("22/11 · 1.200.000đ").
 * TODO(design): future days should be blank, not a stub; BarChart has no "no data" bar yet.
 */
@Composable
private fun barEntries(period: StatsPeriod, spending: CurrencySpending): List<BarEntry> {
    val locale = appLocale()
    val last = spending.buckets.lastIndex
    return spending.buckets.mapIndexed { index, bucket ->
        val amount = bucket.myPaid.format()
        when (period) {
            StatsPeriod.WEEK -> {
                val weekday = TripDateFormat.weekdayShort(bucket.start, locale)
                BarEntry(bucket.myPaid.amount, weekday, "$weekday ${TripDateFormat.dayMonth(bucket.start, locale)} · $amount")
            }
            StatsPeriod.MONTH -> {
                val day = TripDateFormat.dayMonth(bucket.start, locale)
                BarEntry(bucket.myPaid.amount, day.takeIf { index % 7 == 0 || index == last }, "$day · $amount")
            }
            StatsPeriod.YEAR -> {
                val month = stringResource(R.string.spo_month_short, bucket.start.monthNumber)
                BarEntry(bucket.myPaid.amount, month, "$month/${bucket.start.year} · $amount")
            }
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
        onCurrencySelected = {},
        onBarSelected = {},
    )
}
