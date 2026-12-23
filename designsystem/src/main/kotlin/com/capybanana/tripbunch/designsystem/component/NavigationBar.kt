package com.capybanana.tripbunch.designsystem.component

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.isReducedMotion

/** [selectedIcon] = the filled (FILL 1) glyph shown on the active item. */
data class TripNavItem(val label: String, val icon: ImageVector, val selectedIcon: ImageVector = icon)

/**
 * Flat navigation bar (tokens `component.navigationBar`, design-01 `.bottomnav`): full width, 80dp + the system
 * inset, card colour with a 1dp outline-variant line on top, no corners or shadow. Drawn OVER the screen: root-tab
 * screens scroll under it and keep [navBarClearance] free at the bottom of their lists / above their FAB and snackbar.
 * Active item: 64×32 primary-container indicator, filled primary glyph, Label 13/700 primary.
 * [visible] = false (hide on scroll, [NavBarScrollState]): slides down by its height + bottom gap and fades out in
 * 250ms standard accelerate, comes back in 300ms emphasized decelerate; reduced motion: a 150ms fade only.
 */
@Composable
fun TripNavigationBar(
    items: List<TripNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    onScrimTap: (() -> Unit)? = null,
) {
    val colors = TripTheme.colors
    val nav = TripComponents.NavigationBar
    val motion = TripTheme.motion
    val line = colors.outlineVariant
    val showSpec = tween<Float>(nav.hideOnScrollShowDuration, easing = motion.emphasizedDecelerate)
    val hideSpec = tween<Float>(nav.hideOnScrollHideDuration, easing = motion.standardAccelerate)
    val reducedSpec = tween<Float>(motion.short3)
    val reduced = isReducedMotion()
    AnimatedVisibility(
        visible,
        modifier,
        enter = if (reduced) fadeIn(reducedSpec) else
            slideInVertically(tween(nav.hideOnScrollShowDuration, easing = motion.emphasizedDecelerate)) { it } + fadeIn(showSpec),
        exit = if (reduced) fadeOut(reducedSpec) else
            slideOutVertically(tween(nav.hideOnScrollHideDuration, easing = motion.standardAccelerate)) { it } + fadeOut(hideSpec),
    ) {
    Box(
        Modifier
            .background(colors.card)
            .drawWithContent {
                drawContent()
                drawRect(line, size = Size(size.width, 1.dp.toPx()))
            }
            .navigationBarsPadding(),
    ) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = nav.height)
            .padding(vertical = nav.paddingV, horizontal = nav.paddingH)
            .selectableGroup(),
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            LargeLabelTooltip(item.label, Modifier.weight(1f)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = nav.height - nav.paddingV * 2)
                    .clip(RoundedCornerShape(nav.indicatorRadius))
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(top = TripTheme.spacing.xs / 2),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(nav.indicatorWidth, nav.indicatorHeight)
                            .clip(RoundedCornerShape(nav.indicatorRadius))
                            .then(if (selected) Modifier.background(colors.primaryContainer) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (selected) item.selectedIcon else item.icon,
                            contentDescription = null,
                            tint = if (selected) colors.primary else colors.onSurface,
                        )
                    }
                    // Label grows with the font size up to 1.3× (12 → 16, tokens `fontScale200.navLabelMax`); icon stays 24.
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(TripComponents.Adaptation.navLabelMaxScale))) {
                        Text(
                            item.label,
                            style = TripTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) colors.primary else colors.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(top = TripTheme.spacing.xs),
                        )
                    }
                }
            }
            }
        }
    }
    // Menu "+" open (wireframe 02: `.dim` covers `.bottomnav`): the bar sits under the scrim and a tap on it only
    // closes the menu (DESIGN "Menu", 2026-11-25).
    val dim by animateFloatAsState(if (onScrimTap != null) 1f else 0f, tween(motion.short4), label = "nav-scrim")
    if (dim > 0f) {
        Box(
            Modifier
                .matchParentSize()
                .background(colors.scrimOverlay.copy(alpha = colors.scrimOverlay.alpha * dim))
                .then(if (onScrimTap != null) Modifier.clickable(interactionSource = null, indication = null, onClick = onScrimTap) else Modifier)
                .clearAndSetSemantics { },
        )
    }
    }
    }
}

