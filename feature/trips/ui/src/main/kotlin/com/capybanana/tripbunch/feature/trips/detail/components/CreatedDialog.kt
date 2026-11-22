package com.capybanana.tripbunch.feature.trips.detail.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.component.TripThumb
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.trip.domain.model.Trip

/** "Tạo trip thành công!" right after SCR-004: Chia sẻ opens the invite sheet, Để sau just closes. */
@Composable
internal fun CreatedDialog(trip: Trip, onShare: () -> Unit, onLater: () -> Unit) {
    TripDialog(
        title = stringResource(R.string.trf_created_title),
        text = stringResource(R.string.trf_created_body),
        onDismiss = onLater,
        confirm = StateAction(stringResource(R.string.inv_share), onShare, TripIcons.Share),
        dismiss = StateAction(stringResource(R.string.trf_created_later), onLater),
    ) {
        Box(contentAlignment = Alignment.Center) {
            TripThumb(trip.icon, trip.color, size = 64.dp)
            IconTile(TripIcons.Check, Modifier.align(Alignment.BottomEnd).offset(x = 8.dp, y = 8.dp), size = 24.dp)
        }
    }
}

@TripPreviews
@Composable
private fun CreatedDialogPreview() = TripPreview {
    CreatedDialog(PreviewData.trip, {}, {})
}
