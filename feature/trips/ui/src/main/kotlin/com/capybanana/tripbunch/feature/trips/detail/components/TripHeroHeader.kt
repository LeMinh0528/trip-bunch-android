package com.capybanana.tripbunch.feature.trips.detail.components

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BandIconButton
import com.capybanana.tripbunch.designsystem.component.BandTab
import com.capybanana.tripbunch.designsystem.component.BandTabRow
import com.capybanana.tripbunch.designsystem.component.FavoriteStar
import com.capybanana.tripbunch.designsystem.component.StatusChip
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
import com.capybanana.tripbunch.feature.trips.common.chipTone
import com.capybanana.tripbunch.feature.trips.common.labelRes
import com.capybanana.tripbunch.feature.trips.detail.TripDetailIntent
import com.capybanana.tripbunch.feature.trips.detail.TripDetailUiState

/**
 * Band header shared by all tabs: actions row (back, favourite, edit for Owner, ⋯ with Mời bạn bè · Lịch sử · Cài đặt), hero (icon, title,
 * dates · status, sync chip) and the 3 tabs with the pending-join badge (Owner only).
 */
@Composable
internal fun TripHeroHeader(
    state: TripDetailUiState,
    onIntent: (TripDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
    collapse: HeroCollapse = rememberHeroCollapse(),
    /** Tap on the tab that is already selected: back to the top, header open. */
    onReselect: () -> Unit = {},
) {
    val trip = state.trip ?: return
    Column(modifier) {
        // Flat header band behind the actions and hero (design-01: no header art).
        Box(Modifier.background(TripTheme.colors.headerBand)) {
            Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)) {
                Row(Modifier.fillMaxWidth().heightIn(min = TripTheme.sizes.topAppBar).padding(horizontal = TripTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    BandIconButton(TripIcons.Back, stringResource(R.string.action_back), { onIntent(TripDetailIntent.Back) })
                    // Collapsed: the name moves up here (fades in once the big one has slid under this row).
                    Text(
                        trip.title,
                        style = TripTheme.typography.titleCard,
                        color = TripTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = TripTheme.spacing.xs)
                            .clearAndSetSemantics {}
                            .graphicsLayer {
                                val q = ((collapse.fraction - MINI_TITLE_FROM) / (1f - MINI_TITLE_FROM)).coerceIn(0f, 1f)
                                alpha = q
                                translationY = (1f - q) * 6.dp.toPx()
                            },
                    )
                    FavoriteStar(trip.isFavorite, { onIntent(TripDetailIntent.ToggleFavorite) })
                    if (trip.isOwner) {
                        // Archived / settled: dimmed but tappable, so the reason is announced (SCR-028 E2).
                        val locked = trip.isArchived || trip.status == TripStatus.SETTLED
                        BandIconButton(
                            TripIcons.Edit,
                            stringResource(R.string.trd_edit),
                            { onIntent(TripDetailIntent.Edit) },
                            modifier = if (locked) Modifier.alpha(DIMMED) else Modifier,
                        )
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
                    Modifier
                        .heroCollapse(collapse)
                        .graphicsLayer { alpha = 1f - (collapse.fraction / HERO_FADE_END).coerceAtMost(1f) }
                        .fillMaxWidth()
                        .padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.md, top = TripTheme.spacing.xs, bottom = TripTheme.spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                    // Icon level with the name (top), not centred on the whole name / dates / sync block.
                    verticalAlignment = Alignment.Top,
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
                            // `.m` dates + status chip (design-01 `.stc`).
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                                Text(
                                    trip.dateText(today),
                                    style = TripTheme.typography.bodySmall,
                                    color = TripTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                StatusChip(stringResource(status.labelRes()), status.chipTone())
                            }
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
                BandTab(stringResource(R.string.prp_tab)),
                BandTab(stringResource(R.string.trd_tab_expenses)),
                BandTab(stringResource(R.string.mem_title), badge = state.pendingJoinCount.takeIf { trip.isOwner }),
            ),
            selectedIndex = state.selectedTab,
            onSelect = { if (it == state.selectedTab) onReselect() else onIntent(TripDetailIntent.SelectTab(it)) },
        )
    }
}

private const val DIMMED = 0.38f

/** Collapse fraction at which the hero has fully faded / the small title starts to appear. */
private const val HERO_FADE_END = 0.8f
private const val MINI_TITLE_FROM = 0.6f

/** DESIGN "Top Bar Ladder Rule": 48dp hero thumb. */

@TripPreviews
@Composable
private fun TripHeroHeaderPreview() = TripPreview {
    TripHeroHeader(PreviewData.owner, {})
}
