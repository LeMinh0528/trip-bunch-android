package com.capybanana.tripbunch.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import kotlin.math.roundToInt

/**
 * One bar. [axisLabel] null = no tick under it (month view labels days 1, 5, 10 … only).
 * [valueLabel] is shown above the bar when it is the peak or the selected one ("22/11 · 1.200.000đ").
 * [isFuture] = a day / month still to come: its column stays empty (no stub) and cannot be selected.
 * [a11yLabel] is what a screen reader says for this bar when the chart has no [BarChart] description.
 */
data class BarEntry(val value: Long, val axisLabel: String?, val valueLabel: String, val isFuture: Boolean = false, val a11yLabel: String? = null)

/**
 * Teal-mist bars with the peak (or selected) bar in teal and its value on top, kept inside the chart at the edges;
 * zero days show a 3dp stub. Axis labels sit centred under their bar. Tapping anywhere in a column selects it.
 * [description] non-null: read instead of the bars; null: each bar is read on its own ([BarEntry.a11yLabel]).
 * [barWidth] non-null: bars keep that width and the chart scrolls sideways (opens at the first bar, right edge fades).
 */
@Composable
fun BarChart(
    entries: List<BarEntry>,
    description: String?,
    modifier: Modifier = Modifier,
    height: Dp = 80.dp, // wireframe `.bars`
    selectedIndex: Int? = null,
    onSelect: ((Int) -> Unit)? = null,
    gap: Dp = if (entries.size > 14) 2.dp else TripTheme.spacing.xs,
    barWidth: Dp? = null,
) {
    if (entries.isEmpty()) return
    val max = entries.maxOf { it.value }.takeIf { it > 0 } ?: 1L
    val highlighted = selectedIndex ?: entries.indices.maxByOrNull { entries[it].value }?.takeIf { entries[it].value > 0 }
    val colors = TripTheme.colors
    val labelGap = TripTheme.spacing.xs
    val scroll = if (barWidth != null) rememberScrollState() else null
    val select by rememberUpdatedState(onSelect)
    val hideText = if (description == null) Modifier.clearAndSetSemantics {} else Modifier
    Box(
        modifier
            .fillMaxWidth()
            .then(if (description != null) Modifier.semantics(mergeDescendants = true) { contentDescription = description } else Modifier)
            .then(if (scroll != null) Modifier.fadeEnd(scroll.canScrollForward).horizontalScroll(scroll) else Modifier),
    ) {
        Layout(
            // Scrolling clips at its edges: leave room for the first / last axis label to sit centred on its bar.
            modifier = (if (scroll != null) Modifier.padding(horizontal = AXIS_OVERHANG) else Modifier)
                .then(if (onSelect == null) Modifier else Modifier.pointerInput(entries, gap) {
                detectTapGestures { offset ->
                    val pitch = (size.width + gap.toPx()) / entries.size
                    val index = (offset.x / pitch).toInt().coerceIn(entries.indices)
                    if (!entries[index].isFuture) select?.invoke(index)
                }
            }),
            content = {
                Text(
                    highlighted?.let { entries[it].valueLabel }.orEmpty(),
                    style = TripTheme.typography.labelSmall,
                    color = colors.onPrimaryContainer, // `.bars i.peak::after`: brand-d
                    maxLines = 1,
                    softWrap = false,
                    modifier = hideText,
                )
                entries.forEachIndexed { index, entry ->
                    Box(
                        Modifier
                            .semantics {
                                if (description == null) contentDescription = entry.a11yLabel ?: entry.valueLabel
                                if (onSelect != null && !entry.isFuture) onClick { select?.invoke(index); true }
                            }
                            .clip(RoundedCornerShape(topStart = BAR_RADIUS, topEnd = BAR_RADIUS))
                            .background(
                                when {
                                    entry.isFuture -> Color.Transparent
                                    index == highlighted -> colors.primary
                                    entry.value <= 0 -> colors.outlineVariant
                                    else -> colors.secondaryContainer
                                },
                            ),
                    )
                }
                entries.forEach { entry ->
                    entry.axisLabel?.let {
                        Text(it, style = TripTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, softWrap = false, modifier = hideText)
                    }
                }
            },
        ) { measurables, constraints ->
            val n = entries.size
            val gapPx = gap.toPx()
            val width = barWidth?.let { (n * it.toPx() + (n - 1) * gapPx).roundToInt() } ?: constraints.maxWidth
            val colWidth = (width - gapPx * (n - 1)) / n
            fun centerOf(index: Int) = index * (colWidth + gapPx) + colWidth / 2
            val loose = Constraints()
            val value = measurables[0].measure(loose)
            val barsHeight = height.roundToPx()
            val stub = STUB.toPx()
            val bars = entries.mapIndexed { index, entry ->
                val h = when {
                    entry.isFuture -> 0
                    else -> (barsHeight * entry.value.toFloat() / max).coerceAtLeast(stub).roundToInt()
                }
                measurables[1 + index].measure(Constraints.fixed(colWidth.roundToInt().coerceAtLeast(1), h))
            }
            val axisIndices = entries.indices.filter { entries[it].axisLabel != null }
            val axis = measurables.drop(1 + n).map { it.measure(loose) }
            val top = value.height + labelGap.roundToPx()
            val axisTop = top + barsHeight + if (axis.isEmpty()) 0 else labelGap.roundToPx()
            val total = axisTop + (axis.maxOfOrNull { it.height } ?: 0)
            layout(width, total) {
                highlighted?.let {
                    value.place((centerOf(it) - value.width / 2f).roundToInt().coerceIn(0, (width - value.width).coerceAtLeast(0)), 0)
                }
                bars.forEachIndexed { index, bar -> bar.place((index * (colWidth + gapPx)).roundToInt(), top + barsHeight - bar.height) }
                // Labels overhang the first / last bar (a fitted chart into the card padding, a scrolling one into AXIS_OVERHANG).
                // The last label always shows; any other one that would touch its neighbour is skipped.
                val overhang = if (scroll != null) AXIS_OVERHANG.roundToPx() else Int.MAX_VALUE / 2
                val xs = axis.mapIndexed { i, label -> (centerOf(axisIndices[i]) - label.width / 2f).roundToInt().coerceIn(-overhang, width - label.width + overhang) }
                val minGap = labelGap.roundToPx()
                var right = Int.MIN_VALUE / 2
                axis.forEachIndexed { i, label ->
                    val isLast = i == axis.lastIndex
                    if (isLast || (xs[i] >= right + minGap && xs[i] + label.width + minGap <= xs.last())) {
                        label.place(xs[i], axisTop)
                        right = xs[i] + label.width
                    }
                }
            }
        }
    }
}

/** Right edge fades out while there is more to scroll (SCR-013 > 31 days). */
private fun Modifier.fadeEnd(active: Boolean) = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (active) {
            val fade = FADE.toPx()
            drawRect(
                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fade, endX = size.width),
                topLeft = Offset(size.width - fade, 0f),
                size = Size(fade, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
    }

private val STUB = 3.dp
private val BAR_RADIUS = 3.dp
private val FADE = 32.dp
private val AXIS_OVERHANG = 14.dp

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
