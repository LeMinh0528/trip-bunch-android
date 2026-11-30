package com.capybanana.tripbunch.feature.settings.editprofile

import com.capybanana.tripbunch.feature.settings.navigation.SettingsDeps
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.text.e3Res
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.DiscardDialog
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.GoogleSignInButton
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripScaffold
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.user.domain.model.DisplayNameRules

@Composable
internal fun EditProfileRoute(deps: SettingsDeps, onSaved: () -> Unit, onClose: () -> Unit, onUpgrade: () -> Unit) {
    val viewModel = viewModel { EditProfileViewModel(deps.userRepository, deps.updateDisplayName, deps.connectivity) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                // Drop the keyboard before leaving, or it stays over Cài đặt (and its "Đã lưu" snackbar).
                EditProfileUiEffect.Saved -> {
                    focus.clearFocus()
                    onSaved()
                }
                EditProfileUiEffect.Closed -> {
                    focus.clearFocus()
                    onClose()
                }
                EditProfileUiEffect.OpenUpgrade -> onUpgrade()
                is EditProfileUiEffect.SaveFailed -> {
                    val message = context.getString((effect.code ?: ErrorCode.SERVER).e3Res(), context.getString(R.string.prf_err_save))
                    if (snackbar.showActionMessage(message, context.getString(R.string.action_retry))) viewModel.onIntent(EditProfileIntent.Save)
                }
            }
        }
    }
    EditProfileScreen(state, viewModel::onIntent, snackbar)
}

/** Full screen from the profile card (wireframe 02 "SCR-024 · Sửa hồ sơ"): × / Back ask first when the name changed. */
@Composable
internal fun EditProfileScreen(
    state: EditProfileUiState,
    onIntent: (EditProfileIntent) -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    BackHandler { onIntent(EditProfileIntent.Close) }
    TripScaffold(
        modifier = Modifier.imePadding(),
        topBar = { TripTopBar(stringResource(R.string.prf_edit_title), { onIntent(EditProfileIntent.Close) }, navigation = TopBarNavigation.Close) },
        bottomBar = {
            if (!state.isLoading) {
                FooterBar {
                    if (!state.isOnline) OfflineNote(stringResource(R.string.prf_error_offline))
                    TripButton(
                        text = stringResource(R.string.action_save),
                        onClick = { onIntent(EditProfileIntent.Save) },
                        enabled = state.canSave,
                        loading = state.isSaving,
                        size = TripButtonSize.Medium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        snackbarHost = { TripSnackbarHost(snackbar) },
    ) { padding ->
        if (state.isLoading) {
            LoadingState(Modifier.padding(padding))
        } else {
            EditProfileBody(state, onIntent, Modifier.padding(padding))
        }
    }
    if (state.showDiscard) {
        DiscardDialog(
            title = stringResource(R.string.form_discard_title_edit),
            onKeepEditing = { onIntent(EditProfileIntent.KeepEditing) },
            onDiscard = { onIntent(EditProfileIntent.Discard) },
        )
    }
}

@Composable
private fun EditProfileBody(state: EditProfileUiState, onIntent: (EditProfileIntent) -> Unit, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        // Profile hero: big letter avatar following the name being typed (FR-USER-16).
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            // Wireframe `.profile-hero .av`: 4dp white ring + card shadow.
            MemberAvatar(
                state.name.ifBlank { state.savedName },
                colorKey = state.savedName,
                size = AvatarSize.Hero,
                modifier = Modifier
                    .tripShadow(TripTheme.elevation.card, CircleShape)
                    .border(4.dp, TripTheme.colors.surfaceContainerLowest, CircleShape),
            )
            Text(
                stringResource(R.string.prf_avatar_hint),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        val error = when {
            state.name.isBlank() -> stringResource(R.string.prf_error_name_empty)
            state.trimmedLength > DisplayNameRules.MAX_LENGTH -> stringResource(R.string.mem_error_name_too_long)
            else -> null
        }
        TripTextField(
            value = state.name,
            onValueChange = { onIntent(EditProfileIntent.NameChanged(it)) },
            label = stringResource(R.string.prf_display_name),
            error = error,
            helper = stringResource(R.string.prf_display_name_hint),
            counter = "${state.trimmedLength} / ${DisplayNameRules.MAX_LENGTH}",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )
        if (state.isGuest) {
            GoogleSignInButton(stringResource(R.string.prf_guest_sign_in_google), { onIntent(EditProfileIntent.SignIn) }, Modifier.fillMaxWidth())
        } else {
            SectionHeader(stringResource(R.string.prf_account_block))
            GroupedSection {
                val locked = stringResource(R.string.prf_account_locked_a11y)
                ListRow(
                    title = stringResource(R.string.prf_account_method, GOOGLE),
                    subtitle = state.email,
                    leading = {
                        Icon(painterResource(R.drawable.ic_google_logo), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(LOGO))
                    },
                    trailing = {
                        Icon(
                            TripIcons.Lock,
                            contentDescription = null,
                            tint = TripTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp).semantics { contentDescription = locked },
                        )
                    },
                )
            }
        }
    }
}

/** Provider name is a brand, not translated. */
private const val GOOGLE = "Google"
private val LOGO = 20.dp

@TripPreviews
@Composable
private fun EditProfilePreview() = TripPreview {
    EditProfileScreen(EditProfileUiState(isLoading = false, savedName = "Minh", name = "Minh", email = "minh@gmail.com"), {})
}

@TripPreviews
@Composable
private fun EditProfileGuestOfflinePreview() = TripPreview {
    EditProfileScreen(EditProfileUiState(isLoading = false, savedName = "Minh", name = "Minh Lê", isGuest = true, isOnline = false), {})
}
