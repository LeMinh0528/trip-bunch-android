package com.capybanana.tripbunch.feature.settings.editprofile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.user.domain.UpdateDisplayNameUseCase
import com.capybanana.tripbunch.user.domain.UserRepository
import com.capybanana.tripbunch.user.domain.model.DisplayNameRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** SCR-024 "Sửa hồ sơ" (FR-18, FR-20): display name only; saving is online-only (`PATCH /v1/me`). */
internal class EditProfileViewModel(
    userRepository: UserRepository,
    private val updateDisplayName: UpdateDisplayNameUseCase,
    connectivity: Flow<Boolean>,
) : ViewModel() {
    private val _state = MutableStateFlow(EditProfileUiState())
    val state: StateFlow<EditProfileUiState> = _state.asStateFlow()
    private val _effects = Channel<EditProfileEffect>(Channel.BUFFERED)
    val effects: Flow<EditProfileEffect> = _effects.receiveAsFlow()

    init {
        connectivity.onEach { online -> _state.update { it.copy(isOnline = online) } }.launchIn(viewModelScope)
        viewModelScope.launch {
            val profile = userRepository.observeCurrentUser().first()
            _state.update {
                it.copy(
                    isLoading = false,
                    savedName = profile?.displayName.orEmpty(),
                    name = profile?.displayName.orEmpty(),
                    isGuest = profile?.isGuest == true,
                    email = profile?.email,
                )
            }
        }
    }

    fun onIntent(intent: EditProfileIntent) {
        when (intent) {
            // One over the limit so the "Tên tối đa 50 ký tự" error can show.
            is EditProfileIntent.NameChanged -> _state.update { it.copy(name = intent.text.take(DisplayNameRules.MAX_LENGTH + 1)) }
            EditProfileIntent.Save -> save()
            EditProfileIntent.Close -> if (_state.value.isDirty) _state.update { it.copy(showDiscard = true) } else send(EditProfileEffect.Closed)
            EditProfileIntent.KeepEditing -> _state.update { it.copy(showDiscard = false) }
            EditProfileIntent.Discard -> {
                _state.update { it.copy(showDiscard = false) }
                send(EditProfileEffect.Closed)
            }
            EditProfileIntent.SignIn -> send(EditProfileEffect.OpenUpgrade)
        }
    }

    private fun save() {
        val s = _state.value
        if (!s.canSave) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                updateDisplayName(s.name)
                _effects.send(EditProfileEffect.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppException) {
                _effects.send(EditProfileEffect.SaveFailed(e.code))
            } catch (e: Exception) {
                _effects.send(EditProfileEffect.SaveFailed(null))
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun send(effect: EditProfileEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
