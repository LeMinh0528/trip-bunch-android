package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Menu ⋯ (DESIGN "Menu ⋯", TripBunch card, not the M3 menu): white, 20dp corners, 6dp padding, min 232dp wide,
 * deep teal-tinted shadow. Fill it with [TripMenuItem]s.
 */
@Composable
fun TripMenu(expanded: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(TripTheme.radius.menu)
    // The M3 popup surface is transparent; the card + elevation.menu are drawn inside it with room around
    // so the two-layer shadow is not clipped.
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier
            .padding(start = SHADOW_SIDE, end = SHADOW_SIDE, bottom = SHADOW_BELOW)
            .tripShadow(TripTheme.elevation.menu, shape)
            .clip(shape)
            .background(TripTheme.colors.overlay)
            .widthIn(min = TripComponents.Menu.minWidth)
            .padding(horizontal = TripComponents.Menu.padding),
        shape = RectangleShape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        content = content,
    )
}

/** Menu item: 52dp, 14dp corners, 34dp secondary-container icon disc (20dp glyph), Label Large; [danger] = error. */
@Composable
fun TripMenuItem(icon: ImageVector, text: String, onClick: () -> Unit, modifier: Modifier = Modifier, danger: Boolean = false) {
    val colors = TripTheme.colors
    Row(
        // Full menu width: the whole row is the touch target, not just the label (the popup column is IntrinsicSize.Max).
        modifier
            .fillMaxWidth()
            .heightIn(min = TripComponents.Menu.itemHeight)
            .padding(vertical = TripComponents.Menu.itemGap / 2)
            .clip(RoundedCornerShape(TripTheme.radius.menuItem))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = TripComponents.Menu.itemPaddingH),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        Box(
            Modifier.size(TripComponents.Menu.iconDisc).clip(CircleShape).background(if (danger) colors.errorContainer else colors.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (danger) colors.error else colors.onSecondaryContainer, modifier = Modifier.size(TripComponents.Menu.icon))
        }
        Text(text, style = TripTheme.typography.labelLarge, color = if (danger) colors.error else colors.onSurface, maxLines = 1)
    }
}

/** Line between menu groups (wireframe `.menu.pop > hr`): outline variant, 6dp above / below, 10dp in from the sides. */
@Composable
fun TripMenuDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier.padding(horizontal = TripComponents.Menu.itemPaddingH, vertical = 6.dp), color = TripTheme.colors.outlineVariant)
}

// ponytail: fixed room for elevation.menu (16dp y, 36dp blur) inside the transparent popup; the faint tail beyond is
// cut. The side room also keeps the card 12dp in from its anchor's edge (≈ the 16dp screen margin for ⋯ menus).
private val SHADOW_SIDE = 12.dp
private val SHADOW_BELOW = 40.dp

@TripPreviews
@Composable
private fun MenuPreview() = TripPreview {
    androidx.compose.foundation.layout.Column(Modifier.padding(TripTheme.spacing.lg)) {
        TripMenuItem(TripIcons.UserPlus, "Mời bạn bè", {})
        TripMenuDivider()
        TripMenuItem(TripIcons.Settings, "Cài đặt chuyến đi", {})
        TripMenuItem(TripIcons.History, "Lịch sử", {})
        TripMenuItem(TripIcons.Delete, "Xoá", {}, danger = true)
    }
}
