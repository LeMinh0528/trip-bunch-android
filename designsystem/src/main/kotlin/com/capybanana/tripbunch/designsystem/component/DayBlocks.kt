package com.capybanana.tripbunch.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.isReducedMotion
import com.capybanana.tripbunch.designsystem.theme.tripFade
import com.capybanana.tripbunch.designsystem.theme.tripTween
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/** One day chip: bold [label] ("Ngày 1") + [detail] ("T7 12/12"). */
data class DayChip(val label: String, val detail: String)

/**
 * Day chips of the itinerary (DESIGN "Chip ngày"): 36dp pills, surface container high, 13sp on-surface-variant with
 * a 600 date; selected = primary. Scrolls horizontally, bleeding to the right edge with a 40dp fade.
 */
@Composable
fun DayChipRow(chips: List<DayChip>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    val scroll = rememberScrollState()
    // Chip bounds (start x, width) in the scrolling row, to bring the tapped chip to the middle (medium2 standard).
    val bounds = remember { mutableStateMapOf<Int, Pair<Int, Int>>() }
    var viewport by remember { mutableIntStateOf(0) }
    val spec = tripTween<Float>(TripTheme.motion.medium2)
    LaunchedEffect(selectedIndex, viewport) {
        val (x, w) = bounds[selectedIndex] ?: return@LaunchedEffect
        scroll.animateScrollTo((x + w / 2 - viewport / 2).coerceIn(0, scroll.maxValue), spec)
    }
    Row(
        modifier
            .fillMaxWidth()
            .onSizeChanged { viewport = it.width }
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val fade = TripComponents.DayChip.edgeFade.toPx()
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fade, endX = size.width),
                    blendMode = BlendMode.DstIn,
                )
            }
            .horizontalScroll(scroll)
            .padding(end = TripComponents.DayChip.edgeFade)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        chips.forEachIndexed { index, chip ->
            val selected = index == selectedIndex
            val ink = if (selected) colors.onPrimary.copy(alpha = TripComponents.DayChip.selectedPrefixAlpha) else colors.onSurfaceVariant
            Row(
                Modifier
                    .onPlaced { bounds[index] = it.positionInParent().x.toInt() to it.size.width }
                    .heightIn(min = TripComponents.DayChip.height)
                    .clip(CircleShape)
                    .background(if (selected) colors.primary else colors.surfaceContainerHigh)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(horizontal = TripComponents.DayChip.paddingH),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = if (selected) colors.onPrimary else colors.onSurface)) { append(chip.label) }
                        append(' ')
                        append(chip.detail)
                    },
                    style = TripTheme.typography.bodyMedium.copy(fontSize = TripComponents.DayChip.textSize, lineHeight = TripComponents.DayChip.textLine),
                    color = ink,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Collapsible day block (DESIGN "Khối theo ngày"): white 16dp block with the card shadow; tappable header
 * ("Ngày n" 18/24 bold + a 22dp primary chevron that turns 180° when open, [subtitle] 12/16 one line, bold
 * [total] on the right). Open = secondary-container header and [content] rows below.
 */
@Composable
fun DayBlock(
    title: String,
    subtitle: String,
    total: String?,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = TripTheme.colors
    val motion = TripTheme.motion
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, tripTween(motion.medium1), label = "day-chevron")
    val header by animateColorAsState(if (expanded) colors.secondaryContainer else colors.surfaceContainerLowest, tripFade(motion.short4), label = "day-header")
    val reduced = isReducedMotion()
    Column(modifier.fillMaxWidth().cardSurface(shape = RoundedCornerShape(TripTheme.radius.dayBlock))) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(header)
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = TripTheme.spacing.lg, vertical = TripComponents.DayBlock.headerPaddingV),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = TripTheme.typography.titleSheet.copy(fontWeight = FontWeight.Bold, lineHeight = TripComponents.DayBlock.titleLine), color = colors.onSurface, maxLines = 1)
                    Icon(TripIcons.ChevronDown, contentDescription = null, tint = colors.primary, modifier = Modifier.size(TripComponents.DayBlock.chevron).rotate(rotation))
                }
                Text(subtitle, style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            total?.let { Text(it, style = TripTheme.typography.amountSmall, color = colors.onSurface, maxLines = 1) }
        }
        AnimatedVisibility(
            visible = expanded,
            // Open: frame (medium2 standard) then rows fade in (short3, 50ms later); close: rows fade (100ms) as the
            // frame shrinks (short4 standard accelerate). Reduced motion: instant, only the header colour changes.
            enter = if (reduced) EnterTransition.None else
                expandVertically(tripTween(motion.medium2)) + fadeIn(tripFade(motion.short3, delay = motion.dayBlockItemsStagger)),
            exit = if (reduced) ExitTransition.None else
                shrinkVertically(tripTween(motion.short4, motion.standardAccelerate)) + fadeOut(tripFade(motion.short2)),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = TripTheme.spacing.lg), content = content)
        }
    }
}


@TripPreviews
@Composable
private fun DayBlocksPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
        DayChipRow(listOf(DayChip("Ngày 1", "T6 12/12"), DayChip("Ngày 2", "T7 13/12"), DayChip("Ngày 3", "CN 14/12")), 1, {})
        DayBlock("Ngày 1", "T6 12/12 · 3 khoản", "1.200.000đ", expanded = true, onToggle = {}) {
            ListRow(title = "Vé cáp treo")
        }
        DayBlock("Ngày 2", "T7 13/12 · 0 khoản", null, expanded = false, onToggle = {}) {}
    }
}
