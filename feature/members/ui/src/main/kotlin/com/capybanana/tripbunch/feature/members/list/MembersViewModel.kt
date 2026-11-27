package com.capybanana.tripbunch.feature.members.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.feature.members.common.UiText
import com.capybanana.tripbunch.feature.members.common.asAppException
import com.capybanana.tripbunch.feature.members.common.e3
import com.capybanana.tripbunch.feature.members.common.text
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps
import com.capybanana.tripbunch.trip.domain.MemberNameError
import com.capybanana.tripbunch.trip.domain.TripRules
import com.capybanana.tripbunch.trip.domain.model.JoinRequest
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
internal class MembersViewModel(private val tripId: TripId, private val deps: MembersDeps) : ViewModel() {

    private val overlay = MutableStateFlow<MembersOverlay?>(null)
    private val busy = MutableStateFlow(emptySet<JoinRequestId>())
    private val fetchedJoinUrl = MutableStateFlow<String?>(null)
    private val showPending = MutableStateFlow(false)
    private val effectChannel = Channel<MembersEffect>(Channel.BUFFERED)
    val effects: Flow<MembersEffect> = effectChannel.receiveAsFlow()

    private val trip = deps.tripRepository.observeTrip(tripId)

    /** Pending requests are fetched only for the Owner and only online (null = block hidden). */
    private val requests: Flow<List<JoinRequest>?> = combine(trip, deps.connectivity) { t, online -> t?.isOwner == true && online }
        .flatMapLatest { visible -> if (visible) deps.memberRepository.observeJoinRequests(tripId) else flowOf(null) }

    private val base = combine(trip, deps.memberRepository.observeMembers(tripId), deps.connectivity, requests) { t, members, online, reqs ->
        if (t == null) MembersUiState(isOnline = online) else contentState(t, members, online, reqs)
    }

    val state: StateFlow<MembersUiState> = combine(base, overlay, busy, fetchedJoinUrl, showPending) { s, o, b, url, pending ->
        s.copy(overlay = o, busyRequestIds = b, joinUrl = s.joinUrl ?: url, showPending = pending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), MembersUiState())

    init {
        // Join link is cached on the trip; fetch it once when missing and online (FR-MEM-19).
        viewModelScope.launch {
            combine(trip, deps.connectivity) { t, online -> t != null && t.joinUrl == null && online }.collect { missing ->
                if (missing && fetchedJoinUrl.value == null) {
                    attempt { fetchedJoinUrl.value = deps.memberRepository.getJoinLink(tripId) }
                        ?.let { send(MembersEffect.Snackbar(e3(text(R.string.inv_err_link), it))) }
                }
            }
        }
    }

    fun onIntent(intent: MembersIntent) {
        val s = state.value
        when (intent) {
            MembersIntent.Invite -> send(MembersEffect.OpenInvite)
            MembersIntent.CopyLink -> s.joinUrl?.let { send(MembersEffect.CopyToClipboard(it)) }
            MembersIntent.ShareLink -> s.joinUrl?.let { send(MembersEffect.Share(s.tripTitle, it)) }
            MembersIntent.OpenPending -> showPending.value = true
            MembersIntent.ClosePending -> showPending.value = false
            is MembersIntent.Approve -> approve(intent.request)
            is MembersIntent.Reject -> reject(intent.request)
            MembersIntent.AddPlaceholder -> overlay.value = MembersOverlay.NameInput(member = null)
            is MembersIntent.OpenActions -> overlay.value = MembersOverlay.Actions(intent.member)
            is MembersIntent.ChooseAction -> chooseAction(s, intent.member, intent.action)
            is MembersIntent.SaveName -> saveName(s, intent.member, intent.name)
            is MembersIntent.Remove -> remove(intent.member)
            is MembersIntent.Unassign -> unassign(intent.member)
            is MembersIntent.Merge -> merge(intent.placeholder, intent.into)
            is MembersIntent.ViewBalance -> {
                overlay.value = null
                send(MembersEffect.OpenBalance(intent.member.id))
            }
            MembersIntent.DismissOverlay -> overlay.value = null
        }
    }

