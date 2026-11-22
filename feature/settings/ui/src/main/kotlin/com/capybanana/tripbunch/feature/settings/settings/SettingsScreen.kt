package com.capybanana.tripbunch.feature.settings.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.CurrencyPickerSheet
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.IconSegment
import com.capybanana.tripbunch.designsystem.component.IconSegmentedControl
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SettingsRow
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripDialog
import com.capybanana.tripbunch.designsystem.component.TypeToConfirmDialog
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.settings.settings.components.EditNameSheet
import com.capybanana.tripbunch.feature.settings.settings.components.LanguageSheet
import com.capybanana.tripbunch.feature.settings.settings.components.LogoutSheet
import com.capybanana.tripbunch.feature.settings.settings.components.ProfileHeader
import com.capybanana.tripbunch.feature.settings.settings.components.SettingsPreviewData
import com.capybanana.tripbunch.feature.settings.settings.components.languageLabel
import com.capybanana.tripbunch.user.domain.model.DataExport

@Composable
internal fun SettingsScreen(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ProfileHeader(state.profile, { onIntent(SettingsIntent.EditNameClicked) }, { onIntent(SettingsIntent.UpgradeClicked) })
        if (state.isLoading) {
            LoadingState()
            return@Column
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            GeneralSection(state, onIntent)
            AccountSection(state, onIntent)
            SupportSection(state.supportEmail, onIntent)
            Text(
                stringResource(R.string.prf_app_version, state.appVersion, state.buildNumber),
                style = TripTheme.typography.caption,
                color = TripTheme.colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = TripTheme.spacing.sm),
            )
        }
    }
    SettingsOverlays(state, onIntent)
}

@Composable
private fun GeneralSection(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    val profile = state.profile ?: return
    SectionHeader(stringResource(R.string.prf_section_general))
    GroupedSection {
        SettingsRow(TripIcons.Languages, stringResource(R.string.prf_language), { onIntent(SettingsIntent.LanguageClicked) },
            value = stringResource(languageLabel(profile.locale)))
        ListDivider()
        SettingsRow(TripIcons.Wallet, stringResource(R.string.prf_default_currency), { onIntent(SettingsIntent.CurrencyClicked) },
            value = profile.defaultCurrency.code, enabled = state.isOnline,
            subtitle = if (state.isOnline) null else stringResource(R.string.prf_error_offline))
    }
    // Theme is a device preference: works offline, applies at once (FR-USER-05).
    GroupedSection {
        val themes = listOf(ThemePreference.SYSTEM, ThemePreference.LIGHT, ThemePreference.DARK)
        ListRow(
            title = stringResource(R.string.prf_theme),
            leading = { IconTile(TripIcons.Appearance) },
            trailing = {
                IconSegmentedControl(
                    options = listOf(
                        IconSegment(TripIcons.Smartphone, stringResource(R.string.prf_theme_system)),
                        IconSegment(TripIcons.Sun, stringResource(R.string.prf_theme_light)),
                        IconSegment(TripIcons.Moon, stringResource(R.string.prf_theme_dark)),
                    ),
                    selectedIndex = themes.indexOf(state.theme),
                    onSelect = { onIntent(SettingsIntent.ThemeSelected(themes[it])) },
                )
            },
        )
    }
}

