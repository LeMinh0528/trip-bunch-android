package com.capybanana.tripbunch.itinerary.domain

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.FxReference
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TripDateUseCasesTest {
    private val tripId = TripId("t1")
    private val draft = TripDraft(
        title = "  Đà Lạt  ", icon = TripIcon.entries.first(), color = TripColor.entries.first(), description = "Đi chơi",
        startDate = LocalDate(2026, 12, 12), endDate = LocalDate(2026, 12, 13), destinationName = null,
        timeZone = TimeZone.UTC, baseCurrency = CurrencyCode.VND,
    )

    @Test
    fun savesTrimmedTripAndReturnsPlacesTheServerMoved() = runBlocking {
        val trips = RecordingTrips(moved = listOf("Langbiang"))
        val moved = UpdateTripUseCase(trips)(tripId, draft)
        assertEquals("Đà Lạt", trips.saved?.title)
        assertEquals(listOf("Langbiang"), moved)
    }

    @Test
    fun invalidDraftSavesNothing() = runBlocking {
        val trips = RecordingTrips()
        assertFailsWith<AppException> { UpdateTripUseCase(trips)(tripId, draft.copy(title = " ")) }
        assertTrue(trips.saved == null)
    }

    private class RecordingTrips(private val moved: List<String> = emptyList()) : TripRepository {
        var saved: TripDraft? = null
        override suspend fun updateTrip(tripId: TripId, draft: TripDraft): List<String> = moved.also { saved = draft }

        override fun observeTrips(): Flow<List<Trip>> = TODO()
        override fun observeTrip(tripId: TripId): Flow<Trip?> = TODO()
        override suspend fun createTrip(tripId: TripId, draft: TripDraft): Trip = TODO()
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
        override fun observeFxRates(tripId: TripId): Flow<List<FxRate>> = TODO()
        override suspend fun updateFxRate(tripId: TripId, currency: CurrencyCode, rate: String) = TODO()
        override suspend fun getFxReference(currency: CurrencyCode, base: CurrencyCode): FxReference? = TODO()
    }
}
