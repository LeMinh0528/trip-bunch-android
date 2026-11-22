package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Teal band ("you are at a home"): root tabs and trip detail. Includes the status bar area. */
@Composable
fun BrandBand(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(TripTheme.colors.primary)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = TripTheme.spacing.md),
        content = content,
    )
}

/**
 * Shared header of the 3 root tabs (Chuyến đi, Thống kê, Cài đặt): big title in the band, tab controls below it,
 * content starts under the band (DESIGN "Clear Band Rule").
 */
@Composable
fun BrandRootHeader(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {},
) {
    BrandBand(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = TripTheme.typography.headline,
                color = TripTheme.colors.onPrimary,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            actions()
        }
        Column(
            Modifier.padding(horizontal = TripTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
            content = content,
        )
    }
}

/** Icon button inside the band (white glyph). */
@Composable
fun BandIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TopBarIconButton(icon, contentDescription, onClick, modifier, enabled, tint = TripTheme.colors.onPrimary)
}

/** Segmented control on the band: translucent-white track, white thumb with teal text (Tất cả / Yêu thích / …). */
@Composable
fun BandSegmentedControl(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TripTheme.radius.md))
            .background(colors.onPrimaryOverlay)
            .padding(SEGMENT_INSET)
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = SEGMENT_HEIGHT)
                    .clip(RoundedCornerShape(TripTheme.radius.sm))
                    .background(if (selected) colors.surface else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option,
                    style = TripTheme.typography.label,
                    color = if (selected) colors.onPrimaryContainer else colors.onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

data class BandTab(val label: String, val badge: Int? = null)

/** Trip detail tabs inside the band: muted labels, active one white with a 3dp underline, optional count badge. */
@Composable
fun BandTabRow(tabs: List<BandTab>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    Row(modifier.fillMaxWidth().background(colors.primary).selectableGroup()) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            Column(
                Modifier
                    .weight(1f)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(top = TripTheme.spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier.heightIn(min = 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
                ) {
                    Text(
                        text = tab.label,
                        style = if (selected) TripTheme.typography.bodyStrong else TripTheme.typography.body,
                        color = if (selected) colors.onPrimary else colors.onPrimaryMuted,
                        maxLines = 1,
                    )
                    tab.badge?.takeIf { it > 0 }?.let { CountBadge(it, inverted = true) }
                }
                Box(
                    Modifier
                        .fillMaxWidth(0.6f)
                        .height(UNDERLINE)
                        .background(if (selected) colors.onPrimary else Color.Transparent),
                )
            }
        }
    }
}

private val SEGMENT_INSET = 3.dp
private val SEGMENT_HEIGHT = 36.dp
private val UNDERLINE = 3.dp

@TripPreviews
@Composable
private fun BrandHeaderPreview() = TripPreview {
    Column {
        BrandRootHeader(
            title = "Chuyến đi",
            actions = { BandIconButton(TripIcons.Calendar, "Lịch", {}) },
        ) {
            BandSegmentedControl(listOf("Tất cả", "Yêu thích", "Đã lưu trữ"), 0, {})
        }
        BandTabRow(listOf(BandTab("Lịch trình"), BandTab("Chi phí"), BandTab("Thành viên", badge = 2)), 1, {})
    }
}

