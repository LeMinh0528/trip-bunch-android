package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.network.generated.models.Member as ApiMember
import com.capybanana.tripbunch.core.network.generated.models.Trip as ApiTrip
import com.capybanana.tripbunch.core.network.generated.models.TripFxRates as ApiTripFxRates
import com.capybanana.tripbunch.core.sync.ChangeItem
import com.capybanana.tripbunch.core.sync.Mutation
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncParticipant
import kotlinx.datetime.toJavaInstant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.OffsetDateTime
import java.time.ZoneOffset

/** The Trip domain's part of the sync engine: trips, members, FX rates in Room; `trip_favorite` in the outbox. */
internal class TripSync(private val store: TripStore) : SyncParticipant {
    private val dao = store.dao
    private val json = store.network.json

    override val entities = setOf("trips", "trip_members", "trip_fx_rates")
    override val outbox = setOf(SyncEntity.TRIP_FAVORITE)

    override suspend fun apply(item: ChangeItem) {
        val data = item.data
        when (item.entity) {
            // A deleted trip is forgotten by the engine itself.
            "trips" -> if (data != null) store.putServerTrip(json.decodeFromJsonElement(ApiTrip.serializer(), data), own = false)
            "trip_members" -> if (data == null) {
                dao.deleteMember(item.id)
            } else {
                val member = json.decodeFromJsonElement(ApiMember.serializer(), data)
                val local = dao.member(item.id)
                if (local == null || member.version > local.version) dao.upsertMembers(listOf(member.toEntity()))
            }
            // version null: the whole table of the trip is replaced (AC-SYNC-10); `id` = trip_id.
            "trip_fx_rates" -> if (data == null) {
                dao.deleteFxRates(item.id)
            } else {
                dao.replaceFxRates(item.id, json.decodeFromJsonElement(ApiTripFxRates.serializer(), data).toEntities(item.id))
            }
        }
    }

    override suspend fun clearTrip(tripId: String, gone: Boolean) {
        dao.deleteMembers(tripId)
        dao.deleteFxRates(tripId)
        if (gone) dao.deleteTrip(tripId) // a full reload keeps the row: the snapshot replaces it, join_url survives
    }

    /** `{"favorite": bool}` → PUT / DELETE favorite with X-Client-At. 204: the next pull brings the server's columns. */
    override suspend fun send(mutation: Mutation): suspend () -> Unit {
        val favorite = Json.parseToJsonElement(mutation.payload).jsonObject["favorite"]!!.jsonPrimitive.boolean
        val tripId = uuidOf(mutation.tripId)
        val at = OffsetDateTime.ofInstant(mutation.clientAt.toJavaInstant(), ZoneOffset.UTC)
        store.network.call {
            if (favorite) store.tripsApi.favoriteTrip(tripId, at) else store.tripsApi.unfavoriteTrip(tripId, at)
        }
        return {}
    }

    override suspend fun label(mutation: Mutation): String = dao.trip(mutation.tripId)?.title ?: mutation.entityId

    /**
     * listTrips (active + archived, every page) → Room; a local trip missing from the list is one I left or was
     * removed from (FR-SYNC-08). Any failure leaves Room as it is.
     */
    suspend fun refreshIndex() {
        val all = listOf(false, true).flatMap { archived ->
            buildList {
                var cursor: String? = null
                do {
                    val page = store.network.call { store.tripsApi.listTrips(archived = archived, cursor = cursor, limit = PAGE) }
                    addAll(page.items)
                    cursor = page.nextCursor
                } while (cursor != null)
            }
        }
        val ids = all.map { it.id.toString() }.toSet()
        store.db.transaction {
            all.forEach { store.putServerTrip(it, own = false) }
            (dao.tripIds() - ids).forEach { store.engine.forget(it) }
        }
    }

    private companion object {
        const val PAGE = 100
    }
}
