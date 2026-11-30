package com.capybanana.tripbunch.feature.auth.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.feature.auth.common.AuthFailure
import com.capybanana.tripbunch.user.domain.SignInWithGoogleUseCase
import com.capybanana.tripbunch.user.domain.UpgradeGuestUseCase
import com.capybanana.tripbunch.user.domain.model.ExistingAccount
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
    private val signInWithGoogle: SignInWithGoogleUseCase,
    private val upgradeGuest: UpgradeGuestUseCase,
    connectivity: Flow<Boolean>,
) : ViewModel() {

    private val _state = MutableStateFlow(SignInUiState(isUpgrade = isUpgrade))
    val state: StateFlow<SignInUiState> = _state.asStateFlow()

    private val _effects = Channel<SignInUiEffect>(Channel.BUFFERED)
    val effects: Flow<SignInUiEffect> = _effects.receiveAsFlow()

    /** Kept for "Chuyển dữ liệu": the upgrade is re-sent with the same token (SRS-SCR-002-FR-05). */
    private var pendingIdToken: String? = null

    init {
        viewModelScope.launch { connectivity.collect { online -> _state.update { it.copy(isOnline = online) } } }
    }

    fun onIntent(intent: SignInIntent) {
        when (intent) {
            SignInIntent.GoogleClicked -> {
                val s = _state.value
                if (!s.isOnline || s.isAuthenticating) return
                _state.update { it.copy(isAuthenticating = true) }
                _effects.trySend(SignInUiEffect.RequestGoogleToken)
            }
            is SignInIntent.GoogleTokenReceived -> {
                val token = intent.idToken
                if (token == null) {
                    // User dismissed the Google sheet: back to choosing, no error, no request (FR-10).
                    _state.update { it.copy(isAuthenticating = false) }
                } else {
                    authenticate(token, transfer = false)
                }
            }
            SignInIntent.GoogleFailed -> {
                _state.update { it.copy(isAuthenticating = false) }
                _effects.trySend(SignInUiEffect.ShowError(if (_state.value.isUpgrade) SignInStage.Upgrade else SignInStage.SignIn, AuthFailure.GOOGLE))
            }
            SignInIntent.ConfirmTransfer -> pendingIdToken?.let { token ->
                _state.update { it.copy(transferTarget = null, isAuthenticating = true) }
                authenticate(token, transfer = true)
            }
            SignInIntent.CancelTransfer -> {
                pendingIdToken = null
                _state.update { it.copy(transferTarget = null, isAuthenticating = false) }
            }
        }
    }

    private fun authenticate(idToken: String, transfer: Boolean) {
        val upgrade = _state.value.isUpgrade
        val stage = when {
            transfer -> SignInStage.Transfer
            upgrade -> SignInStage.Upgrade
            else -> SignInStage.SignIn
        }
        viewModelScope.launch {
            try {
                if (upgrade) upgradeGuest(idToken, transfer) else signInWithGoogle(idToken)
                pendingIdToken = null
                _effects.send(SignInUiEffect.Done)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                if (e.code == ErrorCode.IDENTITY_IN_USE && upgrade && !transfer) {
                    pendingIdToken = idToken
                    val account = ExistingAccount(e.details["display_name"].orEmpty(), e.details["email"].orEmpty())
                    _state.update { it.copy(transferTarget = account) }
                } else {
                    _effects.send(SignInUiEffect.ShowError(stage, AuthFailure.of(e.code)))
                }
            } catch (e: Exception) {
                _effects.send(SignInUiEffect.ShowError(stage, AuthFailure.SERVER))
            } finally {
                _state.update { it.copy(isAuthenticating = false) }
            }
        }
    }
}
