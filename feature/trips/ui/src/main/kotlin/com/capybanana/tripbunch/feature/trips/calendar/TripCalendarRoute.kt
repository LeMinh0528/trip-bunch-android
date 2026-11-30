package com.capybanana.tripbunch.feature.trips.calendar

import com.capybanana.tripbunch.feature.trips.common.deviceWeekStart
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.trips.navigation.TripsDeps
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import com.capybanana.tripbunch.designsystem.component.GroupedList
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TagTone
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripRow
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.calendar.components.MonthGrid
import com.capybanana.tripbunch.feature.trips.calendar.components.PreviewData
import com.capybanana.tripbunch.feature.trips.common.dateDestinationLine

@Composable
internal fun TripCalendarRoute(deps: TripsDeps, onOpenTrip: (TripId) -> Unit, onCreateTrip: () -> Unit, onBack: () -> Unit) {
    val viewModel = viewModel { TripCalendarViewModel(deps.tripRepository, deps.clock, deviceWeekStart()) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is TripCalendarUiEffect.OpenTrip -> onOpenTrip(effect.tripId)
                TripCalendarUiEffect.OpenCreate -> onCreateTrip()
                TripCalendarUiEffect.Back -> onBack()
            }
        }
    }
    TripCalendarScreen(state, viewModel::onIntent)
}

@Composable
internal fun TripCalendarScreen(state: TripCalendarUiState, onIntent: (TripCalendarIntent) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TripTopBar(
            title = stringResource(R.string.cal_title),
            onNavigate = { onIntent(TripCalendarIntent.Back) },
            actions = {
                TripButton(stringResource(R.string.date_today), { onIntent(TripCalendarIntent.Today) }, style = TripButtonStyle.Ghost, size = TripButtonSize.Small)
            },
        )
        ContentTray(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize()) {
                if (state.isLoading) {
                    LoadingState()
                    return@Column
                }
                LazyColumn(
                    contentPadding = PaddingValues(TripTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
                ) {
                    item(key = "grid") {
                        MonthGrid(
                            month = state.month,
                            today = state.today,
                            weeks = state.weeks,
                            selectedDate = state.selectedDate,
                            onPrevious = { onIntent(TripCalendarIntent.PreviousMonth) },
                            onNext = { onIntent(TripCalendarIntent.NextMonth) },
                            onSelectDate = { onIntent(TripCalendarIntent.SelectDate(it)) },
                        )
                    }
                    item(key = "header") {
                        SectionHeader(state.selectedDate?.let { TripDateFormat.fullDate(it, appLocale()) } ?: stringResource(R.string.cal_upcoming))
                    }
                    if (state.items.isEmpty() && state.selectedDate == null) {
                        item(key = "empty") {
                            EmptyState(
                                illustration = R.drawable.illo_empty_trips,
                                title = stringResource(R.string.cal_empty),
                                body = stringResource(R.string.trl_empty_body),
                                primaryAction = StateAction(stringResource(R.string.trl_create_trip), { onIntent(TripCalendarIntent.CreateTrip) }, TripIcons.Plus),
                            )
                        }
                    }
                    // Wireframe: one `.list` card, rows split by dividers.
                    if (state.items.isNotEmpty()) {
                        item(key = "trips") {
                            GroupedList(state.items) { item -> CalendarTripRow(item) { onIntent(TripCalendarIntent.OpenTrip(item.trip.id)) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarTripRow(item: CalendarListItem, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = TripTheme.spacing.md)) {
        TripRow(
            title = item.trip.title,
            icon = item.trip.icon,
            color = item.trip.color,
            lines = listOf(item.trip.dateDestinationLine(item.today)),
            extra = {
                when (val tag = item.tag) {
                    CalendarTripTag.Ongoing -> TripTag(stringResource(R.string.trd_status_ongoing))
                    is CalendarTripTag.DaysLeft -> TripTag(pluralStringResource(R.plurals.cal_days_left, tag.days, tag.days))
                    CalendarTripTag.NoDate -> TripTag(stringResource(R.string.trl_no_date), tone = TagTone.Neutral)
                    CalendarTripTag.None -> Unit
                }
            },
        )
    }
}

@TripPreviews
@Composable
private fun TripCalendarContentPreview() = TripPreview { TripCalendarScreen(PreviewData.content, {}) }

@TripPreviews
@Composable
private fun TripCalendarEmptyPreview() = TripPreview { TripCalendarScreen(PreviewData.empty, {}) }

@TripPreviews
@Composable
private fun TripCalendarSelectedDayPreview() = TripPreview {
    TripCalendarScreen(PreviewData.content.copy(selectedDate = PreviewData.content.today), {})
}

@TripPreviews
@Composable
private fun TripCalendarLoadingPreview() = TripPreview { TripCalendarScreen(PreviewData.content.copy(isLoading = true), {}) }
