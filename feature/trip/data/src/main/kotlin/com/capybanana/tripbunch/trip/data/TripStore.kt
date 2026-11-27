package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.InviteLinkParser
import com.capybanana.tripbunch.trip.domain.JoinRepository
import com.capybanana.tripbunch.trip.domain.MemberRepository
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.JoinRequest
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.MyJoinRequest
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.Clock

/**
 * ponytail: shared in-memory tables standing in for Room `trips`, `trip_members`, `trip_fx_rates`
 * and the online-only join request endpoints. Lost on process death; swap for :core:database + :core:network.
 */
internal class TripStore(val clock: Clock, val inviteLinks: InviteLinkParser, debugSamples: Boolean = false) {
    val trips = MutableStateFlow(TripSeed.trips(clock, inviteLinks, debugSamples))
    val members = MutableStateFlow(TripSeed.members(debugSamples))
    val joinRequests = MutableStateFlow(TripSeed.joinRequests(clock, debugSamples))
    val fxRates = MutableStateFlow<Map<TripId, List<FxRate>>>(TripSeed.fxRates())
    val myJoinRequests = MutableStateFlow<Map<String, MyJoinRequest>>(emptyMap())

    fun membersOf(tripId: TripId): List<Member> = members.value.filter { it.tripId == tripId }

    fun trip(tripId: TripId): Trip? = trips.value.firstOrNull { it.id == tripId }

    fun requestsOf(tripId: TripId): List<JoinRequest> = joinRequests.value.filter { it.tripId == tripId }

    companion object {
        const val WRITE_DELAY = 400L
        val REFERENCE_RATES = mapOf(
            CurrencyCode("USD") to "25380",
            CurrencyCode("EUR") to "27500",
            CurrencyCode("THB") to "718",
            CurrencyCode("JPY") to "170",
        )
    }
}

/** Public builder: one store behind the three trip-domain repositories. */
class TripData internal constructor(store: TripStore) {
    val trips: TripRepository = InMemoryTripRepository(store)
    val members: MemberRepository = InMemoryMemberRepository(store)
    val join: JoinRepository = InMemoryJoinRepository(store)
}

/** [debugSamples]: debug builds only, extra long sample trips (see [TripSeed.trips]). */
fun tripData(inviteLinks: InviteLinkParser, clock: Clock = Clock.System, debugSamples: Boolean = false): TripData =
    TripData(TripStore(clock, inviteLinks, debugSamples))
