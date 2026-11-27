package com.capybanana.tripbunch.feature.expense.tab.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.HighlightPanel
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.Meter
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.PromptCard
import com.capybanana.tripbunch.designsystem.component.StateAction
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
    // Prompt card (DESIGN "Thẻ nhắc"): "Để sau" left (auto), main action right (fills).
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        PromptCard(
            icon = TripIcons.Flag,
            text = stringResource(R.string.trd_past_end_title),
            body = stringResource(R.string.trd_past_end_body),
            action = StateAction(stringResource(R.string.ext_end_trip), if (isOnline && !ending) onEnd else onOfflineTap),
            later = StateAction(stringResource(R.string.ext_later), onLater),
            tone = IconTileTone.Warning,
            modifier = Modifier.alpha(if (isOnline) 1f else OFFLINE_ALPHA),
        )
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
                    Text(stringResource(R.string.ext_end_trip), style = TripTheme.typography.titleSmall, color = TripTheme.colors.onSurface)
                    Text(stringResource(R.string.ext_end_trip_hint), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
                }
                Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant)
            }
        }
        if (!isOnline) OfflineNote(stringResource(R.string.ext_end_need_network))
    }
}

/** "Đang tính tiền" / "Đã tính xong" header with Xuất CSV and the paid progress (FR-SET-02, FR-EXP-23). */
@Composable
internal fun SettlementStatusCard(settled: Boolean, paidCount: Int, totalCount: Int, onExportCsv: () -> Unit) {
    // Wireframe: icon + title, progress line, meter, ⓘ hint (14dp), then "Xuất CSV" at the end of the card.
    HighlightPanel {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            IconTile(if (settled) TripIcons.CheckDouble else TripIcons.Lock)
            Text(
                stringResource(if (settled) R.string.ext_settled_title else R.string.ext_settling_title),
                style = TripTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
        }
        if (!settled && totalCount > 0) {
            Text(
                stringResource(R.string.ext_settling_progress, paidCount, totalCount),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
            )
            Meter(paidCount.toLong(), totalCount.toLong())
            HelpText(stringResource(R.string.ext_settling_hint))
        }
        TripButton(
            stringResource(R.string.ext_export_csv),
            onExportCsv,
            Modifier.align(Alignment.End),
            style = TripButtonStyle.Secondary,
            size = TripButtonSize.Small,
            icon = TripIcons.Download,
        )
    }
}

/** Archived trip: read-only for everyone. */
@Composable
internal fun ArchivedCard() {
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            IconTile(TripIcons.Archive)
            Text(stringResource(R.string.trd_archived_banner), style = TripTheme.typography.titleSmall)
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
