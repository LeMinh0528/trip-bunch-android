package com.capybanana.tripbunch.feature.members.scan

import com.capybanana.tripbunch.designsystem.text.UiText

internal enum class CameraState { CHECKING, READY, PERMISSION_DENIED, NO_CAMERA }

internal data class ScanUiState(
    val camera: CameraState = CameraState.CHECKING,
    /** Hidden when the device has no flash unit (filled by CameraX once wired). */
    val hasTorch: Boolean = false,
    val torchOn: Boolean = false,
    val isOnline: Boolean = true,
)

internal sealed interface ScanIntent {
    data class CameraChecked(val state: CameraState) : ScanIntent
    data object ToggleTorch : ScanIntent

    /** Text read from a QR, by the camera or from a picked image (null = no QR found in the image). */
    data class QrRead(val text: String?, val fromImage: Boolean) : ScanIntent
}

internal sealed interface ScanUiEffect {
    data class OpenJoin(val token: String) : ScanUiEffect
    data class Toast(val message: UiText) : ScanUiEffect
}
