package com.capybanana.tripbunch.feature.settings.settings.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.IconSegment
import com.capybanana.tripbunch.designsystem.component.IconSegmentedControl
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SettingsRow
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.feature.settings.settings.SettingsIntent
import com.capybanana.tripbunch.feature.settings.settings.SettingsUiState
import com.capybanana.tripbunch.feature.settings.settings.components.languageLabel
import com.capybanana.tripbunch.user.domain.model.DataExport

@Composable
internal fun GeneralSection(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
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
internal fun AccountSection(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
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
internal fun SupportSection(email: String, onIntent: (SettingsIntent) -> Unit) {
    SectionHeader(stringResource(R.string.prf_section_support))
    GroupedSection {
        SettingsRow(TripIcons.Star, stringResource(R.string.prf_rate_app), { onIntent(SettingsIntent.RateClicked) },
            subtitle = stringResource(R.string.prf_rate_app_body))
        ListDivider()
        SettingsRow(TripIcons.Share, stringResource(R.string.prf_share_app), { onIntent(SettingsIntent.ShareAppClicked) },
            subtitle = stringResource(R.string.prf_share_app_body))
        ListDivider()
        SettingsRow(TripIcons.Mail, stringResource(R.string.prf_contact_support), { onIntent(SettingsIntent.ContactSupportClicked) }, subtitle = email)
    }
}
