package com.capybanana.tripbunch.core.sync

import com.capybanana.tripbunch.core.database.PendingMutationEntity
import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.core.model.TripId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.datetime.Instant

/** SCR-025 and the badges read the Room outbox (`pending_mutations`) directly. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RoomSyncRepository(private val engine: SyncEngine) : SyncRepository {
    private val outbox = engine.db.outbox()

    override val totalUnsynced: Flow<Int> = outbox.observeAll().map { it.size }

    override fun observeTrips(): Flow<List<TripSyncState>> = outbox.observeAll().mapLatest { rows ->
        val local = engine.db.trips().tripIds().toSet()
        rows.groupBy { it.tripId }
            .map { (tripId, items) -> TripSyncState(TripId(tripId), items.map { it.toChange() }, isOrphan = tripId !in local) }
            .sortedWith(compareByDescending<TripSyncState> { it.isPaused }.thenBy { it.changes.first().clientAt })
    }

    override fun observeTrip(tripId: TripId): Flow<TripSyncState> = outbox.observeAll().mapLatest { rows ->
        val local = engine.db.trips().trip(tripId.value) != null
        TripSyncState(tripId, rows.filter { it.tripId == tripId.value }.map { it.toChange() }, isOrphan = !local)
    }

    /** The local draft stays as it is; the next pull brings the server copy back (nothing pending blocks it any more). */
    override suspend fun discard(opId: String) {
        val row = outbox.get(opId)
        engine.db.transaction {
            outbox.delete(opId)
            row?.toMutation()?.let { m -> engine.participants.firstOrNull { m.entity in it.outbox }?.discarded(m) }
        }
        // The discarded draft has the server's version number, so a delta pull would never replace it: reload the trip
        // in full (participants keep rows that still have other unsent changes).
        row?.let { engine.db.syncState().delete(it.tripId) }
        engine.requestSync()
    }

    override suspend fun resend(opId: String) {
        outbox.markQueued(opId, nextAttemptAt = null, error = null)
        engine.requestSync()
    }

    override fun requestSync() = engine.requestSync()

    private suspend fun PendingMutationEntity.toChange(): PendingChange {
        val mutation = toMutation()
        val label = engine.participants.firstOrNull { mutation.entity in it.outbox }?.label(mutation) ?: entityId
        return PendingChange(
            opId = opId,
            tripId = TripId(tripId),
            entity = mutation.entity,
            entityId = entityId,
            entityLabel = label,
            op = mutation.op,
            status = MutationStatus.valueOf(status.uppercase()),
            clientAt = Instant.parse(clientAt),
            attempts = attempts,
            rejectReason = lastError?.takeIf { status == SyncEngine.REJECTED }?.let(::rejectReason),
        )
    }

    private fun rejectReason(code: String): RejectReason = when (code) {
        "TRIP_LOCKED" -> RejectReason.TRIP_LOCKED
        "FORBIDDEN_ROLE" -> RejectReason.FORBIDDEN
        "NOT_FOUND" -> RejectReason.NOT_MEMBER
        else -> RejectReason.VALIDATION
    }
}

/** Public builder (CODING_RULES §2.1): the SCR-025 face of [engine]. */
fun syncRepository(engine: SyncEngine): SyncRepository = RoomSyncRepository(engine)
