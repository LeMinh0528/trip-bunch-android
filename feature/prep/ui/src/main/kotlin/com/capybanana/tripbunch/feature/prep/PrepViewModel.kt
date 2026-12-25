package com.capybanana.tripbunch.feature.prep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.prep.domain.PrepDraft
import com.capybanana.tripbunch.prep.domain.PrepHint
import com.capybanana.tripbunch.prep.domain.PrepItem
import com.capybanana.tripbunch.prep.domain.PrepKind
import com.capybanana.tripbunch.prep.domain.PrepRepository
import com.capybanana.tripbunch.prep.domain.PrepRules
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import com.capybanana.tripbunch.trip.domain.model.Member
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.todayIn

internal data class PrepUiState(
    val tripId: String = "",
    val isLoading: Boolean = true,
    /** Every item; an assignee who left the trip already reads as nobody. */
    val items: List<PrepItem> = emptyList(),
    val me: MemberId? = null,
    val isOwner: Boolean = false,
    val isArchived: Boolean = false,
    val today: LocalDate? = null,
    val startDate: LocalDate? = null,
    /** Active members, Owner first: the assignee chips and avatars. */
    val members: List<Member> = emptyList(),
    val sheet: PrepSheet? = null,
    val showSuggestions: Boolean = false,
    val confirmClear: Boolean = false,
) {
    val canEdit: Boolean get() = !isArchived
    val open: List<PrepItem> get() = PrepRules.sorted(items.filter { !it.isDone })
    val tasks: List<PrepItem> get() = open.filter { it.kind == PrepKind.TASK }
    val things: List<PrepItem> get() = open.filter { it.kind == PrepKind.ITEM }
    val done: List<PrepItem> get() = PrepRules.doneFirst(items.filter { it.isDone })
    val hint: PrepHint? get() = me?.let { m -> today?.let { PrepRules.hint(items, m, it) } }
    val atLimit: Boolean get() = items.size >= PrepRules.MAX_ITEMS
    fun member(id: MemberId?): Member? = id?.let { members.firstOrNull { m -> m.id == it } }

    /** The creator or the Owner deletes (SCR-036 FR-01). */
    fun canDelete(item: PrepItem): Boolean = canEdit && (isOwner || item.createdById == me)
}

/** Add (with the kind to start on) or edit one item. */
internal sealed interface PrepSheet {
    data class Add(val kind: PrepKind) : PrepSheet
    data class Edit(val item: PrepItem) : PrepSheet
}

internal sealed interface PrepIntent {
    data class Toggle(val item: PrepItem) : PrepIntent
    data class Claim(val item: PrepItem) : PrepIntent
    data class Unclaim(val item: PrepItem) : PrepIntent
    data object OpenAdd : PrepIntent
    data class OpenEdit(val item: PrepItem) : PrepIntent
    data object CloseSheet : PrepIntent

    /** Add (sheet stays open) or save the edited item. */
    data class Save(val draft: PrepDraft) : PrepIntent
    data class Delete(val item: PrepItem) : PrepIntent
    data object OpenSuggestions : PrepIntent
    data object CloseSuggestions : PrepIntent
    data class AddSuggestions(val drafts: List<PrepDraft>) : PrepIntent
    data object AskClearDone : PrepIntent
    data object ConfirmClearDone : PrepIntent
    data object DismissClearDone : PrepIntent
}

internal sealed interface PrepUiEffect {
    data class ClaimedByOther(val name: String) : PrepUiEffect
    data class Added(val count: Int) : PrepUiEffect
}

