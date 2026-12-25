package com.capybanana.tripbunch.core.sync

import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.core.model.TripId
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Instant

/** Outbox entities in 1.0.0 (Domain Requirements §9.2). */
enum class SyncEntity { EXPENSE, PLACE, PLACE_VOTE, TRIP_FAVORITE, CHAT_MESSAGE, PREP_ITEM }

enum class SyncOp { CREATE, UPDATE, DELETE }

enum class MutationStatus { QUEUED, SENDING, REJECTED }

/** One `pending_mutations` row as presentation sees it (SCR-025 `SyncItem`). */
data class PendingChange(
    val opId: String,
    val tripId: TripId,
    val entity: SyncEntity,
    val entityId: String,
    val entityLabel: String,
    val op: SyncOp,
    val status: MutationStatus,
    val clientAt: Instant,
    val attempts: Int,
    val rejectReason: RejectReason? = null,
)

/** Outbox of one trip, oldest first (the queue head decides whether the trip is paused, FR-SYNC-03). */
data class TripSyncState(
    val tripId: TripId,
    val changes: List<PendingChange>,
    /** I am no longer a member of the trip (FR-SYNC-08): items can only be discarded. */
    val isOrphan: Boolean = false,
) {
    val isPaused: Boolean get() = changes.firstOrNull()?.status == MutationStatus.REJECTED
    val blockingOpId: String? get() = changes.firstOrNull()?.takeIf { isPaused }?.opId
    val rejected: List<PendingChange> get() = changes.filter { it.status == MutationStatus.REJECTED }
    val pending: List<PendingChange> get() = changes.filter { it.status != MutationStatus.REJECTED }
}

/**
 * Public, read-mostly face of the sync engine (ADR-014 §2.3). The engine, DAOs and mutation handlers stay internal.
 * Presentation uses it for SCR-025 and the "n mục chờ đồng bộ" badges.
 */
interface SyncRepository {
    /** Σ unsynced changes across trips (badge FR-SYNC-05). */
    val totalUnsynced: Flow<Int>

    /** Trips that still have changes in the outbox; paused trips first, then by oldest change. */
    fun observeTrips(): Flow<List<TripSyncState>>

    fun observeTrip(tripId: TripId): Flow<TripSyncState>

    /** Drop one change; later changes that depend on it will be rejected by the server in turn. */
    suspend fun discard(opId: String)

    /** Re-queue a rejected change as it is (same id): after the user fixed its draft, or "Gửi lại" of a chat message. */
    suspend fun resend(opId: String)

    /** Non-blocking full sync run ("Thử lại" of a trip not on this device yet, SCR-028 E7). */
    fun requestSync()
}
