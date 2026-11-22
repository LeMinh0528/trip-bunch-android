package com.capybanana.tripbunch.feature.members.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.feature.members.common.text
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

/** SCR-031 scan: parsing and toasts only; frames and images never leave the device (FR-11). */
internal class ScanViewModel(deps: MembersDeps) : ViewModel() {

    private val mutableState = MutableStateFlow(ScanUiState())
    val state: StateFlow<ScanUiState> = mutableState.asStateFlow()
    private val effectChannel = Channel<ScanEffect>(Channel.BUFFERED)
    val effects: Flow<ScanEffect> = effectChannel.receiveAsFlow()

    private var lastRejected: Pair<String, Long>? = null

    init {
        viewModelScope.launch { deps.connectivity.collect { online -> mutableState.update { it.copy(isOnline = online) } } }
    }

    fun onIntent(intent: ScanIntent) {
        when (intent) {
            is ScanIntent.CameraChecked -> mutableState.update { it.copy(camera = intent.state) }
            // TODO(setup): CameraControl.enableTorch(torchOn) once CameraX is wired.
            ScanIntent.ToggleTorch -> mutableState.update { it.copy(torchOn = !it.torchOn) }
            is ScanIntent.QrRead -> onQrRead(intent.text, intent.fromImage)
        }
    }

    private fun onQrRead(content: String?, fromImage: Boolean) {
        if (content == null) {
            toast(R.string.jsc_image_no_qr)
            return
        }
        val token = InviteLinkParser.parse(content)
        when {
            token == null -> {
                // Same non-invite QR is reported at most once per 3 s while the camera keeps scanning (FR-04).
                val now = System.currentTimeMillis()
                val last = lastRejected
                if (fromImage || last == null || last.first != content || now - last.second > DEDUPE_MS) {
                    lastRejected = content to now
                    toast(R.string.jsc_not_invite_qr)
                }
            }
            !mutableState.value.isOnline -> toast(R.string.jsc_offline)
            else -> effectChannel.trySend(ScanEffect.OpenJoin(token))
        }
    }

    private fun toast(id: Int) {
        effectChannel.trySend(ScanEffect.Toast(text(id)))
    }

    private companion object {
        const val DEDUPE_MS = 3_000L
    }
}
