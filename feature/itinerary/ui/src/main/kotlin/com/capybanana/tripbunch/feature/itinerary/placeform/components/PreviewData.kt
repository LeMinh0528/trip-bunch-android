package com.capybanana.tripbunch.feature.itinerary.placeform.components

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.itinerary.placeform.BUDGET_KEY
import com.capybanana.tripbunch.feature.itinerary.placeform.CostLineInput
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormUiState
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

internal object PreviewData {
    private val days = (1..3).map { TripDay(DayId("d$it"), TripId("t"), LocalDate(2026, 12, 11 + it), it, null, null) }

    val ownerPlace = PlaceFormUiState(
        isLoading = false,
        canChooseKind = true,
        canChooseTarget = true,
        targetDayId = days[1].id,
        days = days,
        name = "Đỉnh Langbiang",
        category = Category.SIGHT,
        startTime = LocalTime(9, 0),
        durationMin = 180,
        costs = listOf(CostLineInput(0, "Vé vào cổng", "30.000", 30_000, CurrencyCode.VND, CostType.PER_PERSON)),
    )

    val ownerBudgetItem = ownerPlace.copy(
        kind = PlaceKind.BUDGET_ITEM,
        name = "Thuê xe máy",
        budgetCost = CostLineInput(BUDGET_KEY, amountText = "150.000", amountMinor = 150_000, currency = CurrencyCode.VND),
    )

    val participantWishlist = PlaceFormUiState(isLoading = false, days = days, name = "", showErrors = true)

    val locked = ownerPlace.copy(isLocked = true)
}
