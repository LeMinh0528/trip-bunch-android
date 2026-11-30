package com.capybanana.tripbunch.feature.members.join

import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.designsystem.text.UiText
import com.capybanana.tripbunch.trip.domain.model.JoinPreview
import com.capybanana.tripbunch.trip.domain.model.MyJoinRequest

/** SCR-016 phases. */
internal enum class JoinPhase {
    LOADING,

    /** Choose a placeholder or type a new name. */
    CHOOSE,

    /** Request sent, waiting for the Owner (3 steps). */
    PENDING,

    /** Latest request was rejected: "Gửi lại". */
    REJECTED,

    /** 410 / 404 / malformed token: no trip card, no send button. */
    INVALID,

    /** Preview could not load (offline or server): E7 with retry. */
    LOAD_ERROR,
}

internal data class JoinUiState(
    val phase: JoinPhase = JoinPhase.LOADING,
    val preview: JoinPreview? = null,
    val request: MyJoinRequest? = null,
    val selected: MemberId? = null,
    val newName: String = "",
    val nameError: UiText? = null,
    val isSending: Boolean = false,
    val isOnline: Boolean = true,
    val loadError: UiText? = null,
) {
    val canSend: Boolean
        get() = isOnline && !isSending && nameError == null && (selected != null || newName.isNotBlank())
}

internal sealed interface JoinIntent {
    data object Retry : JoinIntent
    data object Refresh : JoinIntent
    data class Select(val memberId: MemberId) : JoinIntent
    data class NewNameChanged(val name: String) : JoinIntent
    data object Send : JoinIntent
    data object Cancel : JoinIntent
    data object Resend : JoinIntent
}

internal sealed interface JoinUiEffect {
    data class Joined(val tripId: String) : JoinUiEffect
    data class Snackbar(val message: UiText, val retry: JoinIntent? = null) : JoinUiEffect

    /** E4 rule snackbar: the chosen placeholder [name] was just claimed by someone else; the list is reloaded. */
    data class PlaceholderTaken(val name: String) : JoinUiEffect
}
