package com.capybanana.tripbunch.feature.chat.conversation

import com.capybanana.tripbunch.chat.domain.ChatRules
import com.capybanana.tripbunch.chat.domain.model.ChatMessage
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId

internal data class ChatUiState(
    /** Room answered at least once (until then an empty list means "not known yet"). */
    val cacheLoaded: Boolean = false,
    val messages: List<ChatMessage> = emptyList(),
    val isLoadingFirst: Boolean = true,
    /** First page failed; shown as E7 only while nothing is cached. */
    val firstLoadError: ErrorCode? = null,
    /** Cursor of the next older page; null = nothing older (or the first page never loaded). */
    val olderCursor: String? = null,
    val isLoadingOlder: Boolean = false,
    val loadOlderFailed: Boolean = false,
    val myMemberId: MemberId? = null,
    /** Active members, unclaimed placeholders excluded; Owner first (header, FR-18). */
    val memberCount: Int = 0,
    val memberPreview: List<Pair<String, String>> = emptyList(),
    val isOnline: Boolean = true,
    val draft: String = "",
) {
    val isLoading: Boolean get() = messages.isEmpty() && (!cacheLoaded || (isLoadingFirst && firstLoadError == null))
    val showError: Boolean get() = messages.isEmpty() && cacheLoaded && firstLoadError != null
    val isEmpty: Boolean get() = messages.isEmpty() && cacheLoaded && !isLoadingFirst && firstLoadError == null
    val canSend: Boolean get() = myMemberId != null && ChatRules.isSendable(draft)
}

internal sealed interface ChatIntent {
    data object Close : ChatIntent
    data object OpenMembers : ChatIntent
    data class DraftChanged(val text: String) : ChatIntent
    data object Send : ChatIntent
    data object Retry : ChatIntent
    data object LoadOlder : ChatIntent
    data object RetryOlder : ChatIntent
    data object OpenRejected : ChatIntent
}

internal sealed interface ChatUiEffect {
    data object Close : ChatUiEffect
    data object ClosedByOwner : ChatUiEffect
    data object OpenMembers : ChatUiEffect
    data object OpenSyncStatus : ChatUiEffect
    data object SendFailed : ChatUiEffect
}
