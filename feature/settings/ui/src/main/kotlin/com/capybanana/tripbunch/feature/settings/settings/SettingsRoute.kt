package com.capybanana.tripbunch.feature.settings.settings

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.SignOutButton
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.navBarClearance
import com.capybanana.tripbunch.designsystem.component.rootHeaderBackground
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.text.e3Res
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.settings.navigation.SettingsDeps
import com.capybanana.tripbunch.feature.settings.settings.components.AccountSection
import com.capybanana.tripbunch.feature.settings.settings.components.GeneralSection
import com.capybanana.tripbunch.feature.settings.settings.components.GoogleReauth
import com.capybanana.tripbunch.feature.settings.settings.components.GuestSignInCard
import com.capybanana.tripbunch.feature.settings.settings.components.ProfileHeader
import com.capybanana.tripbunch.feature.settings.settings.components.SettingsOverlays
import com.capybanana.tripbunch.feature.settings.settings.components.SettingsPreviewData
import com.capybanana.tripbunch.feature.settings.settings.components.SupportSection

/** SCR-024 entry. Platform work (mail app, clipboard, browser, Google re-auth) happens here, not in the ViewModel. */
@Composable
internal fun SettingsRoute(
    deps: SettingsDeps,
    onUpgradeAccount: () -> Unit,
    onSignedOut: () -> Unit,
    onLanguageChanged: (String) -> Unit,
    onEditProfile: () -> Unit,
    profileSaved: Boolean,
    onProfileSavedShown: () -> Unit,
) {
    val viewModel = viewModel {
        SettingsViewModel(
            userRepository = deps.userRepository,
            preferences = deps.preferences,
            syncRepository = deps.syncRepository,
            updateLanguage = deps.updateLanguage,
            updateDefaultCurrency = deps.updateDefaultCurrency,
            setTheme = deps.setTheme,
            logout = deps.logout,
            deleteAccount = deps.deleteAccount,
            requestDataExport = deps.requestDataExport,
            connectivity = deps.connectivity,
            appVersion = deps.appVersion,
            buildNumber = deps.buildNumber,
            supportEmail = deps.supportEmail,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    // "Đã lưu" after returning from Sửa hồ sơ (FR-18).
    LaunchedEffect(profileSaved) {
        if (profileSaved) {
            // Reset only after showing: resetting first would change the key and cancel this effect.
            snackbar.showActionMessage(context.getString(R.string.prf_saved))
            onProfileSavedShown()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SettingsUiEffect.OpenUpgrade -> onUpgradeAccount()
                SettingsUiEffect.OpenEditProfile -> onEditProfile()
                SettingsUiEffect.SignedOut -> onSignedOut()
                is SettingsUiEffect.LanguageChanged -> onLanguageChanged(effect.tag)
                is SettingsUiEffect.OpenUrl -> if (!startView(context, effect.url)) {
                    snackbar.showActionMessage(context.getString(R.string.err_e3_server, context.getString(R.string.prf_err_download)))
                }
                is SettingsUiEffect.ContactSupport -> if (!sendSupportMail(context, effect, state.appVersion, state.buildNumber)) {
                    copyToClipboard(context, effect.email)
                    snackbar.showActionMessage(context.getString(R.string.prf_support_email_copied))
                }
                SettingsUiEffect.RequestReauth ->
                    viewModel.onIntent(SettingsIntent.ReauthTokenReceived(GoogleReauth.requestIdToken(context)))
                is SettingsUiEffect.ShowError -> {
                    val message = context.getString((effect.code ?: ErrorCode.SERVER).e3Res(), context.getString(effect.what))
                    val retry = effect.retry
                    if (snackbar.showActionMessage(message, retry?.let { context.getString(R.string.action_retry) }) && retry != null) {
                        viewModel.onIntent(retry)
                    }
                }
            }
        }
    }
    Box(Modifier.fillMaxSize().background(TripTheme.colors.contentTray)) {
        SettingsScreen(state, viewModel::onIntent)
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = navBarClearance()))
    }
}

private fun startView(context: Context, url: String): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    true
} catch (e: ActivityNotFoundException) {
    false
}

/** FR-USER-06: mail app with recipient, subject and device info pre-filled; false when no mail app. */
private fun sendSupportMail(context: Context, effect: SettingsUiEffect.ContactSupport, version: String, build: String): Boolean {
    val body = context.getString(R.string.prf_support_body, version, build, "Android ${Build.VERSION.RELEASE}", Build.MODEL, effect.userId)
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(effect.email))
        .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.prf_support_subject))
        .putExtra(Intent.EXTRA_TEXT, body)
    return try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(text, text))
}

@Composable
internal fun SettingsScreen(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    Column(Modifier.fillMaxSize().rootHeaderBackground()) {
        ProfileHeader(state.profile, { onIntent(SettingsIntent.EditProfileClicked) })
        ContentTray(Modifier.weight(1f), bottomInset = false, ground = Color.Transparent) {
            if (state.isLoading) {
                LoadingState()
                return@ContentTray
            }
            SettingsBody(state, onIntent)
        }
    }
    SettingsOverlays(state, onIntent)
}

@Composable
private fun SettingsBody(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    Column(
        // Root tab: the last row scrolls up above the floating navigation bar.
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg).padding(bottom = navBarClearance()),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        if (state.isGuest) GuestSignInCard(onUpgrade = { onIntent(SettingsIntent.UpgradeClicked) })
        GeneralSection(state, onIntent)
        AccountSection(state, onIntent)
        SupportSection(state.supportEmail, onIntent)
        // Guests have no "Đăng xuất": signing out would lose the account forever (2026-11-21).
        if (!state.isGuest) {
            SignOutButton(stringResource(R.string.prf_logout), { if (state.isOnline) onIntent(SettingsIntent.LogoutClicked) })
            if (!state.isOnline) OfflineNote(stringResource(R.string.prf_logout_need_network))
        }
        Text(
            stringResource(R.string.prf_app_version, state.appVersion, state.buildNumber),
            style = TripTheme.typography.bodySmall,
            color = TripTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = TripTheme.spacing.sm),
        )
    }
}

@TripPreviews
@Composable
private fun SettingsContentPreview() = TripPreview { SettingsScreen(SettingsPreviewData.content, {}) }

@TripPreviews
@Composable
private fun SettingsGuestPreview() = TripPreview { SettingsScreen(SettingsPreviewData.guestContent, {}) }

@TripPreviews
@Composable
private fun SettingsOfflinePreview() = TripPreview { SettingsScreen(SettingsPreviewData.offline, {}) }

@TripPreviews
@Composable
private fun SettingsLoadingPreview() = TripPreview { SettingsScreen(SettingsPreviewData.loading, {}) }
