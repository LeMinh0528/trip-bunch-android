package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** What a bill cost: unsigned, ink, tabular ("Expense totals stay unsigned in Ink"). */
@Composable
fun MoneyText(
    money: Money,
    modifier: Modifier = Modifier,
    style: TextStyle = TripTheme.typography.money,
    color: Color = TripTheme.colors.onSurface,
) {
    Text(money.format(), modifier = modifier, style = style, color = color, maxLines = 1)
}

/**
 * A balance or share: + in positive green, − (U+2212) in negative red, 0 in ink.
 * The sign carries the meaning for colour-blind users (DESIGN "Signed Money Rule").
 */
@Composable
fun BalanceText(money: Money, modifier: Modifier = Modifier, style: TextStyle = TripTheme.typography.moneyStrong) {
    val colors = TripTheme.colors
    val color = when {
        money.isPositive -> colors.positive
        money.isNegative -> colors.negative
        else -> colors.onSurface
    }
    Text(money.format(signed = true), modifier = modifier, style = style, color = color, maxLines = 1)
}

@TripPreviews
@Composable
private fun MoneyTextPreview() = TripPreview {
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        MoneyText(Money(6_400_000, CurrencyCode.VND))
        MoneyText(Money(2_500, CurrencyCode.USD))
        BalanceText(Money(350_000, CurrencyCode.VND))
        BalanceText(Money(-1_300_000_000, CurrencyCode.VND), style = TripTheme.typography.amountHero)
        BalanceText(Money(0, CurrencyCode.VND))
    }
}
