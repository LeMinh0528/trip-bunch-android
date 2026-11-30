package com.capybanana.tripbunch.feature.history.list

import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.history.domain.model.HistoryCategory
import com.capybanana.tripbunch.history.domain.model.HistoryFilter
import com.capybanana.tripbunch.history.domain.model.HistoryRow
import com.capybanana.tripbunch.history.domain.model.HistoryTarget
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal data class HistoryDay(val date: LocalDate, val rows: List<HistoryRow>)

internal data class HistoryActorOption(val memberId: MemberId, val name: String)

/** E7 full-screen error cause; E6 for "load more". */
internal enum class HistoryError { OFFLINE, SERVER }

internal data class HistoryUiState(
    val isLoading: Boolean = true,
    val timeZone: TimeZone = TimeZone.UTC,
    val filter: HistoryFilter = HistoryFilter(),
    val actors: List<HistoryActorOption> = emptyList(),
    val days: List<HistoryDay> = emptyList(),
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false,
    val loadMoreError: HistoryError? = null,
    val error: HistoryError? = null,
    val isOnline: Boolean = true,
    /** Showing the last cached page (offline). */
    val isStale: Boolean = false,
    val expanded: Set<String> = emptySet(),
    val actorPickerOpen: Boolean = false,
) {
    val isEmpty: Boolean get() = !isLoading && error == null && days.isEmpty()

    /** Filters and paging need the server (SCR-020 §1.1 offline banner). */
    val canQuery: Boolean get() = isOnline && !isStale
}

internal sealed interface HistoryIntent {
    data object Retry : HistoryIntent
    data object LoadMore : HistoryIntent
    data class SelectCategory(val category: HistoryCategory?) : HistoryIntent
    data object OpenActorPicker : HistoryIntent
    data class SelectActor(val memberId: MemberId?) : HistoryIntent
    data object DismissActorPicker : HistoryIntent
    data class ToggleGroup(val eventId: String) : HistoryIntent
    data class Open(val target: HistoryTarget) : HistoryIntent
}

internal sealed interface HistoryUiEffect {
    data class Open(val target: HistoryTarget) : HistoryUiEffect
}
