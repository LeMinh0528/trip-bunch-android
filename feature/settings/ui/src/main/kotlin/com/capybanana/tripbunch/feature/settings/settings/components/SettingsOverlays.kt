package com.capybanana.tripbunch.feature.settings.settings.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.CurrencyPickerSheet
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.component.TypeToConfirmDialog
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.feature.settings.settings.SettingsIntent
import com.capybanana.tripbunch.feature.settings.settings.SettingsOverlay
import com.capybanana.tripbunch.feature.settings.settings.SettingsUiState
import com.capybanana.tripbunch.feature.settings.settings.components.LanguageSheet
import com.capybanana.tripbunch.feature.settings.settings.components.LogoutSheet

@Composable
internal fun SettingsOverlays(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    val dismiss = { onIntent(SettingsIntent.DismissOverlay) }
    when (state.overlay) {
        SettingsOverlay.Language -> LanguageSheet(state.profile?.locale ?: "vi", { onIntent(SettingsIntent.LanguageSelected(it)) }, dismiss)
        SettingsOverlay.Currency -> CurrencyPickerSheet(
            selected = state.profile?.defaultCurrency,
            onSelect = { onIntent(SettingsIntent.CurrencySelected(it.code)) },
            frequent = state.frequentCurrencies,
            onDismiss = dismiss,
            title = stringResource(R.string.prf_default_currency),
        )
        SettingsOverlay.Logout -> LogoutSheet(state.pendingChanges, { onIntent(SettingsIntent.LogoutConfirmed(it)) }, dismiss)
        // Signed-in account: confirm, then the Google re-login is the second check (02-home); no typing.
        SettingsOverlay.DeleteAccount -> ConfirmDialog(
            title = stringResource(R.string.prf_delete_account),
            text = stringResource(R.string.prf_delete_account_body) + "\n\n" + stringResource(R.string.prf_delete_reauth),
            confirmText = stringResource(R.string.prf_delete_account),
            onConfirm = { onIntent(SettingsIntent.DeleteConfirmed) },
            onDismiss = dismiss,
            destructive = true,
            icon = TripIcons.Delete,
        )
        // Guest: type "XOÁ" (vi) / "DELETE" (en) to confirm: prf_delete_confirm_word follows the app language.
        SettingsOverlay.DeleteGuestData -> TypeToConfirmDialog(
            title = stringResource(R.string.prf_delete_guest_data),
            text = stringResource(R.string.prf_delete_guest_body),
            expected = stringResource(R.string.prf_delete_confirm_word),
            confirmText = stringResource(R.string.prf_delete_guest_data),
            onConfirm = { onIntent(SettingsIntent.DeleteConfirmed) },
            onDismiss = dismiss,
            fieldLabel = stringResource(R.string.prf_delete_type_confirm),
        )
        SettingsOverlay.ReauthFailed -> TripDialog(
            title = stringResource(R.string.prf_err_reauth_title),
            text = stringResource(R.string.prf_err_reauth_body),
            icon = TripIcons.Key,
            onDismiss = dismiss,
            confirm = StateAction(stringResource(R.string.err_session_expired_cta), { onIntent(SettingsIntent.DeleteConfirmed) }),
            dismiss = StateAction(stringResource(R.string.action_close), dismiss),
        )
        null -> Unit
    }
}
