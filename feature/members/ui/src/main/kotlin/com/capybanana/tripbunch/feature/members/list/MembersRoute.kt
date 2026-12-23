package com.capybanana.tripbunch.feature.members.list

import androidx.compose.runtime.getValue
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.InviteButton
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.MemberRow
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripBanner
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripSnackbarKind
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.component.showTripMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.members.list.components.MembersOverlayHost
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.feature.members.list.components.PendingEntryCard
import com.capybanana.tripbunch.feature.members.list.components.PendingSheet
import com.capybanana.tripbunch.feature.members.list.components.PreviewData
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps
import kotlinx.coroutines.launch

@Composable
internal fun MembersRoute(
    tripId: String,
    deps: MembersDeps,
    onOpenBalance: (tripId: String, memberId: String) -> Unit,
    onInvite: () -> Unit,
) {
    val viewModel = viewModel(key = "members-$tripId") {
        MembersViewModel(
            TripId(tripId), deps.observeTripMembers, deps.memberRepository, deps.addPlaceholder, deps.renameMember,
            deps.removeMember, deps.mergePlaceholder, deps.unassignMember, deps.approveJoinRequest, deps.rejectJoinRequest,
            deps.connectivity,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val locale = appLocale()
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is MembersUiEffect.Snackbar -> {
                    val retry = effect.retry
                    val tapped = snackbar.showActionMessage(
                        effect.message.resolve(context, locale),
                        retry?.let { context.getString(R.string.mem_retry) },
                    )
                    if (tapped && retry != null) viewModel.onIntent(retry)
                }
                // launch: a rule bar with a button stays up; other effects must not queue behind it.
                is MembersUiEffect.Rule -> launch {
                    val tapped = snackbar.showTripMessage(
                        effect.message.resolve(context, locale),
                        TripSnackbarKind.Rule,
                        title = effect.title.resolve(context, locale),
                        actionLabel = effect.action?.resolve(context, locale),
                        icon = TripIcons.Scale,
                    )
                    effect.onAction?.takeIf { tapped }?.let(viewModel::onIntent)
                }
                is MembersUiEffect.CopyToClipboard -> {
                    clipboard.setText(AnnotatedString(effect.url))
                    snackbar.showActionMessage(context.getString(R.string.inv_copied))
                }
                is MembersUiEffect.Share -> {
                    // ponytail: system share sheet directly; the shared "Mời bạn bè" sheet lives in :feature:trips (SCR-028 §1.2).
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, context.getString(R.string.inv_message, effect.tripTitle, effect.url))
                    context.startActivity(Intent.createChooser(send, context.getString(R.string.inv_title, effect.tripTitle)))
                }
                MembersUiEffect.OpenInvite -> onInvite()
                is MembersUiEffect.OpenBalance -> onOpenBalance(tripId, effect.memberId.value)
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        MembersScreen(state, viewModel::onIntent, snackbar)
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
internal fun MembersScreen(
    state: MembersUiState,
    onIntent: (MembersIntent) -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    if (state.isLoading) {
        LoadingState()
        return
    }
    val requests = state.requests.orEmpty()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        StatusNotes(state)
        // "Mời bạn bè" (wireframe 06) opens the trip's "Mời bạn bè" sheet (Gửi link / Mã QR / Sao chép, SCR-028 §1.2).
        // Archived: dimmed, says why, does nothing (FR-03).
        InviteButton(
            title = stringResource(R.string.mem_invite),
            subtitle = stringResource(if (state.isArchived) R.string.inv_archived else R.string.mem_invite_hint),
            onClick = { if (!state.isArchived) onIntent(MembersIntent.Invite) },
            modifier = Modifier.alpha(if (state.isArchived) DISABLED_ALPHA else 1f),
        )
        // Owner online with requests: one entry card (2026-11-25); offline / none → nothing (FR-SYNC-07).
        if (state.isOwner && state.isOnline && requests.isNotEmpty()) PendingEntryCard(requests, onClick = { onIntent(MembersIntent.OpenPending) })
        MembersSection(state, onIntent)
        if (state.isAlone) AloneInvite(enabled = state.canWrite, onAdd = { onIntent(MembersIntent.AddPlaceholder) })
    }
    if (state.showPending && requests.isNotEmpty()) {
        PendingSheet(
            requests = requests,
            enabled = state.canWrite,
            isOnline = state.isOnline,
            busyIds = state.busyRequestIds,
            snackbar = snackbar,
            onApprove = { onIntent(MembersIntent.Approve(it)) },
            onReject = { onIntent(MembersIntent.Reject(it)) },
            onClose = { onIntent(MembersIntent.ClosePending) },
        )
    }
    MembersOverlayHost(state.overlay, onIntent)
}

@Composable
private fun StatusNotes(state: MembersUiState) {
    when {
        state.isArchived -> TripBanner(stringResource(R.string.mem_archived_note), icon = TripIcons.Archive)
        !state.isOnline -> TripBanner(stringResource(R.string.mem_need_network), icon = TripIcons.CloudOff)
    }
}

@Composable
private fun MembersSection(state: MembersUiState, onIntent: (MembersIntent) -> Unit) {
    SectionHeader(stringResource(R.string.mem_section_members, state.members.size))
    // "Thêm tên giữ chỗ" is the group's last row (Owner, 2026-11-25); the alone state keeps its own button.
    val showAdd = state.isOwner && !state.isAlone
    GroupedSection {
        state.members.forEachIndexed { index, member ->
            MemberItemRow(member, state.canWrite, onIntent)
            if (index < state.members.lastIndex || showAdd) ListDivider()
        }
        if (showAdd) AddPlaceholderRow(enabled = state.canWrite, onClick = { onIntent(MembersIntent.AddPlaceholder) })
    }
}

@Composable
private fun MemberItemRow(member: MemberItem, canWrite: Boolean, onIntent: (MembersIntent) -> Unit) {
    MemberRow(
        name = member.name,
        memberKey = member.id.value,
        isMe = member.isMe,
        isPlaceholder = member.isPlaceholder,
        subtitle = if (member.isPlaceholder) stringResource(R.string.mem_placeholder_label) else null,
    ) {
        if (!member.isPlaceholder) {
            TripTag(stringResource(if (member.role == MemberRole.OWNER) R.string.mem_role_owner else R.string.mem_role_participant))
        }
        if (member.actions.isNotEmpty()) {
            IconButton(onClick = { onIntent(MembersIntent.OpenActions(member)) }, enabled = canWrite) {
                Icon(
                    if (member.isMe) TripIcons.Edit else TripIcons.More,
                    contentDescription = stringResource(R.string.ds_more_actions),
                    tint = TripTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** Wireframe `.row.addrow`: dashed primary circle with +, avatar-sized, primary 600 label; the whole row taps. */
@Composable
private fun AddPlaceholderRow(enabled: Boolean, onClick: () -> Unit) {
    val primary = TripTheme.colors.primary
    ListRow(
        title = stringResource(R.string.mem_add_placeholder),
        titleStyle = TripTheme.typography.bodyMedium.copy(color = primary, fontWeight = FontWeight.SemiBold),
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.alpha(if (enabled) 1f else DISABLED_ALPHA),
        leading = {
            Box(
                Modifier.size(AvatarSize.Medium.size).drawBehind {
                    val stroke = ADD_RING.toPx()
                    drawCircle(
                        primary,
                        radius = (size.minDimension - stroke) / 2,
                        style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))),
                    )
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(TripIcons.Plus, contentDescription = null, tint = primary, modifier = Modifier.size(ADD_ICON))
            }
        },
    )
}

@Composable
private fun AloneInvite(enabled: Boolean, onAdd: () -> Unit) {
    EmptyState(
        illustration = R.drawable.illo_empty_members,
        title = stringResource(R.string.mem_alone_title),
        body = stringResource(R.string.mem_alone_body),
        illustrationScale = EMPTY_MEMBERS_SCALE,
        secondaryAction = StateAction(stringResource(R.string.mem_add_placeholder), { if (enabled) onAdd() }, TripIcons.UserPlus),
    )
}

private const val DISABLED_ALPHA = 0.55f
private val ADD_RING = 1.5.dp
private val ADD_ICON = 20.dp

/** SCR-015 shows empty-members at 70% (tokens.json assets.illustrations). */
private const val EMPTY_MEMBERS_SCALE = 0.7f

@TripPreviews
@Composable
private fun MembersOwnerPreview() = TripPreview { MembersScreen(PreviewData.ownerContent, {}) }

@TripPreviews
@Composable
private fun MembersAlonePreview() = TripPreview { MembersScreen(PreviewData.alone, {}) }

@TripPreviews
@Composable
private fun MembersParticipantPreview() = TripPreview { MembersScreen(PreviewData.participant, {}) }

@TripPreviews
@Composable
private fun MembersOfflinePreview() = TripPreview { MembersScreen(PreviewData.offline, {}) }

@TripPreviews
@Composable
private fun MembersArchivedPreview() = TripPreview { MembersScreen(PreviewData.archived, {}) }

@TripPreviews
@Composable
private fun MembersLoadingPreview() = TripPreview { MembersScreen(MembersUiState(), {}) }
