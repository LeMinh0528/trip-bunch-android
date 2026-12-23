package com.capybanana.tripbunch.feature.trips.form

import com.capybanana.tripbunch.designsystem.text.e3
import com.capybanana.tripbunch.designsystem.text.UiText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.core.model.frequentCurrencies
import com.capybanana.tripbunch.feature.trips.form.components.dateSheetMinDate
import com.capybanana.tripbunch.trip.domain.CreateTripUseCase
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.TripRules
import com.capybanana.tripbunch.itinerary.domain.PreviewDateChangeUseCase
import com.capybanana.tripbunch.itinerary.domain.UpdateTripUseCase
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import com.capybanana.tripbunch.user.domain.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.todayIn

/** SCR-004 create / edit. Saving is online-only (`trf_error_offline`); validation lives in [TripRules]. */
internal class TripFormViewModel(
    private val tripId: TripId?,
    private val tripRepository: TripRepository,
    private val userRepository: UserRepository,
    private val createTrip: CreateTripUseCase,
    private val updateTrip: UpdateTripUseCase,
    private val previewDateChange: PreviewDateChangeUseCase,
    connectivity: Flow<Boolean>,
    clock: Clock,
    weekStart: DayOfWeek,
    private val editDates: Boolean = false,
) : ViewModel() {

    private val _state = MutableStateFlow(
        TripFormUiState(
            isEdit = tripId != null,
            isLoading = tripId != null,
            detailsExpanded = tripId != null,
            // Random default colour; the swatch row scrolls to it (wireframe 03).
            color = TripColor.entries.random(),
            weekStart = weekStart,
        ).let { s -> clock.todayIn(s.timeZone).let { today -> s.copy(today = today, minPickDate = dateSheetMinDate(today, null)) } },
    )
    val state: StateFlow<TripFormUiState> = _state.asStateFlow()

    private val _effects = Channel<TripFormUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    // Declared before init: the launch below can assign it synchronously.
    /** Draft as opened; Close asks before discarding anything that differs from it (FR-20). */
    private var pristine: TripDraft? = null

    private val isDirty: Boolean
        get() = _state.value.let { s -> s.memberInput.isNotBlank() || pristine?.let { it != s.draft() } ?: false }

    init {
        connectivity.onEach { online -> _state.update { it.copy(isOnline = online) } }.launchIn(viewModelScope)
        viewModelScope.launch {
            val user = userRepository.observeCurrentUser().first()
            // Newest trip first: trip ids are UUIDv7, so they sort by creation time.
            val tripCurrencies = tripRepository.observeTrips().first().sortedByDescending { it.id.value }.map { it.baseCurrency }
            _state.update {
                it.copy(
                    ownerName = user?.displayName.orEmpty(),
                    baseCurrency = user?.defaultCurrency ?: it.baseCurrency,
                    frequentCurrencies = frequentCurrencies(user?.defaultCurrency, tripCurrencies),
                )
            }
            if (tripId != null) load(tripId) else pristine = _state.value.draft()
        }
    }

    private suspend fun load(id: TripId) {
        val trip = tripRepository.observeTrip(id).first()
        if (trip == null) {
            _state.update { it.copy(isLoading = false, notFound = true) }
            return
        }
        _state.update {
            it.copy(
                isLoading = false,
                readOnly = !trip.isOwner || trip.lockState.itineraryLocked,
                title = trip.title,
                icon = trip.icon,
                color = trip.color,
                description = trip.description,
                startDate = trip.startDate,
                endDate = trip.endDate,
                destination = trip.destinationName.orEmpty(),
                timeZone = trip.timeZone,
                baseCurrency = trip.baseCurrency,
                baseCurrencyLocked = trip.hasExpenses,
                datesLocked = trip.status == TripStatus.SETTLING,
                minPickDate = it.today?.let { today -> dateSheetMinDate(today, trip.startDate) },
                sheet = TripFormSheet.DATES.takeIf {
                    editDates && trip.isOwner && !trip.lockState.itineraryLocked && trip.status != TripStatus.SETTLING
                },
            )
        }
        pristine = _state.value.draft()
    }

    fun onIntent(intent: TripFormIntent) {
        when (intent) {
            is TripFormIntent.TitleChanged -> _state.update { it.copy(title = intent.value.take(TripRules.TITLE_MAX)) }
            is TripFormIntent.IconSelected -> _state.update { it.copy(icon = intent.icon, sheet = null) }
            is TripFormIntent.ColorSelected -> _state.update { it.copy(color = intent.color) }
            is TripFormIntent.DescriptionChanged -> _state.update { it.copy(description = intent.value.take(TripRules.DESCRIPTION_MAX)) }
            is TripFormIntent.DestinationChanged -> _state.update { it.copy(destination = intent.value.take(TripRules.DESTINATION_MAX)) }
            is TripFormIntent.DatesSelected -> _state.update { it.copy(startDate = intent.start, endDate = intent.end, sheet = null) }
            is TripFormIntent.TimeZoneSelected -> _state.update { it.copy(timeZone = intent.zone, sheet = null) }
            is TripFormIntent.CurrencySelected -> _state.update { it.copy(baseCurrency = intent.currency, sheet = null) }
            is TripFormIntent.MemberInputChanged -> _state.update { it.copy(memberInput = intent.value, memberError = null) }
            TripFormIntent.AddMember -> addMember()
            is TripFormIntent.RemoveMember -> _state.update { it.copy(placeholders = it.placeholders - intent.name) }
            is TripFormIntent.OpenSheet -> openSheet(intent.sheet)
            TripFormIntent.CloseSheet -> _state.update { it.copy(sheet = null) }
            TripFormIntent.ToggleDetails -> _state.update { it.copy(detailsExpanded = !it.detailsExpanded) }
            TripFormIntent.Save -> save()
            TripFormIntent.ConfirmDateChange -> {
                _state.update { it.copy(dateChange = null) }
                save(datesConfirmed = true)
            }
            TripFormIntent.CancelDateChange -> _state.update { it.copy(dateChange = null) }
            TripFormIntent.DismissMoved -> send(TripFormUiEffect.Close)
            TripFormIntent.Close -> if (isDirty && !_state.value.readOnly) _state.update { it.copy(showDiscard = true) } else send(TripFormUiEffect.Close)
            TripFormIntent.KeepEditing -> _state.update { it.copy(showDiscard = false) }
            TripFormIntent.Discard -> {
                _state.update { it.copy(showDiscard = false) }
                send(TripFormUiEffect.Close)
            }
        }
    }

    private fun openSheet(sheet: TripFormSheet) {
        if (sheet == TripFormSheet.DATES && _state.value.datesLocked) return
        if (sheet == TripFormSheet.CURRENCY && _state.value.baseCurrencyLocked) {
            send(TripFormUiEffect.BaseCurrencyLocked)
            return
        }
        _state.update { it.copy(sheet = sheet) }
    }

    private fun addMember() {
        val s = _state.value
        val error = TripRules.validateMemberName(s.memberInput, s.placeholders + s.ownerName)
        if (error != null) {
            _state.update { it.copy(memberError = error) }
            return
        }
        _state.update { it.copy(placeholders = it.placeholders + it.memberInput.trim(), memberInput = "", memberError = null) }
    }

    private fun save(datesConfirmed: Boolean = false) {
        val s = _state.value
        if (!s.canSave) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                // Days follow their order: only dropping trailing days that hold places needs a confirmation (SCR-004).
                val impact = if (tripId != null && !datesConfirmed) previewDateChange(tripId, s.startDate, s.endDate) else null
                if (impact != null && impact.placesToWishlist > 0) {
                    _state.update { it.copy(dateChange = impact) }
                } else if (tripId == null) {
                    val trip = createTrip(s.draft())
                    _effects.send(TripFormUiEffect.Created(trip.id))
                } else {
                    val moved = updateTrip(tripId, s.draft())
                    if (moved.isEmpty()) _effects.send(TripFormUiEffect.Close) else _state.update { it.copy(movedToWishlist = moved) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                val what = if (tripId == null) R.string.trf_err_create else R.string.trf_err_update
                _effects.send(TripFormUiEffect.Error(e3(UiText(what, listOf(s.title.trim())), e.code)))
            } catch (e: Exception) {
                _effects.send(TripFormUiEffect.Error(e3(UiText(R.string.trf_err_create, listOf(s.title.trim())), ErrorCode.SERVER)))
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun send(effect: TripFormUiEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
