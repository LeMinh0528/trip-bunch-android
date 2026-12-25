package com.capybanana.tripbunch.feature.itinerary.placeform.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.itinerary.map.toGoogle
import com.capybanana.tripbunch.feature.itinerary.placeform.GeoState
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormIntent
import com.capybanana.tripbunch.feature.itinerary.placeform.PlaceFormUiState
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.CameraPosition
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState

/**
 * Under the address field (SCR-007, wireframe 15): searching / found (static map + "Chỉnh ghim") / not found
 * ("Đặt ghim"; saving still works). Nothing while the address is empty.
 */
@Composable
internal fun LocationPreview(state: PlaceFormUiState, onIntent: (PlaceFormIntent) -> Unit) {
    if (state.isLocked) return
    val location = state.location
    when {
        state.geoState == GeoState.SEARCHING -> HelpText(stringResource(R.string.map_geo_searching))
        location != null -> {
            Box(Modifier.fillMaxWidth().height(PREVIEW_HEIGHT).clip(RoundedCornerShape(TripTheme.radius.lg))) {
                // Lite mode: a static bitmap of the map, no gestures (still the free Maps SDK, no Map ID).
                key(location) {
                    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(location.toGoogle(), PREVIEW_ZOOM) }
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = camera,
                        googleMapOptionsFactory = { GoogleMapOptions().liteMode(true) },
                        uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
                    ) {
                        Marker(state = rememberMarkerState(position = location.toGoogle()))
                    }
                }
                TripButton(
                    text = stringResource(R.string.map_edit_pin),
                    onClick = { onIntent(PlaceFormIntent.PickLocation) },
                    icon = TripIcons.Edit,
                    style = TripButtonStyle.Secondary,
                    size = TripButtonSize.Small,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(TripTheme.spacing.sm),
                )
            }
            StatusLine(TripIcons.Check, stringResource(R.string.map_geo_found))
            if (state.locationManual && state.address.isNotBlank()) {
                TripButton(
                    text = stringResource(R.string.map_geo_retry),
                    onClick = { onIntent(PlaceFormIntent.RetryGeocode) },
                    style = TripButtonStyle.Text,
                    size = TripButtonSize.Small,
                )
            }
        }
        state.address.isNotBlank() -> {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(PREVIEW_HEIGHT)
                    .clip(RoundedCornerShape(TripTheme.radius.lg))
                    .background(TripTheme.colors.surfaceContainerLow)
                    .border(1.dp, TripTheme.colors.outlineVariant, RoundedCornerShape(TripTheme.radius.lg)),
                contentAlignment = Alignment.Center,
            ) {
                if (state.geoState == GeoState.NOT_FOUND) {
                    Text(
                        stringResource(R.string.map_geo_not_found),
                        style = TripTheme.typography.bodySmall,
                        color = TripTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = TripTheme.spacing.lg),
                    )
                }
                TripButton(
                    text = stringResource(R.string.map_drop_pin),
                    onClick = { onIntent(PlaceFormIntent.PickLocation) },
                    icon = TripIcons.MapPin,
                    style = TripButtonStyle.Secondary,
                    size = TripButtonSize.Small,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(TripTheme.spacing.sm),
                )
            }
            if (state.geoState == GeoState.NOT_FOUND) StatusLine(TripIcons.Info, stringResource(R.string.map_geo_not_found_hint))
        }
    }
}

@Composable
private fun StatusLine(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Text(text, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
    }
}

private val PREVIEW_HEIGHT = 128.dp
private const val PREVIEW_ZOOM = 15f