@Composable
private fun AccountSection(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    val online = state.isOnline && !state.isBusy
    SectionHeader(stringResource(R.string.prf_section_account))
    GroupedSection {
        val export = state.export
        SettingsRow(
            TripIcons.Download,
            stringResource(R.string.prf_export_data),
            { onIntent(SettingsIntent.ExportClicked) },
            enabled = online && export != DataExport.Processing,
            subtitle = when {
                !state.isOnline -> stringResource(R.string.prf_export_need_network)
                export == DataExport.Processing -> stringResource(R.string.prf_export_processing)
                export == DataExport.Expired -> stringResource(R.string.prf_export_expired)
                else -> null
            },
            value = if (export == DataExport.Expired) stringResource(R.string.prf_export_again) else null,
        )
        if (export is DataExport.Ready) {
            ListDivider()
            SettingsRow(TripIcons.Download, stringResource(R.string.prf_export_download), { onIntent(SettingsIntent.DownloadExportClicked) })
        }
        // Guests have no "Đăng xuất": signing out would lose the account forever (2026-11-21).
        if (!state.isGuest) {
            ListDivider()
            SettingsRow(
                TripIcons.LogOut,
                stringResource(R.string.prf_logout),
                { onIntent(SettingsIntent.LogoutClicked) },
                enabled = online,
                subtitle = if (state.isOnline) null else stringResource(R.string.prf_logout_need_network),
            )
        }
        ListDivider()
        SettingsRow(
            TripIcons.Delete,
            stringResource(if (state.isGuest) R.string.prf_delete_guest_data else R.string.prf_delete_account),
            { onIntent(SettingsIntent.DeleteClicked) },
            danger = true,
            enabled = online,
            subtitle = when {
                state.isOnline -> null
                state.isGuest -> stringResource(R.string.prf_delete_guest_need_network)
                else -> stringResource(R.string.prf_delete_need_network)
            },
        )
    }
}

@Composable
private fun SupportSection(email: String, onIntent: (SettingsIntent) -> Unit) {
    SectionHeader(stringResource(R.string.prf_section_support))
    GroupedSection {
        SettingsRow(TripIcons.Mail, stringResource(R.string.prf_contact_support), { onIntent(SettingsIntent.ContactSupportClicked) }, subtitle = email)
    }
}

@Composable
private fun SettingsOverlays(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    val dismiss = { onIntent(SettingsIntent.DismissOverlay) }
    when (val overlay = state.overlay) {
        is SettingsOverlay.EditName -> EditNameSheet(
            text = overlay.text,
            isOnline = state.isOnline,
            onTextChange = { onIntent(SettingsIntent.NameChanged(it)) },
            onSave = { onIntent(SettingsIntent.SaveNameClicked) },
            onDismiss = dismiss,
        )
        SettingsOverlay.Language -> LanguageSheet(state.profile?.locale ?: "vi", { onIntent(SettingsIntent.LanguageSelected(it)) }, dismiss)
        SettingsOverlay.Currency -> CurrencyPickerSheet(
            selected = state.profile?.defaultCurrency,
            onSelect = { onIntent(SettingsIntent.CurrencySelected(it.code)) },
            onDismiss = dismiss,
            title = stringResource(R.string.prf_default_currency),
        )
        SettingsOverlay.Logout -> LogoutSheet(state.pendingChanges, { onIntent(SettingsIntent.LogoutConfirmed(it)) }, dismiss)
        SettingsOverlay.DeleteAccount -> ConfirmDialog(
            title = stringResource(R.string.prf_delete_account),
            text = stringResource(R.string.prf_delete_account_body) + "\n\n" + stringResource(R.string.prf_delete_reauth),
            confirmText = stringResource(R.string.prf_delete_account),
            onConfirm = { onIntent(SettingsIntent.DeleteConfirmed) },
            onDismiss = dismiss,
            destructive = true,
            icon = TripIcons.Delete,
        )
        SettingsOverlay.DeleteGuestData -> TypeToConfirmDialog(
            title = stringResource(R.string.prf_delete_guest_data),
            text = stringResource(R.string.prf_delete_guest_body),
            expected = stringResource(R.string.prf_delete_confirm_word),
            confirmText = stringResource(R.string.prf_delete_guest_data),
            onConfirm = { onIntent(SettingsIntent.DeleteConfirmed) },
            onDismiss = dismiss,
            fieldLabel = stringResource(R.string.prf_delete_type_confirm),
        )
        SettingsOverlay.ReauthFailed -> TripDialog(
            title = stringResource(R.string.prf_err_reauth_title),
            text = stringResource(R.string.prf_err_reauth_body),
            icon = TripIcons.Key,
            onDismiss = dismiss,
            confirm = StateAction(stringResource(R.string.err_session_expired_cta), { onIntent(SettingsIntent.DeleteConfirmed) }),
            dismiss = StateAction(stringResource(R.string.action_close), dismiss),
        )
        null -> Unit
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
