package com.capybanana.tripbunch.history.domain

import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.history.domain.model.HistoryCategory
import com.capybanana.tripbunch.history.domain.model.HistoryEntry
import com.capybanana.tripbunch.history.domain.model.HistoryFilter
import com.capybanana.tripbunch.history.domain.model.HistoryRow
import kotlin.time.Duration.Companion.minutes

data class HistoryRowsPage(val rows: List<HistoryRow>, val nextCursor: String?, val isStale: Boolean)

/** Loads one page and groups it (FR-HIS-08): same type, same actor, itinerary/wishlist only, consecutive within 10 min. */
class LoadHistoryPageUseCase(private val repository: HistoryRepository) {
    suspend operator fun invoke(tripId: TripId, filter: HistoryFilter, cursor: String?): HistoryRowsPage {
        val page = repository.loadPage(tripId, filter, cursor)
        return HistoryRowsPage(group(page.entries), page.nextCursor, page.isStale)
    }

    private fun group(entries: List<HistoryEntry>): List<HistoryRow> {
        val rows = mutableListOf<MutableList<HistoryEntry>>()
        for (entry in entries.sortedByDescending { it.occurredAt }) {
            val current = rows.lastOrNull()
            val previous = current?.last()
            val groupable = entry.type.category == HistoryCategory.ITINERARY || entry.type.category == HistoryCategory.WISHLIST
            if (previous != null && groupable && previous.type == entry.type && previous.actor == entry.actor &&
                previous.occurredAt - entry.occurredAt <= GROUP_WINDOW
            ) {
                current += entry
            } else {
                rows += mutableListOf(entry)
            }
        }
        return rows.map { HistoryRow(it) }
    }

    private companion object {
        val GROUP_WINDOW = 10.minutes
    }
}
