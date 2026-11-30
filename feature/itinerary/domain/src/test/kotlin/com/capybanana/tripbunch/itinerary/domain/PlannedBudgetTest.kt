package com.capybanana.tripbunch.itinerary.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlannedBudgetTest {
    private fun cost(amount: Long, type: CostType, currency: CurrencyCode = CurrencyCode.VND) =
        EstimatedCost(label = null, amount = Money(amount, currency), type = type)

    @Test
    fun perPersonLinesSumAndGroupTotal() {
        val summary = PlannedBudgetCalculator.placeCostSummary(listOf(cost(100, CostType.PER_PERSON), cost(50, CostType.PER_PERSON)), 4)
        assertEquals(Money(150, CurrencyCode.VND), summary.sum)
        assertEquals(CostType.PER_PERSON, summary.sumType)
        assertEquals(Money(600, CurrencyCode.VND), summary.groupTotal)
    }

    @Test
    fun mixedTypesHaveNoHeaderSum() {
        val summary = PlannedBudgetCalculator.placeCostSummary(listOf(cost(100, CostType.PER_PERSON), cost(50, CostType.TOTAL)), 2)
        assertNull(summary.sum)
        assertEquals(Money(250, CurrencyCode.VND), summary.groupTotal)
    }

    @Test
    fun overByOnlyWhenSpendingExceedsPlan() {
        val plan = PlannedBudget(Money(1_000, CurrencyCode.VND), lineCount = 1, missingFxCurrencies = emptySet(), days = emptyList())
        assertNull(plan.overBy(Money(1_000, CurrencyCode.VND)))
        assertEquals(Money(250, CurrencyCode.VND), plan.overBy(Money(1_250, CurrencyCode.VND)))
    }

    @Test
    fun mixedCurrenciesShowNoTotals() {
        val summary = PlannedBudgetCalculator.placeCostSummary(
            listOf(cost(100, CostType.PER_PERSON), cost(5, CostType.PER_PERSON, CurrencyCode("USD"))),
            2,
        )
        assertNull(summary.sum)
        assertNull(summary.groupTotal)
    }
}
