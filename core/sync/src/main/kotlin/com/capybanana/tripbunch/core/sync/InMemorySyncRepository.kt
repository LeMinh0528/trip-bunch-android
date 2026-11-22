package com.capybanana.tripbunch.core.sync

import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.core.model.TripId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlin.time.Duration.Companion.minutes

/**
 * ponytail: in-memory outbox seeded from the wireframes (08-trip-admin SCR-025); no real SyncEngine yet.
 * Replace with the Room `pending_mutations` + outbox sender + delta pull (MOBILE §2.1) when :core:database lands.
 */
internal class InMemorySyncRepository(clock: Clock) : SyncRepository {

    private val changes = MutableStateFlow(seed(clock))

    override val totalUnsynced: Flow<Int> = changes.map { it.size }

    override fun observeTrips(): Flow<List<TripSyncState>> = changes.map { all ->
        all.groupBy { it.tripId }
            .map { (tripId, items) -> TripSyncState(tripId, items.sortedBy { it.clientAt }) }
            .sortedWith(compareByDescending<TripSyncState> { it.isPaused }.thenBy { it.changes.first().clientAt })
    }

    override fun observeTrip(tripId: TripId): Flow<TripSyncState> = changes.map { all ->
        TripSyncState(tripId, all.filter { it.tripId == tripId }.sortedBy { it.clientAt })
    }

    override suspend fun discard(opId: String) {
        delay(WRITE_DELAY)
        changes.update { list -> list.filterNot { it.opId == opId } }
    }

    override suspend fun resend(opId: String) {
        delay(WRITE_DELAY)
        changes.update { list ->
            list.map { if (it.opId == opId) it.copy(status = MutationStatus.QUEUED, rejectReason = null) else it }
        }
    }

    private companion object {
        val WRITE_DELAY = 300L

        // Ids must match the seeds in :feature:trip:data, :feature:expense:data and :feature:itinerary:data.
        fun seed(clock: Clock): List<PendingChange> {
            val now = clock.now()
            return listOf(
                PendingChange(
                    opId = "op-1", tripId = TripId("trip-nhatrang"), entity = SyncEntity.EXPENSE,
                    entityId = "exp-nt-market", entityLabel = "Chợ đêm", op = SyncOp.CREATE,
                    status = MutationStatus.REJECTED, clientAt = now - 90.minutes, attempts = 1,
                    rejectReason = RejectReason.TRIP_LOCKED,
                ),
                PendingChange(
                    opId = "op-2", tripId = TripId("trip-dalat"), entity = SyncEntity.EXPENSE,
                    entityId = "exp-dl-taxi", entityLabel = "Taxi về khách sạn", op = SyncOp.CREATE,
                    status = MutationStatus.QUEUED, clientAt = now - 40.minutes, attempts = 0,
                ),
                PendingChange(
                    opId = "op-3", tripId = TripId("trip-dalat"), entity = SyncEntity.PLACE,
                    entityId = "place-dl-langbiang", entityLabel = "Đỉnh Langbiang", op = SyncOp.UPDATE,
                    status = MutationStatus.QUEUED, clientAt = now - 30.minutes, attempts = 0,
                ),
                PendingChange(
                    opId = "op-4", tripId = TripId("trip-phuquoc"), entity = SyncEntity.TRIP_FAVORITE,
                    entityId = "trip-phuquoc", entityLabel = "Phú Quốc", op = SyncOp.UPDATE,
                    status = MutationStatus.QUEUED, clientAt = now - 10.minutes, attempts = 0,
                ),
            )
        }
    }
}

/** Public builder (CODING_RULES §2.1). // TODO(api): getTripChanges + outbox sender replace this placeholder. */
fun syncRepository(clock: Clock = Clock.System): SyncRepository = InMemorySyncRepository(clock)
