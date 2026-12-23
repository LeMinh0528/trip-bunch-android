package com.capybanana.tripbunch.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import com.capybanana.tripbunch.designsystem.theme.tripTween
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * Where a segmented control sits (DESIGN "Segmented"). design-01 draws the same surface-container-high track
 * everywhere; Band (root header) only makes it taller with 16/20 labels.
 */
enum class SegmentPlacement { Tray, Band, Card }

/**
 * TripBunch segmented control (not the M3 outlined one): pill track, the selected segment is a raised card-colour
 * thumb with bold primary text.
 * [small] = 36dp track (split methods). Colours animate 300ms standard easing, instant under reduced motion.
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placement: SegmentPlacement = SegmentPlacement.Tray,
    small: Boolean = false,
) {
    // Band = root header (color.rootHeader): taller 56 track, 16/20 semibold labels.
    val band = placement == SegmentPlacement.Band && !small
    val height = when {
        small -> TripComponents.Segmented.smallHeight
        band -> TripComponents.Segmented.bandHeight
        else -> TripComponents.Segmented.height
    }
    val inset = when {
        small -> TripComponents.Segmented.smallInset
        band -> TripComponents.Segmented.bandInset
        else -> TripComponents.Segmented.inset
    }
    val style = TripTheme.typography.labelLarge.let { if (band) it.copy(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold) else it }
    // 200% font (11-adapt §B): labels wrap to 2 lines and the track grows instead of cutting them.
    val largeFont = TripTheme.isLargeFont
    SegmentTrack(modifier.fillMaxWidth(), height = height, inset = inset, grow = largeFont) {
        options.forEachIndexed { index, option ->
            Segment(selected = index == selectedIndex, enabled = enabled, onClick = { onSelect(index) }, modifier = Modifier.weight(1f)) { tint ->
                Text(
                    option,
                    modifier = if (largeFont) Modifier.padding(vertical = LARGE_FONT_PAD_V) else Modifier,
                    style = style,
                    fontWeight = if (index == selectedIndex) FontWeight.Bold else null,
                    color = tint,
                    maxLines = if (largeFont) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

data class IconSegment(val icon: ImageVector, val label: String)

/** Icon-only segments (theme picker: system / light / dark): 40dp track, 36dp segments, 20dp glyphs. */
@Composable
fun IconSegmentedControl(
    options: List<IconSegment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentTrack(modifier, height = TripComponents.Segmented.iconTrack, inset = TripComponents.Segmented.smallInset) {
        options.forEachIndexed { index, option ->
            Segment(
                selected = index == selectedIndex,
                enabled = true,
                onClick = { onSelect(index) },
                modifier = Modifier.width(TripComponents.Segmented.iconSegment).semantics { contentDescription = option.label },
            ) { tint ->
                Icon(option.icon, contentDescription = null, tint = tint, modifier = Modifier.size(TripComponents.Segmented.icon))
            }
        }
    }
}

@Composable
private fun SegmentTrack(
    modifier: Modifier,
    height: Dp,
    inset: Dp,
    grow: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .then(if (grow) Modifier.heightIn(min = height).height(IntrinsicSize.Min) else Modifier.height(height))
            .clip(CircleShape)
            .background(TripTheme.colors.surfaceContainerHigh)
            .padding(inset)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(TripComponents.Segmented.gap),
        content = content,
    )
}

@Composable
private fun Segment(
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    content: @Composable (Color) -> Unit,
) {
    val colors = TripTheme.colors
    val container by animateColorAsState(if (selected) colors.surfaceContainerLowest else Color.Transparent, tripTween(TripTheme.motion.medium2), label = "segment")
    val tint by animateColorAsState(if (selected) colors.primary else colors.onSurfaceVariant, tripTween(TripTheme.motion.medium2), label = "segment-tint")
    Box(
        modifier
            .fillMaxHeight()
            .then(if (selected) Modifier.tripShadow(TripTheme.elevation.segment, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(container)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = TripTheme.spacing.sm),
        contentAlignment = Alignment.Center,
    ) { content(if (enabled) tint else tint.copy(alpha = TripTheme.stateLayer.disabledContent)) }
}

private val LARGE_FONT_PAD_V = 6.dp

@TripPreviews
@Composable
private fun SegmentedControlPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        SegmentedControl(listOf("Chi phí", "Chuyển tiền"), 0, {})
        SegmentedControl(listOf("Chia đều", "Một người", "Tuỳ chỉnh"), 2, {}, placement = SegmentPlacement.Card, small = true)
        Box(Modifier.background(TripTheme.colors.headerBand).padding(TripTheme.spacing.md)) {
            SegmentedControl(listOf("Tất cả", "Yêu thích", "Đã lưu trữ"), 1, {}, placement = SegmentPlacement.Band)
        }
        IconSegmentedControl(
            listOf(IconSegment(TripIcons.Smartphone, "Theo hệ thống"), IconSegment(TripIcons.Sun, "Sáng"), IconSegment(TripIcons.Moon, "Tối")),
            0,
            {},
        )
    }
}
