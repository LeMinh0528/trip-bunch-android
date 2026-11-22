package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Hairline track with a white thumb (Theo ngày / Toàn chuyến, Chi phí / Chuyển tiền, Chia đều / Một người / Tuỳ chỉnh). */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    SegmentTrack(modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            Segment(selected = index == selectedIndex, enabled = enabled, onClick = { onSelect(index) }, modifier = Modifier.weight(1f)) {
                Text(
                    option,
                    style = TripTheme.typography.label,
                    color = if (index == selectedIndex) TripTheme.colors.onPrimaryContainer else TripTheme.colors.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

data class IconSegment(val icon: ImageVector, val label: String)

/** Compact icon-only segments (theme picker: system / light / dark). Screen readers read [IconSegment.label]. */
@Composable
fun IconSegmentedControl(options: List<IconSegment>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    SegmentTrack(modifier) {
        options.forEachIndexed { index, option ->
            Segment(
                selected = index == selectedIndex,
                enabled = true,
                onClick = { onSelect(index) },
                modifier = Modifier.widthIn(min = 44.dp).semantics { contentDescription = option.label },
            ) {
                Icon(
                    option.icon,
                    contentDescription = null,
                    tint = if (index == selectedIndex) TripTheme.colors.onPrimaryContainer else TripTheme.colors.onSurfaceMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun SegmentTrack(modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(TripTheme.radius.md))
            .background(TripTheme.colors.outline)
            .padding(INSET)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(INSET),
        content = content,
    )
}

@Composable
private fun Segment(selected: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(TripTheme.radius.sm)
    Box(
        modifier
            .heightIn(min = HEIGHT)
            .then(if (selected) Modifier.shadow(1.dp, shape) else Modifier)
            .clip(shape)
            .background(if (selected) TripTheme.colors.surface else Color.Transparent)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = TripTheme.spacing.sm),
        contentAlignment = Alignment.Center,
    ) { content() }
}

private val INSET = 3.dp
private val HEIGHT = 36.dp

@TripPreviews
@Composable
private fun SegmentedControlPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        SegmentedControl(listOf("Chia đều", "Một người", "Tuỳ chỉnh"), 0, {})
        IconSegmentedControl(
            listOf(IconSegment(TripIcons.Smartphone, "Theo hệ thống"), IconSegment(TripIcons.Sun, "Sáng"), IconSegment(TripIcons.Moon, "Tối")),
            0,
            {},
        )
    }
}
