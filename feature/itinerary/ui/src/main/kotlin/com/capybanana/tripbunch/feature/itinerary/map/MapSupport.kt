package com.capybanana.tripbunch.feature.itinerary.map

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.location.Address
import android.location.Geocoder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.doOnLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.capybanana.tripbunch.itinerary.domain.RetryPendingGeocodesUseCase
import com.capybanana.tripbunch.itinerary.domain.model.GeoResult
import com.capybanana.tripbunch.itinerary.domain.model.LatLng
import com.capybanana.tripbunch.itinerary.domain.model.Place
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import org.maplibre.android.geometry.LatLng as MLatLng

/**
 * Address ↔ point with the platform Geocoder (free, on the device; no Google web API, so no key and no bill).
 * It needs the network: offline (or a failed call) is [GeoResult.Offline], retried later; no match is NotFound.
 * Public: :app also runs it for the offline retry ([RetryPendingGeocodesUseCase]).
 */
@Suppress("DEPRECATION") // pre-33 blocking Geocoder calls, only below TIRAMISU
class PlaceGeocoder(context: Context) {
    private val geocoder = Geocoder(context.applicationContext)
    private val connectivity = context.applicationContext.getSystemService(ConnectivityManager::class.java)

    suspend fun locate(address: String): GeoResult =
        when (val found = first({ getFromLocationName(address, 1, it) }, { getFromLocationName(address, 1) })) {
            null -> GeoResult.Offline
            else -> found.firstOrNull()?.let { GeoResult.Found(LatLng(it.latitude, it.longitude)) } ?: GeoResult.NotFound
        }

    /** Area name under a dropped pin (shown only; never written into the address field); null when unknown. */
    suspend fun describe(point: LatLng): String? =
        first({ getFromLocation(point.lat, point.lng, 1, it) }, { getFromLocation(point.lat, point.lng, 1) })
            ?.firstOrNull()
            ?.let { a -> listOfNotNull(a.subLocality ?: a.thoroughfare, a.locality ?: a.subAdminArea, a.adminArea).distinct().joinToString(", ") }
            ?.ifEmpty { null }

    /**
     * API 33+ listener variant, else the (deprecated) blocking call on IO. null = the lookup could not run (offline,
     * no geocoder backend, service error); an empty list = it ran and found nothing.
     * ponytail: every listener error counts as offline (retried on each reconnect); split by message if that loops.
     */
    private suspend fun first(
        async: Geocoder.(Geocoder.GeocodeListener) -> Unit,
        blocking: Geocoder.() -> List<Address>?,
    ): List<Address>? {
        if (!Geocoder.isPresent()) return emptyList() // no backend on this device: never findable here
        val online = connectivity?.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (!online) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return suspendCancellableCoroutine { cont ->
                geocoder.async(object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) = cont.resume(addresses.toList())
                    override fun onError(errorMessage: String?) = cont.resume(null)
                })
            }
        }
        return withContext(Dispatchers.IO) {
            try {
                geocoder.blocking().orEmpty()
            } catch (e: IOException) {
                null // network / service unavailable
            } catch (e: IllegalArgumentException) {
                emptyList()
            }
        }
    }
}

internal fun LatLng.toMap() = MLatLng(lat, lng)

internal fun MLatLng.toDomain() = LatLng(latitude, longitude)

/**
 * OpenFreeMap "liberty" style (OpenStreetMap data): free, no key, no account. Not Google Maps: Google Maps Platform
 * can't be billed to accounts in Vietnam (prohibited territory). Light tiles on both themes.
 */
private const val MAP_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val ATTRIBUTION_URL = "https://www.openstreetmap.org/copyright"

/**
 * MapLibre MapView driven by the screen's lifecycle. [onReady] runs once the view is laid out (bounds fits need its
 * size); the style loads on its own, so pins drawn over the map still work offline. No gestures when ![interactive].
 * Built-in logo/attribution are off: each screen shows [MapAttribution] where its cards don't cover it.
 */
@Composable
internal fun MapLibreView(modifier: Modifier = Modifier, interactive: Boolean = true, onReady: (MapLibreMap) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val ready by rememberUpdatedState(onReady)
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        // TextureView: clips to rounded corners and scrolls with the form (a SurfaceView would not).
        MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true)).apply { onCreate(null) }
    }
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }
    AndroidView(
        factory = {
            mapView.apply {
                doOnLayout {
                    getMapAsync { map ->
                        map.uiSettings.apply {
                            isLogoEnabled = false
                            isAttributionEnabled = false
                            isCompassEnabled = false
                            isRotateGesturesEnabled = false
                            isTiltGesturesEnabled = false
                            if (!interactive) setAllGesturesEnabled(false)
                        }
                        map.setStyle(MAP_STYLE_URL)
                        ready(map)
                    }
                }
            }
        },
        modifier = modifier,
    )
}

/** OpenStreetMap/OpenFreeMap credit (required by their licences); opens the OSM copyright page. */
@Composable
internal fun MapAttribution(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Text(
        "© OpenFreeMap © OpenMapTiles © OpenStreetMap",
        style = TripTheme.typography.labelSmall,
        color = Color(0xFF555C6B),
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.85f))
            .clickable { context.openUri(Uri.parse(ATTRIBUTION_URL)) }
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/**
 * Places the element with its bottom centre on [point] of [map], [nudgeX] px to the right (same-spot pins).
 * [camera] is read at placement, so a camera move re-places the pin without recomposing it.
 */
internal fun Modifier.anchorAt(map: MapLibreMap, point: LatLng, camera: () -> Int, nudgeX: Int = 0) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(placeable.width, placeable.height) {
        camera()
        val screen = map.projection.toScreenLocation(point.toMap())
        placeable.place(screen.x.roundToInt() - placeable.width / 2 + nudgeX, screen.y.roundToInt() - placeable.height)
    }
}

/**
 * How many earlier pins sit on the same spot (≈1 m grid) as each pin: the n-th is drawn n steps to the right so every
 * pin stays tappable (two days at the same café). Display only; the stored point is unchanged.
 */
internal fun <K> sameSpotRank(points: List<Pair<K, LatLng>>): Map<K, Int> {
    val seen = HashMap<Pair<Long, Long>, Int>()
    return points.associate { (key, p) ->
        val spot = (p.lat * 1e5).roundToLong() to (p.lng * 1e5).roundToLong()
        val rank = seen.getOrDefault(spot, 0)
        seen[spot] = rank + 1
        key to rank
    }
}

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
 * Teardrop pin drawn over the map (anchor = bottom centre, see [anchorAt]).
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
