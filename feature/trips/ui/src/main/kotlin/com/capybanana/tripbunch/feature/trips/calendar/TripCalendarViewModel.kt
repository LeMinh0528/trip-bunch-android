package com.capybanana.tripbunch.feature.trips.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripPhase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/** SCR-027. Archived trips are excluded (AC-05); dates are each trip's own calendar days (FR-02). */
internal class TripCalendarViewModel(
    tripRepository: TripRepository,
    private val clock: Clock,
    weekStart: DayOfWeek,
) : ViewModel() {

    private var trips: List<Trip> = emptyList()
    private val deviceToday = clock.todayIn(TimeZone.currentSystemDefault())

    private val _state = MutableStateFlow(
        TripCalendarUiState(month = LocalDate(deviceToday.year, deviceToday.month, 1), today = deviceToday, weekStart = weekStart),
    )
    val state: StateFlow<TripCalendarUiState> = _state.asStateFlow()

    private val _effects = Channel<TripCalendarUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        tripRepository.observeTrips().onEach { list ->
            trips = list.filterNot { it.isArchived }
            rebuild()
        }.launchIn(viewModelScope)
    }

    fun onIntent(intent: TripCalendarIntent) {
        when (intent) {
            TripCalendarIntent.PreviousMonth -> moveMonth(-1)
            TripCalendarIntent.NextMonth -> moveMonth(1)
            TripCalendarIntent.Today -> {
                _state.update { it.copy(month = LocalDate(deviceToday.year, deviceToday.month, 1), selectedDate = null) }
                rebuild()
            }
            is TripCalendarIntent.SelectDate -> {
                // Tapping the selected day again goes back to "Sắp tới" (FR-04).
                _state.update { it.copy(selectedDate = intent.date.takeIf { d -> d != it.selectedDate }) }
                rebuild()
            }
            is TripCalendarIntent.OpenTrip -> send(TripCalendarUiEffect.OpenTrip(intent.tripId))
            TripCalendarIntent.CreateTrip -> send(TripCalendarUiEffect.OpenCreate)
            TripCalendarIntent.Back -> send(TripCalendarUiEffect.Back)
        }
    }

    private fun moveMonth(steps: Int) {
        _state.update { it.copy(month = it.month.plus(DatePeriod(months = steps))) }
        rebuild()
    }

    private fun todayOf(trip: Trip) = trip.today(clock)

    private fun rebuild() {
        _state.update { s ->
            val selected = s.selectedDate
            val items = if (selected != null) {
                trips.filter { t -> t.span(todayOf(t))?.contains(selected) == true }.map(::item)
            } else {
                trips.map(::item)
                    .filter { it.tag !is CalendarTripTag.None }
                    .sortedWith(compareBy<CalendarListItem> { it.trip.startDate == null }.thenBy { it.trip.startDate })
            }
            s.copy(isLoading = false, weeks = buildMonth(s.month, s.weekStart, trips, ::todayOf), items = items)
        }
    }

    private fun item(trip: Trip): CalendarListItem {
        val today = todayOf(trip)
        val tag = when {
            trip.startDate == null && trip.phase(today) != TripPhase.PAST -> CalendarTripTag.NoDate
            trip.phase(today) == TripPhase.ONGOING -> CalendarTripTag.Ongoing
            trip.phase(today) == TripPhase.UPCOMING -> trip.daysUntilStart(today)?.let { CalendarTripTag.DaysLeft(it) } ?: CalendarTripTag.None
            else -> CalendarTripTag.None
        }
        return CalendarListItem(trip, today, tag)
    }

    private fun send(effect: TripCalendarUiEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
