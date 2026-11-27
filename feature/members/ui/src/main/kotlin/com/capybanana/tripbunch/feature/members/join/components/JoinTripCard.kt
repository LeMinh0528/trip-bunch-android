package com.capybanana.tripbunch.feature.members.join.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.capybanana.tripbunch.designsystem.component.InfoItem
import com.capybanana.tripbunch.designsystem.component.TripCard
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.trip.domain.model.JoinPreview
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Trip preview of an invitation: title, then calendar + dates and shield + owner on one info line (`GET /join/{token}`). */
@Composable
internal fun JoinTripCard(preview: JoinPreview, modifier: Modifier = Modifier) {
    val locale = appLocale()
    val year = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year
    val dates = preview.startDate?.let { TripDateFormat.range(it, preview.endDate, locale, year) }
    val info = listOfNotNull(dates?.let { InfoItem(TripIcons.Calendar, it) }, InfoItem(TripIcons.Shield, preview.ownerName))
    TripCard(title = preview.tripTitle, icon = preview.icon, color = preview.color, info = listOf(info), modifier = modifier)
}

@TripPreviews
@Composable
private fun JoinTripCardPreview() = TripPreview { JoinTripCard(PreviewData.preview) }
