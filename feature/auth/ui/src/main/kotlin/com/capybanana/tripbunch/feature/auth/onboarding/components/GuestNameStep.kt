package com.capybanana.tripbunch.feature.auth.onboarding.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ErrorBox
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.TripBanner
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.auth.onboarding.OnboardingIntent
import com.capybanana.tripbunch.feature.auth.onboarding.OnboardingUiState
import com.capybanana.tripbunch.user.domain.model.DisplayNameRules

/** Guest step: name (1–50), guest note, E3 box above the button, E2 note when offline. */
@Composable
internal fun GuestNameStep(state: OnboardingUiState, onIntent: (OnboardingIntent) -> Unit) {
    Column(Modifier.fillMaxSize().imePadding()) {
        TripTopBar("", { onIntent(OnboardingIntent.BackClicked) }, containerColor = Color.Transparent)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.lg, top = TripTheme.spacing.xs, bottom = TripTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
        ) {
            Text(
                stringResource(R.string.onb_guest_title),
                style = TripTheme.typography.headlineMedium,
                color = TripTheme.colors.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            TripTextField(
                value = state.displayName,
                onValueChange = { onIntent(OnboardingIntent.NameChanged(it.take(DisplayNameRules.MAX_LENGTH + 1))) },
                label = stringResource(R.string.onb_display_name_label),
                placeholder = stringResource(R.string.onb_display_name_hint),
                counter = "${state.displayName.trim().length} / ${DisplayNameRules.MAX_LENGTH}",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onIntent(OnboardingIntent.ContinueClicked) }),
                modifier = Modifier.padding(top = TripTheme.spacing.md),
            )
            TripBanner(stringResource(R.string.onb_guest_note))
        }
        FooterBar {
            state.failure?.let { ErrorBox(stringResource(R.string.onb_err_guest_title), stringResource(it.guestReason), icon = TripIcons.WifiOff) }
            if (!state.isOnline) OfflineNote(stringResource(R.string.onb_error_offline))
            TripButton(
                text = stringResource(if (state.failure != null) R.string.onb_retry else R.string.onb_continue),
                onClick = { onIntent(OnboardingIntent.ContinueClicked) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canContinue,
                loading = state.isSubmitting,
            )
        }
    }
}

@TripPreviews
@Composable
private fun GuestNameStepPreview() = TripPreview { GuestNameStep(OnboardingPreviewData.guestError, {}) }