    private fun chooseAction(s: MembersUiState, member: MemberItem, action: MemberAction) {
        overlay.value = when (action) {
            MemberAction.RENAME, MemberAction.NICKNAME -> MembersOverlay.NameInput(member)
            MemberAction.REMOVE -> MembersOverlay.ConfirmRemove(member)
            MemberAction.UNASSIGN -> MembersOverlay.ConfirmUnassign(member)
            MemberAction.MERGE -> MembersOverlay.PickMergeTarget(member, s.members.filter { !it.isPlaceholder && it.id != member.id })
        }
    }

    private fun saveName(s: MembersUiState, member: MemberItem?, name: String) {
        val others = s.members.filter { it.id != member?.id }.map { it.name }
        when (TripRules.validateMemberName(name, others)) {
            MemberNameError.TAKEN -> {
                overlay.value = MembersOverlay.NameInput(member, error = text(R.string.mem_error_name_taken))
                return
            }
            MemberNameError.REQUIRED, MemberNameError.TOO_LONG -> return
            null -> Unit
        }
        overlay.value = null
        viewModelScope.launch {
            val error = attempt {
                if (member == null) deps.addPlaceholder(tripId, name) else deps.renameMember(tripId, member.id, name)
            } ?: return@launch
            when {
                error.code == ErrorCode.VALIDATION_FAILED ->
                    overlay.value = MembersOverlay.NameInput(member, error = text(R.string.mem_error_name_taken))
                member == null -> failed(error, text(R.string.mem_err_add_placeholder, name), MembersIntent.SaveName(null, name))
                else -> failed(error, text(R.string.mem_err_nickname, member.name), MembersIntent.SaveName(member, name))
            }
        }
    }

    private fun remove(member: MemberItem) {
        overlay.value = null
        viewModelScope.launch {
            val error = attempt { deps.removeMember(tripId, member.id) } ?: return@launch
            if (error.code == ErrorCode.MEMBER_HAS_BALANCE) {
                val balance = error.details["balance"]?.toLongOrNull() ?: 0L
                overlay.value = MembersOverlay.HasBalance(member, Money(balance, state.value.baseCurrency))
            } else {
                failed(error, text(R.string.mem_err_remove, member.name), MembersIntent.Remove(member))
            }
        }
    }

    private fun unassign(member: MemberItem) {
        overlay.value = null
        viewModelScope.launch {
            val error = attempt { deps.unassignMember(tripId, member.id) } ?: return@launch
            if (error.code == ErrorCode.INVALID_TRANSITION) {
                send(MembersEffect.Snackbar(text(R.string.mem_err_unassign_settled)))
            } else {
                failed(error, text(R.string.mem_err_unassign, member.name), MembersIntent.Unassign(member))
            }
        }
    }

    private fun merge(placeholder: MemberItem, into: MemberItem) {
        overlay.value = null
        viewModelScope.launch {
            val error = attempt { deps.mergePlaceholder(tripId, placeholder.id, into.id) } ?: return@launch
            failed(error, text(R.string.mem_err_merge, placeholder.name, into.name), MembersIntent.Merge(placeholder, into))
        }
    }

    private fun approve(request: RequestItem) = withBusy(request) {
        val error = attempt { deps.approveJoinRequest(request.id) } ?: return@withBusy closeIfDone()
        val name = request.newName ?: request.claimName ?: request.requesterName
        when (error.code) {
            ErrorCode.PLACEHOLDER_TAKEN -> send(MembersEffect.Snackbar(text(R.string.mem_info_placeholder_taken, name)))
            ErrorCode.INVALID_TRANSITION -> {
                send(MembersEffect.Snackbar(text(R.string.mem_info_request_gone)))
                closeIfDone()
            }
            ErrorCode.VALIDATION_FAILED -> overlay.value = MembersOverlay.ApproveNameTaken(name)
            else -> failed(error, text(R.string.mem_err_approve, request.requesterName), MembersIntent.Approve(request))
        }
    }

