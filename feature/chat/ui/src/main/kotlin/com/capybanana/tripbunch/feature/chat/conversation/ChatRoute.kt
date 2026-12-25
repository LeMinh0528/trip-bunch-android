package com.capybanana.tripbunch.feature.chat.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarStack
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.chat.conversation.components.ChatEmpty
import com.capybanana.tripbunch.feature.chat.conversation.components.ChatSkeleton
import com.capybanana.tripbunch.feature.chat.conversation.components.Composer
import com.capybanana.tripbunch.feature.chat.conversation.components.MessageItem
import com.capybanana.tripbunch.feature.chat.conversation.components.OlderMessagesRow
import com.capybanana.tripbunch.feature.chat.conversation.components.PreviewData
import com.capybanana.tripbunch.feature.chat.navigation.ChatDeps

@Composable
internal fun ChatRoute(
    tripId: String,
    deps: ChatDeps,
    onClose: () -> Unit,
    onClosedByOwner: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenSyncStatus: () -> Unit,
) {
    val viewModel = viewModel(key = "chat-$tripId") {
        ChatViewModel(TripId(tripId), deps.chatRepository, deps.sendMessage, deps.loadPage, deps.observeTripMembers, deps.connectivity)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ChatUiEffect.Close -> onClose()
                ChatUiEffect.ClosedByOwner -> onClosedByOwner()
                ChatUiEffect.OpenMembers -> onOpenMembers()
                ChatUiEffect.OpenSyncStatus -> onOpenSyncStatus()
                ChatUiEffect.SendFailed -> snackbar.showActionMessage(context.getString(R.string.err_local_write_failed))
            }
        }
    }
    ChatScreen(state, viewModel::onIntent, snackbar)
}

@Composable
internal fun ChatScreen(state: ChatUiState, onIntent: (ChatIntent) -> Unit, snackbar: SnackbarHostState = remember { SnackbarHostState() }) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(TripTheme.colors.headerBand)) {
            ChatHeader(state, onIntent)
            ContentTray(Modifier.weight(1f), bottomInset = false) {
                // Nav bar or keyboard, whichever is taller: the composer always sits right above it.
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            state.isLoading -> ChatSkeleton()
                            state.showError -> ErrorState(
                                title = stringResource(R.string.cht_err_load_title),
                                body = stringResource(
                                    if (!state.isOnline || state.firstLoadError == ErrorCode.NETWORK) R.string.err_load_offline_body else R.string.err_load_server_body,
                                ),
                                onRetry = { onIntent(ChatIntent.Retry) },
                                illustration = R.drawable.illo_chat_error, // chat's own picture, server and network alike
                            )
                            state.isEmpty -> ChatEmpty()
                            else -> MessageList(state, onIntent)
                        }
                    }
                    Composer(state.draft, state.canSend, onChange = { onIntent(ChatIntent.DraftChanged(it)) }, onSend = { onIntent(ChatIntent.Send) })
                }
            }
        }
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)))
    }
}

/**
 * Close (chevron down) + "Trò chuyện nhóm · {n} thành viên" (offline: "☁ Không có mạng") + ≤ 3 avatars; the member
 * block opens the Members tab.
 */
