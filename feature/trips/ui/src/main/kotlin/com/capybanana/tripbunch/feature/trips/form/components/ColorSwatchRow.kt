package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.color
import com.capybanana.tripbunch.designsystem.theme.labelRes

/** 20 trip colours on one horizontal row; opens scrolled to the selected colour (wireframe 03). */
@Composable
internal fun ColorSwatchRow(selected: TripColor, onSelect: (TripColor) -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selected.ordinal - 2).coerceAtLeast(0))
    LazyRow(
        modifier.selectableGroup(),
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        contentPadding = PaddingValues(vertical = TripTheme.spacing.xs),
    ) {
        itemsIndexed(TripColor.entries, key = { _, c -> c.key }) { _, color ->
            val isSelected = color == selected
            val label = stringResource(color.labelRes())
            Box(
                Modifier
                    .size(SWATCH)
                    .clip(CircleShape)
                    .background(color.color())
                    .border(if (isSelected) 3.dp else 0.dp, if (isSelected) TripTheme.colors.onSurface else Color.Transparent, CircleShape)
                    .selectable(selected = isSelected, enabled = enabled, role = Role.RadioButton, onClick = { onSelect(color) })
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) Icon(TripIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private val SWATCH = 36.dp

@TripPreviews
@Composable
private fun ColorSwatchRowPreview() = TripPreview {
    ColorSwatchRow(TripColor.BLUE, {}, enabled = true, modifier = Modifier.padding(TripTheme.spacing.lg))
}
