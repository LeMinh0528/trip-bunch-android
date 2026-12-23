package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.theme.TripComponents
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
    FitText(money.format(), modifier, style, color)
}

/**
 * A balance or share: + in positive green, − (U+2212) in negative red, 0 in ink.
 * The sign carries the meaning for colour-blind users (DESIGN "Signed Money Rule").
 */
@Composable
fun BalanceText(money: Money, modifier: Modifier = Modifier, style: TextStyle = TripTheme.typography.moneyStrong) {
    val colors = TripTheme.colors
    val color = when {
        money.isPositive -> colors.success
        money.isNegative -> colors.error
        else -> colors.onSurface
    }
    FitText(money.format(signed = true), modifier, style, color)
}

/**
 * One line, never "…": shrinks down to 70% (tokens `adaptation.amountFit`) when the amount does not fit (200% font,
 * narrow screen); beyond that it is clipped rather than wrapped mid-number.
 */
@Composable
fun FitText(text: String, modifier: Modifier = Modifier, style: TextStyle, color: Color) {
    val size = style.fontSize.takeIf { it.isSpecified } ?: LocalTextStyle.current.fontSize
    BasicText(
        text,
        modifier,
        style = LocalTextStyle.current.merge(style).copy(color = color),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = size * TripComponents.Adaptation.amountMinScale, maxFontSize = size, stepSize = FIT_STEP),
    )
}

private val FIT_STEP = 0.5.sp

/**
 * Totals card (design-01 "thẻ 3 tổng": Tổng chi / Tổng đóng quỹ / Trung bình mỗi người): equal columns split by 1dp
 * outline-variant lines, a muted 11.5/15 label (2 lines reserved) over the amount in 13 bold ink.
 */
@Composable
fun TotalsCard(totals: List<Pair<String, Money>>, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    val label = TripTheme.typography.bodySmall.copy(fontSize = TripComponents.TotalsCard.labelSize, lineHeight = TripComponents.TotalsCard.labelLine, letterSpacing = 0.sp)
    val figure = TripTheme.typography.moneySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em)
    Row(modifier.fillMaxWidth().cardSurface().height(IntrinsicSize.Min).padding(vertical = TripTheme.spacing.md)) {
        totals.forEachIndexed { index, (name, money) ->
            if (index > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(colors.outlineVariant))
            Column(
                Modifier.weight(1f).padding(start = TripComponents.TotalsCard.columnStart, end = TripTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
            ) {
                Text(name, style = label, color = colors.onSurfaceVariant, minLines = 2, maxLines = 2)
                MoneyText(money, style = figure, color = colors.onSurface)
            }
        }
    }
}

@TripPreviews
@Composable
private fun MoneyTextPreview() = TripPreview {
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        MoneyText(Money(6_400_000, CurrencyCode.VND))
        MoneyText(Money(2_500, CurrencyCode.USD))
        BalanceText(Money(350_000, CurrencyCode.VND))
        BalanceText(Money(-1_300_000_000, CurrencyCode.VND), style = TripTheme.typography.displaySmall)
        BalanceText(Money(0, CurrencyCode.VND))
    }
}
