package com.capybanana.tripbunch.feature.auth.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.feature.auth.common.AuthFailure
import com.capybanana.tripbunch.user.domain.SignInWithGoogleUseCase
import com.capybanana.tripbunch.user.domain.UpgradeGuestUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class SignInViewModel(
    isUpgrade: Boolean,
    hasInvite: Boolean,
    private val signInWithGoogle: SignInWithGoogleUseCase,
    private val upgradeGuest: UpgradeGuestUseCase,
    connectivity: Flow<Boolean>,
) : ViewModel() {

    private val _state = MutableStateFlow(SignInUiState(isUpgrade = isUpgrade, hasInvite = hasInvite))
    val state: StateFlow<SignInUiState> = _state.asStateFlow()

    private val _effects = Channel<SignInUiEffect>(Channel.BUFFERED)
    val effects: Flow<SignInUiEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch { connectivity.collect { online -> _state.update { it.copy(isOnline = online) } } }
    }

    fun onIntent(intent: SignInIntent) {
        when (intent) {
            SignInIntent.GoogleClicked -> {
                val s = _state.value
                if (s.isAuthenticating) return
                if (!s.isOnline) {
                    _effects.trySend(SignInUiEffect.ShowOffline)
                    return
                }
                _state.update { it.copy(isAuthenticating = true) }
                _effects.trySend(SignInUiEffect.RequestGoogleToken)
            }
            is SignInIntent.GoogleTokenReceived -> {
                val token = intent.idToken
                if (token == null) {
                    // User dismissed the Google sheet: back to choosing, no error, no request (FR-10).
                    _state.update { it.copy(isAuthenticating = false) }
                } else {
                    authenticate(token)
                }
            }
            SignInIntent.GoogleFailed -> {
                _state.update { it.copy(isAuthenticating = false) }
                _effects.trySend(SignInUiEffect.ShowError(_state.value.isUpgrade, AuthFailure.GOOGLE))
            }
            SignInIntent.TryGuestClicked -> _effects.trySend(SignInUiEffect.OpenGuest)
        }
    }

    /**
     * Also the way back after an expired session: the new session replaces the expired one; SyncEngine keeps local data
     * for the same user and wipes it for another one. 409 IDENTITY_IN_USE on upgrade is a plain error, guest kept.
     */
    private fun authenticate(idToken: String) {
        val upgrade = _state.value.isUpgrade
        viewModelScope.launch {
            try {
                if (upgrade) upgradeGuest(idToken) else signInWithGoogle(idToken)
                _effects.send(SignInUiEffect.Done)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                _effects.send(SignInUiEffect.ShowError(upgrade, AuthFailure.of(e.code)))
            } catch (e: Exception) {
                _effects.send(SignInUiEffect.ShowError(upgrade, AuthFailure.SERVER))
            } finally {
                _state.update { it.copy(isAuthenticating = false) }
            }
        }
    }
}
