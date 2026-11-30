package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.icu.text.TimeZoneNames
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Column
import com.capybanana.tripbunch.designsystem.component.ListDivider
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.matchesSearch
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs
import android.icu.util.TimeZone as IcuTimeZone
import java.util.TimeZone as JavaTimeZone
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * SCR-004 "Múi giờ" (FR-19, create only): "Theo máy" = [device], then every IANA region zone sorted by current
 * offset then city. Search matches city, country or IANA id, ignoring case and accents. Tap = select + close.
 * City / country / zone names come from ICU in the app language (no keys).
 */
@Composable
internal fun TimeZonePickerSheet(selected: TimeZone, device: TimeZone, onSelect: (TimeZone) -> Unit, onDismiss: () -> Unit) {
    val locale = appLocale()
    var query by rememberSaveable { mutableStateOf("") }
    // ~430 zones with ICU names: built off the main thread, listed lazily.
    val all by produceState(emptyList<ZoneRow>(), locale) { value = withContext(Dispatchers.Default) { allZones(locale) } }
    val deviceRow = remember(locale, device) { zoneRow(device.id, TimeZoneNames.getInstance(locale), locale, preferZoneName = true) }
    val pick: (ZoneRow) -> Unit = { onSelect(TimeZone.of(it.id)) }
    FullScreenSheet(
        title = stringResource(R.string.trf_field_timezone),
        subtitle = stringResource(R.string.trf_timezone_sheet_hint),
        onClose = onDismiss,
        scrollable = false,
    ) {
        TripTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.trf_timezone_search_hint),
            leadingIcon = TripIcons.Search,
        )
        val found = remember(query, all) { if (query.isBlank()) all else all.filter { matchesSearch(query, it.city, it.country.orEmpty(), it.id) } }
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            if (query.isBlank()) {
                item(key = "device-header") { SectionHeader(stringResource(R.string.trf_timezone_device)) }
                item(key = "device") { ZoneRadio(deviceRow, deviceRow.id == selected.id, pick) }
                item(key = "all-header") { SectionHeader(stringResource(R.string.trf_timezone_all)) }
            } else if (found.isEmpty() && all.isNotEmpty()) {
                item(key = "none") {
                    Text(stringResource(R.string.trf_timezone_no_result), style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurfaceVariant)
                }
            }
            itemsIndexed(found, key = { _, z -> z.id }) { i, z ->
                if (i > 0) ListDivider()
                ZoneRadio(z, z.id == selected.id, pick)
            }
        }
    }
}

private data class ZoneRow(val id: String, val offsetSeconds: Int, val city: String, val country: String?, val detail: String)

@Composable
private fun ZoneRadio(row: ZoneRow, selected: Boolean, onClick: (ZoneRow) -> Unit) {
    val spoken = "${stringResource(R.string.gap_trf_tz_gmt_offset, offsetText(row.offsetSeconds))}, ${row.city}, ${row.detail}"
    RadioRow(
        selected = selected,
        onClick = { onClick(row) },
        title = row.city,
        subtitle = row.detail,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
        radioAtEnd = true,
        leading = {
            Box(
                Modifier.size(TripComponents.CodeTile.width, TripComponents.CodeTile.height).clip(RoundedCornerShape(TripComponents.CodeTile.radius)).background(TripTheme.colors.run { if (isDark) surfaceContainerHigh else surface }),
                contentAlignment = Alignment.Center,
            ) {
                // Wireframe `.cur.tz`: small "GMT" (8/600, 70%) over the offset (11/700).
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.gap_trf_tz_gmt), fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.SemiBold, color = TripTheme.colors.onPrimaryContainer.copy(alpha = 0.7f))
                    Text(offsetText(row.offsetSeconds), fontSize = 12.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, color = TripTheme.colors.onPrimaryContainer, maxLines = 1)
                }
            }
        },
    )
}

private val Regions = setOf("Africa", "America", "Antarctica", "Asia", "Atlantic", "Australia", "Europe", "Indian", "Pacific")

/** Every IANA region zone, canonical ids only, sorted by current offset then city. */
private fun allZones(locale: Locale): List<ZoneRow> {
    val names = TimeZoneNames.getInstance(locale)
    return ZoneId.getAvailableZoneIds()
        .filter { id -> id.substringBefore('/') in Regions && '/' in id && IcuTimeZone.getCanonicalID(id) == id }
        .map { zoneRow(it, names, locale, preferZoneName = false) }
        .sortedWith(compareBy<ZoneRow> { it.offsetSeconds }.thenBy { it.city })
}

private fun zoneRow(id: String, names: TimeZoneNames, locale: Locale, preferZoneName: Boolean): ZoneRow {
    val city = names.getExemplarLocationName(id) ?: id.substringAfterLast('/').replace('_', ' ')
    val country = IcuTimeZone.getRegion(id).takeIf { it != "001" }?.let { Locale("", it).getDisplayCountry(locale) }
    val zoneName = JavaTimeZone.getTimeZone(id).getDisplayName(false, JavaTimeZone.LONG, locale)
    val tail = if (preferZoneName) zoneName else country?.takeIf { it != city }
    return ZoneRow(id, offsetSeconds(TimeZone.of(id)), city, country, listOfNotNull(id, tail).joinToString(" · "))
}

private fun offsetSeconds(zone: TimeZone): Int = zone.offsetAt(Clock.System.now()).totalSeconds

/** "+7", "+5:30", "−5", "+0": current offset (daylight saving included). */
private fun offsetText(seconds: Int): String {
    val sign = if (seconds < 0) "−" else "+"
    val minutes = abs(seconds) / 60
    return if (minutes % 60 == 0) "$sign${minutes / 60}" else "$sign${minutes / 60}:%02d".format(minutes % 60)
}

/** "+7" for the form's "GMT+7 · Giờ Việt Nam" line. */
internal fun gmtOffset(zone: TimeZone): String = offsetText(offsetSeconds(zone))


@TripPreviews
@Composable
private fun TimeZonePickerPreview() = TripPreview {
    TimeZonePickerSheet(TimeZone.of("Asia/Ho_Chi_Minh"), TimeZone.of("Asia/Ho_Chi_Minh"), {}, {})
}
