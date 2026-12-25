package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * Header band (design-01): flat white ground shared by the status bar, the top app bar and the tabs of every screen
 * with an app bar. Content goes in a [ContentTray] right below it (which draws the 1dp line between them).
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
 * Ground of the 3 root screens: surface. [BrandRootHeader] draws its own sky over it; the content below it has no
 * top line (design-01 "Nền trời nhạt").
 */
@Composable
fun Modifier.rootHeaderBackground(): Modifier = background(TripTheme.colors.surface)

/**
 * Top bar of the 3 root screens (Chuyến đi, Thống kê, Cài đặt) on [rootHeaderBackground]: title Headline Medium
 * (30/36 bold), actions, then the screen's own controls (segmented, period, profile card). The flight art
 * (illo_header_flight, `component.headerFlight`) sits between the title and the action.
 * Ground: sky behind the status bar and the top 40% of the header, fading to surface at its bottom.
 * No [content] (Chuyến đi): the title row keeps 8 below it, the screen adds 8 more before its first item.
 */
@Composable
fun BrandRootHeader(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val sky = TripTheme.colors.rootHeaderSky
    val ground = TripTheme.colors.surface
    val statusBars = WindowInsets.statusBars
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val top = statusBars.getTop(this).toFloat()
                val flatEnd = if (size.height > 0f) (top + (size.height - top) * SKY_FLAT) / size.height else 0f
                drawRect(Brush.verticalGradient(0f to sky, flatEnd to sky, 1f to ground))
            }
            .windowInsetsPadding(statusBars),
    ) {
        Box(Modifier.fillMaxWidth()) {
            // Dotted trail + plane + cloud between the title and the action, same place on all 3 root screens; under the
            // title and actions, decorative. Hidden at 200% font where the title fills the row.
            if (!TripTheme.isLargeFont) {
                val art = TripComponents.HeaderFlight
                Image(
                    painterResource(R.drawable.illo_header_flight),
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = art.top, end = art.end).size(art.width, art.height),
                )
            }
        Row(
            Modifier
                .fillMaxWidth()
                // No controls (trip list): same title top, 56 row so the list starts ~26 under the title text.
                .padding(
                    start = TripTheme.spacing.lg,
                    end = TripTheme.spacing.lg,
                    top = if (content == null) (TITLE_ROW - TITLE_ROW_BARE) / 2 else 0.dp,
                    bottom = if (content == null) TripTheme.spacing.sm else 0.dp,
                )
                .heightIn(min = if (content == null) TITLE_ROW_BARE else TITLE_ROW),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = TripTheme.typography.headlineMedium,
                color = TripTheme.colors.onRootHeader,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            actions()
        }
        }
        if (content != null) {
            Column(
                Modifier.padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripTheme.spacing.md, bottom = TripTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                content = content,
            )
        }
    }
}

/**
 * Action on the root header: 48 square, radius 12, on-surface glyph, no shadow. On the sky: lowest at 80% with a
 * primary 10% ring; dark: white 6%, no ring.
 */
@Composable
fun HeaderActionButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    val shape = RoundedCornerShape(TripTheme.radius.md)
    TopBarIconButton(
        icon,
        contentDescription,
        onClick,
        modifier
            .size(TripTheme.sizes.iconButtonTarget)
            .clip(shape)
            .background(if (colors.isDark) Color.White.copy(alpha = 0.06f) else colors.surfaceContainerLowest.copy(alpha = 0.8f))
            .then(if (colors.isDark) Modifier else Modifier.border(1.dp, colors.primary.copy(alpha = 0.1f), shape)),
        tint = colors.onSurface,
    )
}

private val TITLE_ROW = 84.dp
private val TITLE_ROW_BARE = 56.dp

/** Share of the header (under the status bar) that stays flat sky before the fade (wireframe `.bar.brand.root`). */
private const val SKY_FLAT = 0.4f

/** Icon button inside the band: on-surface-variant glyph, 48dp target. */
@Composable
fun BandIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TopBarIconButton(icon, contentDescription, onClick, modifier, enabled, tint = TripTheme.colors.onSurfaceVariant)
}

/** Segmented control on the band (Tất cả / Yêu thích / Đã lưu trữ…). */
@Composable
fun BandSegmentedControl(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    SegmentedControl(options, selectedIndex, onSelect, modifier, placement = SegmentPlacement.Band)
}

data class BandTab(val label: String, val badge: Int? = null)

/**
 * Tabs inside the band: no divider (the content area draws the header line), 48dp, 8dp side padding, Title Small
 * on-surface-variant; the selected tab is bold primary with a 3dp indicator (rounded top) as wide as its label.
 * Optional count badge next to the label.
 */
@Composable
fun BandTabRow(tabs: List<BandTab>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    // 200% font (11-adapt §B): scrollable tabs as wide as their label + 16 padding; the selected one scrolls into view.
    val largeFont = TripTheme.isLargeFont
    // 4 tabs (Lịch trình · Chuẩn bị · Chi phí · Thành viên, wireframe 2026-12-25): 14sp, widths follow the labels.
    val dense = tabs.size > 3
    val selectedInView = remember { BringIntoViewRequester() }
    if (largeFont) LaunchedEffect(selectedIndex) { selectedInView.bringIntoView() }
    Row(
        modifier
            .fillMaxWidth()
            .background(TripTheme.colors.headerBand)
            .then(if (largeFont) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = TripTheme.spacing.sm)
            .selectableGroup(),
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            Box(
                Modifier
                    .then(
                        when {
                            largeFont -> Modifier.heightIn(min = TripTheme.sizes.tab)
                            dense -> Modifier.weight(tab.label.length + if ((tab.badge ?: 0) > 0) 3f else 0f).height(TripTheme.sizes.tab)
                            else -> Modifier.weight(1f).height(TripTheme.sizes.tab)
                        },
                    )
                    .then(if (selected) Modifier.bringIntoViewRequester(selectedInView) else Modifier)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .then(if (largeFont) Modifier.padding(start = TripTheme.spacing.lg, top = LARGE_FONT_TAB_TOP, end = TripTheme.spacing.lg) else Modifier),
                contentAlignment = Alignment.BottomCenter,
            ) { BandTabLabel(tab, selected, dense && !largeFont) }
        }
    }
}

@Composable
private fun BandTabLabel(tab: BandTab, selected: Boolean, dense: Boolean) {
    val colors = TripTheme.colors
    Column(Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.padding(bottom = TripComponents.Tabs.labelGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
        ) {
            Text(
                text = tab.label,
                style = if (dense) TripTheme.typography.titleSmall.copy(fontSize = DENSE_TAB_SIZE, letterSpacing = 0.sp) else TripTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else null,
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

private val LARGE_FONT_TAB_TOP = 14.dp
private val DENSE_TAB_SIZE = 14.sp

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
            ContentTray(Modifier.height(80.dp), topLine = false) { Text("Nội dung", Modifier.padding(TripTheme.spacing.lg)) }
        }
        BandTabRow(listOf(BandTab("Lịch trình"), BandTab("Chi phí"), BandTab("Thành viên", badge = 2)), 1, {})
    }
}
