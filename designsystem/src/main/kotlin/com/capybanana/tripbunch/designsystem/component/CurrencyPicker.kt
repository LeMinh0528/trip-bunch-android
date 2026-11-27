package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.capybanana.tripbunch.designsystem.format.matchesSearch
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/** Fixed fill-up list of "Thường dùng" (SCR-004 FR-16). */
val FrequentCurrencies = listOf("VND", "USD", "EUR", "THB", "JPY").map(::CurrencyCode)

/**
 * "Thường dùng" (SCR-004 FR-16): [default] first, then the base currencies of my trips (newest trip first,
 * [tripCurrencies] already in that order), filled up from [FrequentCurrencies]; at most 5, no duplicates.
 */
fun frequentCurrencies(default: CurrencyCode?, tripCurrencies: List<CurrencyCode>): List<CurrencyCode> =
    (listOfNotNull(default) + tripCurrencies + FrequentCurrencies).distinct().take(FREQUENT_MAX)

private const val FREQUENT_MAX = 5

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
    val matches: (CurrencyCode) -> Boolean = { code -> matchesSearch(query, code.code, MoneyFormat.displayName(code, locale)) }
    FullScreenSheet(title = title, onClose = onDismiss, scrollable = false) {
        TripTextField(value = query, onValueChange = { query = it }, placeholder = stringResource(R.string.trf_currency_search_hint), leadingIcon = TripIcons.Search)
        // ~160 ISO codes: listed lazily.
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            if (query.isNotBlank()) {
                // Searching: no section titles, one list of matches (FR-16).
                val found = (frequent + all.filter { it !in frequent }).filter(matches)
                if (found.isEmpty()) {
                    item(key = "none") {
                        Text(stringResource(R.string.trf_currency_no_result), style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurfaceVariant)
                    }
                }
                itemsIndexed(found, key = { _, c -> c.code }) { i, c -> CurrencyRow(c, c == selected, onSelect, divider = i > 0) }
            } else {
                item(key = "frequent") { SectionHeader(stringResource(R.string.trf_currency_frequent)) }
                itemsIndexed(frequent, key = { _, c -> "f-${c.code}" }) { i, c -> CurrencyRow(c, c == selected, onSelect, divider = i > 0) }
                item(key = "all") { SectionHeader(stringResource(R.string.trf_currency_all)) }
                itemsIndexed(all.filter { it !in frequent }, key = { _, c -> c.code }) { i, c -> CurrencyRow(c, c == selected, onSelect, divider = i > 0) }
            }
        }
    }
}

@Composable
private fun CurrencyRow(code: CurrencyCode, selected: Boolean, onSelect: (CurrencyCode) -> Unit, divider: Boolean) {
    val locale = appLocale()
    // Wireframe: code tile left, name + full name, radio at the end; rows split by outline-variant dividers.
    if (divider) ListDivider()
    RadioRow(
        selected = selected,
        onClick = { onSelect(code) },
        title = code.code,
        subtitle = MoneyFormat.displayName(code, locale),
        radioAtEnd = true,
        leading = {
            Box(
                Modifier.size(TripComponents.CodeTile.width, TripComponents.CodeTile.height).clip(RoundedCornerShape(TripComponents.CodeTile.radius)).background(TripTheme.colors.run { if (isDark) surfaceContainerHigh else surface }),
                contentAlignment = Alignment.Center,
            ) {
                Text(MoneyFormat.symbol(code, locale), style = TripTheme.typography.labelMedium, color = TripTheme.colors.onPrimaryContainer, maxLines = 1)
            }
        },
    )
}

