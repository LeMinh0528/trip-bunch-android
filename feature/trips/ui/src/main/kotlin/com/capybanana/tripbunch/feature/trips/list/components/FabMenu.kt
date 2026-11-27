package com.capybanana.tripbunch.feature.trips.list.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FabMenuItem
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.component.FabMenu as DsFabMenu

/**
 * Home "+" menu (M3 Expressive FAB menu): Quét mã QR / Tham gia bằng link / Tạo chuyến đi mới as pills stacked
 * above the FAB, which the screen draws on top as a primary × disc. Closes on scrim tap or Back.
 */
@Composable
internal fun FabMenu(
    visible: Boolean,
    onScan: () -> Unit,
    onLink: () -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DsFabMenu(visible = visible, onDismiss = onDismiss, modifier = modifier) {
        FabMenuItem(TripIcons.ScanQr, stringResource(R.string.trl_menu_scan), onScan)
        FabMenuItem(TripIcons.Link, stringResource(R.string.trl_menu_link), onLink)
        FabMenuItem(TripIcons.Plus, stringResource(R.string.trl_menu_create), onCreate)
    }
}

@TripPreviews
@Composable
private fun FabMenuPreview() = TripPreview {
    FabMenu(true, {}, {}, {}, {})
}
