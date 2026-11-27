package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Filter chip (wireframe `.chip`, design decision 2026-11-23): 32dp pill, outline-variant border, Label Large
 * on-surface-variant; selected = solid primary, on-primary label, no border, 18dp ✓ in front.
 * [trailingIcon]: ChevronDown for "opens a picker", Close for "clear this filter".
 */
@Composable
fun TripFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null,
    leadingIcon: ImageVector? = null,
) {
    val colors = TripTheme.colors
    val leading = if (selected) TripIcons.Check else leadingIcon
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = TripTheme.sizes.chip),
        label = { Text(text, style = TripTheme.typography.labelLarge, maxLines = 1) },
        leadingIcon = leading?.let { icon -> @Composable { Icon(icon, contentDescription = null, modifier = Modifier.size(CHECK_ICON)) } },
        trailingIcon = trailingIcon?.let { icon -> @Composable { Icon(icon, contentDescription = null, modifier = Modifier.size(CHECK_ICON)) } },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            labelColor = colors.onSurfaceVariant,
            iconColor = colors.onSurfaceVariant,
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary,
            selectedLeadingIconColor = colors.onPrimary,
            selectedTrailingIconColor = colors.onPrimary,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.outlineVariant,
            selectedBorderColor = Color.Transparent,
        ),
    )
}

/** Horizontally scrolling row of chips. */
@Composable
fun ChipRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        content = content,
    )
}

private val CHECK_ICON = 18.dp


@TripPreviews
@Composable
private fun ChipsPreview() = TripPreview {
    ChipRow {
        TripFilterChip("Danh mục", selected = false, onClick = {}, trailingIcon = TripIcons.ChevronDown)
        TripFilterChip("Đồ ăn", selected = true, onClick = {}, trailingIcon = TripIcons.Close)
        TripFilterChip("Có tôi", selected = false, onClick = {})
    }
}
