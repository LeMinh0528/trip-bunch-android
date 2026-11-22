package com.capybanana.tripbunch.feature.trips.form.components

import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.feature.trips.form.TripFormUiState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal object PreviewData {
    private val zone = TimeZone.of("Asia/Ho_Chi_Minh")

    val create = TripFormUiState(
        title = "Đà Lạt cuối tuần",
        icon = TripIcon.PLANE,
        color = TripColor.BLUE,
        ownerName = "Minh",
        placeholders = listOf("Lan", "Phúc"),
        timeZone = zone,
        today = LocalDate(2026, 11, 22),
    )
    val createDetails = create.copy(
        detailsExpanded = true,
        startDate = LocalDate(2026, 12, 12),
        endDate = LocalDate(2026, 12, 14),
        destination = "Đà Lạt",
    )
    val edit = createDetails.copy(isEdit = true, placeholders = emptyList(), baseCurrencyLocked = true)
    val offline = create.copy(isOnline = false)
    val readOnly = edit.copy(readOnly = true)
}
