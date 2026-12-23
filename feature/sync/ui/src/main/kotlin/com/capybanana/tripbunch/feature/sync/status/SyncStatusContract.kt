package com.capybanana.tripbunch.feature.sync.status

import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.sync.PendingChange
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncOp
import com.capybanana.tripbunch.core.sync.TripSyncState

/** One trip block. [title] null when the trip is gone from this device (I left / was removed, FR-SYNC-08). */
internal data class SyncTripUi(
    val sync: TripSyncState,
    val title: String?,
    val icon: TripIcon?,
    val color: TripColor?,
) {
    val isOrphan: Boolean get() = sync.isOrphan || title == null
}

internal data class SyncStatusUiState(
    val isLoading: Boolean = true,
    val trips: List<SyncTripUi> = emptyList(),
    val isOnline: Boolean = true,
    val focusTripId: String? = null,
    val confirmDiscard: PendingChange? = null,
) {
    val isEmpty: Boolean get() = !isLoading && trips.isEmpty()
}

/** "Sửa" only for entities with a form, never for orphans (trip favourite / vote → Huỷ only). */
internal fun PendingChange.canEdit(orphan: Boolean): Boolean =
    !orphan && (entity == SyncEntity.EXPENSE || entity == SyncEntity.PLACE)

/** A chat message is never edited: its first button is "Gửi lại" = the same message re-queued, same id (SYN-08). */
internal val PendingChange.resendsInsteadOfEdit: Boolean get() = entity == SyncEntity.CHAT_MESSAGE

internal fun PendingChange.hasPrimaryAction(orphan: Boolean): Boolean = canEdit(orphan) || (!orphan && resendsInsteadOfEdit)

/** Undoing an update / delete restores the server copy, so it needs network (syn_discard_need_network). */
internal val PendingChange.discardNeedsNetwork: Boolean get() = op != SyncOp.CREATE

internal sealed interface SyncStatusIntent {
    data object Back : SyncStatusIntent
    /** "Sửa", or "Gửi lại" for a chat message ([resendsInsteadOfEdit]). */
    data class Edit(val change: PendingChange) : SyncStatusIntent
    data class RequestDiscard(val change: PendingChange) : SyncStatusIntent
    data object ConfirmDiscard : SyncStatusIntent
    data object DismissDiscard : SyncStatusIntent
}

internal sealed interface SyncStatusUiEffect {
    data object NavigateBack : SyncStatusUiEffect
    data class OpenEditor(val tripId: String, val entity: SyncEntity, val entityId: String) : SyncStatusUiEffect
    data class DiscardFailed(val code: ErrorCode?) : SyncStatusUiEffect
}
