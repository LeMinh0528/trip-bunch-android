package com.capybanana.tripbunch.feature.trips.form

import com.capybanana.tripbunch.designsystem.text.UiText
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.trip.domain.MemberNameError
import com.capybanana.tripbunch.trip.domain.TripDraftError
import com.capybanana.tripbunch.trip.domain.TripRules
import com.capybanana.tripbunch.trip.domain.model.DateChangeImpact
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal enum class TripFormSheet { ICON, CURRENCY, DATES, TIME_ZONE }

internal data class TripFormUiState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val notFound: Boolean = false,
    /** Participant, archived or settled trip: fields shown but not editable, no Save (SCR-004 §2). */
    val readOnly: Boolean = false,
    val title: String = "",
    val icon: TripIcon = TripIcon.DEFAULT,
    val color: TripColor = TripColor.BLUE,
    val description: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val destination: String = "",
    val timeZone: TimeZone = TimeZone.currentSystemDefault(),
    val baseCurrency: CurrencyCode = CurrencyCode.VND,
    val baseCurrencyLocked: Boolean = false,
    /** Settling trip: start / end dates can no longer change (the rest of the form stays as is). */
    val datesLocked: Boolean = false,
    val ownerName: String = "",
    val placeholders: List<String> = emptyList(),
    val memberInput: String = "",
    val memberError: MemberNameError? = null,
    val detailsExpanded: Boolean = false,
    val isSaving: Boolean = false,
    val isOnline: Boolean = true,
    val sheet: TripFormSheet? = null,
    val today: LocalDate? = null,
    /** Earliest day of the "Chọn ngày đi" sheet: today − 2 months, or the saved start when earlier (FR-14). */
    val minPickDate: LocalDate? = null,
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    /** "Thường dùng" of the currency sheet (FR-16). */
    val frequentCurrencies: List<CurrencyCode> = emptyList(),
    /** "Bỏ chuyến đi đang tạo?" / "Bỏ thay đổi?" (FR-20). */
    val showDiscard: Boolean = false,
    /** "Chuyến đi còn n ngày" / "Bỏ ngày của chuyến đi?": new dates drop days that hold places; asked before saving. */
    val dateChange: DateChangeImpact? = null,
    /** Saved: names of the places the shorter dates moved to the Wishlist, listed before the form closes. */
    val movedToWishlist: List<String> = emptyList(),
) {
    fun draft() = TripDraft(
        title = title,
        icon = icon,
        color = color,
        description = description,
        startDate = startDate,
        endDate = endDate,
        destinationName = destination.trim().ifEmpty { null },
        timeZone = timeZone,
        baseCurrency = baseCurrency,
        placeholderNames = placeholders,
    )

    val errors: Set<TripDraftError> get() = TripRules.validate(draft())
    val canSave: Boolean get() = !readOnly && isOnline && !isSaving && errors.isEmpty()
}

internal sealed interface TripFormIntent {
    data class TitleChanged(val value: String) : TripFormIntent
    data class IconSelected(val icon: TripIcon) : TripFormIntent
    data class ColorSelected(val color: TripColor) : TripFormIntent
    data class DescriptionChanged(val value: String) : TripFormIntent
    data class DestinationChanged(val value: String) : TripFormIntent
    data class DatesSelected(val start: LocalDate?, val end: LocalDate?) : TripFormIntent
    data class TimeZoneSelected(val zone: TimeZone) : TripFormIntent
    data class CurrencySelected(val currency: CurrencyCode) : TripFormIntent
    data class MemberInputChanged(val value: String) : TripFormIntent
    data object AddMember : TripFormIntent
    data class RemoveMember(val name: String) : TripFormIntent
    data class OpenSheet(val sheet: TripFormSheet) : TripFormIntent
    data object CloseSheet : TripFormIntent
    data object ToggleDetails : TripFormIntent
    data object Save : TripFormIntent
    data object Close : TripFormIntent
    data object KeepEditing : TripFormIntent
    data object Discard : TripFormIntent
    data object ConfirmDateChange : TripFormIntent
    data object CancelDateChange : TripFormIntent
    data object DismissMoved : TripFormIntent
}

internal sealed interface TripFormUiEffect {
    data class Created(val tripId: TripId) : TripFormUiEffect
    data object Close : TripFormUiEffect
    data class Error(val message: UiText) : TripFormUiEffect
    data object BaseCurrencyLocked : TripFormUiEffect
}
