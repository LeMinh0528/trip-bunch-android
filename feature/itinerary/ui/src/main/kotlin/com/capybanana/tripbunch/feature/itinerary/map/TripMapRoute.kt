package com.capybanana.tripbunch.feature.itinerary.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.labelRes
import com.capybanana.tripbunch.feature.itinerary.common.minuteOfDay
import com.capybanana.tripbunch.feature.itinerary.common.minuteToTime
import com.capybanana.tripbunch.feature.itinerary.navigation.ItineraryDeps
import com.capybanana.tripbunch.feature.itinerary.navigation.TripMapDestination
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.LatLng
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap

@Composable
internal fun TripMapRoute(
    destination: TripMapDestination,
    deps: ItineraryDeps,
    onBack: () -> Unit,
    onOpenPlace: (PlaceId) -> Unit,
    onDropPin: (Place) -> Unit,
) {
    val viewModel = viewModel(key = "map-${destination.tripId}") {
        TripMapViewModel(TripId(destination.tripId), destination.dayId?.let(::DayId), deps.observeItinerary, deps.itineraryRepository)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                TripMapUiEffect.Back -> onBack()
                is TripMapUiEffect.OpenPlace -> onOpenPlace(effect.placeId)
                is TripMapUiEffect.DropPin -> onDropPin(effect.place)
            }
        }
    }
    TripMapScreen(state, viewModel::onIntent)
}

