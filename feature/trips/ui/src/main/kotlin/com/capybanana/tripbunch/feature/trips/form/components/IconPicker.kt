package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripIconGroup
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.containerColor
import com.capybanana.tripbunch.designsystem.theme.glyphColor
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.icon.symbol
import com.capybanana.tripbunch.designsystem.component.TripThumb
import com.capybanana.tripbunch.designsystem.component.TripThumbSize
import com.capybanana.tripbunch.designsystem.theme.labelRes

/** First 8 icons (the selected one first) plus a grid cell that opens [IconPickerSheet]. */
@Composable
internal fun IconPickerRow(selected: TripIcon, color: TripColor, onSelect: (TripIcon) -> Unit, onSeeAll: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    val icons = (listOf(selected) + TripIcon.entries.filter { it != selected }).take(ROW_ICONS)
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        icons.forEach { icon ->
            IconCell(icon, color, icon == selected, enabled, { onSelect(icon) }, Modifier.weight(1f))
        }
        val seeAll = stringResource(R.string.trf_icon_see_all)
        Box(
            Modifier
                .weight(1f)
                .height(ROW_CELL_HEIGHT)
                .clip(CircleShape)
                .background(TripTheme.colors.surfaceContainerLowest)
                .border(1.dp, TripTheme.colors.outlineVariant, CircleShape)
                .selectable(selected = false, enabled = enabled, role = Role.Button, onClick = onSeeAll)
                .semantics { contentDescription = seeAll },
            contentAlignment = Alignment.Center,
        ) {
            Icon(TripIcons.Grid, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun IconCell(icon: TripIcon, color: TripColor, selected: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val label = stringResource(icon.labelRes())
    // hifi `.ic.tic.sm`: 9 equal trip-colour tiles 30dp tall, 10dp corners, 18dp glyph; selected = 2dp primary ring.
    val shape = RoundedCornerShape(TripTheme.radius.tripIconForm)
    Box(
        modifier
            .height(TripComponents.TripIcon.formTileHeight)
            .clip(shape)
            .background(color.containerColor())
            .border(2.dp, if (selected) TripTheme.colors.primary else Color.Transparent, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon.symbol(), contentDescription = null, tint = color.glyphColor(), modifier = Modifier.size(TripComponents.TripIcon.formTileGlyph))
    }
}

private val ROW_CELL_HEIGHT = TripComponents.TripIcon.formTileHeight

/** Full-screen picker: 40 icons in 4 groups; tap = select and close. */
@Composable
internal fun IconPickerSheet(selected: TripIcon, color: TripColor, onSelect: (TripIcon) -> Unit, onDismiss: () -> Unit) {
    FullScreenSheet(title = stringResource(R.string.trf_icon_sheet_title), onClose = onDismiss) {
        TripIconGroup.entries.forEach { group ->
            SectionHeader(stringResource(group.labelRes()))
            // Wireframe `.pick`: 4 equal columns, 8dp gaps.
            Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                TripIcon.entries.filter { it.group == group }.chunked(PER_ROW).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                        row.forEach { icon -> LabeledIconCell(icon, color, icon == selected, Modifier.weight(1f)) { onSelect(icon) } }
                        repeat(PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledIconCell(icon: TripIcon, color: TripColor, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    // `.pick > span`: surface ground, 16dp corners, 10/8 padding, 40dp trip icon tile, 11/500 muted label;
    // selected = secondary container + 2dp primary ring, label on-primary-container, tile ringed in the card colour.
    val shape = RoundedCornerShape(TripTheme.radius.lg)
    Column(
        modifier
            .clip(shape)
            .background(if (selected) TripTheme.colors.secondaryContainer else TripTheme.colors.surface)
            .border(2.dp, if (selected) TripTheme.colors.primary else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(top = 10.dp, bottom = TripTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
    ) {
        TripThumb(
            icon,
            color,
            Modifier.border(2.dp, if (selected) TripTheme.colors.card else Color.Transparent, RoundedCornerShape(TripTheme.radius.tripIcon)),
            TripThumbSize.Picker,
            label = null,
        )
        Text(
            stringResource(icon.labelRes()),
            style = TripTheme.typography.labelSmall,
            color = if (selected) TripTheme.colors.onPrimaryContainer else TripTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

private const val ROW_ICONS = 8
private const val PER_ROW = 4

@TripPreviews
@Composable
private fun IconPickerRowPreview() = TripPreview {
    IconPickerRow(TripIcon.BEACH, TripColor.BLUE, {}, {}, enabled = true, modifier = Modifier.padding(TripTheme.spacing.lg))
}
