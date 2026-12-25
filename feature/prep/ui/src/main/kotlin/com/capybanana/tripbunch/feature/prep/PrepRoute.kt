package com.capybanana.tripbunch.feature.prep

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.Meter
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.SyncBadge
import com.capybanana.tripbunch.designsystem.component.TripBanner
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripExtendedFab
import com.capybanana.tripbunch.designsystem.component.TripMenu
import com.capybanana.tripbunch.designsystem.component.TripMenuItem
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.prep.navigation.PrepDeps
import com.capybanana.tripbunch.prep.domain.PrepHint
import com.capybanana.tripbunch.prep.domain.PrepItem

@Composable
internal fun PrepRoute(tripId: String, deps: PrepDeps) {
    val viewModel = viewModel(key = "prep-$tripId") { PrepViewModel(TripId(tripId), deps.prepRepository, deps.observeTripMembers, deps.clock) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            snackbar.showActionMessage(
                when (effect) {
                    is PrepUiEffect.ClaimedByOther -> context.getString(R.string.prp_claimed_by_other, effect.name)
                    is PrepUiEffect.Added -> context.resources.getQuantityString(R.plurals.prp_added_n, effect.count, effect.count.toString())
                },
            )
        }
    }
    // "Đã xong" open / closed, per trip, on this device (SCR-036 §1.1).
    val prefs = remember { context.getSharedPreferences("prep", Context.MODE_PRIVATE) }
    var doneOpen by remember(tripId) { mutableStateOf(prefs.getBoolean("done_open_$tripId", false)) }
    Box(Modifier.fillMaxSize()) {
        PrepScreen(state, viewModel::onIntent, doneOpen) {
            doneOpen = !doneOpen
            prefs.edit().putBoolean("done_open_$tripId", doneOpen).apply()
        }
        if (state.canEdit && state.items.isNotEmpty()) {
            TripExtendedFab(
                text = stringResource(R.string.prp_add),
                icon = TripIcons.Plus,
                onClick = { viewModel.onIntent(PrepIntent.OpenAdd) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(TripTheme.spacing.lg),
                collapsed = snackbar.currentSnackbarData != null,
            )
        }
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    PrepSheets(state, viewModel::onIntent)
}

@Composable
internal fun PrepScreen(state: PrepUiState, onIntent: (PrepIntent) -> Unit, doneOpen: Boolean, onToggleDone: () -> Unit) {
    if (state.isLoading) return LoadingState()
    if (state.items.isEmpty()) return PrepEmpty(state, onIntent)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg).padding(bottom = FAB_CLEARANCE),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        if (state.isArchived) TripBanner(stringResource(R.string.mem_archived_note), icon = TripIcons.Archive)
        ProgressCard(state, onIntent)
        PrepSection(stringResource(R.string.prp_sec_tasks), state.tasks, state, onIntent)
        PrepSection(stringResource(R.string.prp_sec_items), state.things, state, onIntent)
        if (state.done.isNotEmpty()) {
            SectionHeader(
                stringResource(R.string.prp_sec_done, state.done.size),
                Modifier.clickable(role = Role.Button, onClick = onToggleDone),
            ) {
                if (state.isOwner && state.canEdit && doneOpen) {
                    TripButton(stringResource(R.string.prp_clear_done), { onIntent(PrepIntent.AskClearDone) }, style = TripButtonStyle.Text, size = TripButtonSize.Small)
                }
                Icon(if (doneOpen) TripIcons.ChevronUp else TripIcons.ChevronDown, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant)
            }
            if (doneOpen) PrepGroup(state.done, state, onIntent)
        }
    }
}

@Composable
private fun PrepEmpty(state: PrepUiState, onIntent: (PrepIntent) -> Unit) {
    val add = StateAction(stringResource(if (state.isOwner) R.string.prp_empty_manual else R.string.prp_add_title), { onIntent(PrepIntent.OpenAdd) })
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (state.isArchived) {
            Box(Modifier.padding(TripTheme.spacing.lg)) { TripBanner(stringResource(R.string.mem_archived_note), icon = TripIcons.Archive) }
        }
        // ponytail: borrows the itinerary scene until Chuẩn bị has its own 224×132 illustration (SRS câu hỏi mở 2).
        EmptyState(
            illustration = R.drawable.illo_empty_itinerary,
            title = stringResource(R.string.prp_empty_title),
            body = stringResource(R.string.prp_empty_body),
            primaryAction = when {
                !state.canEdit -> null
                state.isOwner -> StateAction(stringResource(R.string.prp_empty_suggest), { onIntent(PrepIntent.OpenSuggestions) }, TripIcons.Lightbulb)
                else -> add
            },
            secondaryAction = add.takeIf { state.canEdit && state.isOwner },
        )
    }
}

@Composable
private fun ProgressCard(state: PrepUiState, onIntent: (PrepIntent) -> Unit) {
    val total = state.items.size
    val done = state.done.size
    val allDone = done == total
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
            IconTile(if (allDone) TripIcons.TaskDone else TripIcons.Checklist, tone = IconTileTone.Neutral)
            Text(
                if (allDone) stringResource(R.string.prp_all_done) else stringResource(R.string.prp_progress, done.toString(), total.toString()),
                style = TripTheme.typography.titleSmall,
                color = if (allDone) TripTheme.colors.success else TripTheme.colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (state.isOwner && state.canEdit) {
                TripButton(
                    stringResource(R.string.prp_suggest), { onIntent(PrepIntent.OpenSuggestions) },
                    style = TripButtonStyle.Text, size = TripButtonSize.Small, icon = TripIcons.Lightbulb,
                )
            }
        }
        if (!allDone) {
            Meter(done.toLong(), total.toLong(), Modifier.padding(top = TripTheme.spacing.sm))
            state.hint?.let { HintText(it) }
        }
    }
}

