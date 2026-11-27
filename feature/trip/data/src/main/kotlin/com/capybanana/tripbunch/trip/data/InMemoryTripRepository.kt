package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.core.model.UuidV7
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.FxReference
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.MemberPreview
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.todayIn

internal class InMemoryTripRepository(private val store: TripStore) : TripRepository {

    // TODO(api): listTrips (+ Room `trips` Flow); the server sends member_count / member_preview with each Trip.
    override fun observeTrips(): Flow<List<Trip>> = combine(store.trips, store.members) { trips, members ->
        trips.map { it.withMembers(members) }
    }

    // TODO(api): getTrip
    override fun observeTrip(tripId: TripId): Flow<Trip?> = observeTrips().map { list -> list.firstOrNull { it.id == tripId } }

    /** What the server computes for `Trip.member_count` / `member_preview` (Owner first, then join order). */
    private fun Trip.withMembers(all: List<Member>): Trip {
        val active = all.filter { it.tripId == id && it.isActive }.sortedByDescending { it.isOwner }
        return copy(
            memberCount = active.size,
            memberPreview = active.take(MEMBER_PREVIEW_MAX).map { MemberPreview(it.id, it.displayName, it.isPlaceholder) },
        )
    }

    // TODO(api): createTrip
    override suspend fun createTrip(tripId: TripId, draft: TripDraft): Trip {
        delay(TripStore.WRITE_DELAY)
        val owner = MemberId(UuidV7.generate())
        val trip = Trip(
            id = tripId,
            title = draft.title,
            icon = draft.icon,
            color = draft.color,
            description = draft.description,
            startDate = draft.startDate,
            endDate = draft.endDate,
            destinationName = draft.destinationName,
            timeZone = draft.timeZone,
            baseCurrency = draft.baseCurrency,
            status = TripStatus.PLANNING,
            archivedAt = null,
            myMemberId = owner,
            myRole = MemberRole.OWNER,
            isFavorite = false,
            favoritedAt = null,
            joinUrl = store.inviteLinks.linkFor(UuidV7.generate().replace("-", "").take(22)),
            hasExpenses = false,
            version = 1,
        )
        val newMembers = listOf(Member(owner, tripId, OWNER_NAME, MemberRole.OWNER, false, false, isMe = true)) +
            draft.placeholderNames.map { name ->
                Member(MemberId(UuidV7.generate()), tripId, name.trim(), MemberRole.PARTICIPANT, true, false, isMe = false)
            }
        store.trips.update { it + trip }
        store.members.update { it + newMembers }
        return trip
    }

    // TODO(api): updateTrip
    override suspend fun updateTrip(tripId: TripId, draft: TripDraft): List<String> {
        delay(TripStore.WRITE_DELAY)
        mutate(tripId) { trip ->
            if (trip.hasExpenses && trip.baseCurrency != draft.baseCurrency) throw AppException(ErrorCode.VALIDATION_FAILED)
            trip.copy(
                title = draft.title,
                icon = draft.icon,
                color = draft.color,
                description = draft.description,
                startDate = draft.startDate,
                endDate = draft.endDate,
                destinationName = draft.destinationName,
                baseCurrency = draft.baseCurrency,
                version = trip.version + 1,
            )
        }
        return emptyList() // Server returns `moved_to_wishlist`; the placeholder never moves places.
    }

    // TODO(api): deleteTrip
    override suspend fun deleteTrip(tripId: TripId) {
        delay(TripStore.WRITE_DELAY)
        store.trips.update { list -> list.filterNot { it.id == tripId } }
    }

    // TODO(api): favoriteTrip / unfavoriteTrip (outbox entity trip_favorite)
    override suspend fun setFavorite(tripId: TripId, favorite: Boolean) {
        delay(LOCAL_WRITE_DELAY)
        mutate(tripId) {
            it.copy(
                isFavorite = favorite,
                favoritedAt = if (favorite) store.clock.now() else null,
                favoriteSyncStatus = SyncStatus.PENDING,
            )
        }
    }

