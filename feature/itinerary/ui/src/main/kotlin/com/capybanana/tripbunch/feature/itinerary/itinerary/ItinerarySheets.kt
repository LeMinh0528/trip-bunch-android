package com.capybanana.tripbunch.feature.itinerary.itinerary

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.feature.itinerary.common.DayPickerSheet
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.DaySheet
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.OverlapSheet
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.PlaceActionsSheet
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.PlannedBudgetSheet
import com.capybanana.tripbunch.feature.itinerary.itinerary.components.SlotSheet
import com.capybanana.tripbunch.feature.itinerary.placeform.StartTimeSheet
import com.capybanana.tripbunch.itinerary.domain.TimelineCalculator

/** Renders the one sheet / dialog the state asks for. */
@Composable
internal fun ItinerarySheets(state: ItineraryUiState, onIntent: (ItineraryIntent) -> Unit) {
    val itinerary = state.itinerary ?: return
    val dismiss = { onIntent(ItineraryIntent.DismissSheet) }
    when (val sheet = state.sheet) {
        null -> Unit
        is ItinerarySheet.Budget ->
            PlannedBudgetSheet(itinerary.budget, sheet.dayId, onOpenLine = { onIntent(ItineraryIntent.OpenBudgetLine(it)) }, onDismiss = dismiss)
        is ItinerarySheet.Overlap ->
            OverlapSheet(sheet.overflow, sheet.day, onOpen = { onIntent(ItineraryIntent.OpenPlace(it.id)) }, onDismiss = dismiss)
        is ItinerarySheet.Day -> itinerary.days.getOrNull(sheet.dayIndex)?.let { day ->
            DaySheet(
                day,
                onOpen = { onIntent(ItineraryIntent.OpenPlace(it.id)) },
                onOpenTimeline = { onIntent(ItineraryIntent.OpenDayFromOverview(sheet.dayIndex)) },
                onDismiss = dismiss,
            )
        }
        is ItinerarySheet.PlaceActions -> PlaceActionsSheet(
            place = sheet.place,
            onSetTime = { onIntent(ItineraryIntent.RequestSetTime(sheet.place)) },
            onClearTime = { onIntent(ItineraryIntent.SetTime(sheet.place, null)) },
            onMoveToDay = { onIntent(ItineraryIntent.RequestMoveToDay(sheet.place)) },
            onMoveToWishlist = { onIntent(ItineraryIntent.MoveToDay(sheet.place, null)) },
            onDismiss = dismiss,
        )
        // Same 5-minute wheel as SCR-007; opens after the day's last timed place when the item has no start.
        is ItinerarySheet.SetTime -> StartTimeSheet(
            initial = sheet.place.plannedStart ?: TimelineCalculator.suggestedStart(
                itinerary.days.flatMap { d -> d.timeline.blocks.map { it.place } + d.timeline.overflows.flatMap { it.places } },
                sheet.place.dayId,
            ),
            duration = sheet.place.durationMin ?: TimelineCalculator.DEFAULT_DURATION_MIN,
            canClear = sheet.place.plannedStart != null,
            onSelect = { onIntent(ItineraryIntent.SetTime(sheet.place, it)) },
            onDismiss = dismiss,
        )
        is ItinerarySheet.MoveToDay -> DayPickerSheet(
            title = stringResource(R.string.iti_move_to_day),
            days = itinerary.days.map { it.day },
            placeCounts = itinerary.days.associate { it.day.id to it.timeline.placeCount },
            initial = sheet.place.dayId,
            onConfirm = { onIntent(ItineraryIntent.MoveToDay(sheet.place, it)) },
            onDismiss = dismiss,
        )
        is ItinerarySheet.Slot -> SlotSheet(
            startMinute = sheet.startMinute,
            onAddNew = { onIntent(ItineraryIntent.AddPlace(sheet.dayId, sheet.startMinute)) },
            // ponytail: opens the Wishlist without the "Đưa vào {time} Ngày {n}" target mode; add when Wishlist takes a slot arg.
            onFromWishlist = { onIntent(ItineraryIntent.OpenWishlist) },
            onDismiss = dismiss,
        )
    }
}
