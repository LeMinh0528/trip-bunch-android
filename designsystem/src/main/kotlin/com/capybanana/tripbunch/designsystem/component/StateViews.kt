package com.capybanana.tripbunch.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripHue
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Button of an empty / error state. */
data class StateAction(val text: String, val onClick: () -> Unit, val icon: ImageVector? = null)

/**
 * Hand-drawn illustration (docs/design-system/illustrations → res/drawable/illo_*.xml, tools/svg_to_vector.py) in
 * its 136×116 frame, [scale]d (members empty state: 0.7). Decorative.
 */
@Composable
fun StateIllustration(@DrawableRes illustration: Int, modifier: Modifier = Modifier, scale: Float = 1f) {
    Image(
        painterResource(illustration),
        contentDescription = null,
        modifier = if (illustration in WIDE_SCENES) {
            modifier.size(224.dp * scale, 132.dp * scale)
        } else {
            modifier.size(TripComponents.Illustration.frameWidth * scale, TripComponents.Illustration.frameHeight * scale)
        },
    )
}

/** Wide designer scenes (2026-12-23/24: itinerary, wishlist, no dates, expenses, paste link, chat, camera denied, request declined, link expired, members, chat error): 588×348 art in a 224×132 frame (2026-12-24 ×1.14, was 196×116) so it is not squeezed and reads at a glance. */
private val WIDE_SCENES = setOf(
    R.drawable.illo_empty_itinerary, R.drawable.illo_empty_favorites, R.drawable.illo_empty_no_dates,
    R.drawable.illo_empty_expenses, R.drawable.illo_paste_link, R.drawable.illo_empty_chat, R.drawable.illo_camera_denied,
    R.drawable.illo_request_declined, R.drawable.illo_link_expired, R.drawable.illo_empty_members,
    R.drawable.illo_chat_error,
)

/**
 * Arrangement for a filled Column / LazyColumn whose last child is an [EmptyState]: children stack [space] apart from
 * the top and the last one is centred in the height left under them (stacks normally when it does not fit). The
 * container must be at least viewport tall (`fillMaxSize`, or `heightIn(min = maxHeight)` inside `verticalScroll`).
 */
fun spacedByCentringLast(space: Dp): Arrangement.Vertical = object : Arrangement.Vertical {
    override val spacing = space

    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        val gap = space.roundToPx()
        var y = 0
        sizes.forEachIndexed { i, size ->
            outPositions[i] = if (i == sizes.lastIndex) y + ((totalSize - y - size) / 2).coerceAtLeast(0) else y
            y += size + gap
        }
    }
}

/** Empty state: illustration, title, body, up to two actions (filled + tonal). */
@Composable
fun EmptyState(
    @DrawableRes illustration: Int,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    illustrationScale: Float = 1f,
    primaryAction: StateAction? = null,
    secondaryAction: StateAction? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        StateIllustration(illustration, scale = illustrationScale)
        // Wireframe `.empty`: title `.b` 14/500, body `.m` 12/16.
        Text(
            title,
            style = TripTheme.typography.titleSmall,
            color = TripTheme.colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        body?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant, textAlign = TextAlign.Center) }
        primaryAction?.let { TripButton(it.text, it.onClick, icon = it.icon) }
        secondaryAction?.let { TripButton(it.text, it.onClick, icon = it.icon, style = TripButtonStyle.Ghost) }
    }
}

/**
 * Empty card (Thống kê, DESIGN "thẻ trống"): one row on the [hue] at 38% over the card (dark 30%), 1.5dp dashed
 * border in the hue ink at 30% (dark 22%), no shadow; the 60×56 mini [illustration] (illo_stats_empty_*_mini) and a
 * single 15/21 600 sentence. No button.
 */
@Composable
fun EmptyCard(text: String, @DrawableRes illustration: Int, hue: TripHue, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    val radius = TripTheme.radius.md
    val ink = hue.content
    val wash = if (colors.isDark) TripComponents.EmptyCard.washDark else TripComponents.EmptyCard.wash
    val borderAlpha = if (colors.isDark) TripComponents.EmptyCard.borderAlphaDark else TripComponents.EmptyCard.borderAlpha
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(hue.container.copy(alpha = wash).compositeOver(colors.card))
            .drawBehind {
                drawRoundRect(
                    color = ink.copy(alpha = borderAlpha),
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(
                        width = TripComponents.EmptyCard.border.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(TripComponents.EmptyCard.dash.toPx(), TripComponents.EmptyCard.dashGap.toPx())),
                    ),
                )
            }
            .padding(TripTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.lg),
    ) {
        Image(
            painterResource(illustration),
            contentDescription = null,
            modifier = Modifier.size(TripComponents.EmptyCard.miniWidth, TripComponents.EmptyCard.miniHeight),
        )
        Text(
            text,
            style = TripTheme.typography.emptyCardText,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

/** E7 full-screen error: nothing to show. [onRetry] null when retrying cannot help (deleted, no access). */
@Composable
fun ErrorState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    @DrawableRes illustration: Int = R.drawable.illo_load_error,
    onRetry: (() -> Unit)? = null,
    secondaryAction: StateAction? = null,
) {
    // E7 is a whole-screen state: centred in the space it gets (wireframe `.empty` flex: 1). In a scrolling parent
    // the height is unbounded and this is a plain column.
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        EmptyState(
            illustration = illustration,
            title = title,
            body = body,
            primaryAction = onRetry?.let { StateAction(stringResource(R.string.action_retry), it, TripIcons.Retry) },
            secondaryAction = secondaryAction,
        )
    }
}

/** First-load spinner, centred in the available space. */
@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(TripTheme.spacing.xl), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = TripTheme.colors.primary)
    }
}

/** Grey placeholder bar while a value is loading (wireframe ".ph"). */
@Composable
fun SkeletonBlock(width: Dp, height: Dp = 12.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(TripTheme.radius.sm))
            .background(TripTheme.colors.outlineVariant)
            .clearAndSetSemantics { },
    )
}


@TripPreviews
@Composable
private fun StateViewsPreview() = TripPreview {
    Column {
        EmptyState(
            illustration = R.drawable.illo_empty_trips,
            title = "Chưa có chuyến đi nào",
            body = "Tạo chuyến đi đầu tiên rồi mời bạn bè tham gia bằng link hoặc mã QR",
            primaryAction = StateAction("Tạo trip", {}, TripIcons.Plus),
            secondaryAction = StateAction("Tham gia bằng mã QR", {}, TripIcons.ScanQr),
        )
        ErrorState("Không tải được chuyến đi", "Chuyến đi này chưa có trên máy và đang không có mạng.", onRetry = {})
        EmptyCard("Chưa có khoản chi nào trong kỳ này", R.drawable.illo_stats_empty_expenses_mini, TripTheme.hues.coral, Modifier.padding(TripTheme.spacing.lg))
        SkeletonBlock(width = 120.dp)
    }
}
