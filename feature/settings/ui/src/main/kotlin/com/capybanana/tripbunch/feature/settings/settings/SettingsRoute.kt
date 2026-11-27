package com.capybanana.tripbunch.feature.settings.settings

import androidx.compose.foundation.layout.padding
import com.capybanana.tripbunch.designsystem.component.navBarClearance
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.settings.settings.components.GoogleReauth

/** SCR-024 entry. Platform work (mail app, clipboard, browser, Google re-auth) happens here, not in the ViewModel. */
@Composable
internal fun SettingsRoute(
    viewModel: SettingsViewModel,
    onUpgradeAccount: () -> Unit,
    onSignedOut: () -> Unit,
    onLanguageChanged: (String) -> Unit,
    onEditProfile: () -> Unit,
    profileSaved: Boolean,
    onProfileSavedShown: () -> Unit,
) {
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
                    val reason = when (effect.code) {
                        ErrorCode.NETWORK -> R.string.err_e3_network
                        ErrorCode.RATE_LIMITED -> R.string.err_e3_rate_limited
                        else -> R.string.err_e3_server
                    }
                    val message = context.getString(reason, context.getString(effect.what))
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
