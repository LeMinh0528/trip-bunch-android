package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.network.generated.models.TransferOwnerRequest
import com.capybanana.tripbunch.core.network.generated.models.TripChatUpdate
import com.capybanana.tripbunch.core.network.generated.models.TripCreate
import com.capybanana.tripbunch.core.network.generated.models.TripFxRateInput
import com.capybanana.tripbunch.core.network.generated.models.TripFxRatesUpdate
import com.capybanana.tripbunch.core.network.generated.models.TripUpdate
import com.capybanana.tripbunch.core.network.generated.models.TripUpdated
import com.capybanana.tripbunch.core.network.generated.models.Trip as ApiTrip
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncOp
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.FxReference
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaInstant
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toKotlinLocalDate
import kotlinx.datetime.todayIn
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Reads: Room Flows (work offline; the engine fills Room from listTrips + delta pull). Writes: online-only API call,
 * then the 2xx response into Room — except the favourite toggle, which goes through the outbox (FR-TRIP-18, §9.2).
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RoomTripRepository(private val store: TripStore) : TripRepository {
    private val api = store.tripsApi
    private val dao = store.dao

    override fun observeTrips(): Flow<List<Trip>> =
        combine(dao.observeTrips(), store.local) { rows, sync -> with(store) { rows.map { it.domain(sync) } } }
            .onStart { store.engine.requestSync() }

    override fun observeTrip(tripId: TripId): Flow<Trip?> =
        combine(dao.observeTrip(tripId.value), store.local) { row, sync -> with(store) { row?.domain(sync) } }
            .distinctUntilChanged()
            .onStart { store.engine.requestSync() }

    private suspend fun put(trip: ApiTrip) = store.putServerTrip(trip, own = true)

    private suspend fun reload(tripId: TripId) = put(store.network.call { api.getTrip(tripId.uuid()) })

    private suspend fun local(tripId: TripId): Trip =
        with(store) { dao.trip(tripId.value)?.domain(LocalTripState()) } ?: throw AppException(ErrorCode.NOT_FOUND)

    override suspend fun createTrip(tripId: TripId, draft: TripDraft): Trip {
        val created = store.network.call {
            api.createTrip(
                TripCreate(
                    id = tripId.uuid(),
                    title = draft.title,
                    description = draft.description,
                    icon = draft.icon.toApi(),
                    baseCurrency = draft.baseCurrency.code,
                    color = draft.color.toApi(),
                    timezone = draft.timeZone.id,
                    startDate = draft.startDate?.toJavaLocalDate(),
                    endDate = draft.endDate?.toJavaLocalDate(),
                    destinationName = draft.destinationName,
                    placeholders = draft.placeholderNames.takeIf { it.isNotEmpty() },
                ),
            )
        }
        store.db.transaction {
            put(created.trip)
            dao.setJoinUrl(tripId.value, created.joinLink.url.toString())
            dao.upsertMembers(created.members.map { it.toEntity() })
        }
        store.engine.requestSync() // first pull sets the cursor
        return local(tripId)
    }

    /**
     * Sends every draft field (null clears an optional one, TripUpdate) with the local version. VERSION_CONFLICT → the
     * latest trip replaces the local row before the error reaches the screen (server wins, Domain Requirements §9).
     * ponytail: `moved_to_wishlist` holds place ids, the itinerary is still in-memory → no names returned yet.
     */
    override suspend fun updateTrip(tripId: TripId, draft: TripDraft): List<String> {
        val current = local(tripId)
        val updated = try {
            store.network.call {
                api.updateTrip(
                    tripId.uuid(),
                    TripUpdate(
                        version = current.version,
                        title = draft.title,
                        description = draft.description,
                        icon = draft.icon.toApi(),
                        color = draft.color.toApi(),
                        startDate = draft.startDate?.toJavaLocalDate(),
                        endDate = draft.endDate?.toJavaLocalDate(),
                        destinationName = draft.destinationName,
                        baseCurrency = draft.baseCurrency.code,
                    ),
                )
            }
        } catch (e: AppException) {
            if (e.code == ErrorCode.VERSION_CONFLICT) runCatching { reload(tripId) }
            throw e
        }
        // TripUpdated = Trip + moved_to_wishlist: re-read as a Trip (unknown keys ignored).
        val json = store.network.json
        put(json.decodeFromJsonElement(ApiTrip.serializer(), json.encodeToJsonElement(TripUpdated.serializer(), updated)))
        // The server moved places off dropped days (FR-MAP-01): names from the local rows, before the pull refreshes them.
        val moved = updated.movedToWishlist.map { it.toString() }
        val names = if (moved.isEmpty()) emptyList() else store.db.itinerary().names(moved)
        store.engine.requestSync()
        return names
    }

    override suspend fun deleteTrip(tripId: TripId) {
        store.network.call { api.deleteTrip(tripId.uuid()) }
        store.engine.forget(tripId.value)
    }

    /** Offline-capable (AC-SYNC-11): local row + outbox row in one transaction; the engine sends it. */
    override suspend fun setFavorite(tripId: TripId, favorite: Boolean) {
        val at = if (favorite) dbTime(store.clock.now().toJavaInstant()) else null
        store.engine.record(
            tripId = tripId.value,
            entity = SyncEntity.TRIP_FAVORITE,
            entityId = tripId.value,
            op = SyncOp.UPDATE,
            payload = """{"favorite":$favorite}""",
        ) { dao.setFavorite(tripId.value, favorite, at) }
    }

    override suspend fun startTrip(tripId: TripId) = put(store.network.call { api.startTrip(tripId.uuid()) })

    // The server creates / cancels the settlement plan in the same transaction: pull so it reaches Room now.
    override suspend fun endTrip(tripId: TripId) = put(store.network.call { api.endTrip(tripId.uuid()) }).also { store.engine.requestSync() }

    override suspend fun reopenTrip(tripId: TripId) = put(store.network.call { api.reopenTrip(tripId.uuid()) }).also { store.engine.requestSync() }

    override suspend fun archiveTrip(tripId: TripId) = put(store.network.call { api.archiveTrip(tripId.uuid()) })

    override suspend fun unarchiveTrip(tripId: TripId) = put(store.network.call { api.unarchiveTrip(tripId.uuid()) })

    /** 409 TRIP_LOCKED (archived on another device): reload the trip so the switch hides, then report it. */
    override suspend fun setChatEnabled(tripId: TripId, enabled: Boolean) {
        try {
            put(store.network.call { store.chatApi.setTripChat(tripId.uuid(), TripChatUpdate(enabled)) })
        } catch (e: AppException) {
            if (e.code == ErrorCode.TRIP_LOCKED) runCatching { reload(tripId) }
            throw e
        }
    }

    override suspend fun leaveTrip(tripId: TripId) {
        store.network.call { store.membersApi.leaveTrip(tripId.uuid()) }
        store.engine.forget(tripId.value)
    }

    override suspend fun transferOwner(tripId: TripId, to: MemberId) {
        store.network.call { store.membersApi.transferOwner(tripId.uuid(), TransferOwnerRequest(uuidOf(to.value))) }
        reload(tripId)
        refreshMembers(store, tripId)
    }

    override fun observeFxRates(tripId: TripId): Flow<List<FxRate>> =
        dao.observeFxRates(tripId.value).mapLatest { rows ->
            val base = dao.trip(tripId.value)?.baseCurrency?.let(::CurrencyCode)
            rows.map { r ->
                val currency = CurrencyCode(r.currency)
                FxRate(currency, r.rateToBase, base?.let { referenceRate(currency, it) })
            }
        }.onStart { store.engine.requestSync() }

    override suspend fun updateFxRate(tripId: TripId, currency: CurrencyCode, rate: String) {
        val rates = store.network.call {
            api.updateTripFxRates(tripId.uuid(), TripFxRatesUpdate(listOf(TripFxRateInput(currency.code, rate))))
        }
        dao.replaceFxRates(tripId.value, rates.toEntities(tripId.value))
    }

    override suspend fun getFxReference(currency: CurrencyCode, base: CurrencyCode): FxReference? {
        val asOf = store.fxReferenceTable()?.asOf?.toKotlinLocalDate() ?: return null
        return referenceRate(currency, base)?.let { FxReference(currency, it, asOf) }
    }

    /** Cross rate from the per-USD table: 1 [currency] = per_usd(base) / per_usd(currency) [base] (FR-TRIP-19). */
    private suspend fun referenceRate(currency: CurrencyCode, base: CurrencyCode): String? {
        val rates = store.fxReferenceTable()?.rates ?: return null
        val perCurrency = rates[currency.code]?.toBigDecimalOrNull() ?: return null
        val perBase = rates[base.code]?.toBigDecimalOrNull() ?: return null
        if (perCurrency.signum() == 0) return null
        return perBase.divide(perCurrency, RATE_SCALE, RoundingMode.HALF_EVEN).stripTrailingZeros().toPlainString()
    }

    /**
     * `/fx/reference` at most once per UTC day; null offline (FR-TRIP-19).
     * ponytail: memory only, not the `fx_reference_rates` table of LOCAL_DATA_MODEL §3; persist it if offline forms need it.
     */
    private suspend fun TripStore.fxReferenceTable() = fxReference
        ?.takeIf { it.first == clock.todayIn(TimeZone.UTC) }?.second
        ?: runCatching { network.call { tripsApi.getFxReference() } }.getOrNull()
            ?.also { fxReference = clock.todayIn(TimeZone.UTC) to it }

    private companion object {
        const val RATE_SCALE = 8
    }
}

/** listMembers → Room (the whole list of the trip); shared by the trip and member repositories. */
internal suspend fun refreshMembers(store: TripStore, tripId: TripId) {
    val items = store.network.call { store.membersApi.listMembers(tripId.uuid()) }.items
    store.dao.replaceMembers(tripId.value, items.map { it.toEntity() })
}

private fun String.toBigDecimalOrNull(): BigDecimal? = runCatching { BigDecimal(this) }.getOrNull()
