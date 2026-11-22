package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Filter chip: white pill with hairline; selected = teal fill, white bold text.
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
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        label = { Text(text, style = if (selected) TripTheme.typography.label else TripTheme.typography.caption, maxLines = 1) },
        leadingIcon = leadingIcon?.let { icon -> @Composable { Icon(icon, contentDescription = null, modifier = Modifier.size(CHIP_ICON)) } },
        trailingIcon = trailingIcon?.let { icon -> @Composable { Icon(icon, contentDescription = null, modifier = Modifier.size(CHIP_ICON)) } },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surface,
            labelColor = colors.onSurface,
            iconColor = colors.onSurfaceMuted,
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary,
            selectedLeadingIconColor = colors.onPrimary,
            selectedTrailingIconColor = colors.onPrimary,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.outline,
            selectedBorderColor = colors.primary,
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

private val CHIP_ICON = 16.dp


@TripPreviews
@Composable
private fun ChipsPreview() = TripPreview {
    ChipRow {
        TripFilterChip("Danh mục", selected = false, onClick = {}, trailingIcon = TripIcons.ChevronDown)
        TripFilterChip("Đồ ăn", selected = true, onClick = {}, trailingIcon = TripIcons.Close)
        TripFilterChip("Có tôi", selected = false, onClick = {})
    }
}