    // TODO(api): startTrip
    override suspend fun startTrip(tripId: TripId) = transition(tripId, TripStatus.PLANNING) { trip ->
        trip.copy(status = TripStatus.ONGOING, startDate = trip.startDate ?: store.clock.todayIn(trip.timeZone))
    }

    // TODO(api): endTrip — `/end` returns settled right away when every balance is 0 (FR-SET-12).
    override suspend fun endTrip(tripId: TripId) = transition(tripId, TripStatus.PLANNING, TripStatus.ONGOING) { trip ->
        trip.copy(status = if (trip.hasExpenses) TripStatus.SETTLING else TripStatus.SETTLED)
    }

    // TODO(api): reopenTrip
    override suspend fun reopenTrip(tripId: TripId) = transition(tripId, TripStatus.SETTLING, TripStatus.SETTLED) {
        it.copy(status = TripStatus.ONGOING)
    }

    // TODO(api): archiveTrip
    override suspend fun archiveTrip(tripId: TripId) {
        delay(TripStore.WRITE_DELAY)
        mutate(tripId) { it.copy(archivedAt = store.clock.now()) }
    }

    // TODO(api): unarchiveTrip
    override suspend fun unarchiveTrip(tripId: TripId) {
        delay(TripStore.WRITE_DELAY)
        mutate(tripId) { it.copy(archivedAt = null) }
    }

    // TODO(api): leaveTrip
    override suspend fun leaveTrip(tripId: TripId) {
        delay(TripStore.WRITE_DELAY)
        store.trips.update { list -> list.filterNot { it.id == tripId } }
    }

    // TODO(api): transferOwner
    override suspend fun transferOwner(tripId: TripId, to: MemberId) {
        delay(TripStore.WRITE_DELAY)
        store.members.update { list ->
            list.map { m ->
                when {
                    m.tripId != tripId -> m
                    m.id == to -> m.copy(role = MemberRole.OWNER)
                    m.role == MemberRole.OWNER -> m.copy(role = MemberRole.PARTICIPANT)
                    else -> m
                }
            }
        }
        mutate(tripId) { it.copy(myRole = MemberRole.PARTICIPANT) }
    }

    // TODO(api): getTripFxRates
    override fun observeFxRates(tripId: TripId): Flow<List<FxRate>> = store.fxRates.map { it[tripId].orEmpty() }

    // TODO(api): updateTripFxRates
    override suspend fun updateFxRate(tripId: TripId, currency: CurrencyCode, rate: String) {
        delay(TripStore.WRITE_DELAY)
        store.fxRates.update { all ->
            val current = all[tripId].orEmpty().filterNot { it.currency == currency }
            all + (tripId to current + FxRate(currency, rate, TripStore.REFERENCE_RATES[currency]))
        }
    }

    // TODO(api): getFxReference
    override suspend fun getFxReference(currency: CurrencyCode, base: CurrencyCode): FxReference? {
        if (base != CurrencyCode.VND) return null
        val rate = TripStore.REFERENCE_RATES[currency] ?: return null
        return FxReference(currency, rate, store.clock.todayIn(kotlinx.datetime.TimeZone.UTC))
    }

    private suspend fun transition(tripId: TripId, vararg from: TripStatus, change: (Trip) -> Trip) {
        delay(TripStore.WRITE_DELAY)
        val trip = store.trip(tripId) ?: throw AppException(ErrorCode.NOT_FOUND)
        if (trip.isArchived) throw AppException(ErrorCode.TRIP_LOCKED)
        if (trip.status !in from) throw AppException(ErrorCode.INVALID_TRANSITION)
        mutate(tripId, change)
    }

    private fun mutate(tripId: TripId, change: (Trip) -> Trip) {
        if (store.trip(tripId) == null) throw AppException(ErrorCode.NOT_FOUND)
        store.trips.update { list -> list.map { if (it.id == tripId) change(it) else it } }
    }

    private companion object {
        const val LOCAL_WRITE_DELAY = 100L
        const val OWNER_NAME = "Minh"
    }
}

private const val MEMBER_PREVIEW_MAX = 3
