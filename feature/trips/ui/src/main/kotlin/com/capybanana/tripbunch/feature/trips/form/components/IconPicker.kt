package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripIconGroup
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.glyph
import com.capybanana.tripbunch.designsystem.theme.labelRes

/** First 8 icons (the selected one first) plus a grid cell that opens [IconPickerSheet]. */
@Composable
internal fun IconPickerRow(selected: TripIcon, onSelect: (TripIcon) -> Unit, onSeeAll: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    val icons = (listOf(selected) + TripIcon.entries.filter { it != selected }).take(ROW_ICONS)
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        icons.forEach { icon ->
            IconCell(icon, icon == selected, enabled, { onSelect(icon) }, Modifier.weight(1f))
        }
        val seeAll = stringResource(R.string.gap_trf_icon_all)
        Box(
            Modifier
                .weight(1f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(TripTheme.radius.icon))
                .border(1.dp, TripTheme.colors.outline, RoundedCornerShape(TripTheme.radius.icon))
                .selectable(selected = false, enabled = enabled, role = Role.Button, onClick = onSeeAll)
                .semantics { contentDescription = seeAll },
            contentAlignment = Alignment.Center,
        ) {
            Icon(TripIcons.Grid, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
        }
    }
}

@Composable
private fun IconCell(icon: TripIcon, selected: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val label = stringResource(icon.labelRes())
    val shape = RoundedCornerShape(TripTheme.radius.icon)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(if (selected) TripTheme.colors.surface else TripTheme.colors.primaryContainer)
            .border(if (selected) 2.dp else 0.dp, if (selected) TripTheme.colors.primary else TripTheme.colors.primaryContainer, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(icon.glyph(), fontSize = 18.sp)
    }
}

/** Full-screen picker: 40 icons in 4 groups; tap = select and close. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IconPickerSheet(selected: TripIcon, onSelect: (TripIcon) -> Unit, onDismiss: () -> Unit) {
    FullScreenSheet(title = stringResource(R.string.gap_trf_icon_sheet_title), onClose = onDismiss) {
        TripIconGroup.entries.forEach { group ->
            SectionHeader(stringResource(group.labelRes()))
            FlowRow(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
                maxItemsInEachRow = PER_ROW,
            ) {
                TripIcon.entries.filter { it.group == group }.forEach { icon ->
                    LabeledIconCell(icon, icon == selected) { onSelect(icon) }
                }
            }
        }
    }
}

@Composable
private fun LabeledIconCell(icon: TripIcon, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(TripTheme.radius.md)
    Column(
        Modifier
            .width(CELL_WIDTH)
            .clip(shape)
            .background(if (selected) TripTheme.colors.primaryContainer else TripTheme.colors.surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) TripTheme.colors.primary else TripTheme.colors.outline, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = TripTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(icon.glyph(), fontSize = 24.sp)
        Text(
            stringResource(icon.labelRes()),
            style = TripTheme.typography.micro,
            color = TripTheme.colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

private const val ROW_ICONS = 8
private const val PER_ROW = 4
private val CELL_WIDTH = 76.dp

@TripPreviews
@Composable
private fun IconPickerRowPreview() = TripPreview {
    IconPickerRow(TripIcon.BEACH, {}, {}, enabled = true, modifier = Modifier.padding(TripTheme.spacing.lg))
}
