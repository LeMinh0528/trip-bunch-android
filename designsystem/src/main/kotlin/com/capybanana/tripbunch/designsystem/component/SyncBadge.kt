package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Per-entity sync badge (FR-SYNC-05): "chờ đồng bộ", "Bị từ chối", or "đã đồng bộ" (shown only where the screen
 * wants a positive confirmation, e.g. SCR-012). Conflicts auto-resolve, so there is no conflict badge.
 */
@Composable
fun SyncBadge(status: SyncStatus, modifier: Modifier = Modifier) {
    when (status) {
        SyncStatus.PENDING -> TripTag(stringResource(R.string.syn_status_pending), modifier, icon = TripIcons.Sync)
        SyncStatus.REJECTED -> TripTag(stringResource(R.string.err_rejected_badge), modifier, icon = TripIcons.Alert, tone = TagTone.Danger)
        SyncStatus.SYNCED -> TripTag(stringResource(R.string.syn_status_synced), modifier, icon = TripIcons.CheckDouble)
    }
}

/**
 * Trip-level tag in the trip hero (header band): "{n} mục chờ đồng bộ", or "Đồng bộ đang dừng" when the queue head was rejected.
 * Hidden by the caller when nothing is pending. Tap → SCR-025.
 */
@Composable
fun TripSyncChip(pendingCount: Int, isPaused: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val text = if (isPaused) {
        stringResource(R.string.syn_badge_paused)
    } else {
        pluralStringResource(R.plurals.syn_badge_total, pendingCount, pendingCount)
    }
    TripTag(
        text = text,
        icon = if (isPaused) TripIcons.CloudOff else TripIcons.Sync,
        tone = if (isPaused) TagTone.Warning else TagTone.Neutral,
        modifier = modifier.clickableTag(onClick),
    )
}

@TripPreviews
@Composable
private fun SyncBadgePreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        SyncBadge(SyncStatus.PENDING)
        SyncBadge(SyncStatus.REJECTED)
        SyncBadge(SyncStatus.SYNCED)
    }
}
