package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ErrorText
import com.capybanana.tripbunch.designsystem.component.FieldLabel
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.IconTile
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
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import java.util.Locale
import java.util.TimeZone as JavaTimeZone
import kotlin.math.abs

/**
 * "Thêm chi tiết (tuỳ chọn)": dates, colour (+ live card preview), destination, time zone.
 * Time zone is read-only here. TODO(design): zone picker at create time (FR-TRIP-01) — the device zone is used.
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
    endBeforeStart: Boolean,
    enabled: Boolean,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    onColorSelect: (TripColor) -> Unit,
    onDestinationChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = appLocale()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
            SelectField(
                value = startDate?.let { TripDateFormat.fullDate(it, locale) },
                placeholder = stringResource(R.string.gap_trf_pick_date),
                onClick = onPickStart,
                label = stringResource(R.string.trf_field_start_date),
                leadingIcon = TripIcons.Calendar,
                trailingIcon = null,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            SelectField(
                value = endDate?.let { TripDateFormat.fullDate(it, locale) },
                placeholder = stringResource(R.string.gap_trf_pick_date),
                onClick = onPickEnd,
                label = stringResource(R.string.trf_field_end_date),
                leadingIcon = TripIcons.Calendar,
                trailingIcon = null,
                // End date only after a start date (wireframe 03).
                enabled = enabled && startDate != null,
                modifier = Modifier.weight(1f),
            )
        }
        if (endBeforeStart) ErrorText(stringResource(R.string.gap_trf_end_before_start))
        FieldLabel(stringResource(R.string.trf_field_color))
        ColorSwatchRow(color, onColorSelect, enabled)
        SectionHeader(stringResource(R.string.gap_trf_preview))
        TripCard(
            title = title.ifBlank { stringResource(R.string.trf_field_title) },
            icon = icon,
            color = color,
            lines = listOfNotNull(
                startDate?.let { TripDateFormat.range(it, endDate, locale, today?.year ?: it.year) },
                destination.takeIf { it.isNotBlank() },
            ).joinToString(" · ").let { listOf(it) }.filter { it.isNotEmpty() },
        )
        TripTextField(
            value = destination,
            onValueChange = onDestinationChange,
            label = stringResource(R.string.trf_field_destination),
            labelTrailing = stringResource(R.string.gap_optional),
            helper = stringResource(R.string.trf_destination_hint),
            counter = stringResource(R.string.gap_counter, destination.length, TripRules.DESTINATION_MAX),
            enabled = enabled,
        )
        GroupedSection {
            ListRow(
                title = stringResource(R.string.trf_field_timezone),
                subtitle = timeZoneLabel(timeZone, locale),
                leading = { IconTile(TripIcons.Globe) },
            )
            HelpText(stringResource(R.string.trf_timezone_hint), modifier = Modifier.padding(bottom = TripTheme.spacing.sm))
        }
    }
}

/** "GMT+07:00 · Giờ Đông Dương" — readable name; the IANA id stays in the data. */
private fun timeZoneLabel(zone: TimeZone, locale: Locale): String {
    val java = JavaTimeZone.getTimeZone(zone.id)
    val offsetMinutes = java.rawOffset / 60_000
    val sign = if (offsetMinutes >= 0) "+" else "-"
    val absMinutes = abs(offsetMinutes)
    return "GMT$sign%02d:%02d · %s".format(absMinutes / 60, absMinutes % 60, java.getDisplayName(false, JavaTimeZone.LONG, locale))
}

/** Material date picker; dates are calendar days, converted through UTC midnight. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TripDatePickerDialog(
    initial: LocalDate?,
    minDate: LocalDate?,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val minMillis = minDate?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: minDate)?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = minMillis == null || utcTimeMillis >= minMillis
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { onPick(Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date) }
                },
                enabled = state.selectedDateMillis != null,
            ) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        DatePicker(state = state)
    }
}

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
        endBeforeStart = false,
        enabled = true,
        onPickStart = {},
        onPickEnd = {},
        onColorSelect = {},
        onDestinationChange = {},
        modifier = Modifier.padding(TripTheme.spacing.lg),
    )
}
