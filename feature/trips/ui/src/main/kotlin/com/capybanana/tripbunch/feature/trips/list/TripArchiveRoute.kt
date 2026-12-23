package com.capybanana.tripbunch.feature.trips.list

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripComponents
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.list.components.PreviewData
import com.capybanana.tripbunch.feature.trips.list.components.TripListCard
import com.capybanana.tripbunch.feature.trips.navigation.TripsDeps
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * SCR-003a Đã lưu trữ: child screen opened from the list's archive row. Same ViewModel and trip flow as the list
 * (its `archived`); star toggles favourite with the list's undo snackbar. Goes back once nothing is archived any more.
 */
@Composable
internal fun TripArchiveRoute(deps: TripsDeps, onOpenTrip: (TripId) -> Unit, onBack: () -> Unit) {
    val viewModel = viewModel { TripListViewModel(deps.observeTripList, deps.userRepository, deps.setFavorite, deps.clock) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is TripListUiEffect.OpenTrip -> onOpenTrip(effect.tripId)
                is TripListUiEffect.Unfavorited -> {
                    val undo = snackbar.showActionMessage(
                        context.getString(R.string.trl_unfavorite_snackbar),
                        context.getString(R.string.trl_undo),
                    )
                    if (undo) viewModel.onIntent(TripListIntent.UndoUnfavorite(effect.tripId))
                }
                else -> Unit
            }
        }
    }
    val emptied = !state.isLoading && state.archived.isEmpty()
    LaunchedEffect(emptied) { if (emptied) onBack() }
    TripArchiveScreen(state, viewModel::onIntent, onBack, snackbar)
}

@Composable
internal fun TripArchiveScreen(
    state: TripListUiState,
    onIntent: (TripListIntent) -> Unit,
    onBack: () -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    val colors = TripTheme.colors
    val c = TripComponents.ArchiveScreen
    // Year of archiving in device time; the list is newest archived first, so years come out newest first too.
    val years = remember(state.archived) {
        state.archived.groupBy { it.trip.archivedAt?.toLocalDateTime(TimeZone.currentSystemDefault())?.year ?: 0 }
    }
    val skyEnd = with(LocalDensity.current) { c.skyHeight.toPx() }
    Box(Modifier.fillMaxSize().background(colors.surface)) {
        Column(Modifier.fillMaxSize()) {
            TripTopBar(title = stringResource(R.string.arc_title), onNavigate = onBack, containerColor = colors.rootHeaderSky)
            if (state.isLoading) return@Column LoadingState()
            // ponytail: plain scrolling column (few archived trips) so the sky fade scrolls with the content; LazyColumn if lists grow.
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .background(Brush.verticalGradient(listOf(colors.rootHeaderSky, colors.surface), endY = skyEnd))
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(TripTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
            ) {
                ArchiveHero(state.archived.size)
                years.forEach { (year, items) ->
                    SectionHeader(stringResource(R.string.arc_year, year.toString()))
                    items.forEach { item ->
                        TripListCard(
                            item = item,
                            onClick = { onIntent(TripListIntent.OpenTrip(item.trip.id)) },
                            onToggleFavorite = { onIntent(TripListIntent.ToggleFavorite(item.trip)) },
                        )
                    }
                }
            }
        }
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** Wireframe `.archero`: count (22/28 bold) + hint on the left, suitcase art on the right (decorative). */
@Composable
private fun ArchiveHero(count: Int) {
    val c = TripComponents.ArchiveScreen
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(c.heroGap)) {
        Column(Modifier.weight(1f)) {
            Text(
                pluralStringResource(R.plurals.arc_count, count, count),
                style = TripTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em),
                color = TripTheme.colors.onSurface,
            )
            Text(
                stringResource(R.string.arc_hint),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = TripTheme.spacing.xs),
            )
        }
        Image(painterResource(R.drawable.illo_empty_archive_scene), contentDescription = null, modifier = Modifier.size(c.heroArtWidth, c.heroArtHeight))
    }
}

@TripPreviews
@Composable
private fun TripArchivePreview() = TripPreview { TripArchiveScreen(PreviewData.content, {}, {}) }
