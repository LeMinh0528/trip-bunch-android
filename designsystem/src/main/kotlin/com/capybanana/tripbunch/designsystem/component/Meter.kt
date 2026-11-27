package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.labelRes

/**
 * 6dp hairline track with a teal fill. [part] / [total] are display ratios only (never money maths).
 * [over] paints the fill amber (budget exceeded).
 */
@Composable
fun Meter(part: Long, total: Long, modifier: Modifier = Modifier, over: Boolean = false) {
    val fraction = if (total <= 0) 0f else (part.coerceIn(0, total).toFloat() / total.toFloat())
    Box(
        modifier
            .fillMaxWidth()
            .height(TRACK)
            .clip(CircleShape)
            .background(TripTheme.colors.secondaryContainer)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(if (over) TripTheme.colors.warning else TripTheme.colors.primary),
        )
    }
}

/** "Đồ ăn ······ 1.218.000đ · 42%" + meter (SCR-013, SCR-026). */
@Composable
fun CategoryMeterRow(category: Category, amount: Money, percent: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = TripTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        CategoryThumb(category)
        Column(Modifier.weight(1f).padding(start = TripTheme.spacing.md)) {
            Row(Modifier.fillMaxWidth()) {
                Text(stringResource(category.labelRes()), style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurface, modifier = Modifier.weight(1f))
                Text(amount.format(), style = TripTheme.typography.money, color = TripTheme.colors.onSurface)
                Text(" · $percent%", style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
            }
            Meter(percent.toLong(), 100, Modifier.padding(top = TripTheme.spacing.xs))
        }
    }
}

private val TRACK = 4.dp

@TripPreviews
@Composable
private fun MeterPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg)) {
        Meter(6_400_000, 4_200_000, over = true)
        CategoryMeterRow(Category.FOOD, Money(1_218_000, CurrencyCode.VND), 42)
    }
}
