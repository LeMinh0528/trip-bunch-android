package com.capybanana.tripbunch.feature.itinerary.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.navigation.ItineraryDeps
import com.capybanana.tripbunch.feature.itinerary.navigation.PinPickerDestination
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Fixed pin in the middle, the user drags the map under it (easier than dragging a pin). The area name under the pin
 * is only shown, never written into the address. [onDone]: the "lat,lng" picked for the caller, or null when the pin
 * was saved on [PinPickerDestination.placeId] / the user closed the picker.
 */
@Composable
internal fun PinPickerRoute(destination: PinPickerDestination, deps: ItineraryDeps, onDone: (String?) -> Unit) {
    val context = LocalContext.current
    val geocoder = remember { PlaceGeocoder(context) }
    val start = destination.start?.let(::parseLatLng)
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(start?.toGoogle() ?: DEFAULT_CENTER, if (start != null) PICK_ZOOM else DEFAULT_ZOOM)
    }
    val scope = rememberCoroutineScope()
    var label by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    // No start point: open over the trip's other pins (their centre), so the user is already near the right town.
    LaunchedEffect(Unit) {
        if (start != null) return@LaunchedEffect
        val points = deps.itineraryRepository.observePlaces(TripId(destination.tripId)).first().mapNotNull { it.location }
        if (points.isNotEmpty()) {
            val centre = com.capybanana.tripbunch.itinerary.domain.model.LatLng(points.map { it.lat }.average(), points.map { it.lng }.average())
            camera.move(CameraUpdateFactory.newLatLngZoom(centre.toGoogle(), AREA_ZOOM))
        }
    }
    LaunchedEffect(camera.isMoving) {
        if (!camera.isMoving) label = geocoder.describe(camera.position.target.toDomain())
    }

    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = camera,
            uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false, compassEnabled = false),
        )
        // Tip of the pin on the map centre.
        Box(Modifier.align(Alignment.Center).offset(y = -PIN_HEIGHT / 2)) {
            PinGlyph(TripTheme.colors.primary, number = null, wishlist = false, selected = true)
        }
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(TripTheme.spacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                RoundMapButton(TripIcons.Close, stringResource(R.string.action_close)) { onDone(null) }
                Column(
                    Modifier.weight(1f).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White)
                        .padding(horizontal = TripTheme.spacing.lg, vertical = 6.dp),
                ) {
                    Text(stringResource(R.string.map_picker_title), style = TripTheme.typography.titleSmall, color = Color(0xFF151821))
                    Text(destination.title, style = TripTheme.typography.bodySmall, color = Color(0xFF555C6B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text(
                stringResource(R.string.map_picker_hint),
                style = TripTheme.typography.labelMedium,
                color = TripTheme.colors.inverseOnSurface,
                modifier = Modifier.padding(top = TripTheme.spacing.sm).clip(CircleShape).background(TripTheme.colors.inverseSurface)
                    .padding(horizontal = TripTheme.spacing.md, vertical = 6.dp),
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color.White, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .navigationBarsPadding()
                .padding(TripTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            val target = camera.position.target
            Text(label ?: stringResource(R.string.map_geo_searching), style = TripTheme.typography.titleMedium, color = Color(0xFF151821))
            Text("%.5f, %.5f".format(target.latitude, target.longitude), style = TripTheme.typography.bodySmall, color = Color(0xFF555C6B))
            TripButton(
                text = stringResource(R.string.map_picker_confirm),
                onClick = {
                    val point = camera.position.target.toDomain()
                    val placeId = destination.placeId
                    if (placeId == null) {
                        onDone(point.toArg())
                    } else {
                        saving = true
                        scope.launch {
                            // Offline-capable (outbox), like every place edit.
                            runCatching { deps.setPlaceLocation(PlaceId(placeId), point) }
                            onDone(null)
                        }
                    }
                },
                loading = saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    BackHandler { onDone(null) }
}

private val PIN_HEIGHT = 52.dp // PinGlyph selected: 40dp head × 1.3
private const val PICK_ZOOM = 16f
private const val AREA_ZOOM = 12f
