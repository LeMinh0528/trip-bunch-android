package com.capybanana.tripbunch.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.tripTween

/** Main "add" action on trip screens: icon + word, never icon-only (DESIGN "Extended FAB"). */
@Composable
fun TripExtendedFab(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(TripTheme.radius.fab),
        containerColor = TripTheme.colors.primary,
        contentColor = TripTheme.colors.onPrimary,
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(FAB_ICON)) },
        text = { Text(text, style = TripTheme.typography.bodyStrong) },
    )
}

/** Home "+" that turns into "×" while its menu is open (45° rotation; instant under reduced motion). */
@Composable
fun TripMenuFab(expanded: Boolean, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val rotation by animateFloatAsState(if (expanded) 45f else 0f, tripTween(medium = true), label = "fab-rotation")
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.semantics { this.contentDescription = contentDescription },
        shape = RoundedCornerShape(TripTheme.radius.fab),
        containerColor = TripTheme.colors.primary,
        contentColor = TripTheme.colors.onPrimary,
    ) {
        Icon(TripIcons.Plus, contentDescription = null, modifier = Modifier.size(FAB_ICON).rotate(rotation))
    }
}

private val FAB_ICON = 22.dp

@TripPreviews
@Composable
private fun FabPreview() = TripPreview {
    TripExtendedFab("Khoản chi", TripIcons.Plus, {})
}
