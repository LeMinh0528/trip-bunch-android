package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.money.Currencies
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** "Thường dùng" before the A–Z list (default currency first, then common travel currencies). */
val FrequentCurrencies = listOf("VND", "USD", "EUR", "THB", "JPY").map(::CurrencyCode)

/**
 * Full-screen currency picker (SCR-004 base currency, SCR-011 / SCR-007 amounts, SCR-022 fx, SCR-024 default).
 * Names follow the app language. Tap a row = select + close.
 */
@Composable
fun CurrencyPickerSheet(
    selected: CurrencyCode?,
    onSelect: (CurrencyCode) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.ds_currency_sheet_title),
    frequent: List<CurrencyCode> = FrequentCurrencies,
) {
    val locale = appLocale()
    var query by rememberSaveable { mutableStateOf("") }
    val all = remember { Currencies.all() }
    val matches: (CurrencyCode) -> Boolean = { code ->
        query.isBlank() || code.code.contains(query.trim(), ignoreCase = true) ||
            MoneyFormat.displayName(code, locale).contains(query.trim(), ignoreCase = true)
    }
    FullScreenSheet(title = title, onClose = onDismiss) {
        TripTextField(value = query, onValueChange = { query = it }, placeholder = stringResource(R.string.ds_currency_search), leadingIcon = TripIcons.Search)
        val frequentShown = frequent.filter(matches)
        if (frequentShown.isNotEmpty()) {
            SectionHeader(stringResource(R.string.ds_currency_frequent))
            frequentShown.forEach { CurrencyRow(it, it == selected, onSelect) }
        }
        SectionHeader(stringResource(R.string.ds_currency_all))
        all.filter { it !in frequent && matches(it) }.forEach { CurrencyRow(it, it == selected, onSelect) }
    }
}

@Composable
private fun CurrencyRow(code: CurrencyCode, selected: Boolean, onSelect: (CurrencyCode) -> Unit) {
    val locale = appLocale()
    RadioRow(
        selected = selected,
        onClick = { onSelect(code) },
        title = code.code,
        subtitle = MoneyFormat.displayName(code, locale),
        leading = {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(TripTheme.radius.icon)).background(TripTheme.colors.background),
                contentAlignment = Alignment.Center,
            ) {
                Text(MoneyFormat.symbol(code, locale), style = TripTheme.typography.label, color = TripTheme.colors.onSurface, maxLines = 1)
            }
        },
    )
}
