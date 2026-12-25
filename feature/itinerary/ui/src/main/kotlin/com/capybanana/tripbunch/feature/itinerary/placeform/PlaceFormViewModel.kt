package com.capybanana.tripbunch.feature.itinerary.placeform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.itinerary.domain.CreatePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.DeletePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.ItineraryRepository
import com.capybanana.tripbunch.itinerary.domain.UpdatePlaceUseCase
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import com.capybanana.tripbunch.itinerary.domain.ItineraryPermissions
import com.capybanana.tripbunch.itinerary.domain.PlaceRules
import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.PlaceDraft
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.GeoResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class PlaceFormViewModel(
    private val tripId: TripId,
    dayId: DayId?,
    startMinute: Int?,
    private val placeId: PlaceId?,
    budgetItem: Boolean,
    observeTripMembers: ObserveTripMembersUseCase,
    private val itineraryRepository: ItineraryRepository,
    private val createPlace: CreatePlaceUseCase,
    private val updatePlace: UpdatePlaceUseCase,
    private val deletePlace: DeletePlaceUseCase,
    /** Address → point on the device; a lambda so the VM stays off android.location. */
    private val geocode: suspend (String) -> GeoResult,
    connectivity: Flow<Boolean>,
) : ViewModel() {

    private val mutableState = MutableStateFlow(PlaceFormUiState())
    val state: StateFlow<PlaceFormUiState> = mutableState.asStateFlow()
    private val effectChannel = Channel<PlaceFormUiEffect>(Channel.BUFFERED)
    val effects: Flow<PlaceFormUiEffect> = effectChannel.receiveAsFlow()
    private var myMemberId: MemberId? = null
    private var nextKey = 0
    private var baseCurrency = CurrencyCode.VND

    /** Draft as opened; × / Back asks before dropping anything that differs from it. Declared before init. */
    private var pristine: PlaceDraft? = null
    private var geocodeJob: Job? = null

    init {
        viewModelScope.launch {
            val trip = observeTripMembers(tripId).filterNotNull().first().trip
            val days = itineraryRepository.observeDays(tripId).first()
            val places = itineraryRepository.observePlaces(tripId).first()
            val permissions = ItineraryPermissions.of(trip)
            myMemberId = trip.myMemberId
            val existing = places.firstOrNull { it.id == placeId }
            // Participants always add to the Wishlist (FR-MAP-08); budget items always target a day.
            val target = when {
                existing != null -> existing.dayId
                !permissions.canEditItinerary -> null
                else -> dayId ?: days.firstOrNull()?.id.takeIf { budgetItem }
            }
            val kind = existing?.kind ?: if (budgetItem && permissions.canEditItinerary) PlaceKind.BUDGET_ITEM else PlaceKind.PLACE
            val base = trip.baseCurrency
            val budgetLine = existing?.takeIf { it.kind == PlaceKind.BUDGET_ITEM }?.estimatedCosts?.firstOrNull()
            mutableState.value = PlaceFormUiState(
                isLoading = false,
                isEdit = existing != null,
                kind = kind,
                canChooseKind = existing == null && permissions.canEditItinerary && days.isNotEmpty(),
                canChooseTarget = permissions.canEditItinerary && days.isNotEmpty() && kind == PlaceKind.PLACE,
                targetDayId = target,
                days = days,
                places = places,
                name = existing?.name.orEmpty(),
                note = existing?.note.orEmpty(),
                url = existing?.url.orEmpty(),
                address = existing?.address.orEmpty(),
                location = existing?.location,
                geoState = if (existing?.location != null) GeoState.FOUND else GeoState.IDLE,
                locationManual = existing?.location?.manual == true,
                category = existing?.category ?: Category.DEFAULT,
                startTime = existing?.plannedStart ?: startMinute?.let(::minuteToTime),
                // "Thời lượng" always has a value (wheel sheet, no "Bỏ"); 1 giờ by default.
                durationMin = existing?.durationMin ?: TimelineCalculator.DEFAULT_DURATION_MIN,
                costs = existing?.takeIf { it.kind == PlaceKind.PLACE }?.estimatedCosts.orEmpty().map { cost ->
                    CostLineInput(nextKey++, cost.label.orEmpty(), "", cost.amount.amount, cost.amount.currency, cost.type)
                },
                budgetCost = CostLineInput(
                    key = BUDGET_KEY,
                    amountMinor = budgetLine?.amount?.amount,
                    currency = budgetLine?.amount?.currency ?: base,
                    type = budgetLine?.type ?: CostType.TOTAL,
                ),
                isLocked = if (target == null) !permissions.canAddToWishlist else !permissions.canEditItinerary,
            )
            baseCurrency = base
            pristine = mutableState.value.toDraft()
        }
        // Still on the form when the network comes back: look the address up now.
        viewModelScope.launch {
            connectivity.collect { online -> if (online && mutableState.value.geoState == GeoState.OFFLINE) geocodeSoon(delayMs = 0) }
        }
    }

    fun onIntent(intent: PlaceFormIntent) {
        when (intent) {
            is PlaceFormIntent.SelectKind -> mutableState.update { s ->
                s.copy(kind = intent.kind, targetDayId = s.targetDayId ?: s.days.firstOrNull()?.id.takeIf { intent.kind == PlaceKind.BUDGET_ITEM })
            }
            is PlaceFormIntent.NameChanged -> mutableState.update { it.copy(name = intent.value) }
            is PlaceFormIntent.NoteChanged -> mutableState.update { it.copy(note = intent.value) }
            is PlaceFormIntent.UrlChanged -> mutableState.update { it.copy(url = intent.value) }
            is PlaceFormIntent.AddressChanged -> addressChanged(intent.value)
            PlaceFormIntent.PickLocation -> mutableState.value.let { s ->
                send(PlaceFormUiEffect.PickLocation(s.name.trim().ifEmpty { s.address.trim() }, s.location))
            }
            is PlaceFormIntent.LocationPicked -> {
                geocodeJob?.cancel()
                mutableState.update { it.copy(location = intent.location, geoState = GeoState.FOUND, locationManual = true) }
            }
            PlaceFormIntent.RetryGeocode -> {
                mutableState.update { it.copy(locationManual = false) }
                geocodeSoon(delayMs = 0)
            }
            PlaceFormIntent.AddressFocusLost -> mutableState.value.let { s ->
                // Only when the debounce is still pending (or offline): never re-look-up an address already resolved.
                if (!s.locationManual && s.address.isNotBlank() && (geocodeJob?.isActive == true || s.geoState == GeoState.OFFLINE)) {
                    geocodeSoon(delayMs = 0)
                }
            }
            is PlaceFormIntent.CategorySelected -> mutableState.update { it.copy(category = intent.category, sheet = null) }
            is PlaceFormIntent.TargetSelected -> mutableState.update { it.copy(targetDayId = intent.dayId, sheet = null) }
            is PlaceFormIntent.StartTimeSelected -> mutableState.update { it.copy(startTime = intent.time, sheet = null) }
            is PlaceFormIntent.DurationSelected -> mutableState.update { it.copy(durationMin = intent.minutes, sheet = null) }
            PlaceFormIntent.AddCost -> mutableState.update { s ->
                if (s.costs.size >= PlaceRules.MAX_COSTS) s else s.copy(costs = s.costs + CostLineInput(nextKey++, currency = baseCurrency))
            }
            is PlaceFormIntent.RemoveCost -> mutableState.update { s -> s.copy(costs = s.costs.filterNot { it.key == intent.key }) }
            is PlaceFormIntent.CostLabelChanged -> updateLine(intent.key) { it.copy(label = intent.value) }
            is PlaceFormIntent.CostAmountChanged -> updateLine(intent.key) { it.copy(amountText = intent.text, amountMinor = intent.minor) }
            is PlaceFormIntent.CostCurrencySelected -> {
                // Minor units differ per currency: the typed text is re-parsed by the screen, so drop the stale value.
                updateLine(intent.key) { it.copy(currency = intent.currency, amountText = "", amountMinor = null) }
                mutableState.update { it.copy(sheet = null) }
            }
            is PlaceFormIntent.CostTypeChanged -> updateLine(intent.key) { it.copy(type = intent.type) }
            is PlaceFormIntent.OpenSheet -> mutableState.update { it.copy(sheet = intent.sheet) }
            PlaceFormIntent.DismissSheet -> mutableState.update { it.copy(sheet = null) }
            PlaceFormIntent.Save -> save()
            PlaceFormIntent.RequestDelete -> mutableState.update { it.copy(confirmDelete = true) }
            PlaceFormIntent.DismissDelete -> mutableState.update { it.copy(confirmDelete = false) }
            PlaceFormIntent.ConfirmDelete -> placeId?.let { id -> write { deletePlace(id) } }
            PlaceFormIntent.Close -> {
                val s = mutableState.value
                val dirty = !s.isLoading && pristine != null && pristine != s.toDraft()
                if (dirty && !s.isLocked) mutableState.update { it.copy(showDiscard = true) } else send(PlaceFormUiEffect.Close)
            }
            PlaceFormIntent.KeepEditing -> mutableState.update { it.copy(showDiscard = false) }
            PlaceFormIntent.Discard -> {
                mutableState.update { it.copy(showDiscard = false) }
                send(PlaceFormUiEffect.Close)
            }
        }
    }

    /** Clearing the address drops the pin; otherwise geocode 1 s after typing stops, unless the pin was placed by hand. */
    private fun addressChanged(value: String) {
        mutableState.update { it.copy(address = value) }
        if (value.isBlank()) {
            geocodeJob?.cancel()
            mutableState.update { it.copy(location = null, geoState = GeoState.IDLE, locationManual = false) }
        } else if (!mutableState.value.locationManual) {
            geocodeSoon(GEOCODE_DEBOUNCE_MS)
        }
    }

    private fun geocodeSoon(delayMs: Long) {
        geocodeJob?.cancel()
        val address = mutableState.value.address.trim().ifEmpty { return }
        geocodeJob = viewModelScope.launch {
            delay(delayMs)
            mutableState.update { it.copy(geoState = GeoState.SEARCHING) }
            val result = geocode(address)
            mutableState.update {
                when (result) {
                    is GeoResult.Found -> it.copy(location = result.point, geoState = GeoState.FOUND, locationManual = false)
                    GeoResult.NotFound -> it.copy(location = null, geoState = GeoState.NOT_FOUND)
                    GeoResult.Offline -> it.copy(location = null, geoState = GeoState.OFFLINE)
                }
            }
        }
    }

    private fun updateLine(key: Int, change: (CostLineInput) -> CostLineInput) = mutableState.update { s ->
        if (key == BUDGET_KEY) s.copy(budgetCost = change(s.budgetCost)) else s.copy(costs = s.costs.map { if (it.key == key) change(it) else it })
    }

    private fun save() {
        val current = mutableState.value
        if (current.isSaving || current.isLocked) return
        val draft = current.toDraft()
        if (PlaceRules.validate(draft).isNotEmpty()) {
            mutableState.update { it.copy(showErrors = true) }
            return
        }
        val me = myMemberId ?: return
        // Saved before the address could be looked up: this device finds it once online (SCR-007 offline).
        val pendingAddress = draft.address?.takeIf {
            draft.location == null && current.geoState in setOf(GeoState.OFFLINE, GeoState.SEARCHING)
        }
        write {
            val id = if (placeId == null) createPlace(tripId, draft, me) else placeId.also { updatePlace(it, draft) }
            pendingAddress?.let { itineraryRepository.markGeocodePending(id, it) }
        }
    }

    private fun write(block: suspend () -> Unit) {
        mutableState.update { it.copy(isSaving = true, confirmDelete = false) }
        viewModelScope.launch {
            try {
                block()
                send(PlaceFormUiEffect.Close)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Offline-first write: only a local storage failure lands here; the draft stays on screen.
                send(PlaceFormUiEffect.Message(R.string.err_local_write_failed))
            } finally {
                mutableState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun send(effect: PlaceFormUiEffect) {
        effectChannel.trySend(effect)
    }
}

private const val GEOCODE_DEBOUNCE_MS = 1_000L
