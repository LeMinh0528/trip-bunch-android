package com.capybanana.tripbunch.feature.itinerary.map

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.itinerary.domain.model.LatLng
import com.capybanana.tripbunch.itinerary.domain.model.Place
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import com.google.android.gms.maps.model.LatLng as GLatLng

/**
 * Address ↔ point with the platform Geocoder (free, on the device; no Google web API, so no key and no bill).
 * Every failure (no backend on the device, offline, nothing found) is null: the place simply has no pin yet.
 */
@Suppress("DEPRECATION") // pre-33 blocking Geocoder calls, only below TIRAMISU
internal class PlaceGeocoder(context: Context) {
    private val geocoder = Geocoder(context.applicationContext)

    suspend fun locate(address: String): LatLng? =
        first({ getFromLocationName(address, 1, it) }, { getFromLocationName(address, 1) })
            ?.let { LatLng(it.latitude, it.longitude) }

    /** Area name under a dropped pin (shown only; never written into the address field). */
    suspend fun describe(point: LatLng): String? =
        first({ getFromLocation(point.lat, point.lng, 1, it) }, { getFromLocation(point.lat, point.lng, 1) })
            ?.let { a -> listOfNotNull(a.subLocality ?: a.thoroughfare, a.locality ?: a.subAdminArea, a.adminArea).distinct().joinToString(", ") }
            ?.ifEmpty { null }

    /** API 33+ listener variant, else the (deprecated) blocking call on IO. */
    private suspend fun first(
        async: Geocoder.(Geocoder.GeocodeListener) -> Unit,
        blocking: Geocoder.() -> List<Address>?,
    ): Address? {
        if (!Geocoder.isPresent()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return suspendCancellableCoroutine { cont ->
                geocoder.async(object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) = cont.resume(addresses.firstOrNull())
                    override fun onError(errorMessage: String?) = cont.resume(null)
                })
            }
        }
        return withContext(Dispatchers.IO) { runCatching { geocoder.blocking()?.firstOrNull() }.getOrNull() }
    }
}

internal fun LatLng.toGoogle() = GLatLng(lat, lng)

internal fun GLatLng.toDomain() = LatLng(latitude, longitude)

/** "Chỉ đường" / "Mở bản đồ": the device's map app at the point (labelled), else a search for the address. */
internal fun mapsUri(place: Place): Uri? {
    place.location?.let { p -> return Uri.parse("geo:${p.lat},${p.lng}?q=${p.lat},${p.lng}(${Uri.encode(place.name)})") }
    return place.address?.let { Uri.parse("geo:0,0?q=" + Uri.encode(it)) }
}

/** ACTION_VIEW; false when no app can handle it. */
internal fun Context.openUri(uri: Uri): Boolean = try {
    startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: ActivityNotFoundException) {
    false
}

/**
 * Day colours of the pins: the "-on" ink of the 7 identity hues in a fixed order (teal, rose, ochre, green, blue,
 * rust, taupe), cycling for longer trips. Light values on both themes: the map tiles stay light.
 */
private val DAY_PIN_COLORS = listOf(
    Color(0xFF14566E), Color(0xFF8E2B4D), Color(0xFF6B4A10), Color(0xFF1F5A38),
    Color(0xFF1F3A7A), Color(0xFF8A3417), Color(0xFF5A4636),
)
internal val WISHLIST_PIN_COLOR = Color(0xFF737A8A)

internal fun dayPinColor(dayIndex: Int): Color = DAY_PIN_COLORS[dayIndex % DAY_PIN_COLORS.size]

/**
 * Teardrop pin drawn as a composable (MarkerComposable turns it into the marker bitmap; anchor = bottom centre).
 * [number] for timed day places; Wishlist pins carry a heart; untimed day places are blank.
 */
@Composable
internal fun PinGlyph(color: Color, number: Int?, wishlist: Boolean, selected: Boolean = false) {
    val head: Dp = when {
        selected -> 40.dp
        wishlist -> 22.dp
        else -> 30.dp
    }
    Box(Modifier.size(head, head * 1.3f)) {
        Canvas(Modifier.size(head, head * 1.3f)) {
            val r = size.width / 2
            val tip = Path().apply {
                moveTo(r * 0.38f, r * 1.55f)
                lineTo(r, size.height)
                lineTo(r * 1.62f, r * 1.55f)
                close()
            }
            drawPath(tip, color)
            drawCircle(color, r, Offset(r, r))
            drawCircle(Color.White, r - 1.dp.toPx(), Offset(r, r), style = Stroke(width = (if (selected) 3 else 2).dp.toPx()))
        }
        Box(Modifier.size(head), contentAlignment = Alignment.Center) {
            when {
                wishlist -> Icon(TripIcons.HeartFilled, contentDescription = null, tint = Color.White, modifier = Modifier.size(head * 0.5f))
                number != null -> Text(
                    number.toString(),
                    color = Color.White,
                    fontSize = if (selected) 16.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = TripTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** "lat,lng" of the navigation arguments / results (Navigation has no Double nav type). */
internal fun parseLatLng(text: String): LatLng? {
    val (lat, lng) = text.split(',').mapNotNull { it.trim().toDoubleOrNull() }.takeIf { it.size == 2 } ?: return null
    return LatLng(lat, lng)
}

internal fun LatLng.toArg(): String = "$lat,$lng"
