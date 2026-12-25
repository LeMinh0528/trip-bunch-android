package com.capybanana.tripbunch.feature.itinerary.placedetail

import androidx.annotation.StringRes
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.itinerary.domain.PlaceCostSummary
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import kotlinx.datetime.TimeZone

internal enum class PlaceDetailDialog { CONFIRM_DELETE, MOVE_TO_DAY }

/** One voter / creator shown with a letter avatar: (member id, display name). */
internal data class PersonUi(val key: String, val name: String)

internal data class PlaceDetailUiState(
    val isLoading: Boolean = true,
    val isDeleted: Boolean = false,
    val place: Place? = null,
    val day: TripDay? = null,
    val days: List<TripDay> = emptyList(),
    /** Places per day, for the day picker rows ("Langbiang · 5 điểm"). */
    val dayPlaceCounts: Map<DayId, Int> = emptyMap(),
    val timeZone: TimeZone = TimeZone.UTC,
    val myMemberId: MemberId? = null,
    val voters: List<PersonUi> = emptyList(),
    val votedByMe: Boolean = false,
    val activeMembers: Int = 0,
    val costSummary: PlaceCostSummary = PlaceCostSummary(sum = null, sumType = null, groupTotal = null),
    val canEdit: Boolean = false,
    val canVote: Boolean = false,
    val canMoveToItinerary: Boolean = false,
    val canMoveDay: Boolean = false,
    val dialog: PlaceDetailDialog? = null,
)

internal sealed interface PlaceDetailIntent {
    data object Back : PlaceDetailIntent
    data object Edit : PlaceDetailIntent
    data object RequestDelete : PlaceDetailIntent
    data object ConfirmDelete : PlaceDetailIntent
    data object ToggleVote : PlaceDetailIntent
    data object RequestMove : PlaceDetailIntent
    data class MoveTo(val dayId: DayId) : PlaceDetailIntent
    data object OpenMap : PlaceDetailIntent
    data object OpenUrl : PlaceDetailIntent
    /** "Đặt ngày đi" in the day picker of a trip without dates. */
    data object SetTripDates : PlaceDetailIntent
    data object DismissDialog : PlaceDetailIntent
}

internal sealed interface PlaceDetailUiEffect {
    data object Back : PlaceDetailUiEffect
    data object Edit : PlaceDetailUiEffect
    /** At the place's point when it has one (FR-MAP-30), else a search for its address. */
    data class OpenMap(val place: com.capybanana.tripbunch.itinerary.domain.model.Place) : PlaceDetailUiEffect
    data class OpenUrl(val url: String) : PlaceDetailUiEffect
    data object EditTripDates : PlaceDetailUiEffect
    data class Message(@StringRes val text: Int) : PlaceDetailUiEffect
    /** "Đã đưa vào Ngày {k} · Xem". */
    data class Moved(val dayId: DayId, val dayIndex: Int) : PlaceDetailUiEffect
}
