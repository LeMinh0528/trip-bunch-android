package com.capybanana.tripbunch.feature.trips.settings.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CurrencyPickerSheet
import com.capybanana.tripbunch.designsystem.component.MemberRow
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.settings.SettingsSheet
import com.capybanana.tripbunch.feature.trips.settings.TripSettingsIntent
import com.capybanana.tripbunch.trip.domain.model.Member

@Composable
internal fun SettingsSheets(
    sheet: SettingsSheet,
    baseCurrency: CurrencyCode,
    frequentCurrencies: List<CurrencyCode>,
    candidates: List<Member>,
    isBusy: Boolean,
    onIntent: (TripSettingsIntent) -> Unit,
) {
    val dismiss = { onIntent(TripSettingsIntent.DismissSheet) }
    when (sheet) {
        SettingsSheet.PickCurrency -> CurrencyPickerSheet(
            selected = null,
            onSelect = { if (it != baseCurrency) onIntent(TripSettingsIntent.CurrencyPicked(it)) },
            frequent = frequentCurrencies,
            onDismiss = dismiss,
            title = stringResource(R.string.gap_tse_add_currency),
        )
        is SettingsSheet.FxEditor -> FxRateSheet(sheet, baseCurrency, isBusy, onIntent)
        SettingsSheet.TransferOwner -> TransferOwnerSheet(candidates, onTransfer = { onIntent(TripSettingsIntent.Transfer(it)) }, onDismiss = dismiss)
    }
}

/** "1 USD = [25400] VND", pre-filled with the reference rate; rate must be > 0 (tse_err_fx_invalid). */
@Composable
private fun FxRateSheet(editor: SettingsSheet.FxEditor, base: CurrencyCode, isBusy: Boolean, onIntent: (TripSettingsIntent) -> Unit) {
    TripBottomSheet(
        onDismiss = { onIntent(TripSettingsIntent.DismissSheet) },
        title = stringResource(R.string.tse_fx_rates),
    ) {
        TripTextField(
            value = editor.rateText,
            onValueChange = { onIntent(TripSettingsIntent.FxTextChanged(it)) },
            label = stringResource(R.string.gap_tse_fx_rate_label, editor.currency.code),
            trailing = { Text(base.code, style = TripTheme.typography.titleSmall, color = TripTheme.colors.onSurfaceVariant) },
            error = if (editor.invalid) stringResource(R.string.tse_err_fx_invalid) else null,
            helper = editor.reference?.let { stringResource(R.string.gap_tse_fx_reference, it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        TripButton(
            stringResource(R.string.trf_save),
            { onIntent(TripSettingsIntent.SaveFx) },
            enabled = editor.rateText.isNotBlank(),
            loading = isBusy,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Pick the new Owner among real active members; I become Participant (FR-MEM-08). */
@Composable
private fun TransferOwnerSheet(candidates: List<Member>, onTransfer: (MemberId) -> Unit, onDismiss: () -> Unit) {
    TripBottomSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.tse_transfer_owner),
        subtitle = stringResource(R.string.gap_tse_transfer_hint),
    ) {
        if (candidates.isEmpty()) {
            Text(stringResource(R.string.gap_tse_no_candidates), style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurfaceVariant)
        }
        candidates.forEach { member ->
            MemberRow(member.displayName, member.id.value, onClick = { onTransfer(member.id) })
        }
    }
}
