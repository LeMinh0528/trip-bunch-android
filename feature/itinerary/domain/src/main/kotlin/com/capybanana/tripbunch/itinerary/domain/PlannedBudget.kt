package com.capybanana.tripbunch.itinerary.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.money.Decimal
import com.capybanana.tripbunch.core.money.convertToBase
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import com.capybanana.tripbunch.trip.domain.model.FxRate

/** One estimated cost with its total in its own currency (prefills "Ghi chi") and in base (null = missing rate). */
data class BudgetLine(val cost: EstimatedCost, val lineTotal: Money, val lineTotalBase: Money?)

data class PlaceBudget(val place: Place, val lines: List<BudgetLine>) {
    fun totalBase(base: CurrencyCode): Money = Money(lines.sumOf { it.lineTotalBase?.amount ?: 0L }, base)
}

data class DayBudget(val day: TripDay, val total: Money, val places: List<PlaceBudget>) {
    val lineCount: Int get() = places.sumOf { it.lines.size }
}

/**
 * FR-MAP-21 / FR-MAP-23: only places that sit in a day count; wishlist items never do. [undated]: budget items of a
 * trip whose dates were removed; they count in [total] and show in the trip-level sheet only.
 */
data class PlannedBudget(
    val total: Money,
    val lineCount: Int,
    val missingFxCurrencies: Set<CurrencyCode>,
    val days: List<DayBudget>,
    val undated: List<PlaceBudget> = emptyList(),
    /** Head count behind PER_PERSON lines ("x × n người"). */
    val activeMembers: Int = 0,
) {
    fun dayTotal(dayId: DayId): Money? = days.firstOrNull { it.day.id == dayId }?.total

    /** How far [spent] (base currency) is over the plan; null when within it (SRS-SCR-010-FR-22). */
    fun overBy(spent: Money): Money? {
        require(spent.currency == total.currency) { "spent and plan are both in base currency" }
        return (spent.amount - total.amount).takeIf { it > 0 }?.let { Money(it, total.currency) }
    }
}

/**
 * "Chi phí dự kiến" card of one place (SCR-006). [sum]: all lines added up, only when there are several lines of one
 * currency and one type ([sumType] PER_PERSON = "x / người"). [groupTotal]: "= x cho n người" when some line is per
 * person (one currency, members known).
 */
data class PlaceCostSummary(val sum: Money?, val sumType: CostType?, val groupTotal: Money?)

object PlannedBudgetCalculator {
    fun lineTotal(cost: EstimatedCost, activeMembers: Int): Money = when (cost.type) {
        CostType.TOTAL -> cost.amount
        CostType.PER_PERSON -> Money(Math.multiplyExact(cost.amount.amount, activeMembers.toLong()), cost.amount.currency)
    }

    fun placeCostSummary(costs: List<EstimatedCost>, activeMembers: Int): PlaceCostSummary {
        val currency = costs.map { it.amount.currency }.distinct().singleOrNull()
            ?: return PlaceCostSummary(sum = null, sumType = null, groupTotal = null)
        val sameType = costs.map { it.type }.distinct().singleOrNull()
        val sum = if (sameType != null && costs.size > 1) Money(costs.sumOf { it.amount.amount }, currency) else null
        val groupTotal = if (costs.any { it.type == CostType.PER_PERSON } && activeMembers > 0) {
            Money(costs.sumOf { lineTotal(it, activeMembers).amount }, currency)
        } else {
            null
        }
        return PlaceCostSummary(sum, sameType.takeIf { sum != null }, groupTotal)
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

        fun budgets(of: List<Place>) = of.filter { it.estimatedCosts.isNotEmpty() }
            .sortedWith(compareBy<Place> { it.plannedStart == null }.thenBy { it.plannedStart }.thenBy { it.position })
            .map { place ->
                PlaceBudget(place, place.estimatedCosts.map { cost ->
                    val total = lineTotal(cost, activeMembers)
                    BudgetLine(cost, total, toBase(total))
                })
            }

        val dayBudgets = days.sortedBy { it.index }.map { day ->
            val placeBudgets = budgets(places.filter { it.dayId == day.id })
            DayBudget(day, Money(placeBudgets.sumOf { it.totalBase(base).amount }, base), placeBudgets)
        }
        val undated = budgets(places.filter { it.dayId == null && it.kind == PlaceKind.BUDGET_ITEM })
        return PlannedBudget(
            total = Money(dayBudgets.sumOf { it.total.amount } + undated.sumOf { it.totalBase(base).amount }, base),
            lineCount = dayBudgets.sumOf { d -> d.places.sumOf { it.lines.size } } + undated.sumOf { it.lines.size },
            missingFxCurrencies = missing,
            days = dayBudgets.filter { it.places.isNotEmpty() },
            undated = undated,
            activeMembers = activeMembers,
        )
    }
}