/** SCR-036: the trip's Chuẩn bị list from Room, every write through the outbox (works offline). */
internal class PrepViewModel(
    private val tripId: TripId,
    private val repository: PrepRepository,
    observeTripMembers: ObserveTripMembersUseCase,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow(PrepUiState(tripId = tripId.value))
    val state: StateFlow<PrepUiState> = _state.asStateFlow()

    private val _effects = Channel<PrepUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        combine(repository.observeItems(tripId), observeTripMembers(tripId)) { items, tm ->
            val trip = tm?.trip
            val active = tm?.activeMembers.orEmpty().sortedByDescending { it.isOwner }
            val ids = active.map { it.id }.toSet()
            _state.update {
                it.copy(
                    isLoading = trip == null,
                    items = items.map { i -> if (i.assigneeId != null && i.assigneeId !in ids) i.copy(assigneeId = null) else i },
                    me = trip?.myMemberId,
                    isOwner = trip?.isOwner == true,
                    isArchived = trip?.isArchived == true,
                    today = trip?.let { t -> clock.todayIn(t.timeZone) },
                    startDate = trip?.startDate,
                    members = active,
                )
            }
        }.launchIn(viewModelScope)
        repository.claimLost.filter { it.first == tripId }.onEach { (_, holder) ->
            _state.value.member(holder)?.let { _effects.send(PrepUiEffect.ClaimedByOther(it.displayName)) }
        }.launchIn(viewModelScope)
    }

    fun onIntent(intent: PrepIntent) {
        val s = _state.value
        when (intent) {
            is PrepIntent.Toggle -> write(s) { repository.setDone(intent.item, !intent.item.isDone, s.me ?: return@write) }
            is PrepIntent.Claim -> write(s) { repository.assign(intent.item, s.me) }
            is PrepIntent.Unclaim -> write(s) { repository.assign(intent.item, null) }
            PrepIntent.OpenAdd -> if (s.canEdit) _state.update { it.copy(sheet = PrepSheet.Add(PrepKind.TASK)) }
            is PrepIntent.OpenEdit -> if (s.canEdit) _state.update { it.copy(sheet = PrepSheet.Edit(intent.item)) }
            PrepIntent.CloseSheet -> _state.update { it.copy(sheet = null) }
            is PrepIntent.Save -> when (val sheet = s.sheet) {
                is PrepSheet.Add -> {
                    if (!s.atLimit) write(s) { repository.create(tripId, intent.draft) }
                    _state.update { it.copy(sheet = PrepSheet.Add(intent.draft.kind)) } // next item starts on the same kind
                }
                is PrepSheet.Edit -> {
                    write(s) { repository.update(sheet.item, intent.draft) }
                    _state.update { it.copy(sheet = null) }
                }
                null -> Unit
            }
            is PrepIntent.Delete -> {
                if (s.canDelete(intent.item)) write(s) { repository.delete(intent.item) }
                _state.update { it.copy(sheet = null) }
            }
            PrepIntent.OpenSuggestions -> if (s.canEdit && s.isOwner) _state.update { it.copy(showSuggestions = true) }
            PrepIntent.CloseSuggestions -> _state.update { it.copy(showSuggestions = false) }
            is PrepIntent.AddSuggestions -> {
                val drafts = intent.drafts.take(PrepRules.MAX_ITEMS - s.items.size)
                _state.update { it.copy(showSuggestions = false) }
                write(s) {
                    drafts.forEach { repository.create(tripId, it) }
                    if (drafts.isNotEmpty()) _effects.send(PrepUiEffect.Added(drafts.size))
                }
            }
            PrepIntent.AskClearDone -> if (s.isOwner && s.canEdit) _state.update { it.copy(confirmClear = true) }
            PrepIntent.DismissClearDone -> _state.update { it.copy(confirmClear = false) }
            PrepIntent.ConfirmClearDone -> {
                _state.update { it.copy(confirmClear = false) }
                write(s) { s.done.forEach { repository.delete(it) } }
            }
        }
    }

    /** Archived = read-only: nothing is written (SCR-036 FR-06). */
    private fun write(s: PrepUiState, block: suspend () -> Unit) {
        if (s.canEdit) viewModelScope.launch { block() }
    }
}
