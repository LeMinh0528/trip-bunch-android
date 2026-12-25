package com.capybanana.tripbunch.itinerary.data

import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.database.PendingGeocodeEntity
import com.capybanana.tripbunch.core.database.PlaceEntity
import com.capybanana.tripbunch.core.database.PlaceVoteEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.network.generated.apis.ItineraryApi
import com.capybanana.tripbunch.core.network.generated.models.EstimatedCost as ApiEstimatedCost
import com.capybanana.tripbunch.core.network.generated.models.ExpenseCategory
import com.capybanana.tripbunch.core.network.generated.models.PlaceCreate
import com.capybanana.tripbunch.core.network.generated.models.PlaceKind as ApiPlaceKind
import com.capybanana.tripbunch.core.network.generated.models.PlaceUpdate
import com.capybanana.tripbunch.core.network.generated.models.TripDayUpdate
import com.capybanana.tripbunch.core.sync.SyncEngine
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncOp
import com.capybanana.tripbunch.itinerary.domain.ItineraryRepository
import com.capybanana.tripbunch.itinerary.domain.model.LatLng
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceDraft
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import com.capybanana.tripbunch.trip.domain.model.DateChangeImpact
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toJavaInstant
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.net.URI
import java.util.UUID

/** Room tables + generated API + engine, shared by the repository and the sync participant. */
internal class ItineraryStore(val network: Network, val db: AppDatabase, val engine: SyncEngine, val clock: Clock) {
    val api = network.api(::ItineraryApi)
    val dao = db.itinerary()
    val json = network.json

    fun now(): String = dbTime(clock.now().toJavaInstant())

    /** Outbox rows of [entities], by entity id. */
    suspend fun pendingIds(vararg entities: String): Set<String> =
        db.outbox().all().filter { it.entity in entities }.map { it.entityId }.toSet()
}

/**
 * Itinerary on Room (LOCAL_DATA_MODEL): reads observe Room and work offline. Place writes and votes are offline-capable
 * (Room + outbox in one transaction, Domain Requirements §9.2); day writes are online (API, then the 2xx into Room).
 */
internal class RoomItineraryRepository(private val s: ItineraryStore) : ItineraryRepository {
    private val dao = s.dao

    /** Outbox state of each place (its own rows and its votes) → the PENDING / REJECTED badge (FR-SYNC-05). */
    private val placeSync: Flow<Map<String, SyncStatus>> = s.db.outbox().observeAll().map { rows ->
        rows.filter { it.entity == PLACE || it.entity == VOTE }.groupBy { it.entityId }.mapValues { (_, list) ->
            if (list.any { it.status == "rejected" }) SyncStatus.REJECTED else SyncStatus.PENDING
        }
    }

    override fun observeDays(tripId: TripId): Flow<List<TripDay>> = dao.observeDays(tripId.value).map { it.toDomain() }

