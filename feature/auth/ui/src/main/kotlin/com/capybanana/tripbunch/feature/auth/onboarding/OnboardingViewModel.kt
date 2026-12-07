package com.capybanana.tripbunch.feature.auth.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.feature.auth.common.AuthFailure
import com.capybanana.tripbunch.user.domain.SignInAsGuestUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * SCR-001: the welcome carousel ([guestOnly] = false, shown once per install) or the guest name step pushed from
 * SCR-002 ([guestOnly] = true). Sign-in itself lives only on SCR-002 (2026-12-07).
 */
internal class OnboardingViewModel(
    private val inviteToken: String?,
    private val guestOnly: Boolean,
    private val signInAsGuest: SignInAsGuestUseCase,
    private val markOnboardingSeen: () -> Unit,
    connectivity: Flow<Boolean>,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState(step = if (guestOnly) OnboardingStep.GuestName else OnboardingStep.Welcome))
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    private val _effects = Channel<OnboardingUiEffect>(Channel.BUFFERED)
    val effects: Flow<OnboardingUiEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch { connectivity.collect { online -> _state.update { it.copy(isOnline = online) } } }
    }

    fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.PageChanged -> _state.update { it.copy(page = intent.page.coerceIn(0, PAGE_COUNT - 1)) }
            OnboardingIntent.NextClicked -> _state.update { it.copy(page = (it.page + 1).coerceAtMost(PAGE_COUNT - 1)) }
            OnboardingIntent.SkipClicked -> _state.update { it.copy(page = PAGE_COUNT - 1) }
            OnboardingIntent.GetStartedClicked -> {
                markOnboardingSeen()
                _effects.trySend(OnboardingUiEffect.Finished)
            }
            OnboardingIntent.BackClicked -> _effects.trySend(OnboardingUiEffect.Back)
            is OnboardingIntent.NameChanged -> _state.update { it.copy(displayName = intent.value) }
            OnboardingIntent.ContinueClicked -> startGuest()
        }
    }

    private fun startGuest() {
        if (!_state.value.canContinue) return
        _state.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            try {
                signInAsGuest(_state.value.displayName)
                _effects.send(OnboardingUiEffect.Authenticated(inviteToken))
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                // Name is kept; nothing is written on failure (SRS-SCR-001-FR-10).
                _effects.send(OnboardingUiEffect.GuestFailed(AuthFailure.of(e.code)))
            } catch (e: Exception) {
                _effects.send(OnboardingUiEffect.GuestFailed(AuthFailure.SERVER))
            } finally {
                _state.update { it.copy(isSubmitting = false) }
            }
        }
    }
}
