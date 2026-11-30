package com.capybanana.tripbunch.feature.members.link

internal data class PasteLinkUiState(
    val input: String = "",
    /** Parsed join token (InviteLinkParser); non-null = valid, "Tiếp tục" enabled. */
    val token: String? = null,
    /** Invalid format is reported only after a paste or when the field loses focus (FR-07). */
    val showFormatError: Boolean = false,
    /** Neutral hint: the clipboard had no text (FR-13). */
    val clipboardEmpty: Boolean = false,
    /** "Cần mạng để mở lời mời" after tapping "Tiếp tục" offline (FR-08). */
    val showOffline: Boolean = false,
    val isOnline: Boolean = true,
)

internal sealed interface PasteLinkIntent {
    data class InputChanged(val text: String) : PasteLinkIntent

    /** Clipboard text, or null when it was empty / not text. */
    data class Pasted(val text: String?) : PasteLinkIntent
    data object Clear : PasteLinkIntent
    data object FocusLost : PasteLinkIntent
    data object Continue : PasteLinkIntent
}

internal sealed interface PasteLinkUiEffect {
    data class OpenJoin(val token: String) : PasteLinkUiEffect
}
