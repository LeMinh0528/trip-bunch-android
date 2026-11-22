package com.capybanana.tripbunch.feature.expense.tab.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.HighlightPanel
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.Meter
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Owner prompt when an ongoing trip is past its end date (FR-TRIP-06); "Để sau" hides it until tomorrow. */
@Composable
internal fun PastEndPromptCard(isOnline: Boolean, ending: Boolean, onEnd: () -> Unit, onLater: () -> Unit, onOfflineTap: () -> Unit) {
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            IconTile(TripIcons.Flag, tone = IconTileTone.Warning)
            Text(stringResource(R.string.trd_past_end_banner), style = TripTheme.typography.bodyStrong, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(top = TripTheme.spacing.sm), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            TripButton(
                stringResource(R.string.ext_end_trip),
                onClick = if (isOnline) onEnd else onOfflineTap,
                loading = ending,
                modifier = Modifier.weight(1f).alpha(if (isOnline) 1f else OFFLINE_ALPHA),
            )
            TripButton(stringResource(R.string.ext_later), onLater, style = TripButtonStyle.Ghost, modifier = Modifier.weight(1f))
        }
        if (!isOnline) OfflineNote(stringResource(R.string.ext_end_need_network))
    }
}

/** "Kết thúc hành trình" entry (Owner, planning / ongoing). Offline: dimmed + E2 note; tap repeats the reason. */
@Composable
internal fun EndTripCard(isOnline: Boolean, ending: Boolean, onClick: () -> Unit, onOfflineTap: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        HighlightPanel(
            modifier = Modifier.alpha(if (isOnline && !ending) 1f else OFFLINE_ALPHA),
            onClick = if (isOnline) onClick else onOfflineTap,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
                IconTile(TripIcons.Flag)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.ext_end_trip), style = TripTheme.typography.bodyStrong, color = TripTheme.colors.onSurface)
                    Text(stringResource(R.string.ext_end_trip_hint), style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
                }
                Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
            }
        }
        if (!isOnline) OfflineNote(stringResource(R.string.ext_end_need_network))
    }
}

/** "Đang tính tiền" / "Đã tính xong" header with Xuất CSV and the paid progress (FR-SET-02, FR-EXP-23). */
@Composable
internal fun SettlementStatusCard(settled: Boolean, paidCount: Int, totalCount: Int, onExportCsv: () -> Unit) {
    HighlightPanel {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            IconTile(if (settled) TripIcons.CheckDouble else TripIcons.Lock)
            Text(
                stringResource(if (settled) R.string.ext_settled_title else R.string.ext_settling_title),
                style = TripTheme.typography.bodyStrong,
                modifier = Modifier.weight(1f),
            )
            TripButton(
                stringResource(R.string.ext_export_csv),
                onExportCsv,
                style = TripButtonStyle.Secondary,
                size = TripButtonSize.Small,
                icon = TripIcons.Download,
            )
        }
        if (!settled && totalCount > 0) {
            Text(
                stringResource(R.string.ext_settling_progress, paidCount, totalCount),
                style = TripTheme.typography.caption,
                color = TripTheme.colors.onSurfaceMuted,
            )
            Meter(paidCount.toLong(), totalCount.toLong())
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                Icon(TripIcons.Info, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
                Text(stringResource(R.string.ext_settling_hint), style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
            }
        }
    }
}

/** Archived trip: read-only for everyone. */
@Composable
internal fun ArchivedCard() {
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            IconTile(TripIcons.Archive)
            Text(stringResource(R.string.trd_archived_banner), style = TripTheme.typography.bodyStrong)
        }
    }
}

private const val OFFLINE_ALPHA = 0.55f

@TripPreviews
@Composable
private fun TabHeaderCardsPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        PastEndPromptCard(isOnline = true, ending = false, onEnd = {}, onLater = {}, onOfflineTap = {})
        EndTripCard(isOnline = false, ending = false, onClick = {}, onOfflineTap = {})
        SettlementStatusCard(settled = false, paidCount = 1, totalCount = 3, onExportCsv = {})
        ArchivedCard()
    }
}
