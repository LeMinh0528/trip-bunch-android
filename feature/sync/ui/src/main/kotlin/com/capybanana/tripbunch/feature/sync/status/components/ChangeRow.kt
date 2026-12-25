package com.capybanana.tripbunch.feature.sync.status.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.core.sync.MutationStatus
import com.capybanana.tripbunch.core.sync.PendingChange
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncOp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.sync.status.hasPrimaryAction
import com.capybanana.tripbunch.feature.sync.status.resendsInsteadOfEdit
import com.capybanana.tripbunch.feature.sync.status.discardNeedsNetwork

/**
 * One outbox item: "Khoản chi · Chợ đêm" + status / reason. Rejected (or orphan) items get "Sửa" (chat: "Gửi lại") / "Huỷ";
 * queued items are read-only (they wait for the queue head, FR-SYNC-03). Read as one element by TalkBack.
 */
@Composable
internal fun ChangeRow(
    change: PendingChange,
    orphan: Boolean,
    isOnline: Boolean,
    onEdit: (PendingChange) -> Unit,
    onDiscard: (PendingChange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionable = change.status == MutationStatus.REJECTED || orphan
    val discardBlocked = change.discardNeedsNetwork && !isOnline
    Column(modifier.semantics(mergeDescendants = true) { }) {
        ListRow(
            title = stringResource(R.string.syn_item_label, change.entityTitle(), change.entityLabel),
            subtitle = when {
                orphan -> stringResource(R.string.err_reject_reason_not_member)
                change.status == MutationStatus.REJECTED -> stringResource(rowReasonRes(change))
                else -> stringResource(R.string.syn_status_pending)
            },
            leading = { IconTile(change.entity.icon()) },
        )
        if (actionable) {
            Row(Modifier.padding(start = ACTION_INDENT, bottom = TripTheme.spacing.sm), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                if (change.hasPrimaryAction(orphan)) {
                    val label = if (change.resendsInsteadOfEdit) R.string.syn_resend else R.string.syn_edit
                    TripButton(stringResource(label), { onEdit(change) }, style = TripButtonStyle.Secondary, size = TripButtonSize.Small)
                }
                TripButton(
                    stringResource(R.string.syn_discard),
                    { onDiscard(change) },
                    style = TripButtonStyle.Ghost,
                    size = TripButtonSize.Small,
                    enabled = !discardBlocked,
                )
            }
            if (discardBlocked) OfflineNote(stringResource(R.string.syn_discard_need_network), Modifier.padding(start = ACTION_INDENT, bottom = TripTheme.spacing.sm))
        }
    }
}

/** "Khoản chi" — entity name as the first word of a row (sentence case). */
@Composable
internal fun PendingChange.entityTitle(): String =
    stringResource(entity.labelRes()).replaceFirstChar { it.titlecase(appLocale()) }

@StringRes
internal fun SyncEntity.labelRes(): Int = when (this) {
    SyncEntity.EXPENSE -> R.string.syn_entity_expense
    SyncEntity.PLACE -> R.string.syn_entity_place
    SyncEntity.PLACE_VOTE -> R.string.syn_entity_place_vote
    SyncEntity.TRIP_FAVORITE -> R.string.syn_entity_trip_favorite
    SyncEntity.CHAT_MESSAGE -> R.string.syn_entity_chat_message
    SyncEntity.PREP_ITEM -> R.string.syn_entity_prep_item
}

private fun SyncEntity.icon(): ImageVector = when (this) {
    SyncEntity.EXPENSE -> TripIcons.Receipt
    SyncEntity.PLACE -> TripIcons.MapPin
    SyncEntity.PLACE_VOTE -> TripIcons.Heart
    SyncEntity.TRIP_FAVORITE -> TripIcons.Star
    SyncEntity.CHAT_MESSAGE -> TripIcons.Chat
    SyncEntity.PREP_ITEM -> TripIcons.Checklist
}

/** Row reason (E5 copy, sentence case). A chat message is refused with TRIP_LOCKED when the chat is off or the trip archived (CHAT.md §8). */
@StringRes
private fun rowReasonRes(change: PendingChange): Int = when (change.rejectReason) {
    RejectReason.TRIP_LOCKED -> if (change.entity == SyncEntity.CHAT_MESSAGE) R.string.cht_closed else R.string.err_reject_reason_trip_locked
    RejectReason.ARCHIVED -> R.string.err_reject_reason_archived
    RejectReason.FORBIDDEN -> R.string.err_reject_reason_forbidden
    RejectReason.NOT_MEMBER -> R.string.err_reject_reason_not_member
    RejectReason.VALIDATION, null -> R.string.err_reject_reason_validation
}

/** Reason inside the paused banner ("… bị từ chối — trip đã chốt sổ"). No syn_reason_archived key: falls back to E5 copy. */
@StringRes
internal fun bannerReasonRes(change: PendingChange): Int = when (change.rejectReason) {
    RejectReason.TRIP_LOCKED -> if (change.entity == SyncEntity.CHAT_MESSAGE) R.string.gap_syn_reason_chat_closed else R.string.syn_reason_trip_locked
    RejectReason.ARCHIVED -> R.string.err_reject_reason_archived
    RejectReason.FORBIDDEN -> R.string.syn_reason_forbidden
    RejectReason.NOT_MEMBER -> R.string.syn_reason_not_member
    RejectReason.VALIDATION, null -> R.string.syn_reason_validation
}

private val ACTION_INDENT = 44.dp

@TripPreviews
@Composable
private fun ChangeRowPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg)) {
        ChangeRow(PreviewData.rejected, orphan = false, isOnline = true, onEdit = {}, onDiscard = {})
        ChangeRow(PreviewData.pending, orphan = false, isOnline = true, onEdit = {}, onDiscard = {})
        ChangeRow(PreviewData.pending.copy(op = SyncOp.UPDATE), orphan = true, isOnline = false, onEdit = {}, onDiscard = {})
    }
}