@Composable
private fun ChatHeader(state: ChatUiState, onIntent: (ChatIntent) -> Unit) {
    val subtitle = if (state.isOnline) {
        pluralStringResource(R.plurals.cht_member_count, state.memberCount, state.memberCount)
    } else {
        stringResource(R.string.syn_offline)
    }
    val title = stringResource(R.string.cht_title)
    // Swipe down on the header closes the room (wireframe "vuốt xuống để đóng"); the close button stays for a11y.
    val threshold = with(LocalDensity.current) { SWIPE_CLOSE_DISTANCE.toPx() }
    var dragged by remember { mutableFloatStateOf(0f) }
    Row(
        Modifier
            .fillMaxWidth()
            .draggable(
                rememberDraggableState { dragged += it },
                Orientation.Vertical,
                onDragStarted = { dragged = 0f },
                onDragStopped = { velocity -> if (dragged > threshold || velocity > SWIPE_CLOSE_VELOCITY) onIntent(ChatIntent.Close) },
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .heightIn(min = TripTheme.sizes.topAppBar)
            .padding(horizontal = TripTheme.spacing.xs, vertical = TripTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopBarIconButton(TripIcons.ChevronDown, stringResource(R.string.cht_close), { onIntent(ChatIntent.Close) }, tint = TripTheme.colors.onSurface)
        Row(
            Modifier
                .weight(1f)
                .clickable(role = Role.Button) { onIntent(ChatIntent.OpenMembers) }
                .semantics(mergeDescendants = true) { contentDescription = "$title, $subtitle" }
                .padding(horizontal = TripTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = TripTheme.typography.titleLarge, color = TripTheme.colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                    if (!state.isOnline) Icon(TripIcons.CloudOff, null, Modifier.size(OFFLINE_ICON), tint = TripTheme.colors.onSurfaceVariant)
                    Text(subtitle, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant, maxLines = 1)
                }
            }
            AvatarStack(state.memberPreview, total = state.memberCount, ringColor = TripTheme.colors.headerBand)
        }
    }
}

/** Newest at the bottom (reversed list); reaching the top loads the next older page (CHT-03). */
@Composable
private fun MessageList(state: ChatUiState, onIntent: (ChatIntent) -> Unit) {
    val listState = rememberLazyListState()
    val newestFirst = remember(state.messages) { state.messages.asReversed() }
    val atTop by remember { derivedStateOf { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index == listState.layoutInfo.totalItemsCount - 1 } }
    LaunchedEffect(atTop, state.olderCursor) { if (atTop && state.olderCursor != null) onIntent(ChatIntent.LoadOlder) }
    // My own new message: jump to it even when scrolled up (no animation: reduce motion).
    val newest = newestFirst.firstOrNull()
    LaunchedEffect(newest?.id) { if (newest != null && newest.senderMemberId == state.myMemberId) listState.scrollToItem(0) }
    // A new incoming message is read out politely (SCR-019 a11y); the first composition only sets the baseline.
    val view = LocalView.current
    val incoming = newest?.takeIf { it.senderMemberId != state.myMemberId }
    val deletedUser = stringResource(R.string.cht_deleted_user)
    var announcedId by remember { mutableStateOf(incoming?.id) }
    LaunchedEffect(incoming?.id) {
        if (incoming != null && incoming.id != announcedId) view.announceForAccessibility("${incoming.senderName ?: deletedUser}: ${incoming.body}")
        announcedId = incoming?.id
    }
    Column(Modifier.fillMaxSize()) {
        if (!state.isOnline) OfflineNote(stringResource(R.string.cht_offline), Modifier.padding(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.sm))
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            reverseLayout = true,
            contentPadding = PaddingValues(TripTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            items(newestFirst, key = { it.id }) { message ->
                MessageItem(message, isMine = message.senderMemberId == state.myMemberId, onOpenRejected = { onIntent(ChatIntent.OpenRejected) })
            }
            if (state.olderCursor != null && (state.isLoadingOlder || state.loadOlderFailed)) {
                item(key = "older") { OlderMessagesRow(failed = state.loadOlderFailed, onRetry = { onIntent(ChatIntent.RetryOlder) }) }
            }
        }
    }
}

private val OFFLINE_ICON = 12.dp
private val SWIPE_CLOSE_DISTANCE = 56.dp
private const val SWIPE_CLOSE_VELOCITY = 1500f

@TripPreviews
@Composable
private fun ChatConversationPreview() = TripPreview { ChatScreen(PreviewData.conversation, {}) }

@TripPreviews
@Composable
private fun ChatEmptyPreview() = TripPreview { ChatScreen(PreviewData.conversation.copy(messages = emptyList(), isLoadingFirst = false), {}) }

@TripPreviews
@Composable
private fun ChatOfflinePreview() = TripPreview { ChatScreen(PreviewData.conversation.copy(isOnline = false), {}) }

@TripPreviews
@Composable
private fun ChatErrorPreview() = TripPreview { ChatScreen(PreviewData.conversation.copy(messages = emptyList(), firstLoadError = ErrorCode.SERVER), {}) }
