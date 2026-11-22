package com.capybanana.tripbunch.itinerary.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.money.Decimal
import com.capybanana.tripbunch.core.money.convertToBase
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import com.capybanana.tripbunch.trip.domain.model.FxRate

/** One estimated cost with its total in its own currency (prefills "Ghi chi") and in base (null = missing rate). */
data class BudgetLine(val cost: EstimatedCost, val lineTotal: Money, val lineTotalBase: Money?)

data class PlaceBudget(val place: Place, val lines: List<BudgetLine>) {
    fun totalBase(base: CurrencyCode): Money = Money(lines.sumOf { it.lineTotalBase?.amount ?: 0L }, base)
}

data class DayBudget(val day: TripDay, val total: Money, val places: List<PlaceBudget>)

/** FR-MAP-21 / FR-MAP-23: only places that sit in a day count; wishlist items never do. */
data class PlannedBudget(
    val total: Money,
    val lineCount: Int,
    val missingFxCurrencies: Set<CurrencyCode>,
    val days: List<DayBudget>,
) {
    fun dayTotal(dayId: DayId): Money? = days.firstOrNull { it.day.id == dayId }?.total
}

object PlannedBudgetCalculator {
    fun lineTotal(cost: EstimatedCost, activeMembers: Int): Money = when (cost.type) {
        CostType.TOTAL -> cost.amount
        CostType.PER_PERSON -> Money(Math.multiplyExact(cost.amount.amount, activeMembers.toLong()), cost.amount.currency)
    }

    fun calculate(
        days: List<TripDay>,
        places: List<Place>,
        base: CurrencyCode,
        fxRates: List<FxRate>,
        activeMembers: Int,
    ): PlannedBudget {
        val rates = fxRates.associate { it.currency to Decimal.parse(it.rate) }
        val missing = mutableSetOf<CurrencyCode>()
        fun toBase(m: Money): Money? {
            if (m.currency == base) return m
            val rate = rates[m.currency] ?: run { missing += m.currency; return null }
            return Money(convertToBase(m.amount, m.currency, base, rate), base)
        }

        val dayBudgets = days.sortedBy { it.index }.map { day ->
            val placeBudgets = places.filter { it.dayId == day.id && it.estimatedCosts.isNotEmpty() }
                .sortedWith(compareBy<Place> { it.plannedStart == null }.thenBy { it.plannedStart }.thenBy { it.position })
                .map { place ->
                    PlaceBudget(place, place.estimatedCosts.map { cost ->
                        val total = lineTotal(cost, activeMembers)
                        BudgetLine(cost, total, toBase(total))
                    })
                }
            DayBudget(day, Money(placeBudgets.sumOf { it.totalBase(base).amount }, base), placeBudgets)
        }
        return PlannedBudget(
            total = Money(dayBudgets.sumOf { it.total.amount }, base),
            lineCount = dayBudgets.sumOf { d -> d.places.sumOf { it.lines.size } },
            missingFxCurrencies = missing,
            days = dayBudgets.filter { it.places.isNotEmpty() },
        )
    }
}
