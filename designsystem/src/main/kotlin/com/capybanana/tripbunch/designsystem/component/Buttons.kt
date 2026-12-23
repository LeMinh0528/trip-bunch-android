package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * M3 pill buttons (DESIGN "Buttons"): Primary = filled, Ghost = tonal (secondary container), Secondary = outlined,
 * Text = text button, OnBrand = white pill inside the header band, Danger = filled error.
 */
enum class TripButtonStyle { Primary, Secondary, Ghost, Text, OnBrand, Danger }

/** Regular 40dp; Small = extra small 32dp (rows, app bar); Medium = 56dp in a footer. */
enum class TripButtonSize { Regular, Small, Medium }

/** Wireframe `.foot .btn`: every button inside a [FooterBar] is Medium (56dp, Title Medium) unless it asks for Small. */
internal val LocalInFooter = staticCompositionLocalOf { false }

@Composable
fun TripButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TripButtonStyle = TripButtonStyle.Primary,
    size: TripButtonSize = TripButtonSize.Regular,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false, // wireframe `.foot.pair .btn`: two side by side, 12dp sides, one line
) {
    val colors = TripTheme.colors
    val (container, content) = when (style) {
        TripButtonStyle.Primary -> colors.primary to colors.onPrimary
        TripButtonStyle.Secondary -> Color.Transparent to colors.primary // wireframe `.btn`: outlined, primary label
        TripButtonStyle.Ghost -> colors.secondaryContainer to colors.onSecondaryContainer
        TripButtonStyle.Text -> Color.Transparent to colors.primary
        TripButtonStyle.OnBrand -> colors.surfaceContainerLowest to colors.primary
        TripButtonStyle.Danger -> colors.error to colors.onError
    }
    val sizes = TripTheme.sizes
    val spacing = TripTheme.spacing
    val size = if (size == TripButtonSize.Regular && LocalInFooter.current) TripButtonSize.Medium else size
    val (height, iconSize) = when (size) {
        TripButtonSize.Regular -> sizes.button to BUTTON_ICON
        TripButtonSize.Small -> sizes.buttonExtraSmall to BUTTON_ICON
        TripButtonSize.Medium -> sizes.buttonMedium to sizes.icon
    }
    val horizontal = when {
        compact || style == TripButtonStyle.Text || size == TripButtonSize.Small -> spacing.md
        else -> spacing.xl
    }
    val leadingPad = if (icon != null || loading) horizontal - spacing.sm else horizontal
    val vertical = if (size == TripButtonSize.Small) spacing.xs else spacing.sm
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = height),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = if (container == Color.Transparent) container else colors.onSurface.copy(alpha = TripTheme.stateLayer.disabledContainer),
            disabledContentColor = colors.onSurface.copy(alpha = TripTheme.stateLayer.disabledContent),
        ),
        border = if (style == TripButtonStyle.Secondary) BorderStroke(1.dp, colors.outlineVariant) else null,
        contentPadding = PaddingValues(start = leadingPad.coerceAtLeast(spacing.md), end = horizontal, top = vertical, bottom = vertical),
        elevation = null,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            when {
                loading -> CircularProgressIndicator(Modifier.size(iconSize), color = content, strokeWidth = 2.dp)
                icon != null -> Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize))
            }
            Text(
                text = text,
                style = if (size == TripButtonSize.Medium) TripTheme.typography.titleMedium else TripTheme.typography.labelLarge,
                maxLines = if (size == TripButtonSize.Medium && !compact) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * "Tiếp tục với Google" (SCR-002, SCR-024 guest): white pill, outline border, official 4-colour "G" (Google
 * branding guidelines; the logo colours are Google's, not our tokens).
 */
@Composable
fun GoogleSignInButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = if (LocalInFooter.current) TripTheme.sizes.buttonMedium else TripTheme.sizes.button,
) {
    val colors = TripTheme.colors
    val large = height >= TripTheme.sizes.buttonMedium
    val container = if (colors.isDark) GOOGLE_DARK_FILL else colors.surfaceContainerLowest
    val content = if (colors.isDark) GOOGLE_DARK_TEXT else colors.onSurface
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = height),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = content.copy(alpha = TripTheme.stateLayer.disabledContainer),
            disabledContentColor = content.copy(alpha = TripTheme.stateLayer.disabledContent),
        ),
        border = BorderStroke(1.dp, if (colors.isDark) GOOGLE_DARK_STROKE else colors.outline),
        elevation = null,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(GOOGLE_LOGO), color = colors.primary, strokeWidth = 2.dp)
            } else {
                Icon(painterResource(R.drawable.ic_google_logo), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(GOOGLE_LOGO))
            }
            Text(text, style = if (large) TripTheme.typography.titleMedium else TripTheme.typography.labelLarge)
        }
    }
}

private val BUTTON_ICON = 18.dp
private val GOOGLE_LOGO = 20.dp

// Google's own dark button (branding guidelines; tokens.json onboarding.derived.googleButtonDark), like the logo colours.
private val GOOGLE_DARK_FILL = Color(0xFF131314)
private val GOOGLE_DARK_STROKE = Color(0xFF8E918F)
private val GOOGLE_DARK_TEXT = Color(0xFFE3E3E3)

@TripPreviews
@Composable
private fun ButtonsPreview() = TripPreview {
    Column(
        Modifier.padding(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        TripButton("Tạo chuyến đi", {}, icon = TripIcons.Plus)
        TripButton("Tham gia bằng mã QR", {}, style = TripButtonStyle.Ghost)
        TripButton("Xuất PDF", {}, style = TripButtonStyle.Secondary, loading = true)
        TripButton("Xem tất cả", {}, style = TripButtonStyle.Text)
        TripButton("Duyệt", {}, size = TripButtonSize.Small)
        TripButton("Lưu", {}, size = TripButtonSize.Medium, modifier = Modifier.padding(top = TripTheme.spacing.sm))
        TripButton("Tiếp tục", {}, enabled = false)
        GoogleSignInButton("Tiếp tục với Google", {})
    }
}

/**
 * Action buttons on one line (the primary action last, on the right). [equal] = same width each (dialogs); otherwise
 * the leading buttons hug their label and the last one takes the rest (prompt card "Để sau" + action). When a label
 * would not fit (200% font, long English) they stack full width with the primary on top (DESIGN "Cỡ chữ lớn 200%").
 */
@Composable
fun AdaptiveButtonRow(modifier: Modifier = Modifier, gap: Dp = TripTheme.spacing.sm, equal: Boolean = true, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val width = constraints.maxWidth
        val count = measurables.size
        val free = width - gapPx * (count - 1)
        val wants = measurables.map { it.maxIntrinsicWidth(constraints.maxHeight) }
        val widths = if (equal) List(count) { free / count } else wants.dropLast(1) + (free - wants.dropLast(1).sum())
        if (wants.indices.all { wants[it] <= widths[it] }) {
            val placeables = measurables.mapIndexed { i, m -> m.measure(Constraints(minWidth = widths[i], maxWidth = widths[i])) }
            val height = placeables.maxOf { it.height }
            layout(width, height) {
                var x = 0
                placeables.forEach { it.placeRelative(x, (height - it.height) / 2); x += it.width + gapPx }
            }
        } else {
            val placeables = measurables.reversed().map { it.measure(Constraints(minWidth = width, maxWidth = width)) }
            layout(width, placeables.sumOf { it.height } + gapPx * (count - 1)) {
                var y = 0
                placeables.forEach { it.placeRelative(0, y); y += it.height + gapPx }
            }
        }
    }
}
