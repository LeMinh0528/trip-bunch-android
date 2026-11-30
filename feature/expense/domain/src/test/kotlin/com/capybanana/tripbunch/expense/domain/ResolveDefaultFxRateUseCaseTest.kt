package com.capybanana.tripbunch.expense.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.FxReference
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResolveDefaultFxRateUseCaseTest {
    private val usd = CurrencyCode("USD")
    private val reference = FxReference(usd, "25400", LocalDate(2026, 12, 1))

    @Test
    fun tripRateWinsOverReference() = runBlocking {
        val resolve = ResolveDefaultFxRateUseCase(FakeTripRepository(listOf(FxRate(usd, "25000", null)), reference))
        assertEquals(DefaultFxRate.TripRate("25000"), resolve(TRIP_ID, usd, CurrencyCode.VND))
    }

    @Test
    fun fallsBackToDailyReference() = runBlocking {
        val resolve = ResolveDefaultFxRateUseCase(FakeTripRepository(reference = reference))
        assertEquals(DefaultFxRate.Reference("25400", reference.asOf), resolve(TRIP_ID, usd, CurrencyCode.VND))
    }

    @Test
    fun baseCurrencyOrUnknownHasNoDefault() = runBlocking {
        val resolve = ResolveDefaultFxRateUseCase(FakeTripRepository())
        assertNull(resolve(TRIP_ID, CurrencyCode.VND, CurrencyCode.VND))
        assertNull(resolve(TRIP_ID, usd, CurrencyCode.VND))
    }
}
