package com.capybanana.tripbunch.expense.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.FxReference
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Only the fx reads are used by the tests; everything else fails loudly. */
internal class FakeTripRepository(
    private val rates: List<FxRate> = emptyList(),
    private val reference: FxReference? = null,
) : TripRepository {
    override fun observeFxRates(tripId: TripId): Flow<List<FxRate>> = flowOf(rates)
    override suspend fun getFxReference(currency: CurrencyCode, base: CurrencyCode): FxReference? = reference

    override fun observeTrips(): Flow<List<Trip>> = TODO()
    override fun observeTrip(tripId: TripId): Flow<Trip?> = TODO()
    override suspend fun createTrip(tripId: TripId, draft: TripDraft): Trip = TODO()
    override suspend fun updateTrip(tripId: TripId, draft: TripDraft): List<String> = TODO()
    override suspend fun deleteTrip(tripId: TripId) = TODO()
    override suspend fun setFavorite(tripId: TripId, favorite: Boolean) = TODO()
    override suspend fun startTrip(tripId: TripId) = TODO()
    override suspend fun endTrip(tripId: TripId) = TODO()
    override suspend fun reopenTrip(tripId: TripId) = TODO()
    override suspend fun archiveTrip(tripId: TripId) = TODO()
    override suspend fun unarchiveTrip(tripId: TripId) = TODO()
    override suspend fun setChatEnabled(tripId: TripId, enabled: Boolean) = TODO()
    override suspend fun leaveTrip(tripId: TripId) = TODO()
    override suspend fun transferOwner(tripId: TripId, to: MemberId) = TODO()
    override suspend fun updateFxRate(tripId: TripId, currency: CurrencyCode, rate: String) = TODO()
}
