package com.capybanana.tripbunch.feature.trips.detail.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.DialogArt
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews

/**
 * "Tạo chuyến đi thành công!" right after SCR-004 (FR-11, FR-21): header art `dialog-created` (static confetti,
 * decorative, so Reduce Motion has nothing to stop). No trip name. Only the two buttons close it:
 * no outside tap, no Back (open question 12). Chia sẻ opens the invite sheet, Để sau just closes.
 */
@Composable
internal fun CreatedDialog(onShare: () -> Unit, onLater: () -> Unit) {
    TripDialog(
        title = stringResource(R.string.trf_created_title),
        text = stringResource(R.string.trf_created_body),
        onDismiss = onLater,
        confirm = StateAction(stringResource(R.string.inv_share), onShare, TripIcons.Share),
        dismiss = StateAction(stringResource(R.string.trf_created_later), onLater),
        dismissible = false,
        art = DialogArt.Created, // header art like the other dialogs (2026-12-24): boarding pass + tick, trail to a paper plane
    )
}

@TripPreviews
@Composable
private fun CreatedDialogPreview() = TripPreview {
    CreatedDialog({}, {})
}
