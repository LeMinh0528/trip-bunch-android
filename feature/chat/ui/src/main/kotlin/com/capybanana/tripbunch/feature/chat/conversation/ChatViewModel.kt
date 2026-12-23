package com.capybanana.tripbunch.feature.chat.conversation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.chat.domain.ChatRepository
import com.capybanana.tripbunch.chat.domain.ChatRules
import com.capybanana.tripbunch.chat.domain.LoadChatPageUseCase
import com.capybanana.tripbunch.chat.domain.SendChatMessageUseCase
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.asAppException
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * SCR-019: messages from Room (offline), first / older pages from `/messages` (CHT-01, CHT-03), sending through the
 * outbox (CHT-04). Closes itself when the trip row says the room is shut (CHT-14).
 */
internal class ChatViewModel(
    private val tripId: TripId,
    private val repository: ChatRepository,
    private val sendMessage: SendChatMessageUseCase,
    private val loadPage: LoadChatPageUseCase,
    observeTripMembers: ObserveTripMembersUseCase,
    connectivity: Flow<Boolean>,
) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private val _effects = Channel<ChatUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var firstPageLoaded = false
    private var closed = false

    init {
        repository.observeMessages(tripId).onEach { list ->
            _state.update { it.copy(cacheLoaded = true, messages = list) }
            // On screen = read, new arrivals included (clears the red dot on SCR-028).
            list.filter { it.syncStatus == SyncStatus.SYNCED }.maxOfOrNull { it.createdAt }?.let { repository.markRead(tripId, it) }
        }.launchIn(viewModelScope)
        combine(observeTripMembers(tripId), connectivity) { members, online -> members to online }.onEach { (members, online) ->
            val trip = members?.trip
            when {
                trip == null -> close(ChatUiEffect.Close) // left / removed / deleted: SCR-028 handles it
                !trip.isChatOpen -> close(ChatUiEffect.ClosedByOwner)
                else -> {
                    val people = members.activeMembers.filter { !it.isPlaceholder || it.isClaimed }.sortedByDescending { it.isOwner }
                    val cameOnline = online && !_state.value.isOnline
                    _state.update {
                        it.copy(
                            myMemberId = trip.myMemberId,
                            memberCount = people.size,
                            memberPreview = people.map { m -> m.id.value to m.displayName },
                            isOnline = online,
                        )
                    }
                    // Missed messages arrive by delta pull; only a first page that never loaded is fetched again.
                    if (cameOnline && !firstPageLoaded) loadFirst()
                }
            }
        }.launchIn(viewModelScope)
        loadFirst()
    }

    fun onIntent(intent: ChatIntent) {
        when (intent) {
            ChatIntent.Close -> send(ChatUiEffect.Close)
            ChatIntent.OpenMembers -> send(ChatUiEffect.OpenMembers)
            is ChatIntent.DraftChanged -> if (intent.text.codePointCount(0, intent.text.length) <= ChatRules.MAX_LENGTH) {
                _state.update { it.copy(draft = intent.text) }
            }
            ChatIntent.Send -> send()
            ChatIntent.Retry -> loadFirst()
            ChatIntent.LoadOlder -> if (!_state.value.loadOlderFailed) loadOlder()
            ChatIntent.RetryOlder -> loadOlder()
            ChatIntent.OpenRejected -> send(ChatUiEffect.OpenSyncStatus)
        }
    }

    private fun loadFirst() {
        _state.update { it.copy(isLoadingFirst = true, firstLoadError = null) }
        viewModelScope.launch {
            try {
                val cursor = loadPage(tripId, null)
                firstPageLoaded = true
                _state.update { it.copy(isLoadingFirst = false, olderCursor = cursor) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val code = e.asAppException().code
                // Shut on the server before this device heard of it (CHT-01 → CHT-14).
                if (code == ErrorCode.TRIP_LOCKED) close(ChatUiEffect.ClosedByOwner)
                _state.update { it.copy(isLoadingFirst = false, firstLoadError = code) }
            }
        }
    }

    private fun loadOlder() {
        val s = _state.value
        val cursor = s.olderCursor ?: return
        if (s.isLoadingOlder) return
        _state.update { it.copy(isLoadingOlder = true, loadOlderFailed = false) }
        viewModelScope.launch {
            try {
                val next = loadPage(tripId, cursor)
                _state.update { it.copy(isLoadingOlder = false, olderCursor = next) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e.asAppException().code == ErrorCode.TRIP_LOCKED) close(ChatUiEffect.ClosedByOwner)
                _state.update { it.copy(isLoadingOlder = false, loadOlderFailed = true) }
            }
        }
    }

    /** The composer clears at once (no double send); a failed local write puts the text back (CHT-04). */
    private fun send() {
        val s = _state.value
        val me = s.myMemberId ?: return
        if (!s.canSend) return
        val text = s.draft
        _state.update { it.copy(draft = "") }
        viewModelScope.launch {
            try {
                sendMessage(tripId, me, text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(draft = text) }
                _effects.send(ChatUiEffect.SendFailed)
            }
        }
    }

    private suspend fun close(effect: ChatUiEffect) {
        if (closed) return
        closed = true
        _effects.send(effect)
    }

    private fun send(effect: ChatUiEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
