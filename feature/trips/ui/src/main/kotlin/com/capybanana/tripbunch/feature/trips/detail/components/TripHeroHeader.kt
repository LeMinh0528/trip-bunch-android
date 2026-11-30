package com.capybanana.tripbunch.feature.trips.detail.components

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import com.capybanana.tripbunch.designsystem.component.FavoriteStar
import com.capybanana.tripbunch.designsystem.component.TripMenu
import com.capybanana.tripbunch.designsystem.component.TripMenuDivider
import com.capybanana.tripbunch.designsystem.component.TripMenuItem
import com.capybanana.tripbunch.designsystem.component.TripSyncChip
import com.capybanana.tripbunch.designsystem.component.TripThumb
import com.capybanana.tripbunch.designsystem.component.TripThumbSize
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.common.dateText
import com.capybanana.tripbunch.feature.trips.common.labelRes
import com.capybanana.tripbunch.feature.trips.detail.TripDetailIntent
import com.capybanana.tripbunch.feature.trips.detail.TripDetailUiState

/**
 * Band header shared by all tabs: actions row (back, favourite, edit for Owner, ⋯ with Mời bạn bè · Lịch sử · Cài đặt), hero (icon, title,
 * dates · status, sync chip) and the 3 tabs with the pending-join badge (Owner only).
 */
@Composable
internal fun TripHeroHeader(state: TripDetailUiState, onIntent: (TripDetailIntent) -> Unit, modifier: Modifier = Modifier) {
    val trip = state.trip ?: return
    Column(modifier) {
        // Band ground + misty ridges at the bottom-right, drawn behind the actions and hero (mock 2026-11-29).
        Box(Modifier.background(TripTheme.colors.headerBand)) {
            Image(
                painterResource(R.drawable.header_mist),
                contentDescription = null,
                modifier = Modifier.align(Alignment.BottomEnd).size(228.dp, 95.dp),
                alpha = if (TripTheme.colors.isDark) 0.45f else 1f,
            )
            Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)) {
                Row(Modifier.fillMaxWidth().heightIn(min = TripTheme.sizes.topAppBar).padding(horizontal = TripTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    BandIconButton(TripIcons.Back, stringResource(R.string.action_back), { onIntent(TripDetailIntent.Back) })
                    Spacer(Modifier.weight(1f))
                    FavoriteStar(trip.isFavorite, { onIntent(TripDetailIntent.ToggleFavorite) })
                    if (trip.isOwner) {
                        BandIconButton(TripIcons.Edit, stringResource(R.string.trd_edit), { onIntent(TripDetailIntent.Edit) })
                    }
                    Box {
                        // UI-only: the ViewModel never reads it (rule: ephemeral toggles stay local).
                        var menuOpen by rememberSaveable { mutableStateOf(false) }
                        val pick = { intent: TripDetailIntent -> menuOpen = false; onIntent(intent) }
                        BandIconButton(TripIcons.More, stringResource(R.string.ds_more_actions), { menuOpen = true })
                        TripMenu(expanded = menuOpen, onDismiss = { menuOpen = false }) {
                            // "Mời bạn bè" (2026-11-25, replaces the top-bar Share). Archived: still tappable so the
                            // reason is announced (E2), drawn dimmed.
                            TripMenuItem(
                                TripIcons.UserPlus,
                                stringResource(R.string.mem_invite),
                                { pick(TripDetailIntent.Share) },
                                modifier = if (trip.isArchived) Modifier.alpha(DIMMED) else Modifier,
                            )
                            TripMenuDivider()
                            TripMenuItem(TripIcons.History, stringResource(R.string.trd_menu_history), { pick(TripDetailIntent.OpenHistory) })
                            TripMenuItem(TripIcons.Settings, stringResource(R.string.trd_menu_settings), { pick(TripDetailIntent.OpenSettings) })
                        }
                    }
                }
                // Medium flexible top app bar hero: 48dp thumb + Headline Small name + status line.
                Row(
                    Modifier.fillMaxWidth().padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.md, top = TripTheme.spacing.xs, bottom = TripTheme.spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TripThumb(trip.icon, trip.color, size = TripThumbSize.Hero)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            trip.title,
                            style = TripTheme.typography.headlineSmall,
                            color = TripTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                        val today = state.today
                        val status = state.statusLabel
                        if (today != null && status != null) {
                            Text(
                                "${trip.dateText(today)} · ${stringResource(status.labelRes())}",
                                style = TripTheme.typography.bodySmall,
                                color = TripTheme.colors.onSurfaceVariant,
                            )
                        }
                        if (state.pendingSyncCount > 0) {
                            TripSyncChip(
                                state.pendingSyncCount,
                                state.syncPaused,
                                { onIntent(TripDetailIntent.OpenSyncStatus) },
                                Modifier.padding(top = TripTheme.spacing.xs),
                            )
                        }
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

private const val DIMMED = 0.38f

/** DESIGN "Top Bar Ladder Rule": 48dp hero thumb. */

@TripPreviews
@Composable
private fun TripHeroHeaderPreview() = TripPreview {
    TripHeroHeader(PreviewData.owner, {})
}
