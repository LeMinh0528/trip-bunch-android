package com.capybanana.tripbunch.trip.domain

import com.capybanana.tripbunch.trip.domain.model.MemberNames
import com.capybanana.tripbunch.trip.domain.model.TripDraft

enum class TripDraftError { TITLE_REQUIRED, TITLE_TOO_LONG, DESCRIPTION_REQUIRED, DESCRIPTION_TOO_LONG, DESTINATION_TOO_LONG, END_BEFORE_START, END_WITHOUT_START }

enum class MemberNameError { REQUIRED, TOO_LONG, TAKEN }

/** SCR-004 / SCR-015 / SCR-016 field rules. No limits on days or members in 1.0.0. */
object TripRules {
    const val TITLE_MAX = 100
    const val DESCRIPTION_MAX = 2000
    const val DESTINATION_MAX = 100
    const val MEMBER_NAME_MAX = 50

    fun validate(draft: TripDraft): Set<TripDraftError> = buildSet {
        val title = draft.title.trim()
        if (title.isEmpty()) add(TripDraftError.TITLE_REQUIRED)
        if (title.length > TITLE_MAX) add(TripDraftError.TITLE_TOO_LONG)
        // Lời nhắn is required (FR-TRIP-01, AC-TRIP-34): blank → 422 on the server.
        if (draft.description.isBlank()) add(TripDraftError.DESCRIPTION_REQUIRED)
        if (draft.description.length > DESCRIPTION_MAX) add(TripDraftError.DESCRIPTION_TOO_LONG)
        if ((draft.destinationName?.length ?: 0) > DESTINATION_MAX) add(TripDraftError.DESTINATION_TOO_LONG)
        if (draft.endDate != null && draft.startDate == null) add(TripDraftError.END_WITHOUT_START)
        if (draft.startDate != null && draft.endDate != null && draft.endDate < draft.startDate) add(TripDraftError.END_BEFORE_START)
    }

    /** Name for a placeholder / join request: 1–50 chars, unique in the trip, case-insensitive (FR-MEM-04). */
    fun validateMemberName(name: String, existing: Collection<String>): MemberNameError? = when {
        name.isBlank() -> MemberNameError.REQUIRED
        name.trim().length > MEMBER_NAME_MAX -> MemberNameError.TOO_LONG
        MemberNames.isTaken(name, existing) -> MemberNameError.TAKEN
        else -> null
    }
}
