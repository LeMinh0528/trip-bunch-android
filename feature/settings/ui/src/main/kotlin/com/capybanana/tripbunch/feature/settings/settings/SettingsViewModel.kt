package com.capybanana.tripbunch.feature.settings.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.feature.settings.navigation.SettingsDeps
import com.capybanana.tripbunch.user.domain.model.DataExport
import com.capybanana.tripbunch.user.domain.model.DisplayNameRules
import com.capybanana.tripbunch.user.domain.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class Observed(
    val profile: UserProfile?,
    val theme: ThemePreference,
    val export: DataExport,
    val pending: Int,
    val online: Boolean,
)

internal class SettingsViewModel(private val deps: SettingsDeps) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingsUiState(appVersion = deps.appVersion, buildNumber = deps.buildNumber, supportEmail = deps.supportEmail),
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private val _effects = Channel<SettingsUiEffect>(Channel.BUFFERED)
    val effects: Flow<SettingsUiEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(
                deps.userRepository.observeCurrentUser(),
                deps.preferences.theme,
                deps.userRepository.observeDataExport(),
                deps.syncRepository.totalUnsynced,
                deps.connectivity,
            ) { profile, theme, export, pending, online -> Observed(profile, theme, export, pending, online) }
                .collect { o ->
                    _state.update {
                        it.copy(isLoading = false, profile = o.profile, theme = o.theme, export = o.export, pendingChanges = o.pending, isOnline = o.online)
                    }
                }
        }
    }

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.EditNameClicked -> open(SettingsOverlay.EditName(_state.value.profile?.displayName.orEmpty()))
            is SettingsIntent.NameChanged -> open(SettingsOverlay.EditName(intent.text))
            SettingsIntent.SaveNameClicked -> saveName()
            SettingsIntent.LanguageClicked -> open(SettingsOverlay.Language)
            is SettingsIntent.LanguageSelected -> changeLanguage(intent.tag)
            SettingsIntent.CurrencyClicked -> open(SettingsOverlay.Currency)
            is SettingsIntent.CurrencySelected -> {
                open(null)
                launchWrite(R.string.prf_err_save, intent) { deps.updateDefaultCurrency(CurrencyCode(intent.code)) }
            }
            is SettingsIntent.ThemeSelected -> viewModelScope.launch { deps.setTheme(intent.theme) }
            SettingsIntent.ExportClicked -> launchWrite(R.string.prf_err_export, intent) { deps.requestDataExport() }
            SettingsIntent.DownloadExportClicked -> (_state.value.export as? DataExport.Ready)?.let {
                // ponytail: opens the signed URL in the browser; download into app storage when export files need it.
                _effects.trySend(SettingsUiEffect.OpenUrl(it.url))
            }
            SettingsIntent.LogoutClicked -> open(SettingsOverlay.Logout)
            is SettingsIntent.LogoutConfirmed -> {
                open(null)
                launchWrite(R.string.prf_err_logout, intent, signsOut = true) { deps.logout(intent.allDevices) }
            }
            SettingsIntent.DeleteClicked -> open(if (_state.value.isGuest) SettingsOverlay.DeleteGuestData else SettingsOverlay.DeleteAccount)
            SettingsIntent.DeleteConfirmed -> {
                val guest = _state.value.isGuest
                open(null)
                if (guest) {
                    launchWrite(R.string.prf_err_delete_guest, intent, signsOut = true) { deps.deleteAccount(null) }
                } else {
                    _effects.trySend(SettingsUiEffect.RequestReauth)
                }
            }
            is SettingsIntent.ReauthTokenReceived -> intent.idToken?.let { deleteAccount(it) } // null = sheet dismissed (AC-16)
            SettingsIntent.UpgradeClicked -> _effects.trySend(SettingsUiEffect.OpenUpgrade)
            SettingsIntent.ContactSupportClicked -> _effects.trySend(
                SettingsUiEffect.ContactSupport(deps.supportEmail, _state.value.profile?.id?.value.orEmpty()),
            )
            SettingsIntent.DismissOverlay -> open(null)
        }
    }

    private fun open(overlay: SettingsOverlay?) = _state.update { it.copy(overlay = overlay) }

    private fun saveName() {
        val text = (_state.value.overlay as? SettingsOverlay.EditName)?.text ?: return
        if (DisplayNameRules.normalize(text) == null || !_state.value.isOnline) return
        open(null)
        // Retry re-opens the sheet with the typed name kept (E3: never lose input).
        launchWrite(R.string.prf_err_save, SettingsIntent.NameChanged(text)) { deps.updateDisplayName(text) }
    }

    /** Applied to the UI immediately (per-app language), then saved to `user.locale` (SRS-SCR-024-FR-03). */
    private fun changeLanguage(tag: String) {
        open(null)
        _effects.trySend(SettingsUiEffect.LanguageChanged(tag))
        launchWrite(R.string.prf_err_save, retry = SettingsIntent.LanguageSelected(tag)) { deps.updateLanguage(tag) }
    }

    private fun deleteAccount(idToken: String) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            try {
                deps.deleteAccount(idToken)
                _effects.send(SettingsUiEffect.SignedOut)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                when (e.code) {
                    ErrorCode.UNAUTHENTICATED, ErrorCode.FORBIDDEN_ROLE, ErrorCode.VALIDATION_FAILED -> open(SettingsOverlay.ReauthFailed)
                    else -> _effects.send(SettingsUiEffect.ShowError(R.string.prf_err_delete, e.code, SettingsIntent.DeleteConfirmed))
                }
            } catch (e: Exception) {
                _effects.send(SettingsUiEffect.ShowError(R.string.prf_err_delete, null, SettingsIntent.DeleteConfirmed))
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }
    }

    /** One online write: busy flag, E3 snackbar on failure (state kept), SignedOut effect when it ends the session. */
    private fun launchWrite(what: Int, retry: SettingsIntent?, signsOut: Boolean = false, block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            try {
                block()
                if (signsOut) _effects.send(SettingsUiEffect.SignedOut)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                _effects.send(SettingsUiEffect.ShowError(what, e.code, retry))
            } catch (e: Exception) {
                _effects.send(SettingsUiEffect.ShowError(what, null, retry))
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }
    }
}
