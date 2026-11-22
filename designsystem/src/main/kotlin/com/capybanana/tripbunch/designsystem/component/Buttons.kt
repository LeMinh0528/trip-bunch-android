package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Button roles from DESIGN.md: Primary (teal), Secondary (white + hairline), Ghost (teal mist), OnBrand (inside the band). */
enum class TripButtonStyle { Primary, Secondary, Ghost, OnBrand, Danger }

/** Regular: full-width actions (48dp). Small: inline actions in rows and top bars. */
enum class TripButtonSize { Regular, Small }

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
) {
    val colors = TripTheme.colors
    val (container, content) = when (style) {
        TripButtonStyle.Primary -> colors.primary to colors.onPrimary
        TripButtonStyle.Secondary -> colors.surface to colors.onSurface
        TripButtonStyle.Ghost -> colors.primaryContainer to colors.onPrimaryContainer
        TripButtonStyle.OnBrand -> colors.onPrimaryOverlay to colors.onPrimary
        TripButtonStyle.Danger -> colors.negative to colors.onPrimary
    }
    val small = size == TripButtonSize.Small
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = if (small) SMALL_HEIGHT else REGULAR_HEIGHT),
        shape = RoundedCornerShape(if (small) TripTheme.radius.icon else TripTheme.radius.md),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container.copy(alpha = DISABLED_ALPHA),
            disabledContentColor = content.copy(alpha = DISABLED_ALPHA),
        ),
        border = if (style == TripButtonStyle.Secondary) BorderStroke(1.dp, colors.outline) else null,
        contentPadding = if (small) {
            PaddingValues(horizontal = TripTheme.spacing.md, vertical = TripTheme.spacing.xs)
        } else {
            PaddingValues(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.md)
        },
        elevation = null,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            when {
                loading -> CircularProgressIndicator(Modifier.size(ICON_SIZE), color = content, strokeWidth = 2.dp)
                icon != null -> Icon(icon, contentDescription = null, modifier = Modifier.size(ICON_SIZE))
            }
            Text(
                text = text,
                style = if (small) TripTheme.typography.label else TripTheme.typography.bodyStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * "Tiếp tục với Google" (SCR-002, SCR-024 guest). White button with hairline.
 * TODO(setup): use the official Google "G" logo asset per Google sign-in branding guidelines.
 */
@Composable
fun GoogleSignInButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = REGULAR_HEIGHT),
        shape = RoundedCornerShape(TripTheme.radius.md),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = GoogleInk,
            disabledContainerColor = Color.White.copy(alpha = DISABLED_ALPHA),
            disabledContentColor = GoogleInk.copy(alpha = DISABLED_ALPHA),
        ),
        border = BorderStroke(1.dp, TripTheme.colors.outline),
        elevation = null,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(ICON_SIZE), color = GoogleInk, strokeWidth = 2.dp)
            } else {
                Text(GOOGLE_MARK, style = TripTheme.typography.title, color = GoogleBlue)
            }
            Text(text, style = TripTheme.typography.bodyStrong)
        }
    }
}

private val REGULAR_HEIGHT = 48.dp
private val SMALL_HEIGHT = 36.dp
private val ICON_SIZE = 18.dp
private const val DISABLED_ALPHA = 0.4f

// Google brand colours are fixed by Google, not by our tokens.
private val GoogleInk = Color(0xFF1F1F1F)
private val GoogleBlue = Color(0xFF4285F4)
private const val GOOGLE_MARK = "G"

@TripPreviews
@Composable
private fun ButtonsPreview() = TripPreview {
    Column(
        Modifier.padding(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        TripButton("Tạo trip", {}, icon = TripIcons.Plus)
        TripButton("Tham gia bằng mã QR", {}, style = TripButtonStyle.Ghost)
        TripButton("Xuất PDF", {}, style = TripButtonStyle.Secondary, loading = true)
        TripButton("Duyệt", {}, size = TripButtonSize.Small)
        TripButton("Tiếp tục", {}, enabled = false)
        GoogleSignInButton("Tiếp tục với Google", {})
    }
}