@Composable
internal fun TripMapScreen(state: TripMapUiState, onIntent: (TripMapIntent) -> Unit) {
    if (state.isLoading) {
        LoadingState()
        return
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var cameraTick by remember { mutableIntStateOf(0) } // bumped on every camera move: pins and route re-place
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val density = LocalDensity.current
    val visible = state.visible
    val dayFilter = state.filter as? MapFilter.Day
    // Keep fitted pins clear of the floating title + chips and of the bottom card.
    val fit = with(density) { FitPadding(FIT_PADDING.roundToPx(), (TOP_OVERLAY + FIT_PADDING).roundToPx(), (BOTTOM_OVERLAY + FIT_PADDING).roundToPx()) }

    // Fit every visible pin whenever the filter (or the set of pins) changes, once the map has its size.
    LaunchedEffect(map, state.filter, visible.map { it.place.id to it.place.location }) {
        map?.fit(visible, fit)
    }
    // Day cards: the swiped-to pin comes to the centre, zoomed in; "Tất cả": just pans to the tapped pin.
    LaunchedEffect(map, state.selectedPin?.place?.location) {
        val m = map ?: return@LaunchedEffect
        state.selectedPin?.place?.location?.let {
            val update = if (dayFilter != null) {
                CameraUpdateFactory.newLatLngZoom(it.toMap(), maxOf(m.cameraPosition.zoom, FOCUS_ZOOM))
            } else {
                CameraUpdateFactory.newLatLng(it.toMap())
            }
            m.animateCamera(update)
        }
    }
    val nudge = with(density) { SAME_SPOT_NUDGE.roundToPx() }
    val spotRank = remember(visible) { sameSpotRank(visible.mapNotNull { pin -> pin.place.location?.let { pin.place.id to it } }) }

    Box(Modifier.fillMaxSize()) {
        MapLibreView(Modifier.fillMaxSize()) { m ->
            m.cameraPosition = CameraPosition.Builder().target(DEFAULT_CENTER.toMap()).zoom(DEFAULT_ZOOM).build()
            m.addOnCameraMoveListener { cameraTick++ }
            m.addOnMapClickListener {
                onIntent(TripMapIntent.SelectPin(null))
                true
            }
            map = m
        }
        map?.let { m ->
            val camera = { cameraTick }
            Box(Modifier.fillMaxSize().clipToBounds()) {
                if (dayFilter != null) {
                    val route = visible.filter { it.number != null }.mapNotNull { it.place.location }
                    if (route.size > 1) DayRoute(m, route, dayPinColor(dayFilter.index), camera)
                }
                visible.forEach { pin ->
                    val location = pin.place.location ?: return@forEach
                    val selected = pin.place.id == state.selected
                    Box(
                        Modifier
                            .zIndex(if (selected) 2f else 1f)
                            .anchorAt(m, location, camera, nudgeX = (spotRank[pin.place.id] ?: 0) * nudge)
                            .clickable(role = Role.Button, onClickLabel = pin.place.name) { onIntent(TripMapIntent.SelectPin(pin.place.id)) },
                    ) {
                        PinGlyph(pin.color(), pin.number, wishlist = pin.dayIndex == null, selected = selected)
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(TripTheme.spacing.sm), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                RoundMapButton(TripIcons.Back, stringResource(R.string.action_back)) { onIntent(TripMapIntent.Back) }
                TitlePill(state.tripTitle, subtitle(state), Modifier.weight(1f))
            }
            FilterChips(state, onIntent)
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(bottom = TripTheme.spacing.sm),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            if (visible.size > 1) {
                RoundMapButton(TripIcons.Grid, stringResource(R.string.map_fit_all), Modifier.padding(end = TripTheme.spacing.md)) {
                    map?.fit(visible, fit)
                }
            }
            MapAttribution(Modifier.padding(end = TripTheme.spacing.md))
            Box(Modifier.padding(horizontal = TripTheme.spacing.sm)) {
                when {
                    dayFilter != null -> DayCards(state, dayFilter, onIntent)
                    state.selectedPin != null -> SelectedCard(state, state.selectedPin!!, onIntent, onDirections = { place ->
                        if (mapsUri(place)?.let(context::openUri) != true) {
                            scope.launch { snackbar.showActionMessage(context.getString(R.string.plc_err_open_map)) }
                        }
                    })
                    state.unlocated.isNotEmpty() -> UnlocatedCard(state.unlocated.size) { onIntent(TripMapIntent.ShowUnlocated) }
                }
            }
        }
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
    if (state.showUnlocated) UnlocatedSheet(state, onIntent)
    BackHandler { onIntent(TripMapIntent.Back) }
}

/** Day filter: cards in hour-axis order, synced with the selected pin both ways. */
@Composable
private fun DayCards(state: TripMapUiState, filter: MapFilter.Day, onIntent: (TripMapIntent) -> Unit) {
    val pins = state.visible
    if (pins.isEmpty()) {
        FloatingCard { Text(stringResource(R.string.map_day_empty, state.days[filter.index].index), style = TripTheme.typography.bodyMedium) }
        return
    }
    val pager = rememberPagerState(pageCount = { pins.size })
    LaunchedEffect(pager, pins) {
        // drop(1): opening the day (or a pin update) must not select card 1, which would pan away from the day's fit.
        snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1).collect { page ->
            pins.getOrNull(page)?.let { onIntent(TripMapIntent.SelectPin(it.place.id)) }
        }
    }
    LaunchedEffect(state.selected) {
        val page = pins.indexOfFirst { it.place.id == state.selected }
        if (page >= 0 && page != pager.currentPage) pager.animateScrollToPage(page)
    }
    HorizontalPager(pager, contentPadding = PaddingValues(end = 48.dp), pageSpacing = TripTheme.spacing.sm) { page ->
        val pin = pins[page]
        FloatingCard(
            onClick = { onIntent(TripMapIntent.OpenPlace(pin.place.id)) },
            highlighted = pin.place.id == state.selected,
        ) {
            PinRow(pin, state)
        }
    }
}

/** "Tất cả" / "Muốn đi": the tapped pin, with "Chỉ đường" (device map app) and "Xem chi tiết". */
@Composable
private fun SelectedCard(state: TripMapUiState, pin: MapPin, onIntent: (TripMapIntent) -> Unit, onDirections: (Place) -> Unit) {
    FloatingCard {
        PinRow(pin, state)
        pin.place.address?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant) }
        Row(Modifier.fillMaxWidth().padding(top = TripTheme.spacing.sm), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            TripButton(
                text = stringResource(R.string.map_directions),
                onClick = { onDirections(pin.place) },
                icon = TripIcons.Route,
                style = TripButtonStyle.Secondary,
                modifier = Modifier.weight(1f),
            )
            TripButton(stringResource(R.string.map_view_detail), { onIntent(TripMapIntent.OpenPlace(pin.place.id)) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun UnlocatedCard(count: Int, onClick: () -> Unit) {
    FloatingCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).background(TripTheme.colors.warningContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(TripIcons.MapPin, contentDescription = null, tint = TripTheme.colors.onWarningContainer, modifier = Modifier.size(20.dp))
            }
            Text(
                pluralStringResource(R.plurals.map_unlocated_count, count, count),
                style = TripTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun UnlocatedSheet(state: TripMapUiState, onIntent: (TripMapIntent) -> Unit) {
    TripBottomSheet(
        onDismiss = { onIntent(TripMapIntent.HideUnlocated) },
        title = pluralStringResource(R.plurals.map_unlocated_count, state.unlocated.size, state.unlocated.size),
        subtitle = stringResource(R.string.map_unlocated_hint),
    ) {
        state.unlocated.forEach { pin ->
            Row(
                Modifier.fillMaxWidth().height(64.dp),
                horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NumberBadge(pin)
                Column(Modifier.weight(1f)) {
                    Text(pin.place.name, style = TripTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(groupLabel(pin, state), pin.place.address ?: stringResource(R.string.map_no_address)).joinToString(" · "),
                        style = TripTheme.typography.bodySmall,
                        color = TripTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (pin.place.id in state.editable) {
                    TripButton(
                        text = stringResource(R.string.map_drop_pin),
                        onClick = { onIntent(TripMapIntent.DropPin(pin.place)) },
                        style = TripButtonStyle.Text,
                        size = TripButtonSize.Small,
                    )
                }
            }
        }
        Spacer(Modifier.height(TripTheme.spacing.lg))
    }
}

@Composable
private fun PinRow(pin: MapPin, state: TripMapUiState) {
    Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
        NumberBadge(pin)
        Column(Modifier.weight(1f)) {
            Text(pin.place.name, style = TripTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(placeMeta(pin, state), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NumberBadge(pin: MapPin) {
    Box(Modifier.size(32.dp).background(pin.color(), CircleShape), contentAlignment = Alignment.Center) {
        when {
            pin.dayIndex == null -> Icon(TripIcons.HeartFilled, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            pin.number != null -> Text(pin.number.toString(), color = Color.White, style = TripTheme.typography.labelLarge)
        }
    }
}

/** "Ngày 2 · 09:00 – 12:00 · Tham quan" (Wishlist: "Muốn đi · …"). */
@Composable
private fun placeMeta(pin: MapPin, state: TripMapUiState): String {
    val p = pin.place
    val time = p.plannedStart?.let { start ->
        p.durationMin?.let { stringResource(R.string.psr_time_range, start.formatTime(), minuteToTime(start.minuteOfDay() + it).formatTime()) }
            ?: start.formatTime()
    }
    return listOfNotNull(groupLabel(pin, state), time, stringResource(p.category.labelRes())).joinToString(" · ")
}

@Composable
private fun groupLabel(pin: MapPin, state: TripMapUiState): String =
    pin.dayIndex?.let { stringResource(R.string.map_filter_day, state.days[it].index) } ?: stringResource(R.string.map_filter_wishlist)

@Composable
private fun subtitle(state: TripMapUiState): String {
    val filter = state.filter
    val count = state.visible.size
    return if (filter is MapFilter.Day) {
        val day = state.days[filter.index]
        val date = TripDateFormat.weekdayShort(day.date, appLocale()) + " " + day.date.formatDayMonth()
        pluralStringResource(R.plurals.map_day_subtitle, count, count, day.index, date)
    } else {
        pluralStringResource(R.plurals.map_points_count, count, count)
    }
}

@Composable
private fun FilterChips(state: TripMapUiState, onIntent: (TripMapIntent) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MapChip(stringResource(R.string.map_filter_all), null, state.filter == MapFilter.All) { onIntent(TripMapIntent.SelectFilter(MapFilter.All)) }
        state.days.forEachIndexed { i, day ->
            MapChip(stringResource(R.string.map_filter_day, day.index), dayPinColor(i), state.filter == MapFilter.Day(i)) {
                onIntent(TripMapIntent.SelectFilter(MapFilter.Day(i)))
            }
        }
        if (state.pins.any { it.dayIndex == null } || state.unlocated.any { it.dayIndex == null }) {
            MapChip(stringResource(R.string.map_filter_wishlist), WISHLIST_PIN_COLOR, state.filter == MapFilter.Wishlist) {
                onIntent(TripMapIntent.SelectFilter(MapFilter.Wishlist))
            }
        }
    }
}

/** White pill over the map (selected: primary); a colour dot names the day. Shadowed: it floats on the map. */
@Composable
private fun MapChip(text: String, dot: Color?, selected: Boolean, onClick: () -> Unit) {
    val colors = TripTheme.colors
    Row(
        Modifier
            .height(36.dp)
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(if (selected) colors.primary else Color.White)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dot?.let { Box(Modifier.size(10.dp).background(it, CircleShape)) }
        Text(text, style = TripTheme.typography.labelLarge, color = if (selected) colors.onPrimary else MAP_INK)
    }
}

@Composable
private fun TitlePill(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier.height(48.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White).padding(horizontal = TripTheme.spacing.lg),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = TripTheme.typography.titleSmall, color = MAP_INK, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = TripTheme.typography.bodySmall, color = MAP_INK_MUTED, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun RoundMapButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp).shadow(2.dp, CircleShape).background(Color.White, CircleShape)) {
        Icon(icon, contentDescription = label, tint = MAP_INK)
    }
}

/** White card floating over the map (bottom area of SCR-038). */
@Composable
internal fun FloatingCard(onClick: (() -> Unit)? = null, highlighted: Boolean = false, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(TripTheme.radius.lg)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Color.White)
            .then(if (highlighted) Modifier.border(1.5.dp, TripTheme.colors.primary, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(TripTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
    ) {
        content()
    }
}

private fun MapPin.color(): Color = dayIndex?.let(::dayPinColor) ?: WISHLIST_PIN_COLOR

/** The day's dotted line in time order (straight segments: no paid directions API). Redrawn on camera moves only. */
@Composable
private fun DayRoute(map: MapLibreMap, points: List<LatLng>, color: Color, camera: () -> Int) {
    Canvas(Modifier.fillMaxSize()) {
        camera()
        val path = Path()
        points.forEachIndexed { i, p ->
            val s = map.projection.toScreenLocation(p.toMap())
            if (i == 0) path.moveTo(s.x, s.y) else path.lineTo(s.x, s.y)
        }
        val dot = 4.dp.toPx()
        drawPath(path, color, style = Stroke(width = dot, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0f, dot * 2f))))
    }
}

private class FitPadding(val side: Int, val top: Int, val bottom: Int)

/** Fit [pins] in the padded map; one pin = street level around it; none = keep the camera. */
private fun MapLibreMap.fit(pins: List<MapPin>, padding: FitPadding) {
    val points = pins.mapNotNull { it.place.location?.toMap() }
    when (points.size) {
        0 -> Unit
        1 -> animateCamera(CameraUpdateFactory.newLatLngZoom(points.first(), SINGLE_ZOOM))
        else -> animateCamera(
            CameraUpdateFactory.newLatLngBounds(LatLngBounds.Builder().includes(points).build(), padding.side, padding.top, padding.side, padding.bottom),
        )
    }
}

// Map overlays use fixed light inks: the map tiles stay light in dark mode.
private val MAP_INK = Color(0xFF151821)
private val MAP_INK_MUTED = Color(0xFF555C6B)
private val TOP_OVERLAY = 120.dp
private val BOTTOM_OVERLAY = 150.dp
private val FIT_PADDING = 48.dp

/** Vietnam, before any pin exists. Zooms are MapLibre's (512 px tiles): one less than Google's for the same scale. */
internal val DEFAULT_CENTER = LatLng(16.0, 106.0)
internal const val DEFAULT_ZOOM = 4.0
private const val SINGLE_ZOOM = 13.0
private const val FOCUS_ZOOM = 15.0 // a swiped-to day card zooms at least this close
private val SAME_SPOT_NUDGE = 14.dp
