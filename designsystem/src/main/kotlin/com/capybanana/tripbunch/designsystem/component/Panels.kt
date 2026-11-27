package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.tripShadow

/**
 * True inside sheets and dialogs: cards there drop their shadow ("Soft Card Rule"). Provided by [TripBottomSheet],
 * [FullScreenSheet] and [TripDialog].
 */
val LocalFlatCards = staticCompositionLocalOf { false }

/** Provides [LocalFlatCards] = true for [content]. */
@Composable
fun FlatCards(content: @Composable () -> Unit) = CompositionLocalProvider(LocalFlatCards provides true, content = content)

/**
 * White card shell shared by panels and grouped lists: soft teal-tinted card shadow on the tray (none in sheets /
 * dialogs), [shape] clip, optional ring and click.
 */
@Composable
fun Modifier.cardSurface(
    shape: Shape = RoundedCornerShape(TripTheme.radius.md),
    color: Color = TripTheme.colors.surfaceContainerLowest,
    border: BorderStroke? = null,
    shadow: Boolean = true,
    onClick: (() -> Unit)? = null,
): Modifier {
    val lifted = shadow && !LocalFlatCards.current
    return this
        .then(if (lifted) Modifier.tripShadow(TripTheme.elevation.card, shape) else Modifier)
        .clip(shape)
        .background(color)
        .then(if (border != null) Modifier.border(border, shape) else Modifier)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
}

/** Filled card (white, 12dp, 16dp padding) on the tray. Clickable when [onClick] is set. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    border: BorderStroke? = null,
    color: Color = TripTheme.colors.surfaceContainerLowest,
    contentPadding: Dp = TripTheme.spacing.lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().cardSurface(color = color, border = border, onClick = onClick).padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
        content = content,
    )
}

/** Highlighted card: 1dp primary ring (the "Kết thúc hành trình" card, card.hi). */
@Composable
fun HighlightPanel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Panel(modifier, onClick, border = BorderStroke(1.dp, TripTheme.colors.primary), content = content)
}

/** Selected card: 2dp primary ring on secondary container (Wishlist selection mode). */
@Composable
fun SelectedPanel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Panel(modifier, onClick, border = BorderStroke(SELECTED_RING, TripTheme.colors.primary), color = TripTheme.colors.secondaryContainer, content = content)
}

/** Suggestion card: transparent, dashed outline variant, no shadow (Wishlist entry, "Thêm chi tiết"). */
@Composable
fun SoftPanel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val outline = TripTheme.colors.outlineVariant
    val radius = TripTheme.radius.md
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = outline,
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH.toPx(), GAP.toPx()))),
                )
            }
            .cardSurface(color = Color.Transparent, shadow = false, onClick = onClick)
            .padding(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
        content = content,
    )
}

/**
 * List group: one white card holding 56dp rows split by outline-variant dividers, the last row without one.
 * Rows come from [items] so dividers can never be forgotten.
 */
@Composable
fun <T> GroupedList(items: List<T>, modifier: Modifier = Modifier, row: @Composable (T) -> Unit) {
    GroupedSection(modifier) {
        items.forEachIndexed { index, item ->
            row(item)
            if (index < items.lastIndex) ListDivider()
        }
    }
}

/** List group for heterogeneous rows; place [ListDivider] between rows yourself. */
@Composable
fun GroupedSection(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().cardSurface().padding(horizontal = TripTheme.spacing.lg), content = content)
}

@Composable
fun ListDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, color = TripTheme.colors.outlineVariant)
}

private val SELECTED_RING = 2.dp
private val DASH = 6.dp
private val GAP = 4.dp

@TripPreviews
@Composable
private fun PanelsPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        Panel { Text("Thẻ") }
        HighlightPanel { Text("Thẻ nhấn") }
        SelectedPanel { Text("Thẻ đang chọn") }
        SoftPanel { Text("Muốn đi · 5 mục") }
        GroupedList(listOf("Ngôn ngữ", "Tiền tệ mặc định")) { ListRow(title = it) }
    }
}
