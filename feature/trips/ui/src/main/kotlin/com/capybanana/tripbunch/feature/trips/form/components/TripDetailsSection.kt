package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FieldLabel
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.InfoItem
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SelectField
import com.capybanana.tripbunch.designsystem.component.TripCard
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.trip.domain.TripRules
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import java.util.Locale
import java.util.TimeZone as JavaTimeZone

/**
 * Optional start / end date, right under "Lời nhắn" (wireframe 03, 2026-11-29: no longer inside "Thêm chi tiết"). Both
 * fields open the "Chọn ngày đi" sheet; the end one only once a start is set. Empty = trip without dates.
 */
@Composable
internal fun TripDatesFields(startDate: LocalDate?, endDate: LocalDate?, enabled: Boolean, onPickDates: () -> Unit) {
    val locale = appLocale()
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
        SelectField(
            value = startDate?.let { TripDateFormat.fullDate(it, locale) },
            placeholder = stringResource(R.string.trf_date_unset),
            onClick = onPickDates,
            label = stringResource(R.string.trf_field_start_date),
            leadingIcon = TripIcons.Calendar,
            trailingIcon = null,
            compact = true,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )
        SelectField(
            value = endDate?.let { TripDateFormat.fullDate(it, locale) },
            placeholder = stringResource(R.string.trf_date_unset),
            onClick = onPickDates,
            label = stringResource(R.string.trf_field_end_date),
            leadingIcon = TripIcons.Calendar,
            trailingIcon = null,
            compact = true,
            // End date only after a start date (wireframe 03).
            enabled = enabled && startDate != null,
            modifier = Modifier.weight(1f),
        )
    }
    HelpText(stringResource(R.string.trf_dates_hint))
}

/**
 * "Thêm chi tiết (tuỳ chọn)": colour (+ live card preview, which shows the dates), destination, time zone
 * ([onPickTimeZone] = create only; edit shows it read-only, FR-19).
 */
@Composable
internal fun TripDetailsSection(
    title: String,
    icon: TripIcon,
    color: TripColor,
    startDate: LocalDate?,
    endDate: LocalDate?,
    destination: String,
    timeZone: TimeZone,
    today: LocalDate?,
    enabled: Boolean,
    onPickTimeZone: (() -> Unit)?,
    onColorSelect: (TripColor) -> Unit,
    onDestinationChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = appLocale()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        FieldLabel(stringResource(R.string.trf_field_color))
        ColorSwatchRow(color, onColorSelect, enabled)
        SectionHeader(stringResource(R.string.trf_card_preview))
        TripCard(
            title = title.ifBlank { stringResource(R.string.trf_field_title) },
            icon = icon,
            color = color,
            info = listOf(
                listOfNotNull(
                    startDate?.let { InfoItem(TripIcons.Calendar, TripDateFormat.range(it, endDate, locale, today?.year ?: it.year)) },
                    destination.takeIf { it.isNotBlank() }?.let { InfoItem(TripIcons.MapPin, it) },
                ),
            ).filter { it.isNotEmpty() },
        )
        TripTextField(
            value = destination,
            onValueChange = onDestinationChange,
            label = stringResource(R.string.trf_field_destination),
            helper = stringResource(R.string.trf_destination_hint),
            counter = stringResource(R.string.gap_counter, destination.length, TripRules.DESTINATION_MAX),
            enabled = enabled,
        )
        GroupedSection {
            ListRow(
                title = stringResource(R.string.trf_field_timezone),
                subtitle = timeZoneLabel(timeZone, locale),
                leading = { IconTile(TripIcons.Globe) },
                onClick = onPickTimeZone?.takeIf { enabled },
                trailing = onPickTimeZone?.let {
                    { Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant) }
                },
            )
            HelpText(stringResource(R.string.trf_timezone_hint), modifier = Modifier.padding(bottom = TripTheme.spacing.sm))
        }
    }
}

/** "GMT+7 · Giờ Đông Dương" — readable name; the IANA id stays in the data. */
@Composable
private fun timeZoneLabel(zone: TimeZone, locale: Locale): String =
    "${stringResource(R.string.gap_trf_tz_gmt_offset, gmtOffset(zone))} · ${JavaTimeZone.getTimeZone(zone.id).getDisplayName(false, JavaTimeZone.LONG, locale)}"

@TripPreviews
@Composable
private fun TripDetailsSectionPreview() = TripPreview {
    TripDetailsSection(
        title = "Đà Lạt cuối tuần",
        icon = TripIcon.PLANE,
        color = TripColor.BLUE,
        startDate = LocalDate(2026, 12, 12),
        endDate = LocalDate(2026, 12, 14),
        destination = "Đà Lạt",
        timeZone = TimeZone.of("Asia/Ho_Chi_Minh"),
        today = LocalDate(2026, 11, 22),
        enabled = true,
        onPickTimeZone = {},
        onColorSelect = {},
        onDestinationChange = {},
        modifier = Modifier.padding(TripTheme.spacing.lg),
    )
}
