package com.capybanana.tripbunch.feature.settings.editprofile

import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.user.domain.model.DisplayNameRules

internal data class EditProfileUiState(
    val isLoading: Boolean = true,
    val savedName: String = "",
    val name: String = "",
    val isGuest: Boolean = false,
    val email: String? = null,
    val isOnline: Boolean = true,
    val isSaving: Boolean = false,
    val showDiscard: Boolean = false,
) {
    val trimmedLength: Int get() = name.trim().length
    val isDirty: Boolean get() = name.trim() != savedName
    val canSave: Boolean get() = isDirty && DisplayNameRules.normalize(name) != null && isOnline && !isSaving
}

internal sealed interface EditProfileIntent {
    data class NameChanged(val text: String) : EditProfileIntent
    data object Save : EditProfileIntent
    data object Close : EditProfileIntent
    data object KeepEditing : EditProfileIntent
    data object Discard : EditProfileIntent
    data object SignIn : EditProfileIntent
}

internal sealed interface EditProfileEffect {
    data object Saved : EditProfileEffect
    data object Closed : EditProfileEffect
    data object OpenUpgrade : EditProfileEffect
    data class SaveFailed(val code: ErrorCode?) : EditProfileEffect
}
