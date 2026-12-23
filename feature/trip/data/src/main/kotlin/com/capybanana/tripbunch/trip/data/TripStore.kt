package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.database.TripEntity
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.network.generated.apis.ChatApi
import com.capybanana.tripbunch.core.network.generated.apis.JoinApi
import com.capybanana.tripbunch.core.network.generated.apis.MembersApi
import com.capybanana.tripbunch.core.network.generated.apis.TripsApi
import com.capybanana.tripbunch.core.network.generated.models.FxReference as ApiFxReference
import com.capybanana.tripbunch.core.network.generated.models.Trip as ApiTrip
import com.capybanana.tripbunch.core.sync.SyncEngine
import com.capybanana.tripbunch.trip.domain.JoinRepository
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.JoinRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate

/**
 * Trip data on Room (source of truth for reads, LOCAL_DATA_MODEL) + the generated API for online-only writes.
 * Join requests and the FX reference table are not mirrored in Room (not in LOCAL_DATA_MODEL §3): memory, online.
 */
internal class TripStore(val network: Network, val db: AppDatabase, val engine: SyncEngine, val clock: Clock) {
    val tripsApi = network.api(::TripsApi)
    val membersApi = network.api(::MembersApi)
    val joinApi = network.api(::JoinApi)
    val chatApi = network.api(::ChatApi)
    val dao = db.trips()

    val joinRequests = MutableStateFlow<Map<TripId, List<JoinRequest>>>(emptyMap())
    var fxReference: Pair<LocalDate, ApiFxReference>? = null

    /** Signed-in user id, for Member.isMe. */
    val me: Flow<String?> = network.session.session.map { it?.user?.id?.toString() }.distinctUntilChanged()

    suspend fun meNow(): String? = me.first()

    /**
     * A Trip payload from the server (LOCAL_DATA_MODEL §2): the whole row when newer (or [own] 2xx response), else only
     * the viewer columns (member_count, member_preview, my_*, favourite). A favourite toggle still in the outbox wins.
     * Every trip row passes here, so an archived one also drops its local chat messages.
     */
    suspend fun putServerTrip(api: ApiTrip, own: Boolean) {
        val local = dao.trip(api.id.toString())
        val server = api.toEntity(local)
        var row = if (own || local == null || api.version > local.version) {
            server
        } else {
            local.copy(
                memberCount = server.memberCount,
                memberPreview = server.memberPreview,
                myMemberId = server.myMemberId,
                myRole = server.myRole,
                isFavorite = server.isFavorite,
                favoritedAt = server.favoritedAt,
            )
        }
        if (local != null && db.outbox().count(local.id, FAVORITE) > 0) {
            row = row.copy(isFavorite = local.isFavorite, favoritedAt = local.favoritedAt)
        }
        dao.upsertTrip(row)
        // Archiving deleted every chat message on the server (CHAT.md R7, §7.4); unsent ones stay in the outbox.
        if (row.archivedAt != null) db.chat().deleteTrip(row.id)
    }

    /** `trip_favorite` rows in the outbox → the favourite badge of each trip (FR-SYNC-05). */
    val favoriteSync: Flow<Map<String, SyncStatus>> = db.outbox().observeAll().map { rows ->
        rows.filter { it.entity == FAVORITE }.groupBy { it.tripId }.mapValues { (_, list) ->
            if (list.any { it.status == "rejected" }) SyncStatus.REJECTED else SyncStatus.PENDING
        }
    }

    /** Local facts the API Trip lacks: favourite outbox state, trips with expenses (base currency locked, FR-TRIP-03). */
    val local: Flow<LocalTripState> = combine(favoriteSync, db.expenses().observeTripsWithExpenses()) { favorite, withExpenses ->
        LocalTripState(favorite, withExpenses.toSet())
    }

    fun TripEntity.domain(state: LocalTripState) = toDomain(state.favorite[id] ?: SyncStatus.SYNCED, id in state.withExpenses)

    companion object {
        const val FAVORITE = "trip_favorite"
    }
}

internal data class LocalTripState(val favorite: Map<String, SyncStatus> = emptyMap(), val withExpenses: Set<String> = emptySet())

/** Public builder: one store behind the three trip-domain repositories, plugged into the sync engine. */
class TripData internal constructor(store: TripStore) {
    val trips: TripRepository = RoomTripRepository(store)
    private val memberStore = RoomMemberRepository(store)
    val members: MemberRepository = memberStore
    val join: JoinRepository = NetworkJoinRepository(store)

    init {
        val sync = TripSync(store)
        store.engine.register(sync)
        store.engine.tripIndex = sync::refreshIndex
        store.engine.joinRequestChanged = memberStore::joinRequestChanged
    }
}

fun tripData(network: Network, db: AppDatabase, engine: SyncEngine, clock: Clock = Clock.System): TripData =
    TripData(TripStore(network, db, engine, clock))
