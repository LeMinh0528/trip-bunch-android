package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** White 16dp panel on the ground with the soft panel shadow. Clickable when [onClick] is set. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    border: BorderStroke? = null,
    color: Color = TripTheme.colors.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(TripTheme.radius.lg)
    val inner: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().padding(TripTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
            content = content,
        )
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, color = color, border = border, shadowElevation = PANEL_SHADOW, content = inner)
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = color, border = border, shadowElevation = PANEL_SHADOW, content = inner)
    }
}

/** Highlighted panel: 1.5dp teal-mist ring (balance card, "Kết thúc hành trình" card). */
@Composable
fun HighlightPanel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Panel(modifier, onClick, border = BorderStroke(RING, TripTheme.colors.primaryContainer), content = content)
}

/** Selected panel: 1.5dp teal ring on a teal-mist tint (Wishlist selection mode). */
@Composable
fun SelectedPanel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Panel(modifier, onClick, border = BorderStroke(RING, TripTheme.colors.primary), color = TripTheme.colors.primaryContainer, content = content)
}

/** Dashed hairline, no fill, no shadow: the "soft" placeholder card (Wishlist entry, "Thêm chi tiết"). */
@Composable
fun SoftPanel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val outline = TripTheme.colors.outline
    val radius = TripTheme.radius.lg
    val shape = RoundedCornerShape(radius)
    val dashed = Modifier.drawBehind {
        drawRoundRect(
            color = outline,
            cornerRadius = CornerRadius(radius.toPx()),
            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
        )
    }
    val inner: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(TripTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs), content = content)
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth().then(dashed), shape = shape, color = Color.Transparent, content = inner)
    } else {
        Surface(modifier = modifier.fillMaxWidth().then(dashed), shape = shape, color = Color.Transparent, content = inner)
    }
}

/**
 * Grouped list: one white panel holding ≥48dp rows split by hairlines, the last row without one.
 * Rows come from [items] so dividers can never be forgotten.
 */
@Composable
fun <T> GroupedList(items: List<T>, modifier: Modifier = Modifier, row: @Composable (T) -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(TripTheme.radius.lg),
        color = TripTheme.colors.surface,
        shadowElevation = PANEL_SHADOW,
    ) {
        Column(Modifier.padding(horizontal = TripTheme.spacing.md)) {
            items.forEachIndexed { index, item ->
                row(item)
                if (index < items.lastIndex) ListDivider()
            }
        }
    }
}

/** Grouped panel for heterogeneous rows; place [ListDivider] between rows yourself. */
@Composable
fun GroupedSection(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(TripTheme.radius.lg),
        color = TripTheme.colors.surface,
        shadowElevation = PANEL_SHADOW,
    ) {
        Column(Modifier.padding(horizontal = TripTheme.spacing.md), content = content)
    }
}

@Composable
fun ListDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, color = TripTheme.colors.outline)
}

internal val PANEL_SHADOW = 1.dp
private val RING = 1.5.dp

@TripPreviews
@Composable
private fun PanelsPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        Panel { Text("Panel") }
        HighlightPanel { Text("Highlight") }
        SoftPanel { Text("Wishlist · 5 mục") }
        GroupedList(listOf("Ngôn ngữ", "Tiền tệ mặc định")) { ListRow(title = it) }
    }
}
