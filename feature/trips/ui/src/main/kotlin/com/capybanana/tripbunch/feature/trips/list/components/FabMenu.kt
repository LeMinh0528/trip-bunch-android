package com.capybanana.tripbunch.feature.trips.list.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Home "+" menu: scrim + card just above the FAB. Join options on top, "Tạo trip mới" last (closest to the thumb).
 * Closes on scrim tap or Back. The FAB itself (turned into ×) is drawn by the screen above this overlay.
 */
@Composable
internal fun FabMenu(
    onScan: () -> Unit,
    onLink: () -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(TripTheme.colors.scrim)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .clearAndSetSemantics { },
        )
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = TripTheme.spacing.lg, bottom = MENU_BOTTOM)
                .widthIn(max = 300.dp),
            shape = RoundedCornerShape(TripTheme.radius.md),
            color = TripTheme.colors.surface,
            shadowElevation = 8.dp,
        ) {
            Column(Modifier.padding(horizontal = TripTheme.spacing.md)) {
                MenuItem(TripIcons.ScanQr, stringResource(R.string.trl_menu_scan), stringResource(R.string.trl_menu_scan_sub), onScan)
                MenuItem(TripIcons.Link, stringResource(R.string.trl_menu_link), stringResource(R.string.trl_menu_link_sub), onLink)
                ListDivider()
                MenuItem(TripIcons.Plus, stringResource(R.string.trl_menu_create), stringResource(R.string.trl_menu_create_sub), onCreate)
            }
        }
    }
}

@Composable
private fun MenuItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ListRow(
        title = title,
        subtitle = subtitle,
        titleStyle = TripTheme.typography.bodyStrong,
        onClick = onClick,
        leading = { IconTile(icon) },
    )
}

/** Room for the 56dp FAB plus its 16dp margin. */
private val MENU_BOTTOM = 88.dp

@TripPreviews
@Composable
private fun FabMenuPreview() = TripPreview {
    FabMenu({}, {}, {}, {})
}
