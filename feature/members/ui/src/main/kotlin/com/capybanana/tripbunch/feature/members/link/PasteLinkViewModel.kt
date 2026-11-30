package com.capybanana.tripbunch.feature.members.link

import com.capybanana.tripbunch.trip.domain.InviteLinkParser
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** SCR-031 link mode: parse on every change, report bad format only after paste / blur. No API call here. */
internal class PasteLinkViewModel(private val inviteLinks: InviteLinkParser, private val connectivity: Flow<Boolean>) : ViewModel() {

    private val mutableState = MutableStateFlow(PasteLinkUiState())
    val state: StateFlow<PasteLinkUiState> = mutableState.asStateFlow()
    private val effectChannel = Channel<PasteLinkUiEffect>(Channel.BUFFERED)
    val effects: Flow<PasteLinkUiEffect> = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            connectivity.collect { online -> mutableState.update { it.copy(isOnline = online, showOffline = it.showOffline && !online) } }
        }
    }

    fun onIntent(intent: PasteLinkIntent) {
        when (intent) {
            is PasteLinkIntent.InputChanged -> setInput(intent.text, revealError = false)
            is PasteLinkIntent.Pasted ->
                if (intent.text.isNullOrBlank()) {
                    mutableState.update { it.copy(clipboardEmpty = true) }
                } else {
                    setInput(intent.text.trim(), revealError = true)
                }
            PasteLinkIntent.Clear -> mutableState.update { PasteLinkUiState(isOnline = it.isOnline) }
            PasteLinkIntent.FocusLost -> mutableState.update { it.copy(showFormatError = it.input.isNotBlank() && it.token == null) }
            PasteLinkIntent.Continue -> {
                val s = mutableState.value
                val token = s.token ?: return
                if (s.isOnline) effectChannel.trySend(PasteLinkUiEffect.OpenJoin(token)) else mutableState.update { it.copy(showOffline = true) }
            }
        }
    }

    private fun setInput(text: String, revealError: Boolean) {
        val token = inviteLinks.parse(text)
        mutableState.update {
            it.copy(
                input = text,
                token = token,
                clipboardEmpty = false,
                showOffline = false,
                // Editing hides the error; it comes back on paste or blur.
                showFormatError = revealError && text.isNotBlank() && token == null,
            )
        }
    }
}
