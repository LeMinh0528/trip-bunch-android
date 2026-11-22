package com.capybanana.tripbunch.core.money

import com.capybanana.tripbunch.core.model.CurrencyCode
import java.util.Currency

/** Minor-unit exponent per ISO 4217 (VND/JPY/KRW 0, USD/EUR/THB 2 — Data Contracts §1.2). */
object Currencies {
    fun exponent(currency: CurrencyCode): Int =
        runCatching { Currency.getInstance(currency.code).defaultFractionDigits }
            .getOrNull()
            ?.takeIf { it >= 0 }
            ?: 2

    /** Every ISO 4217 code known to the JVM, A–Z (currency picker "Tất cả tiền tệ"). */
    fun all(): List<CurrencyCode> =
        Currency.getAvailableCurrencies()
            .map { it.currencyCode }
            .filter { it.length == 3 && it.all { c -> c in 'A'..'Z' } }
            .sorted()
            .map(::CurrencyCode)
}
