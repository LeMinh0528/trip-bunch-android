package com.capybanana.tripbunch.feature.members.join

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.feature.members.common.asAppException
import com.capybanana.tripbunch.feature.members.common.e3
import com.capybanana.tripbunch.feature.members.common.text
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps
import com.capybanana.tripbunch.trip.domain.InviteLinkParser
import com.capybanana.tripbunch.trip.domain.MemberNameError
import com.capybanana.tripbunch.trip.domain.TripRules
import com.capybanana.tripbunch.trip.domain.model.JoinPreview
import com.capybanana.tripbunch.trip.domain.model.JoinRequestStatus
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** SCR-016: preview → choose name → request → wait for the Owner. Online only (Domain Requirements §9.2). */
internal class JoinViewModel(private val token: String, private val deps: MembersDeps) : ViewModel() {

    private val mutableState = MutableStateFlow(JoinUiState())
    val state: StateFlow<JoinUiState> = mutableState.asStateFlow()
    private val effectChannel = Channel<JoinEffect>(Channel.BUFFERED)
    val effects: Flow<JoinEffect> = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            deps.connectivity.collect { online ->
                val wasOffline = !mutableState.value.isOnline
                mutableState.update { it.copy(isOnline = online) }
                if (online && wasOffline && mutableState.value.phase == JoinPhase.LOAD_ERROR) load()
            }
        }
        load()
    }

    fun onIntent(intent: JoinIntent) {
        when (intent) {
            JoinIntent.Retry, JoinIntent.Refresh -> load()
            is JoinIntent.Select -> mutableState.update { it.copy(selected = intent.memberId, newName = "", nameError = null) }
            is JoinIntent.NewNameChanged -> mutableState.update { s ->
                s.copy(selected = null, newName = intent.name, nameError = nameError(intent.name, s.preview))
            }
            JoinIntent.Send -> send()
            JoinIntent.Cancel -> cancel()
            JoinIntent.Resend -> resend()
            JoinIntent.DismissDialog -> mutableState.update { it.copy(takenName = null) }
        }
    }

    private fun load() {
        // Malformed token never reaches the API (SRS-SCR-016-FR-14).
        if (InviteLinkParser.parse(InviteLinkParser.linkFor(token)) != token) {
            mutableState.update { it.copy(phase = JoinPhase.INVALID) }
            return
        }
        if (mutableState.value.preview == null) mutableState.update { it.copy(phase = JoinPhase.LOADING) }
        viewModelScope.launch {
            try {
                val preview = deps.joinRepository.preview(token)
                preview.alreadyMemberTripId?.let {
                    effectChannel.trySend(JoinEffect.Joined(it.value))
                    return@launch
                }
                val request = preview.myRequest
                mutableState.update { s ->
                    s.copy(
                        preview = preview,
                        request = request,
                        loadError = null,
                        phase = when (request?.status) {
                            JoinRequestStatus.PENDING -> JoinPhase.PENDING
                            JoinRequestStatus.REJECTED -> JoinPhase.REJECTED
                            else -> JoinPhase.CHOOSE
                        },
                        // Keep a still-free selection after a reload.
                        selected = s.selected?.takeIf { id -> preview.unclaimedPlaceholders.any { it.id == id } },
                    )
                }
            } catch (e: Exception) {
                val error = e.asAppException()
                mutableState.update { s ->
                    when (error.code) {
                        ErrorCode.JOIN_LINK_INVALID, ErrorCode.NOT_FOUND -> s.copy(phase = JoinPhase.INVALID)
                        else -> s.copy(
                            phase = if (s.preview == null) JoinPhase.LOAD_ERROR else s.phase,
                            loadError = text(if (error.code == ErrorCode.NETWORK) R.string.join_error_offline else R.string.err_load_server_body),
                        )
                    }
                }
            }
        }
    }

    private fun send() {
        val s = mutableState.value
        val preview = s.preview ?: return
        if (!s.canSend) return
        mutableState.update { it.copy(isSending = true) }
        viewModelScope.launch {
            try {
                val request = deps.sendJoinRequest(token, s.selected, s.newName.takeIf { s.selected == null }, preview.takenNames)
                mutableState.update { it.copy(isSending = false, request = request, phase = JoinPhase.PENDING) }
            } catch (e: Exception) {
                val error = e.asAppException()
                mutableState.update { it.copy(isSending = false) }
                onSendFailed(error, preview)
            }
        }
    }

    private fun onSendFailed(error: AppException, preview: JoinPreview) {
        when (error.code) {
            ErrorCode.PLACEHOLDER_TAKEN -> {
                val name = preview.unclaimedPlaceholders.firstOrNull { it.id == mutableState.value.selected }?.displayName.orEmpty()
                mutableState.update { it.copy(takenName = name, selected = null) }
                load()
            }
            ErrorCode.VALIDATION_FAILED -> mutableState.update { it.copy(nameError = text(R.string.join_error_name_taken)) }
            ErrorCode.JOIN_LINK_INVALID -> mutableState.update { it.copy(phase = JoinPhase.INVALID) }
            else -> effectChannel.trySend(JoinEffect.Snackbar(e3(text(R.string.join_err_send), error), JoinIntent.Send))
        }
    }

    private fun cancel() {
        val request = mutableState.value.request ?: return
        if (mutableState.value.isSending) return
        mutableState.update { it.copy(isSending = true) }
        viewModelScope.launch {
            try {
                deps.cancelJoinRequest(request.id)
                mutableState.update { it.copy(isSending = false, request = null, phase = JoinPhase.CHOOSE) }
            } catch (e: Exception) {
                val error = e.asAppException()
                mutableState.update { it.copy(isSending = false) }
                effectChannel.trySend(JoinEffect.Snackbar(e3(text(R.string.join_err_cancel), error), JoinIntent.Cancel))
            }
        }
    }

    /** Back to choosing, with the previous name pre-selected / pre-filled (SRS-SCR-016-AC-17). */
    private fun resend() {
        val s = mutableState.value
        val previous = s.request
        val stillFree = previous?.claimMemberId?.takeIf { id -> s.preview?.unclaimedPlaceholders?.any { it.id == id } == true }
        mutableState.update {
            it.copy(
                phase = JoinPhase.CHOOSE,
                selected = stillFree,
                newName = if (previous?.claimMemberId == null) previous?.displayName.orEmpty() else "",
            )
        }
    }

    /** App can only check the Owner and unclaimed placeholders; the server checks the rest (FR-MEM-04). */
    private fun nameError(name: String, preview: JoinPreview?) =
        if (name.isNotBlank() && TripRules.validateMemberName(name, preview?.takenNames.orEmpty()) == MemberNameError.TAKEN) {
            text(R.string.join_error_name_taken)
        } else {
            null
        }
}
