package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.R
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * Header band (DESIGN "Band And Tray Rule"): pale teal ground shared by the status bar, the top app bar and the
 * tabs of every screen with an app bar. Content goes in a [ContentTray] right below it.
 */
@Composable
fun BrandBand(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(TripTheme.colors.headerBand)
            .windowInsetsPadding(WindowInsets.statusBars),
        content = content,
    )
}

/**
 * Ground of the 3 root screens (tokens.json `color.rootHeader`): base + a warm glow at the top-right corner and a cool
 * glow on the left edge. Put it on the whole screen (status bar, [BrandRootHeader] and behind the corners of a
 * [ContentTray] whose ground is transparent).
 */
@Composable
fun Modifier.rootHeaderBackground(): Modifier {
    val colors = TripTheme.colors
    return drawBehind {
        drawRect(colors.rootHeaderBase)
        glow(colors.rootHeaderGlowWarm, Offset(size.width, 0f), 190.dp.toPx(), 150.dp.toPx())
        glow(colors.rootHeaderGlowCool, Offset(0f, 110.dp.toPx()), 150.dp.toPx(), 230.dp.toPx())
    }
}

/** Elliptical radial glow: [color] at [center] fading to transparent at radii [rx] × [ry]. */
private fun DrawScope.glow(color: Color, center: Offset, rx: Float, ry: Float) = scale(1f, ry / rx, pivot = center) {
    drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center, rx), rx, center)
}

/**
 * Top bar of the 3 root screens (Chuyến đi, Thống kê, Cài đặt) on [rootHeaderBackground]: title 34/40 bold with the
 * landscape art behind it on the right, actions, then the screen's own controls (segmented, period, profile card).
 * Art (`assets.rootHeader`, own dark variant in drawable-night): 50% of the width (max 225), 26 from the right edge,
 * bottom on the top of the controls.
 */
@Composable
fun BrandRootHeader(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val colors = TripTheme.colors
    Column(modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Image(
                painterResource(R.drawable.header_landscape),
                contentDescription = null,
                modifier = Modifier.headerArt(end = 26.dp, below = TripTheme.spacing.md),
            )
            Row(
                Modifier.fillMaxWidth().padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg).heightIn(min = TITLE_ROW),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = TripTheme.typography.headlineMedium.copy(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em),
                    color = colors.onRootHeader,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                actions()
            }
        }
        Column(
            Modifier.padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripTheme.spacing.md, bottom = TripTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
            content = content,
        )
    }
}

/**
 * Lays the art out at zero size from its parent's bottom-end corner, so it never grows the title row: drawn up and
 * to the left of that corner, [end] in from the edge and [below] lower (down to the controls), spilling into the
 * status bar like the mock.
 */
private fun Modifier.headerArt(end: Dp, below: Dp) = layout { measurable, constraints ->
    val width = (constraints.maxWidth * ART_WIDTH).roundToInt().coerceAtMost(ART_MAX_WIDTH.roundToPx())
    val art = measurable.measure(Constraints.fixed(width, (width * ART_RATIO).roundToInt()))
    layout(0, 0) { art.place(-art.width - end.roundToPx(), -art.height + below.roundToPx()) }
}

/** Action on the root header: 48 frosted square (white 42% + white 60% hairline; dark 8% / 10%), radius 14. */
@Composable
fun HeaderActionButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val dark = TripTheme.colors.isDark
    val shape = RoundedCornerShape(14.dp)
    TopBarIconButton(
        icon,
        contentDescription,
        onClick,
        modifier
            .size(TripTheme.sizes.iconButtonTarget)
            .clip(shape)
            .background(Color.White.copy(alpha = if (dark) 0.08f else 0.42f))
            .border(1.dp, Color.White.copy(alpha = if (dark) 0.10f else 0.60f), shape),
        tint = TripTheme.colors.onRootHeader,
    )
}

private val TITLE_ROW = 84.dp
private const val ART_WIDTH = 0.50f
private val ART_MAX_WIDTH = 225.dp
private const val ART_RATIO = 279f / 545f

/** Icon button inside the band: on-surface-variant glyph, 48dp target. */
@Composable
fun BandIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TopBarIconButton(icon, contentDescription, onClick, modifier, enabled, tint = TripTheme.colors.onSurfaceVariant)
}

/** Segmented control on the band: white 62% track, primary thumb (Tất cả / Yêu thích / Đã lưu trữ…). */
@Composable
fun BandSegmentedControl(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    SegmentedControl(options, selectedIndex, onSelect, modifier, placement = SegmentPlacement.Band)
}

data class BandTab(val label: String, val badge: Int? = null)

/**
 * M3 primary tabs inside the band: no divider, 48dp, Title Small on-surface-variant; the selected tab is primary
 * with a 3dp indicator (rounded top) as wide as its label. Optional count badge next to the label.
 */
@Composable
fun BandTabRow(tabs: List<BandTab>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    Row(modifier.fillMaxWidth().background(colors.headerBand).selectableGroup()) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            Box(
                Modifier
                    .weight(1f)
                    .height(TripTheme.sizes.tab)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Column(Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        Modifier.padding(bottom = TripComponents.Tabs.labelGap),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
                    ) {
                        Text(
                            text = tab.label,
                            style = TripTheme.typography.titleSmall,
                            color = if (selected) colors.primary else colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                        tab.badge?.takeIf { it > 0 }?.let { CountBadge(it) }
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(TripComponents.Tabs.indicator)
                            .clip(RoundedCornerShape(topStart = TripComponents.Tabs.indicator, topEnd = TripComponents.Tabs.indicator))
                            .background(if (selected) colors.primary else Color.Transparent),
                    )
                }
            }
        }
    }
}


@TripPreviews
@Composable
private fun BrandHeaderPreview() = TripPreview {
    Column {
        Column(Modifier.rootHeaderBackground()) {
            BrandRootHeader(
                title = "Chuyến đi",
                actions = { HeaderActionButton(TripIcons.Calendar, "Lịch", {}) },
            ) {
                BandSegmentedControl(listOf("Tất cả", "Yêu thích", "Đã lưu trữ"), 0, {})
            }
            ContentTray(Modifier.height(80.dp), ground = Color.Transparent) { Text("Nội dung", Modifier.padding(TripTheme.spacing.lg)) }
        }
        BandTabRow(listOf(BandTab("Lịch trình"), BandTab("Chi phí"), BandTab("Thành viên", badge = 2)), 1, {})
    }
}
