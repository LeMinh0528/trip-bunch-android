package com.capybanana.tripbunch.designsystem.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.money.Currencies
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

/** U+2212 MINUS SIGN: negative balances always use the true minus (DESIGN "Signed Money Rule"). */
const val MINUS_SIGN = "−"

/**
 * Money → text, last step only (CODING_RULES §6.1). Exact: minor units go through BigDecimal, never Double.
 * Separators follow the app language, symbols do not (DESIGN "The Locale Format Rule", tokens `adaptation.numberFormat`):
 * vi "635.000đ" · "$25,00", en "635,000₫" · "$25.00" — VND puts its sign after the number, every other currency
 * puts its (US-English) symbol before it.
 */
object MoneyFormat {
    fun format(money: Money, locale: Locale, signed: Boolean = false): String {
        val text = formatAbsolute(abs(money.amount), money.currency, locale)
        return when {
            !signed || money.amount == 0L -> if (money.amount < 0) MINUS_SIGN + text else text
            money.amount > 0 -> "+$text"
            else -> MINUS_SIGN + text
        }
    }

    /** Plain number for inputs ("150.000", "25.00"), no symbol. */
    fun formatNumber(amount: Long, currency: CurrencyCode, locale: Locale): String =
        numberFormat(currency, locale).format(BigDecimal.valueOf(amount, Currencies.exponent(currency)))

    /** Inverse of [formatNumber]: user text → minor units, or null when invalid / too precise. */
    fun parse(text: String, currency: CurrencyCode, locale: Locale): Long? {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val cleaned = text.trim()
            .replace(symbols.groupingSeparator.toString(), "")
            .replace(symbols.decimalSeparator, '.')
        if (cleaned.isEmpty() || !cleaned.matches(Regex("""\d+(\.\d*)?"""))) return null
        val value = BigDecimal(cleaned)
        val exponent = Currencies.exponent(currency)
        if (value.stripTrailingZeros().scale() > exponent) return null
        return runCatching { value.movePointRight(exponent).longValueExact() }.getOrNull()
    }

    /**
     * FX rate (decimal string: 1 foreign unit = [rate] [base]) → "25.400đ"; rates finer than the base exponent keep
     * up to 6 decimals + the code ("0,000039 USD"). Display only, no money maths.
     */
    fun formatRate(rate: String, base: CurrencyCode, locale: Locale): String {
        val value = rate.toBigDecimalOrNull() ?: return rate
        val exponent = Currencies.exponent(base)
        val minor = value.takeIf { it.stripTrailingZeros().scale() <= exponent }
            ?.let { runCatching { it.movePointRight(exponent).longValueExact() }.getOrNull() }
        if (minor != null) return format(Money(minor, base), locale)
        val number = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = MAX_RATE_DECIMALS }.format(value)
        return "$number ${base.code}"
    }

    fun symbol(currency: CurrencyCode, locale: Locale): String = when {
        currency != CurrencyCode.VND -> runCatching { Currency.getInstance(currency.code).getSymbol(Locale.US) }.getOrDefault(currency.code)
        locale.language == VIETNAMESE -> "đ"
        else -> "₫"
    }

    fun displayName(currency: CurrencyCode, locale: Locale): String =
        runCatching { Currency.getInstance(currency.code).getDisplayName(locale) }.getOrDefault(currency.code)

    private fun formatAbsolute(amount: Long, currency: CurrencyCode, locale: Locale): String {
        val number = numberFormat(currency, locale).format(BigDecimal.valueOf(amount, Currencies.exponent(currency)))
        val symbol = symbol(currency, locale)
        return if (currency == CurrencyCode.VND) number + symbol else symbol + number
    }

    private const val VIETNAMESE = "vi"
    private const val MAX_RATE_DECIMALS = 6

    private fun numberFormat(currency: CurrencyCode, locale: Locale): DecimalFormat {
        // VND groups with "." in Vietnamese ("350.000"); other locales keep their own separators.
        val format = NumberFormat.getNumberInstance(locale) as DecimalFormat
        val exponent = Currencies.exponent(currency)
        format.minimumFractionDigits = exponent
        format.maximumFractionDigits = exponent
        format.isGroupingUsed = true
        return format
    }
}

/** Locale of the app language (per-app language), not the device locale (CODING_RULES §6.1). */
@Composable
@ReadOnlyComposable
fun appLocale(): Locale = LocalConfiguration.current.locales[0]

@Composable
@ReadOnlyComposable
fun Money.format(signed: Boolean = false): String = MoneyFormat.format(this, appLocale(), signed)
