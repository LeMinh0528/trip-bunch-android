package com.capybanana.tripbunch.feature.trips.detail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BandIconButton
import com.capybanana.tripbunch.designsystem.component.BandTab
import com.capybanana.tripbunch.designsystem.component.BandTabRow
import com.capybanana.tripbunch.designsystem.component.BrandBand
import com.capybanana.tripbunch.designsystem.component.FavoriteStar
import com.capybanana.tripbunch.designsystem.component.TripSyncChip
import com.capybanana.tripbunch.designsystem.component.TripThumb
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.common.dateText
import com.capybanana.tripbunch.feature.trips.common.labelRes
import com.capybanana.tripbunch.feature.trips.detail.TripDetailIntent
import com.capybanana.tripbunch.feature.trips.detail.TripDetailUiState

/**
 * Band header shared by all tabs: actions row (back, favourite, share, edit for Owner, ⋯), hero (icon, title,
 * dates · status, sync chip) and the 3 tabs with the pending-join badge (Owner only).
 */
@Composable
internal fun TripHeroHeader(state: TripDetailUiState, onIntent: (TripDetailIntent) -> Unit, modifier: Modifier = Modifier) {
    val trip = state.trip ?: return
    Column(modifier) {
        BrandBand {
            Row(Modifier.fillMaxWidth().padding(horizontal = TripTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                BandIconButton(TripIcons.Back, stringResource(R.string.action_back), { onIntent(TripDetailIntent.Back) })
                Spacer(Modifier.weight(1f))
                FavoriteStar(trip.isFavorite, { onIntent(TripDetailIntent.ToggleFavorite) }, onBrand = true)
                // Archived: still tappable so the reason is announced (E2), drawn dimmed.
                BandIconButton(
                    TripIcons.Share,
                    stringResource(R.string.inv_share),
                    { onIntent(TripDetailIntent.Share) },
                    modifier = if (trip.isArchived) Modifier.alpha(DIMMED) else Modifier,
                )
                if (trip.isOwner) {
                    BandIconButton(TripIcons.Edit, stringResource(R.string.trd_edit), { onIntent(TripDetailIntent.Edit) })
                }
                Box {
                    BandIconButton(TripIcons.More, stringResource(R.string.ds_more_actions), { onIntent(TripDetailIntent.OpenMenu) })
                    DropdownMenu(expanded = state.isMenuOpen, onDismissRequest = { onIntent(TripDetailIntent.CloseMenu) }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.trd_menu_history)) },
                            leadingIcon = { Icon(TripIcons.History, contentDescription = null) },
                            onClick = { onIntent(TripDetailIntent.OpenHistory) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.trd_menu_settings)) },
                            leadingIcon = { Icon(TripIcons.Settings, contentDescription = null) },
                            onClick = { onIntent(TripDetailIntent.OpenSettings) },
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = TripTheme.spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                verticalAlignment = Alignment.Top,
            ) {
                TripThumb(trip.icon, trip.color)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        trip.title,
                        style = TripTheme.typography.titleHero,
                        color = TripTheme.colors.onPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    val today = state.today
                    val status = state.statusLabel
                    if (today != null && status != null) {
                        Text(
                            "${trip.dateText(today)} · ${stringResource(status.labelRes())}",
                            style = TripTheme.typography.caption,
                            color = TripTheme.colors.onPrimaryMuted,
                        )
                    }
                    if (state.pendingSyncCount > 0) {
                        TripSyncChip(state.pendingSyncCount, state.syncPaused, { onIntent(TripDetailIntent.OpenSyncStatus) })
                    }
                }
            }
        }
        BandTabRow(
            tabs = listOf(
                BandTab(stringResource(R.string.iti_tab_title)),
                BandTab(stringResource(R.string.trd_tab_expenses)),
                BandTab(stringResource(R.string.mem_title), badge = state.pendingJoinCount.takeIf { trip.isOwner }),
            ),
            selectedIndex = state.selectedTab,
            onSelect = { onIntent(TripDetailIntent.SelectTab(it)) },
        )
    }
}

private const val DIMMED = 0.4f

@TripPreviews
@Composable
private fun TripHeroHeaderPreview() = TripPreview {
    TripHeroHeader(PreviewData.owner, {})
}