/** 200% font: long-press shows the label enlarged (11-adapt §B, Android counterpart of iOS Large Content Viewer). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LargeLabelTooltip(label: String, modifier: Modifier, content: @Composable () -> Unit) {
    if (!TripTheme.isLargeFont) {
        Box(modifier) { content() }
        return
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(label, style = TripTheme.typography.titleLarge) } },
        state = rememberTooltipState(),
        modifier = modifier,
    ) { content() }
}

/** Hide-on-scroll trigger: content scrolled down more than 8dp (tokens `hideOnScroll.trigger`, prose; not generated). */
@Composable
fun rememberNavBarScrollState(): NavBarScrollState {
    val px = with(LocalDensity.current) { TripTheme.spacing.sm.toPx() }
    return remember(px) { NavBarScrollState(px) }
}

/**
 * Hide-on-scroll state of the root-tab bar (tokens `navigationBar.hideOnScroll`), read by the bar and the Home FAB.
 * The root attaches [connection] above the NavHost. Only scroll the content really consumed counts, summed per
 * direction: more than 8dp down hides, more than 8dp back up shows. Overscroll at the end (stretch / pulling further
 * past the last row) is ignored; pulling down at the top shows. A list too short to scroll never hides it.
 * [frozen] (keyboard open, screen reader) keeps it where it is; the root forces it visible on tab change.
 * Sheets and dialogs need no flag: their window takes the touches. Menu "+" sets [scrimDismiss] (its scrim is in the screen,
 * under this bar).
 */
@Stable
class NavBarScrollState(private val thresholdPx: Float) {
    var visible by mutableStateOf(true)
    /** Set by an open [FabMenu]: the bar is dimmed under its scrim and a tap on it calls this (closes the menu). */
    var scrimDismiss: (() -> Unit)? by mutableStateOf(null)
    var frozen = false
    /** Content travel since the last direction change: > 0 down, < 0 up. */
    private var travel = 0f

    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (frozen) return Offset.Zero
            if (consumed.y == 0f) {
                if (available.y > 0f) { travel = 0f; visible = true }  // pulling down at the top
                return Offset.Zero
            }
            val dy = -consumed.y
            travel = if (dy * travel > 0f) travel + dy else dy
            if (travel > thresholdPx) visible = false else if (travel < -thresholdPx) visible = true
            return Offset.Zero
        }
    }
}

/** Provided by the app root; null (previews, tests) = bar always shown. */
val LocalNavBarScrollState = staticCompositionLocalOf<NavBarScrollState?> { null }

/**
 * Bottom offset of a root-tab FAB: [TripComponents.NavigationBar.fabGapAbove] (16) above the bar, or inset + 16 while
 * the bar is hidden, moving with the bar's timing. Reduced motion: stays above the bar (no movement).
 */
@Composable
fun rootFabBottom(): Dp {
    val nav = TripComponents.NavigationBar
    val motion = TripTheme.motion
    val visible = LocalNavBarScrollState.current?.visible ?: true
    val shown = navBarClearance() + nav.fabGapAbove
    val hidden = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + nav.fabGapAbove
    val target = if (visible || isReducedMotion()) shown else hidden
    val bottom by animateDpAsState(
        target,
        if (visible) tween(nav.hideOnScrollShowDuration, easing = motion.emphasizedDecelerate) else tween(nav.hideOnScrollHideDuration, easing = motion.standardAccelerate),
        label = "root-fab-bottom",
    )
    return bottom
}

/**
 * Bottom room a root-tab screen keeps free for the [TripNavigationBar]: system inset + bar height.
 * Lists add it to their bottom content padding (so the last row scrolls above the bar); FAB / snackbar sit on it.
 */
@Composable
fun navBarClearance(): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + TripComponents.NavigationBar.height

@TripPreviews
@Composable
private fun NavigationBarPreview() = TripPreview {
    TripNavigationBar(
        listOf(
            TripNavItem("Chuyến đi", TripIcons.Home, TripIcons.HomeFilled),
            TripNavItem("Thống kê", TripIcons.Stats, TripIcons.StatsFilled),
            TripNavItem("Cài đặt", TripIcons.Settings, TripIcons.SettingsFilled),
        ),
        selectedIndex = 0,
        onSelect = {},
    )
}
