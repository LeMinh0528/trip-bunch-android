package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * One bar. [axisLabel] null = no tick under it (month view labels every 7th day).
 * [valueLabel] is shown above the bar when it is the peak or the selected one ("22/11 · 1.200.000đ").
 */
data class BarEntry(val value: Long, val axisLabel: String?, val valueLabel: String)

/**
 * Teal-mist bars with the peak (or selected) bar in teal and its value on top; zero days show a short stub.
 * [description] is read by screen readers instead of the bars.
 */
@Composable
fun BarChart(
    entries: List<BarEntry>,
    description: String,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp,
    selectedIndex: Int? = null,
    onSelect: ((Int) -> Unit)? = null,
) {
    val max = entries.maxOfOrNull { it.value }?.takeIf { it > 0 } ?: 1L
    val highlighted = selectedIndex ?: entries.indices.maxByOrNull { entries[it].value }?.takeIf { entries[it].value > 0 }
    val colors = TripTheme.colors
    val gap = if (entries.size > 14) 2.dp else TripTheme.spacing.xs
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = description }) {
        Text(
            text = highlighted?.let { entries[it].valueLabel }.orEmpty(),
            style = TripTheme.typography.micro,
            color = colors.onSurface,
            modifier = Modifier.fillMaxWidth().padding(bottom = TripTheme.spacing.xs),
            textAlign = TextAlign.Center,
        )
        Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.Bottom) {
            entries.forEachIndexed { index, entry ->
                val fraction = if (entry.value <= 0) STUB else (entry.value.toFloat() / max.toFloat()).coerceAtLeast(STUB)
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(fraction)
                        .clip(RoundedCornerShape(topStart = BAR_RADIUS, topEnd = BAR_RADIUS))
                        .background(
                            when {
                                index == highlighted -> colors.primary
                                entry.value <= 0 -> colors.outline
                                else -> colors.primaryContainer
                            },
                        )
                        .then(if (onSelect != null) Modifier.clickable { onSelect(index) } else Modifier),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = TripTheme.spacing.xs), horizontalArrangement = Arrangement.spacedBy(gap)) {
            entries.forEach { entry ->
                // Labels may be wider than a 1/30 column (month view): let them overflow, centred on their bar.
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        entry.axisLabel.orEmpty(),
                        style = TripTheme.typography.micro,
                        color = colors.onSurfaceMuted,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(unbounded = true),
                    )
                }
            }
        }
    }
}

private const val STUB = 0.03f
private val BAR_RADIUS = 3.dp

@TripPreviews
@Composable
private fun BarChartPreview() = TripPreview {
    BarChart(
        entries = listOf(
            BarEntry(700_000, "T2", "T2 09/11 · 700.000đ"),
            BarEntry(400_000, "T3", "400.000đ"),
            BarEntry(0, "T4", "0đ"),
            BarEntry(0, "T5", "0đ"),
            BarEntry(0, "T6", "0đ"),
            BarEntry(0, "T7", "0đ"),
            BarEntry(0, "CN", "0đ"),
        ),
        description = "Đã thanh toán theo ngày",
        modifier = Modifier.padding(TripTheme.spacing.lg),
    )
}
