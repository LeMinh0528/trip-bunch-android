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

/**
 * True inside sheets and dialogs: cards there drop their outline ring. Provided by [TripBottomSheet],
 * [FullScreenSheet] and [TripDialog].
 */
val LocalFlatCards = staticCompositionLocalOf { false }

/** Provides [LocalFlatCards] = true for [content]. */
@Composable
fun FlatCards(content: @Composable () -> Unit) = CompositionLocalProvider(LocalFlatCards provides true, content = content)

/**
 * Card shell shared by panels and grouped lists (design-01): card colour, radius 16, no shadow, a 1dp outline-variant
 * inner ring ([outline]; none in sheets / dialogs or when [border] replaces it), [shape] clip and optional click.
 * Coloured shells (primary, balance, ticket) pass `outline = false`.
 */
@Composable
fun Modifier.cardSurface(
    shape: Shape = RoundedCornerShape(TripTheme.radius.card),
    color: Color = TripTheme.colors.card,
    border: BorderStroke? = null,
    outline: Boolean = true,
    onClick: (() -> Unit)? = null,
): Modifier {
    val stroke = border ?: BorderStroke(1.dp, TripTheme.colors.outlineVariant).takeIf { outline && !LocalFlatCards.current }
    return this
        .clip(shape)
        .background(color)
        .then(if (stroke != null) Modifier.border(stroke, shape) else Modifier)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
}

/** Filled card (card colour, 16dp corners and padding, outline ring). Clickable when [onClick] is set. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    border: BorderStroke? = null,
    color: Color = TripTheme.colors.card,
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
    val radius = TripTheme.radius.card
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
            .cardSurface(color = Color.Transparent, outline = false, onClick = onClick)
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
