package com.capybanana.tripbunch.core.model

/** Fixed fill-up list of "Thường dùng" (SCR-004 FR-16). */
private val FrequentFill = listOf("VND", "USD", "EUR", "THB", "JPY").map(::CurrencyCode)
private const val FREQUENT_MAX = 5

/**
 * "Thường dùng" of the currency picker (SCR-004 FR-16): [default] first, then the base currencies of my trips
 * (newest trip first, [tripCurrencies] already in that order), filled up from a fixed list; at most 5, no duplicates.
 */
fun frequentCurrencies(default: CurrencyCode? = null, tripCurrencies: List<CurrencyCode> = emptyList()): List<CurrencyCode> =
    (listOfNotNull(default) + tripCurrencies + FrequentFill).distinct().take(FREQUENT_MAX)