    override fun observePlaces(tripId: TripId): Flow<List<Place>> = combine(
        dao.observePlaces(tripId.value),
        dao.observeTripVotes(tripId.value),
        s.db.trips().observeMembers(tripId.value),
        placeSync,
    ) { places, votes, members, sync ->
        val names = members.associate { it.id to it.displayName }
        // Latest "Muốn đi" first (SCR-029 FR-12).
        val voters = votes.sortedByDescending { it.createdAt }.groupBy({ it.placeId }, { MemberId(it.memberId) })
        places.sortedBy { it.position }.mapIndexed { rank, p ->
            p.toDomain(rank, voters[p.id].orEmpty(), names, sync[p.id] ?: SyncStatus.SYNCED, s.json)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observePlace(placeId: PlaceId): Flow<Place?> = dao.observePlace(placeId.value).flatMapLatest { row ->
        if (row == null) flowOf(null) else observePlaces(TripId(row.tripId)).map { all -> all.firstOrNull { it.id == placeId } }
    }

    override suspend fun createPlace(tripId: TripId, placeId: PlaceId, draft: PlaceDraft, createdBy: MemberId) {
        val create = PlaceCreate(
            id = UUID.fromString(placeId.value),
            position = keyAfter(lastPosition(tripId.value, draft.dayId?.value)),
            name = draft.name,
            dayId = draft.dayId?.let { UUID.fromString(it.value) },
            kind = draft.kind.toApi(),
            plannedStartTime = draft.plannedStart?.hhmm(),
            plannedDurationMin = draft.durationMin,
            estimatedCosts = draft.estimatedCosts.map { it.toApi() },
            note = draft.note,
            url = draft.url?.let(URI::create),
            category = draft.category.toApi(),
            address = draft.address,
            location = draft.location?.toApi(),
        )
        val now = s.now()
        val row = PlaceEntity(
            id = placeId.value, tripId = tripId.value, dayId = draft.dayId?.value, position = create.position,
            name = draft.name, kind = create.kind!!.value, plannedStartTime = create.plannedStartTime,
            plannedDurationMin = draft.durationMin, estimatedCosts = draft.estimatedCosts.toJson(s.json), note = draft.note,
            url = draft.url, category = create.category!!.value, address = draft.address, fromWishlist = draft.dayId == null,
            createdByMemberId = createdBy.value, createdAt = now, updatedAt = now, deletedAt = null, version = 1,
            lat = draft.location?.lat, lng = draft.location?.lng, locationManual = draft.location?.manual ?: false,
        )
        s.engine.record(tripId.value, SyncEntity.PLACE, placeId.value, SyncOp.CREATE, s.json.encodeToString(PlaceCreate.serializer(), create)) {
            dao.upsertPlace(row)
        }
    }

    override suspend fun updatePlace(placeId: PlaceId, draft: PlaceDraft) {
        val cur = current(placeId)
        val sameDay = cur.dayId == draft.dayId?.value
        record(
            cur,
            cur.copy(
                dayId = draft.dayId?.value,
                position = if (sameDay) cur.position else keyAfter(lastPosition(cur.tripId, draft.dayId?.value)),
                name = draft.name,
                kind = draft.kind.toApi().value,
                plannedStartTime = draft.plannedStart?.hhmm(),
                plannedDurationMin = draft.durationMin,
                estimatedCosts = draft.estimatedCosts.toJson(s.json),
                note = draft.note,
                url = draft.url,
                category = draft.category.toApi().value,
                address = draft.address,
                lat = draft.location?.lat,
                lng = draft.location?.lng,
                locationManual = draft.location?.manual ?: false,
            ),
        )
    }

    override suspend fun setLocation(placeId: PlaceId, location: LatLng?) {
        val cur = current(placeId)
        record(cur, cur.copy(lat = location?.lat, lng = location?.lng, locationManual = location?.manual ?: false))
    }

    override suspend fun markGeocodePending(placeId: PlaceId, address: String) =
        dao.upsertPendingGeocode(PendingGeocodeEntity(placeId.value, address))

    override suspend fun pendingGeocodes(): Map<PlaceId, String> = dao.pendingGeocodes().mapNotNull { row ->
        val place = dao.place(row.placeId)
        if (place != null && place.deletedAt == null && place.lat == null && place.address == row.address) {
            PlaceId(row.placeId) to row.address
        } else {
            dao.deletePendingGeocode(row.placeId) // deleted, located by someone, or address changed since
            null
        }
    }.toMap()

    override suspend fun clearGeocodePending(placeId: PlaceId) = dao.deletePendingGeocode(placeId.value)

    override suspend fun deletePlace(placeId: PlaceId) {
        val cur = current(placeId)
        s.engine.record(cur.tripId, SyncEntity.PLACE, cur.id, SyncOp.DELETE, "{}", baseVersion = cur.version) {
            dao.upsertPlace(cur.copy(deletedAt = s.now())) // tombstone until the server accepts the delete
        }
    }

    override suspend fun setVote(placeId: PlaceId, memberId: MemberId, voted: Boolean) {
        val cur = current(placeId)
        val payload = buildJsonObject { put("voted", voted) }.toString()
        s.engine.record(cur.tripId, SyncEntity.PLACE_VOTE, cur.id, if (voted) SyncOp.CREATE else SyncOp.DELETE, payload) {
            if (voted) dao.insertVotes(listOf(PlaceVoteEntity(cur.id, memberId.value, s.now()))) else dao.deleteVote(cur.id, memberId.value)
        }
    }

    /** One PATCH per place (FR-MAP-10), each placed last in its target day / Wishlist in the given order. */
    override suspend fun movePlaces(placeIds: List<PlaceId>, dayId: DayId?, start: LocalTime?, keepStart: Boolean) {
        for (id in placeIds) {
            val cur = current(id)
            record(
                cur,
                cur.copy(
                    dayId = dayId?.value,
                    position = keyAfter(lastPosition(cur.tripId, dayId?.value)),
                    plannedStartTime = if (keepStart) cur.plannedStartTime else start?.hhmm(),
                ),
            )
        }
    }

    /** Days follow their order when dates change: Day n keeps its id; days past the new count go (FR-MAP-01). */
    override suspend fun previewDateChange(tripId: TripId, start: LocalDate?, end: LocalDate?): DateChangeImpact {
        val days = dao.days(tripId.value)
        val newCount = when {
            start == null -> 0
            end == null -> maxOf(1, days.size) // days added one by one stay
            else -> start.daysUntil(end) + 1
        }
        val dropped = days.drop(newCount).map { it.id }.toSet()
        val moving = dao.places(tripId.value).count { it.kind == ApiPlaceKind.PLACE.value && it.dayId in dropped }
        return DateChangeImpact(newCount, dropped.size, moving)
    }

    override suspend fun addDay(tripId: TripId) {
        val day = s.network.call { s.api.addTripDay(UUID.fromString(tripId.value)) }
        dao.upsertDay(day.toEntity())
    }

    override suspend fun updateDay(dayId: DayId, note: String?) {
        val day = dao.day(dayId.value) ?: throw AppException(ErrorCode.NOT_FOUND)
        val updated = try {
            s.network.call {
                s.api.updateTripDay(UUID.fromString(day.tripId), UUID.fromString(day.id), TripDayUpdate(version = day.version, note = note))
            }
        } catch (e: AppException) {
            if (e.code == ErrorCode.VERSION_CONFLICT) s.engine.requestSync() // pull the newer day, then the user retries
            throw e
        }
        dao.upsertDay(updated.toEntity())
    }

    /** Local row + outbox row with only the changed fields (the server merges per field, BR-MAP-02). */
    private suspend fun record(cur: PlaceEntity, next: PlaceEntity) {
        val before = fields(cur)
        val after = fields(next)
        val changed = JsonObject(after.filter { (key, value) -> before[key] != value })
        if (changed.isEmpty()) return
        s.engine.record(cur.tripId, SyncEntity.PLACE, cur.id, SyncOp.UPDATE, changed.toString(), baseVersion = cur.version) {
            dao.upsertPlace(next.copy(updatedAt = s.now()))
        }
    }

    /** The editable fields of a row as `PlaceUpdate` JSON (generated serializer), without `version`. */
    private fun fields(p: PlaceEntity): JsonObject {
        val update = PlaceUpdate(
            version = 0,
            dayId = p.dayId?.let(UUID::fromString),
            position = p.position,
            name = p.name,
            kind = ApiPlaceKind.entries.first { it.value == p.kind },
            plannedStartTime = p.plannedStartTime,
            plannedDurationMin = p.plannedDurationMin,
            estimatedCosts = s.json.decodeFromString(ListSerializer(ApiEstimatedCost.serializer()), p.estimatedCosts),
            note = p.note,
            url = p.url?.let(URI::create),
            category = ExpenseCategory.entries.first { it.value == p.category },
            address = p.address,
            location = p.location()?.toApi(),
        )
        return JsonObject(s.json.encodeToJsonElement(PlaceUpdate.serializer(), update).jsonObject - "version")
    }

    private suspend fun current(placeId: PlaceId): PlaceEntity =
        dao.place(placeId.value)?.takeIf { it.deletedAt == null } ?: throw AppException(ErrorCode.NOT_FOUND)

    private suspend fun lastPosition(tripId: String, dayId: String?): String? =
        dao.places(tripId).filter { it.dayId == dayId }.maxOfOrNull { it.position }

    companion object {
        const val PLACE = "place"
        const val VOTE = "place_vote"
    }
}
