package com.capybanana.tripbunch.feature.members.join.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.TripCard
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.trip.domain.model.JoinPreview
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Trip preview of an invitation: title, dates · Owner (from `GET /join/{token}`). */
@Composable
internal fun JoinTripCard(preview: JoinPreview, modifier: Modifier = Modifier) {
    val locale = appLocale()
    val year = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year
    val dates = preview.startDate?.let { TripDateFormat.range(it, preview.endDate, locale, year) }
    val line = if (dates != null) stringResource(R.string.join_owner_line, dates, preview.ownerName) else preview.ownerName
    TripCard(title = preview.tripTitle, icon = preview.icon, color = preview.color, lines = listOf(line), modifier = modifier)
}

@TripPreviews
@Composable
private fun JoinTripCardPreview() = TripPreview { JoinTripCard(PreviewData.preview) }