    private fun reject(request: RequestItem) = withBusy(request) {
        val error = attempt { deps.rejectJoinRequest(request.id) } ?: return@withBusy closeIfDone()
        if (error.code == ErrorCode.INVALID_TRANSITION) {
            send(MembersEffect.Snackbar(text(R.string.mem_info_request_gone)))
            closeIfDone()
        } else {
            failed(error, text(R.string.mem_err_reject, request.requesterName), MembersIntent.Reject(request))
        }
    }

    /** Last request handled with the sheet open: close it and say so (wireframe 06, 2026-11-25). */
    private suspend fun closeIfDone() {
        if (showPending.value && deps.memberRepository.observeJoinRequests(tripId).first().isEmpty()) {
            showPending.value = false
            send(MembersEffect.Snackbar(text(R.string.mem_pending_all_done)))
        }
    }

    private fun withBusy(request: RequestItem, block: suspend () -> Unit) {
        if (request.id in busy.value) return // double tap guard (CODING_RULES §7.2)
        busy.update { it + request.id }
        viewModelScope.launch {
            try {
                block()
            } finally {
                busy.update { it - request.id }
            }
        }
    }

    /** Rule rejections get their own copy; transport / server failures become E3 with "Thử lại". */
    private fun failed(error: AppException, what: UiText, retry: MembersIntent) {
        val message = when (error.code) {
            ErrorCode.TRIP_LOCKED -> MembersEffect.Snackbar(text(R.string.err_trip_locked_body))
            ErrorCode.FORBIDDEN_ROLE -> MembersEffect.Snackbar(text(R.string.err_not_owner_body))
            else -> MembersEffect.Snackbar(e3(what, error), retry)
        }
        send(message)
    }

    private suspend fun attempt(block: suspend () -> Unit): AppException? = try {
        block()
        null
    } catch (e: Exception) {
        e.asAppException()
    }

    private fun send(effect: MembersEffect) {
        effectChannel.trySend(effect)
    }

    private companion object {
        const val STOP_TIMEOUT = 5_000L
    }
}

private fun contentState(trip: Trip, members: List<Member>, online: Boolean, requests: List<JoinRequest>?): MembersUiState {
    return MembersUiState(
        isLoading = false,
        tripTitle = trip.title,
        baseCurrency = trip.baseCurrency,
        joinUrl = trip.joinUrl,
        isOwner = trip.isOwner,
        isArchived = trip.isArchived,
        isOnline = online,
        members = members.filter { it.isActive }
            .sortedWith(compareByDescending<Member> { it.isOwner }.thenBy { it.isPlaceholder }.thenBy { it.displayName })
            .map { m -> MemberItem(m.id, m.displayName, m.role, m.isPlaceholder, m.isClaimed, m.isMe, actionsFor(m, trip)) },
        requests = requests?.sortedByDescending { it.createdAt }?.map { r ->
            RequestItem(
                id = r.id,
                requesterName = r.requesterName,
                claimName = r.claimName,
                newName = r.newDisplayName,
                createdAt = r.createdAt,
            )
        },
    )
}

/** SCR-015 §1.1: Owner manages others; everyone sets their own nickname; no unassign once settled. */
private fun actionsFor(member: Member, trip: Trip): List<MemberAction> = when {
    member.isMe -> listOf(MemberAction.NICKNAME)
    !trip.isOwner || member.isOwner -> emptyList()
    member.isPlaceholder -> listOf(MemberAction.RENAME, MemberAction.MERGE, MemberAction.REMOVE)
    else -> buildList {
        if (member.isClaimed && trip.status != TripStatus.SETTLED) add(MemberAction.UNASSIGN)
        add(MemberAction.REMOVE)
    }
}
