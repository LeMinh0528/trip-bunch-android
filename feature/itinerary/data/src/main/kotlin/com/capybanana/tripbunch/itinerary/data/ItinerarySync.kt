package com.capybanana.tripbunch.itinerary.data

import com.capybanana.tripbunch.core.database.PlaceVoteEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.network.generated.models.Place as ApiPlace
import com.capybanana.tripbunch.core.network.generated.models.PlaceCreate
import com.capybanana.tripbunch.core.network.generated.models.PlaceVotes as ApiPlaceVotes
import com.capybanana.tripbunch.core.network.generated.models.TripDay as ApiTripDay
import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.sync.ChangeItem
import com.capybanana.tripbunch.core.sync.Mutation
import com.capybanana.tripbunch.core.sync.SyncEngine
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncOp
import com.capybanana.tripbunch.core.sync.SyncParticipant
import com.capybanana.tripbunch.itinerary.data.RoomItineraryRepository.Companion.PLACE
import com.capybanana.tripbunch.itinerary.data.RoomItineraryRepository.Companion.VOTE
import com.capybanana.tripbunch.itinerary.domain.ItineraryRepository
import kotlinx.datetime.Clock
import kotlinx.datetime.toJavaInstant
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/** The itinerary's part of the sync engine: trip_days, places, place_votes in Room; `place` / `place_vote` outbox. */
internal class ItinerarySync(private val s: ItineraryStore) : SyncParticipant {
    private val dao = s.dao
    private val json = s.json

    override val entities = setOf("trip_days", "places", "place_votes")
    override val outbox = setOf(SyncEntity.PLACE, SyncEntity.PLACE_VOTE)

    override suspend fun apply(item: ChangeItem) {
        val data = item.data
        when (item.entity) {
            "trip_days" -> if (data == null) {
                dao.deleteDay(item.id)
            } else {
                val day = json.decodeFromJsonElement(ApiTripDay.serializer(), data)
                val local = dao.day(item.id)
                if (local == null || day.version > local.version) dao.upsertDay(day.toEntity())
            }
            // A place with changes still in the outbox keeps its local draft; the 2xx of the send overwrites it
            // (LOCAL_DATA_MODEL §2, like the trip_favorite rule).
            "places" -> if (item.id !in s.pendingIds(PLACE)) {
                val place = data?.let { json.decodeFromJsonElement(ApiPlace.serializer(), it) }
                val local = dao.place(item.id)
                when {
                    place == null || place.deletedAt != null -> {
                        dao.deleteVotes(item.id)
                        dao.deletePlace(item.id)
                    }
                    local == null || place.version > local.version -> dao.upsertPlace(place.toEntity(json))
                }
            }
            // version null: every vote of the place is replaced; `id` = place_id.
            "place_votes" -> if (item.id !in s.pendingIds(VOTE)) {
                val votes = data?.let { json.decodeFromJsonElement(ApiPlaceVotes.serializer(), it).votes }.orEmpty()
                dao.replaceVotes(item.id, votes.map { PlaceVoteEntity(item.id, it.memberId.toString(), dbTime(it.createdAt.toInstant())) })
            }
        }
    }

    /** Full reload keeps places with unsent changes (their local draft is the only copy); leaving drops everything. */
    override suspend fun clearTrip(tripId: String, gone: Boolean) {
        val keep = if (gone) emptySet() else s.pendingIds(PLACE, VOTE)
        if (keep.isEmpty()) return dao.clearTrip(tripId)
        dao.clearTripDays(tripId)
        dao.places(tripId).filter { it.id !in keep }.forEach {
            dao.deleteVotes(it.id)
            dao.deletePlace(it.id)
        }
    }

    override suspend fun send(mutation: Mutation): suspend () -> Unit {
        val id = UUID.fromString(mutation.entityId)
        val at = OffsetDateTime.ofInstant(mutation.clientAt.toJavaInstant(), ZoneOffset.UTC)
        if (mutation.entity == SyncEntity.PLACE_VOTE) {
            val voted = json.parseToJsonElement(mutation.payload).jsonObject["voted"]!!.jsonPrimitive.boolean
            s.network.call { if (voted) s.api.votePlace(id, at) else s.api.unvotePlace(id, at) }
            return {} // the next pull brings the server's vote list
        }
        // The local row's version: my previous change's 2xx already moved it, so a second edit of the same place does
        // not 409 against my own first one. Pulls skip pending places, so it is still the version I edited from.
        val version = dao.place(mutation.entityId)?.version ?: mutation.baseVersion ?: 1
        return when (mutation.op) {
            SyncOp.CREATE -> {
                val body = json.decodeFromString(PlaceCreate.serializer(), mutation.payload)
                val place = s.network.call { s.api.createPlace(UUID.fromString(mutation.tripId), body, at) }
                ({ putOwn(place) })
            }
            SyncOp.UPDATE -> {
                val body = JsonObject(json.parseToJsonElement(mutation.payload).jsonObject + ("version" to JsonPrimitive(version)))
                val res = s.network.patchJson("/places/$id", body, mapOf("X-Client-At" to at.toString()))
                val place = json.decodeFromJsonElement(ApiPlace.serializer(), res!!)
                ({ putOwn(place) })
            }
            SyncOp.DELETE -> {
                try {
                    s.network.call { s.api.deletePlace(id, version, at) }
                } catch (e: AppException) {
                    if (e.code != ErrorCode.NOT_FOUND) throw e // already gone = done
                }
                ({
                    dao.deleteVotes(mutation.entityId)
                    dao.deletePlace(mutation.entityId)
                })
            }
        }
    }

    /** 409: the server's place replaces the local draft (FR-SYNC-04); a delete that lost shows the place again. */
    override suspend fun applyCurrent(mutation: Mutation, current: String?) {
        if (mutation.entity != SyncEntity.PLACE || current == null) return
        val place = json.decodeFromString(ApiPlace.serializer(), current)
        if (place.deletedAt != null) dao.deletePlace(place.id.toString()) else dao.upsertPlace(place.toEntity(json))
    }

    override suspend fun label(mutation: Mutation): String = dao.place(mutation.entityId)?.name ?: mutation.entityId

    /** My own 2xx overwrites the row, except a later delete still in the outbox keeps its tombstone. */
    private suspend fun putOwn(place: ApiPlace) {
        val tombstone = dao.place(place.id.toString())?.deletedAt
        dao.upsertPlace(place.toEntity(json).let { if (tombstone != null) it.copy(deletedAt = tombstone) else it })
    }
}

/** Public builder: the Room repository, plugged into the sync engine. */
fun itineraryRepository(network: Network, db: AppDatabase, engine: SyncEngine, clock: Clock = Clock.System): ItineraryRepository {
    val store = ItineraryStore(network, db, engine, clock)
    engine.register(ItinerarySync(store))
    return RoomItineraryRepository(store)
}
