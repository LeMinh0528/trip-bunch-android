package com.capybanana.tripbunch.feature.members.list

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.MemberRow
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.Satellite
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripBanner
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.members.list.components.JoinLinkCard
import com.capybanana.tripbunch.feature.members.list.components.MembersOverlayHost
import com.capybanana.tripbunch.feature.members.list.components.PendingRequestCard
import com.capybanana.tripbunch.feature.members.list.components.PreviewData
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps

@Composable
internal fun MembersRoute(
    tripId: String,
    deps: MembersDeps,
    onOpenBalance: (tripId: String, memberId: String) -> Unit,
    onShowQr: (tripId: String) -> Unit,
) {
    val viewModel = viewModel(key = "members-$tripId") { MembersViewModel(TripId(tripId), deps) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is MembersEffect.Snackbar -> {
                    val retry = effect.retry
                    val tapped = snackbar.showActionMessage(
                        effect.message.resolve(context),
                        retry?.let { context.getString(R.string.mem_retry) },
                    )
                    if (tapped && retry != null) viewModel.onIntent(retry)
                }
                is MembersEffect.CopyToClipboard -> {
                    clipboard.setText(AnnotatedString(effect.url))
                    snackbar.showActionMessage(context.getString(R.string.inv_copied))
                }
                is MembersEffect.Share -> {
                    // ponytail: system share sheet directly; the shared "Mời bạn bè" sheet lives in :feature:trips (SCR-028 §1.2).
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, context.getString(R.string.inv_message, effect.tripTitle, effect.url))
                    context.startActivity(Intent.createChooser(send, context.getString(R.string.inv_title, effect.tripTitle)))
                }
                MembersEffect.ShowQr -> onShowQr(tripId)
                is MembersEffect.OpenBalance -> onOpenBalance(tripId, effect.memberId.value)
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        MembersScreen(state, viewModel::onIntent)
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(TripTheme.spacing.lg))
    }
}

@Composable
internal fun MembersScreen(state: MembersUiState, onIntent: (MembersIntent) -> Unit) {
    if (state.isLoading) {
        LoadingState()
        return
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        StatusNotes(state)
        JoinLinkCard(
            joinUrl = state.joinUrl,
            isOnline = state.isOnline,
            onShowQr = { onIntent(MembersIntent.ShowQr) },
            onCopy = { onIntent(MembersIntent.CopyLink) },
            onShare = { onIntent(MembersIntent.ShareLink) },
        )
        PendingSection(state, onIntent)
        MembersSection(state, onIntent)
        if (state.isAlone) AloneInvite(enabled = state.canWrite, onAdd = { onIntent(MembersIntent.AddPlaceholder) })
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
private fun PendingSection(state: MembersUiState, onIntent: (MembersIntent) -> Unit) {
    if (!state.isOwner) return
    val requests = state.requests
    when {
        // Owner offline: the block is hidden, a note explains why (FR-SYNC-07).
        requests == null -> if (!state.isOnline) OfflineNote(stringResource(R.string.mem_pending_need_network))
        requests.isEmpty() -> Unit
        else -> {
            SectionHeader(stringResource(R.string.mem_pending_count, requests.size))
            requests.forEach { request ->
                PendingRequestCard(
                    request = request,
                    enabled = state.canWrite,
                    busy = request.id in state.busyRequestIds,
                    onApprove = { onIntent(MembersIntent.Approve(request)) },
                    onReject = { onIntent(MembersIntent.Reject(request)) },
                )
            }
        }
    }
}

@Composable
private fun MembersSection(state: MembersUiState, onIntent: (MembersIntent) -> Unit) {
    SectionHeader(stringResource(R.string.mem_section_members, state.members.size)) {
        if (state.isOwner && !state.isAlone) {
            TripButton(
                stringResource(R.string.mem_add_placeholder),
                { onIntent(MembersIntent.AddPlaceholder) },
                style = TripButtonStyle.Ghost,
                size = TripButtonSize.Small,
                icon = TripIcons.Plus,
                enabled = state.canWrite,
            )
        }
    }
    GroupedList(state.members) { member ->
        MemberRow(
            name = member.name,
            memberKey = member.id.value,
            isMe = member.isMe,
            isPlaceholder = member.isPlaceholder,
            subtitle = when {
                member.isPlaceholder && !member.isClaimed -> stringResource(R.string.mem_placeholder_unclaimed)
                member.isPlaceholder -> stringResource(R.string.mem_placeholder_label)
                else -> null
            },
        ) {
            if (!member.isPlaceholder) {
                TripTag(stringResource(if (member.role == MemberRole.OWNER) R.string.mem_role_owner else R.string.mem_role_participant))
            }
            if (member.actions.isNotEmpty()) {
                IconButton(onClick = { onIntent(MembersIntent.OpenActions(member)) }, enabled = state.canWrite) {
                    Icon(
                        if (member.isMe) TripIcons.Edit else TripIcons.More,
                        contentDescription = stringResource(R.string.ds_more_actions),
                        tint = TripTheme.colors.onSurfaceMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun AloneInvite(enabled: Boolean, onAdd: () -> Unit) {
    EmptyState(
        icon = TripIcons.Users,
        title = stringResource(R.string.mem_alone_title),
        body = stringResource(R.string.mem_alone_body),
        satellites = listOf(Satellite(TripIcons.Link, TripColor.ORANGE), Satellite(TripIcons.QrCode, TripColor.BLUE)),
        secondaryAction = StateAction(stringResource(R.string.mem_add_placeholder), { if (enabled) onAdd() }, TripIcons.UserPlus),
    )
}

@TripPreviews
@Composable
private fun MembersOwnerPreview() = TripPreview { MembersScreen(PreviewData.ownerContent) {} }

@TripPreviews
@Composable
private fun MembersAlonePreview() = TripPreview { MembersScreen(PreviewData.alone) {} }

@TripPreviews
@Composable
private fun MembersParticipantPreview() = TripPreview { MembersScreen(PreviewData.participant) {} }

@TripPreviews
@Composable
private fun MembersOfflinePreview() = TripPreview { MembersScreen(PreviewData.offline) {} }

@TripPreviews
@Composable
private fun MembersArchivedPreview() = TripPreview { MembersScreen(PreviewData.archived) {} }

@TripPreviews
@Composable
private fun MembersLoadingPreview() = TripPreview { MembersScreen(MembersUiState()) {} }