@Composable
private fun HintText(hint: PrepHint) {
    val text = when (hint) {
        is PrepHint.Overdue -> stringResource(R.string.prp_hint_overdue, hint.title)
        is PrepHint.Unclaimed -> pluralStringResource(R.plurals.prp_hint_unclaimed, hint.count, hint.count.toString())
        is PrepHint.Mine -> pluralStringResource(R.plurals.prp_hint_mine, hint.count, hint.count.toString())
        is PrepHint.DueSoon -> stringResource(R.string.prp_hint_due_soon, hint.title, hint.date.formatDayMonth())
        is PrepHint.Left -> pluralStringResource(R.plurals.prp_hint_left, hint.count, hint.count.toString())
    }
    Text(
        text,
        style = TripTheme.typography.bodyMedium,
        color = if (hint is PrepHint.Overdue) TripTheme.colors.error else TripTheme.colors.onSurfaceVariant,
        modifier = Modifier.padding(top = TripTheme.spacing.xs),
    )
}

@Composable
private fun PrepSection(title: String, items: List<PrepItem>, state: PrepUiState, onIntent: (PrepIntent) -> Unit) {
    if (items.isEmpty()) return
    SectionHeader(title)
    PrepGroup(items, state, onIntent)
}

@Composable
private fun PrepGroup(items: List<PrepItem>, state: PrepUiState, onIntent: (PrepIntent) -> Unit) {
    GroupedSection {
        items.forEachIndexed { i, item ->
            PrepRow(item, state, onIntent)
            if (i < items.lastIndex) ListDivider()
        }
    }
}

/** Tick · name (2 lines) + due / note / sync · taker avatar or "Tôi nhận" (SCR-036 §1.1). */
@Composable
private fun PrepRow(item: PrepItem, state: PrepUiState, onIntent: (PrepIntent) -> Unit) {
    val colors = TripTheme.colors
    val overdue = !item.isDone && item.dueDate != null && state.today != null && item.dueDate!! < state.today
    Row(
        Modifier.fillMaxWidth().padding(vertical = TripTheme.spacing.sm),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
    ) {
        Checkbox(
            checked = item.isDone,
            onCheckedChange = { onIntent(PrepIntent.Toggle(item)) },
            enabled = state.canEdit,
            colors = CheckboxDefaults.colors(checkedColor = colors.primary, uncheckedColor = colors.onSurfaceVariant, checkmarkColor = colors.onPrimary),
            modifier = Modifier.size(CHECK),
        )
        Column(
            Modifier.weight(1f).clickable(enabled = state.canEdit, role = Role.Button) { onIntent(PrepIntent.OpenEdit(item)) },
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                item.title,
                style = TripTheme.typography.bodyLarge,
                color = if (item.isDone) colors.onSurfaceVariant else colors.onSurface,
                textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!item.isDone) {
                item.dueDate?.let {
                    Text(
                        stringResource(if (overdue) R.string.prp_overdue else R.string.prp_due, it.formatDayMonth()),
                        style = TripTheme.typography.bodySmall,
                        color = if (overdue) colors.error else colors.onSurfaceVariant,
                    )
                }
            }
            item.note?.let { Text(it, style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            if (state.isArchived && item.assigneeId == null && !item.isDone) {
                Text(stringResource(R.string.prp_unassigned), style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (item.syncStatus != SyncStatus.SYNCED) SyncBadge(item.syncStatus)
        }
        Taker(item, state, onIntent)
    }
}

@Composable
private fun Taker(item: PrepItem, state: PrepUiState, onIntent: (PrepIntent) -> Unit) {
    val shown = state.member(if (item.isDone) item.doneById else item.assigneeId)
    when {
        shown != null -> {
            var menu by remember { mutableStateOf(false) }
            val mine = !item.isDone && shown.id == state.me && state.canEdit
            Box {
                MemberAvatar(
                    shown.displayName, shown.id.value, size = AvatarSize.Small, isPlaceholder = shown.isPlaceholder && !shown.isClaimed,
                    modifier = Modifier
                        .semantics { contentDescription = shown.displayName }
                        .then(if (mine) Modifier.clickable(role = Role.Button) { menu = true } else Modifier),
                )
                TripMenu(expanded = menu, onDismiss = { menu = false }) {
                    TripMenuItem(TripIcons.UserX, stringResource(R.string.prp_unclaim), {
                        menu = false
                        onIntent(PrepIntent.Unclaim(item))
                    })
                }
            }
        }
        !item.isDone && state.canEdit -> TripButton(
            stringResource(R.string.prp_claim), { onIntent(PrepIntent.Claim(item)) }, style = TripButtonStyle.Text, size = TripButtonSize.Small,
        )
        else -> Unit
    }
}

@Composable
private fun PrepSheets(state: PrepUiState, onIntent: (PrepIntent) -> Unit) {
    state.sheet?.let { PrepItemSheet(it, state, onIntent) }
    if (state.showSuggestions) SuggestionsSheet(state, onIntent)
    if (state.confirmClear) {
        ConfirmDialog(
            title = pluralStringResource(R.plurals.prp_clear_done_title, state.done.size, state.done.size.toString()),
            text = "",
            confirmText = stringResource(R.string.prp_clear_done_confirm),
            onConfirm = { onIntent(PrepIntent.ConfirmClearDone) },
            onDismiss = { onIntent(PrepIntent.DismissClearDone) },
            destructive = true,
        )
    }
}

private val CHECK = 24.dp

/** Room for the FAB under the last row. */
private val FAB_CLEARANCE = 72.dp
