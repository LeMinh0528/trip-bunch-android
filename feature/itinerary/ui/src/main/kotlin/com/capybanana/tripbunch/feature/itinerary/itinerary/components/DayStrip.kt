package com.capybanana.tripbunch.feature.itinerary.itinerary.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.itinerary.domain.model.TripDay

/** Calendar-like day strip (weekday, day number, "Ngày n"); scrolls horizontally on long trips. */
@Composable
internal fun DayStrip(days: List<TripDay>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex) { if (selectedIndex in days.indices) listState.animateScrollToItem(selectedIndex) }
    val locale = appLocale()
    LazyRow(
        modifier.selectableGroup(),
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        itemsIndexed(days, key = { _, day -> day.id.value }) { index, day ->
            val selected = index == selectedIndex
            val colors = TripTheme.colors
            val shape = RoundedCornerShape(TripTheme.radius.md)
            Column(
                Modifier
                    .widthIn(min = CELL_WIDTH)
                    .clip(shape)
                    .background(if (selected) colors.primary else colors.surface)
                    .border(1.dp, if (selected) colors.primary else colors.outline, shape)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(horizontal = TripTheme.spacing.md, vertical = TripTheme.spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val content = if (selected) colors.onPrimary else colors.onSurface
                val muted = if (selected) colors.onPrimaryMuted else colors.onSurfaceMuted
                Text(TripDateFormat.weekdayShort(day.date, locale), style = TripTheme.typography.micro, color = muted)
                Text(day.date.dayOfMonth.toString(), style = TripTheme.typography.title, color = content)
                Text(stringResource(R.string.iti_day_label, day.index), style = TripTheme.typography.micro, color = muted)
            }
        }
    }
}

private val CELL_WIDTH = 64.dp

@TripPreviews
@Composable
private fun DayStripPreview() = TripPreview {
    DayStrip(PreviewData.days, selectedIndex = 1, onSelect = {})
}
