package com.capybanana.tripbunch.designsystem.format

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalTime
import kotlinx.datetime.toLocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Date / time text in the app language; 12/24 h follows the device setting (CODING_RULES §6.1).
 * Trip data is converted with the trip time zone by the caller (Data Contracts §1.3).
 */
object TripDateFormat {
    /**
     * "02/12" (vi, always dd/mm — SCR-003 FR-17); other languages use the locale skeleton "MMMd" ("Dec 2",
     * tokens `adaptation.numberFormat.en`). CLDR's vi skeleton gives "02-12", so vi is pinned.
     */
    fun dayMonth(date: LocalDate, locale: Locale): String {
        val formatter = if (locale.language == "vi") DateTimeFormatter.ofPattern("dd/MM", locale) else pattern(locale, "MMMd")
        return formatter.format(date.toJavaLocalDate())
    }

    /** "12/12/2026" (vi pinned to dd/mm/yyyy like [dayMonth]). */
    fun fullDate(date: LocalDate, locale: Locale): String {
        val formatter = if (locale.language == "vi") DateTimeFormatter.ofPattern("dd/MM/yyyy", locale) else pattern(locale, "MMMdyyyy")
        return formatter.format(date.toJavaLocalDate())
    }

    /** "T7" / "Sat". CLDR's abbreviated Vietnamese form is "Th 7", so vi uses the narrow form ("T7", "CN"). */
    fun weekdayShort(date: LocalDate, locale: Locale): String {
        val style = if (locale.language == "vi") java.time.format.TextStyle.NARROW else java.time.format.TextStyle.SHORT
        return date.toJavaLocalDate().dayOfWeek.getDisplayName(style, locale)
    }

    /** "12/12 – 14/12", or a single date when there is no end; adds the year when not [currentYear]. */
    fun range(start: LocalDate, end: LocalDate?, locale: Locale, currentYear: Int): String {
        val withYear = start.year != currentYear || (end != null && end.year != currentYear)
        val format: (LocalDate) -> String = { if (withYear) fullDate(it, locale) else dayMonth(it, locale) }
        return if (end == null || end == start) format(start) else "${format(start)} – ${format(end)}"
    }

    fun time(time: LocalTime, locale: Locale, is24Hour: Boolean): String =
        pattern(locale, if (is24Hour) "HHmm" else "hm").format(time.toJavaLocalTime())

    fun time(instant: Instant, zone: TimeZone, locale: Locale, is24Hour: Boolean): String =
        time(instant.toLocalDateTime(zone).time, locale, is24Hour)

    private fun pattern(locale: Locale, skeleton: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
}

@Composable
@ReadOnlyComposable
/** Vietnamese is always 24h ("19:30"); other app languages follow the device setting ("7:30 PM"). */
fun is24HourClock(): Boolean = appLocale().language == "vi" || DateFormat.is24HourFormat(LocalContext.current)

@Composable
@ReadOnlyComposable
fun LocalDate.formatDayMonth(): String = TripDateFormat.dayMonth(this, appLocale())

@Composable
@ReadOnlyComposable
fun LocalTime.formatTime(): String = TripDateFormat.time(this, appLocale(), is24HourClock())

@Composable
@ReadOnlyComposable
fun Instant.formatTime(zone: TimeZone): String = TripDateFormat.time(this, zone, appLocale(), is24HourClock())
