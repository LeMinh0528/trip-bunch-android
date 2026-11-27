package com.capybanana.tripbunch.feature.sync.status.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.capybanana.tripbunch.core.sync.PendingChange
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BannerTone
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.TripBanner
import com.capybanana.tripbunch.designsystem.component.TripThumb
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.sync.status.SyncTripUi

/** One trip block: header, paused banner (queue head rejected), "Bị từ chối (n)", "Chờ đồng bộ (n)". */
@Composable
internal fun TripSyncCard(
    trip: SyncTripUi,
    isOnline: Boolean,
    onEdit: (PendingChange) -> Unit,
    onDiscard: (PendingChange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sync = trip.sync
    Panel(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
            if (trip.icon != null && trip.color != null) TripThumb(trip.icon, trip.color) else IconTile(TripIcons.CloudOff, tone = IconTileTone.Danger)
            Text(
                trip.title ?: stringResource(R.string.syn_unknown_trip),
                style = TripTheme.typography.titleSmall,
                color = TripTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(stringResource(R.string.syn_trip_items, sync.changes.size), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
        }
        sync.changes.firstOrNull()?.takeIf { sync.isPaused }?.let { head ->
            // ponytail: the banner is not tappable; the blocking item is the first row right below it.
            TripBanner(
                text = stringResource(
                    R.string.syn_trip_paused_rejected,
                    stringResource(R.string.syn_item_label, stringResource(head.entity.labelRes()), head.entityLabel),
                    stringResource(bannerReasonRes(head.rejectReason)),
                ),
                tone = BannerTone.Danger,
            )
        }
        ChangeSection(stringResource(R.string.syn_section_rejected, sync.rejected.size), sync.rejected, trip.isOrphan, isOnline, onEdit, onDiscard)
        ChangeSection(stringResource(R.string.syn_section_pending, sync.pending.size), sync.pending, trip.isOrphan, isOnline, onEdit, onDiscard)
    }
}

@Composable
private fun ChangeSection(
    title: String,
    changes: List<PendingChange>,
    orphan: Boolean,
    isOnline: Boolean,
    onEdit: (PendingChange) -> Unit,
    onDiscard: (PendingChange) -> Unit,
) {
    if (changes.isEmpty()) return
    SectionHeader(title)
    changes.forEachIndexed { index, change ->
        ChangeRow(change, orphan, isOnline, onEdit, onDiscard)
        if (index < changes.lastIndex) ListDivider()
    }
}

@TripPreviews
@Composable
private fun TripSyncCardPreview() = TripPreview {
    TripSyncCard(PreviewData.content.trips.first(), isOnline = true, onEdit = {}, onDiscard = {})
}
