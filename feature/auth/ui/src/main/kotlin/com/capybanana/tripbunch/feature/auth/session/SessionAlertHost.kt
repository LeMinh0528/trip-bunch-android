package com.capybanana.tripbunch.feature.auth.session

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.user.domain.SessionAlert
import com.capybanana.tripbunch.user.domain.UserRepository

/**
 * Dialog over every screen when this device's guest was deleted by the 90-day cleanup (error-states §4.1, SRS-ERR-FR-08),
 * drawn by the root: "Đăng nhập" / "Đã hiểu" → [onGuestReset] (root goes Home, then SCR-002 upgrade when signIn).
 * An expired Google session is no dialog: the root replaces everything with plain SCR-002 (2026-12-07).
 */
@Composable
fun SessionAlertHost(userRepository: UserRepository, onGuestReset: (signIn: Boolean) -> Unit) {
    val alertFlow = remember(userRepository) { userRepository.observeSessionAlert() }
    val alert by alertFlow.collectAsStateWithLifecycle(null)
    if (alert != SessionAlert.GuestReset) return
    TripDialog(
        title = stringResource(R.string.err_guest_session_title),
        text = stringResource(R.string.err_guest_session_body),
        icon = TripIcons.Info,
        onDismiss = {},
        confirm = StateAction(stringResource(R.string.err_guest_session_cta), {
            userRepository.dismissGuestReset()
            onGuestReset(true)
        }),
        dismiss = StateAction(stringResource(R.string.action_ok), {
            userRepository.dismissGuestReset()
            onGuestReset(false)
        }),
        dismissible = false,
    )
}
