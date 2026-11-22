package com.capybanana.tripbunch.feature.members.link

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps
import com.capybanana.tripbunch.trip.domain.InviteLinkParser
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** SCR-031 link mode: parse on every change, report bad format only after paste / blur. No API call here. */
internal class PasteLinkViewModel(deps: MembersDeps) : ViewModel() {

    private val mutableState = MutableStateFlow(PasteLinkUiState())
    val state: StateFlow<PasteLinkUiState> = mutableState.asStateFlow()
    private val effectChannel = Channel<PasteLinkEffect>(Channel.BUFFERED)
    val effects: Flow<PasteLinkEffect> = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            deps.connectivity.collect { online -> mutableState.update { it.copy(isOnline = online, showOffline = it.showOffline && !online) } }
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
                if (s.isOnline) effectChannel.trySend(PasteLinkEffect.OpenJoin(token)) else mutableState.update { it.copy(showOffline = true) }
            }
        }
    }

    private fun setInput(text: String, revealError: Boolean) {
        val token = InviteLinkParser.parse(text)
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
