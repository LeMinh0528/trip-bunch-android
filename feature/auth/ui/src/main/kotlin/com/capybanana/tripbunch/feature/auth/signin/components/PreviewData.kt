package com.capybanana.tripbunch.feature.auth.signin.components

import com.capybanana.tripbunch.feature.auth.signin.SignInUiState
import com.capybanana.tripbunch.user.domain.model.ExistingAccount

internal object SignInPreviewData {
    val account = ExistingAccount("Minh", "minh@gmail.com")
    val signIn = SignInUiState()
    val transfer = SignInUiState(isUpgrade = true, transferTarget = account)
}
