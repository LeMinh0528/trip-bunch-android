package com.capybanana.tripbunch.feature.itinerary.placeform

import com.capybanana.tripbunch.core.model.frequentCurrencies
import androidx.annotation.StringRes
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.itinerary.domain.PlaceDraftError
import com.capybanana.tripbunch.itinerary.domain.PlaceRules
import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import com.capybanana.tripbunch.itinerary.domain.model.LatLng
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceDraft
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import kotlinx.datetime.LocalTime

/** One editable cost line. [amountMinor] is parsed by the screen in the app locale (null = invalid / empty). */
internal data class CostLineInput(
    val key: Int,
    val label: String = "",
    val amountText: String = "",
    val amountMinor: Long? = null,
    val currency: CurrencyCode,
    val type: CostType = CostType.TOTAL,
) {
    val isValid: Boolean get() = (amountMinor ?: 0) > 0

    fun toCost(withLabel: Boolean) = EstimatedCost(label.trim().takeIf { withLabel }, Money(amountMinor ?: 0, currency), type)
}

internal sealed interface PlaceFormSheet {
    data object Category : PlaceFormSheet
    data object Target : PlaceFormSheet
    data object StartTime : PlaceFormSheet
    data object Duration : PlaceFormSheet

    /** Currency of cost line [key]; [BUDGET_KEY] for the budget item amount. */
    data class Currency(val key: Int) : PlaceFormSheet
}

internal const val BUDGET_KEY = -1

/** Where the address stands on the map (SCR-007, wireframe 15). OFFLINE: looked up later, once online. */
internal enum class GeoState { IDLE, SEARCHING, FOUND, NOT_FOUND, OFFLINE }

internal data class PlaceFormUiState(
    val isLoading: Boolean = true,
    /** "Thường dùng" of the currency picker (FR-16). */
    val frequentCurrencies: List<CurrencyCode> = frequentCurrencies(),
    val isEdit: Boolean = false,
    val kind: PlaceKind = PlaceKind.PLACE,
    val canChooseKind: Boolean = false,
    /** Owner may move the target between days and the Wishlist; Participants always add to the Wishlist. */
    val canChooseTarget: Boolean = false,
    val targetDayId: DayId? = null,
    val days: List<TripDay> = emptyList(),
    /** All places of the trip, for where the start wheel opens (TimelineCalculator.suggestedStart). */
    val places: List<Place> = emptyList(),
    val name: String = "",
    val note: String = "",
    val url: String = "",
    val address: String = "",
    /** Point of the address on the map, geocoded on the device or set with the pin picker; null = no pin. */
    val location: LatLng? = null,
    val geoState: GeoState = GeoState.IDLE,
    /** Pin placed by hand: later address edits no longer move it ("Tìm lại theo địa chỉ" does). */
    val locationManual: Boolean = false,
    val category: Category = Category.DEFAULT,
    val startTime: LocalTime? = null,
    val durationMin: Int? = null,
    val costs: List<CostLineInput> = emptyList(),
    val budgetCost: CostLineInput = CostLineInput(BUDGET_KEY, currency = CurrencyCode.VND),
    val showErrors: Boolean = false,
    val isSaving: Boolean = false,
    val isLocked: Boolean = false,
    val sheet: PlaceFormSheet? = null,
    val confirmDelete: Boolean = false,
    /** "Bỏ mục đang nhập?" / "Bỏ thay đổi?" on × / Back with unsaved input (SCR-007, wireframe 05). */
    val showDiscard: Boolean = false,
) {
    val isWishlistTarget: Boolean get() = targetDayId == null
    val targetDay: TripDay? get() = days.firstOrNull { it.id == targetDayId }
    val suggestedStart: LocalTime get() = TimelineCalculator.suggestedStart(places, targetDayId)

    fun toDraft(): PlaceDraft = when (kind) {
        PlaceKind.BUDGET_ITEM -> PlaceDraft(
            kind = kind,
            name = name,
            dayId = targetDayId,
            estimatedCosts = listOf(budgetCost.toCost(withLabel = false)),
        )
        PlaceKind.PLACE -> PlaceDraft(
            kind = kind,
            name = name,
            note = note.trim().ifEmpty { null },
            url = url.trim().ifEmpty { null },
            category = category,
            address = address.trim().ifEmpty { null },
            location = location?.copy(manual = locationManual),
            dayId = targetDayId,
            plannedStart = startTime,
            durationMin = durationMin,
            estimatedCosts = costs.map { it.toCost(withLabel = true) },
        )
    }

    /** Errors only show after the first "Lưu" so an empty new form is not red. */
    val errors: Set<PlaceDraftError> get() = if (showErrors) PlaceRules.validate(toDraft()) else emptySet()
}

internal sealed interface PlaceFormIntent {
    data class SelectKind(val kind: PlaceKind) : PlaceFormIntent
    data class NameChanged(val value: String) : PlaceFormIntent
    data class NoteChanged(val value: String) : PlaceFormIntent
    data class UrlChanged(val value: String) : PlaceFormIntent
    data class AddressChanged(val value: String) : PlaceFormIntent
    data class CategorySelected(val category: Category) : PlaceFormIntent
    data class TargetSelected(val dayId: DayId?) : PlaceFormIntent
    data class StartTimeSelected(val time: LocalTime?) : PlaceFormIntent
    data class DurationSelected(val minutes: Int?) : PlaceFormIntent
    data object AddCost : PlaceFormIntent
    data class RemoveCost(val key: Int) : PlaceFormIntent
    data class CostLabelChanged(val key: Int, val value: String) : PlaceFormIntent
    data class CostAmountChanged(val key: Int, val text: String, val minor: Long?) : PlaceFormIntent
    data class CostCurrencySelected(val key: Int, val currency: CurrencyCode) : PlaceFormIntent
    data class CostTypeChanged(val key: Int, val type: CostType) : PlaceFormIntent
    data class OpenSheet(val sheet: PlaceFormSheet) : PlaceFormIntent
    data object DismissSheet : PlaceFormIntent
    data object Save : PlaceFormIntent

    /** "Chỉnh ghim" / "Đặt ghim": open the pin picker. */
    data object PickLocation : PlaceFormIntent
    data class LocationPicked(val location: LatLng) : PlaceFormIntent

    /** "Tìm lại theo địa chỉ": drop the hand-placed pin and geocode the address again. */
    data object RetryGeocode : PlaceFormIntent

    /** Focus left the address field: look it up now instead of waiting for the idle debounce. */
    data object AddressFocusLost : PlaceFormIntent
    data object RequestDelete : PlaceFormIntent
    data object ConfirmDelete : PlaceFormIntent
    data object DismissDelete : PlaceFormIntent
    data object Close : PlaceFormIntent
    data object KeepEditing : PlaceFormIntent
    data object Discard : PlaceFormIntent
}

internal sealed interface PlaceFormUiEffect {
    data object Close : PlaceFormUiEffect

    /** [title] heads the picker; [start] = current point, null = the picker picks a start. */
    data class PickLocation(val title: String, val start: LatLng?) : PlaceFormUiEffect
    data class Message(@StringRes val text: Int) : PlaceFormUiEffect
}
