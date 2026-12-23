package com.capybanana.tripbunch.feature.members.scan

import com.capybanana.tripbunch.designsystem.text.UiText

internal enum class CameraState { CHECKING, READY, PERMISSION_DENIED, NO_CAMERA }

internal data class ScanUiState(
    val camera: CameraState = CameraState.CHECKING,
    /** Hidden when the device has no flash unit (reported by CameraX once bound). */
    val hasTorch: Boolean = false,
    val torchOn: Boolean = false,
    /** E6: another app holds the camera; the feed shows the message + "Thử lại" (SRS-SCR-031-FR-12). */
    val cameraBusy: Boolean = false,
    val isOnline: Boolean = true,
)

internal sealed interface ScanIntent {
    data class CameraChecked(val state: CameraState) : ScanIntent
    data object ToggleTorch : ScanIntent
    data class CameraBound(val hasTorch: Boolean) : ScanIntent
    data class CameraBusy(val busy: Boolean) : ScanIntent
    data object TorchFailed : ScanIntent

    /** Text read from a QR, by the camera or from a picked image (null = no QR found in the image). */
    data class QrRead(val text: String?, val fromImage: Boolean) : ScanIntent
}

internal sealed interface ScanUiEffect {
    data class OpenJoin(val token: String) : ScanUiEffect
    data class Toast(val message: UiText) : ScanUiEffect
}
