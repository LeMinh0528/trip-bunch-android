package com.capybanana.tripbunch.designsystem.component

import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import com.capybanana.tripbunch.designsystem.theme.isReducedMotion
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.Tokens
import com.capybanana.tripbunch.designsystem.theme.ShadowToken
import com.capybanana.tripbunch.designsystem.theme.TripElevation
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import com.capybanana.tripbunch.designsystem.theme.tripSpring

/**
 * Extended FAB ("Khoản chi", "Địa điểm"): primary pill 56 / radius 28, 24dp icon + bold label, primary-tinted
 * [TripElevation.fab] shadow and a 2dp ring in the surface colour (separates it from the blue balance card).
 * [collapsed] (a snackbar is showing) and 200% font turn it into the 56dp round icon-only FAB; [text] becomes its
 * accessibility label.
 */
@Composable
fun TripExtendedFab(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, collapsed: Boolean = false) {
    val (container, content) = fabColors()
    if (collapsed || TripTheme.isLargeFont) {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier.size(TripTheme.sizes.fab).fabShadow().semantics { contentDescription = text },
            shape = CircleShape,
            containerColor = container,
            contentColor = content,
            elevation = NoFabElevation,
        ) { Icon(icon, contentDescription = null, modifier = Modifier.size(TripTheme.sizes.icon)) }
        return
    }
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = TripComponents.Fab.height).fabShadow(),
        shape = RoundedCornerShape(TripComponents.Fab.radius),
        containerColor = container,
        contentColor = content,
        elevation = NoFabElevation,
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(TripTheme.sizes.icon)) },
        text = { Text(text, style = TripTheme.typography.labelLarge, fontWeight = FontWeight.Bold) },
    )
}

/**
 * Home "+" (icon only, round, like [TripExtendedFab]); while its [FabMenu] is open the + turns 45° into ×
 * on the spring (instant under reduced motion). The colour stays the same.
 */
@Composable
fun TripMenuFab(expanded: Boolean, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val rotation by animateFloatAsState(if (expanded) 45f else 0f, tripSpring(), label = "fab-rotation")
    val (container, content) = fabColors()
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier
            .size(TripTheme.sizes.fab)
            .fabShadow()
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        containerColor = container,
        contentColor = content,
        elevation = NoFabElevation,
    ) {
        Icon(TripIcons.Plus, contentDescription = null, modifier = Modifier.size(TripTheme.sizes.icon).rotate(rotation))
    }
}

/** Primary / on-primary; dark uses the brighter `fab.darkBackground` with white (the dark primary is a pale blue). */
@Composable
private fun fabColors(): Pair<Color, Color> =
    if (TripTheme.colors.isDark) Tokens.Dark.fab to Color.White else TripTheme.colors.primary to TripTheme.colors.onPrimary

/** [TripElevation.fab] + the 2dp surface-coloured ring around the pill (CSS `0 0 0 2px surface`, drawn on top). */
@Composable
private fun Modifier.fabShadow(): Modifier =
    tripShadow(TripTheme.elevation.fab + ShadowToken(0.dp, 0.dp, 0.dp, TripComponents.Fab.ring, TripTheme.colors.surface), RoundedCornerShape(TripComponents.Fab.radius))

// The FAB shadow is drawn by tripShadow (TripElevation.fab), not M3's tonal elevation.
private val NoFabElevation @Composable get() = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)

/**
 * M3 Expressive FAB menu: scrim (32% / dark 56%), pills stacked right-aligned above the FAB (4dp apart). Closes on
 * scrim tap or Back. The FAB (turned into ×) is drawn by the screen above this overlay. [bottomOffset] = distance
 * from the bottom of the overlay to the lowest item: 16 above the root FAB, wherever it is ([rootFabBottom]).
 * Motion (DESIGN "Chuyển động"): scrim fades in short4 / out short3; the pills rise 16dp, scale 0.8→1 and fade in on
 * the TripBunch spring, and leave sliding 8dp down + fading in short4 emphasized accelerate. Reduced motion: instant.
 */
@Composable
fun FabMenu(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    bottomOffset: Dp = rootFabBottom() + TripTheme.sizes.fab + TripComponents.NavigationBar.fabGapAbove,
    items: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    // The root's floating nav bar is drawn above this screen: it dims and swallows the tap too (NavBarScrollState).
    val navBar = LocalNavBarScrollState.current
    val dismiss by rememberUpdatedState(onDismiss)
    DisposableEffect(navBar, visible) {
        if (visible) navBar?.scrimDismiss = { dismiss() }
        onDispose { navBar?.scrimDismiss = null }
    }
    val motion = TripTheme.motion
    val density = LocalDensity.current
    val rise = with(density) { MENU_RISE.roundToPx() }
    val drop = with(density) { MENU_DROP.roundToPx() }
    val reduced = isReducedMotion()
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible,
            enter = if (reduced) EnterTransition.None else fadeIn(tween(motion.short4, easing = motion.standard)),
            exit = if (reduced) ExitTransition.None else fadeOut(tween(motion.short3, easing = motion.standard)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(TripTheme.colors.scrimOverlay)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                    .clearAndSetSemantics { },
            )
        }
        AnimatedVisibility(
            visible,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = TripTheme.spacing.lg, bottom = bottomOffset),
            enter = if (reduced) EnterTransition.None else
                slideInVertically(tripSpring()) { rise } + scaleIn(tripSpring(), initialScale = MENU_SCALE, transformOrigin = TransformOrigin(1f, 1f)) + fadeIn(tripSpring()),
            exit = if (reduced) ExitTransition.None else
                slideOutVertically(tween(motion.short4, easing = motion.emphasizedAccelerate)) { drop } + fadeOut(tween(motion.short4, easing = motion.emphasizedAccelerate)),
        ) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs), content = items)
        }
    }
}

// DESIGN "Chuyển động" › Menu FAB: 16dp rise, 0.8 scale in, 8dp drop out (not tokens).
// ponytail: the pills animate as one group, not staggered 30 / 20ms each; stagger them if the group reads stiff.
private val MENU_RISE = 16.dp
private val MENU_DROP = 8.dp
private const val MENU_SCALE = 0.8f

/** One FAB menu pill: 56dp, primary container, 24dp icon + Title Medium, elevation 3. */
@Composable
fun FabMenuItem(icon: ImageVector, text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .heightIn(min = TripTheme.sizes.fab)
            .tripShadow(TripTheme.elevation.level3, CircleShape)
            .clip(CircleShape)
            .background(TripTheme.colors.primaryContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        Icon(icon, contentDescription = null, tint = TripTheme.colors.onPrimaryContainer, modifier = Modifier.size(TripTheme.sizes.icon))
        Text(text, style = TripTheme.typography.titleMedium, color = TripTheme.colors.onPrimaryContainer, maxLines = 1)
    }
}

@TripPreviews
@Composable
private fun FabPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
        TripExtendedFab("Khoản chi", TripIcons.Plus, {})
        TripMenuFab(expanded = false, contentDescription = "Tạo hoặc tham gia", onClick = {})
        TripMenuFab(expanded = true, contentDescription = "Đóng", onClick = {})
        FabMenuItem(TripIcons.ScanQr, "Quét mã QR", {})
    }
}
