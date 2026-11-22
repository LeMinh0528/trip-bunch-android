package com.capybanana.tripbunch.itinerary.domain

import com.capybanana.tripbunch.itinerary.domain.model.PlaceDraft
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind

enum class PlaceDraftError {
    NAME_REQUIRED, NAME_TOO_LONG, NOTE_TOO_LONG, URL_INVALID, ADDRESS_TOO_LONG, DURATION_INVALID,
    COST_LABEL_REQUIRED, COST_AMOUNT_INVALID, TOO_MANY_COSTS, BUDGET_ITEM_NEEDS_DAY, BUDGET_ITEM_NEEDS_ONE_COST,
}

/** SCR-007 §2 validation rules. */
object PlaceRules {
    const val NAME_MAX = 200
    const val NOTE_MAX = 2000
    const val URL_MAX = 2000
    const val ADDRESS_MAX = 200
    const val COST_LABEL_MAX = 100
    const val MAX_COSTS = 20
    const val DURATION_STEP = 15
    val DURATION_RANGE = 15..1440

    fun validate(draft: PlaceDraft): Set<PlaceDraftError> = buildSet {
        val name = draft.name.trim()
        if (name.isEmpty()) add(PlaceDraftError.NAME_REQUIRED)
        if (name.length > NAME_MAX) add(PlaceDraftError.NAME_TOO_LONG)
        if ((draft.note?.length ?: 0) > NOTE_MAX) add(PlaceDraftError.NOTE_TOO_LONG)
        draft.url?.takeIf { it.isNotBlank() }?.let { url ->
            if (!(url.startsWith("http://") || url.startsWith("https://")) || url.length > URL_MAX) add(PlaceDraftError.URL_INVALID)
        }
        if ((draft.address?.length ?: 0) > ADDRESS_MAX) add(PlaceDraftError.ADDRESS_TOO_LONG)
        draft.durationMin?.let { if (it !in DURATION_RANGE || it % DURATION_STEP != 0) add(PlaceDraftError.DURATION_INVALID) }
        if (draft.estimatedCosts.size > MAX_COSTS) add(PlaceDraftError.TOO_MANY_COSTS)
        if (draft.estimatedCosts.any { it.amount.amount <= 0 }) add(PlaceDraftError.COST_AMOUNT_INVALID)
        when (draft.kind) {
            PlaceKind.PLACE -> if (draft.estimatedCosts.any { it.label.isNullOrBlank() || it.label.length > COST_LABEL_MAX }) {
                add(PlaceDraftError.COST_LABEL_REQUIRED)
            }
            PlaceKind.BUDGET_ITEM -> {
                if (draft.dayId == null) add(PlaceDraftError.BUDGET_ITEM_NEEDS_DAY)
                if (draft.estimatedCosts.size != 1) add(PlaceDraftError.BUDGET_ITEM_NEEDS_ONE_COST)
            }
        }
    }
}
