package com.capybanana.tripbunch.feature.auth.signin.components

import com.capybanana.tripbunch.feature.auth.common.AuthFailure
import com.capybanana.tripbunch.feature.auth.signin.SignInStage
import com.capybanana.tripbunch.feature.auth.signin.SignInUiState
import com.capybanana.tripbunch.user.domain.model.ExistingAccount

internal object SignInPreviewData {
    val account = ExistingAccount("Minh", "minh@gmail.com")
    val signIn = SignInUiState()
    val error = SignInUiState(failure = AuthFailure.GOOGLE)
    val transfer = SignInUiState(isUpgrade = true, transferTarget = account, failedStage = SignInStage.Upgrade)
}
