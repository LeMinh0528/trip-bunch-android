package com.capybanana.tripbunch.history.domain

import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.history.domain.model.HistoryFilter
import com.capybanana.tripbunch.history.domain.model.HistoryPage

/** Online, cursor-paged trip history; the last loaded first page is cached for offline viewing (FR-SYNC-01). */
interface HistoryRepository {
    /** Throws AppException(NETWORK) offline unless a cached first page exists (then [HistoryPage.isStale] = true). */
    suspend fun loadPage(tripId: TripId, filter: HistoryFilter, cursor: String?): HistoryPage
}
