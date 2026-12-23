package com.capybanana.tripbunch.feature.members.scan

import com.capybanana.tripbunch.trip.domain.InviteLinkParser
import com.capybanana.tripbunch.designsystem.text.UiText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.designsystem.R
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** SCR-031 scan: parsing and toasts only; frames and images never leave the device (FR-11). */
internal class ScanViewModel(private val inviteLinks: InviteLinkParser, private val connectivity: Flow<Boolean>) : ViewModel() {

    private val mutableState = MutableStateFlow(ScanUiState())
    val state: StateFlow<ScanUiState> = mutableState.asStateFlow()
    private val effectChannel = Channel<ScanUiEffect>(Channel.BUFFERED)
    val effects: Flow<ScanUiEffect> = effectChannel.receiveAsFlow()

    private var lastRead: Pair<String, Long>? = null
    private var opened = false

    init {
        viewModelScope.launch { connectivity.collect { online -> mutableState.update { it.copy(isOnline = online) } } }
    }

    fun onIntent(intent: ScanIntent) {
        when (intent) {
            is ScanIntent.CameraChecked -> mutableState.update { it.copy(camera = intent.state) }
            ScanIntent.ToggleTorch -> mutableState.update { it.copy(torchOn = !it.torchOn) }
            is ScanIntent.CameraBound -> mutableState.update { it.copy(hasTorch = intent.hasTorch) }
            is ScanIntent.CameraBusy -> mutableState.update { it.copy(cameraBusy = intent.busy) }
            ScanIntent.TorchFailed -> {
                mutableState.update { it.copy(torchOn = false) }
                toast(R.string.jsc_err_torch)
            }
            is ScanIntent.QrRead -> onQrRead(intent.text, intent.fromImage)
        }
    }

    private fun onQrRead(content: String?, fromImage: Boolean) {
        if (content == null) {
            toast(R.string.jsc_image_no_qr)
            return
        }
        if (opened) return
        // The camera reads the same QR every frame: react to one content at most once per 3 s (FR-04).
        val now = System.currentTimeMillis()
        val last = lastRead
        if (!fromImage && last != null && last.first == content && now - last.second <= DEDUPE_MS) return
        lastRead = content to now
        val token = inviteLinks.parse(content)
        when {
            token == null -> toast(R.string.jsc_not_invite_qr)
            !mutableState.value.isOnline -> toast(R.string.jsc_offline)
            else -> {
                opened = true
                effectChannel.trySend(ScanUiEffect.OpenJoin(token))
            }
        }
    }

    private fun toast(id: Int) {
        effectChannel.trySend(ScanUiEffect.Toast(UiText(id)))
    }

    private companion object {
        const val DEDUPE_MS = 3_000L
    }
}
