package com.capybanana.tripbunch.core.money

import com.capybanana.tripbunch.core.model.CurrencyCode

/**
 * amount_base = round_half_even(amount × fx_rate × 10^(exp_base − exp_cur)) (Data Contracts §5.4.2).
 * [fxRate] is "1 major unit of [currency] = fxRate major units of [base]".
 */
fun convertToBase(amount: Long, currency: CurrencyCode, base: CurrencyCode, fxRate: Decimal): Long {
    if (currency == base) return amount
    if (amount < 0) return -convertToBase(-amount, currency, base, fxRate)
    val expDiff = Currencies.exponent(base) - Currencies.exponent(currency)
    val multiplier = Math.multiplyExact(fxRate.unscaled, pow10(maxOf(0, expDiff)))
    val divisor = pow10(fxRate.scale + maxOf(0, -expDiff))
    val (quotient, remainder) = mulDivRem(amount, multiplier, divisor)
    val upper = divisor - remainder
    return when {
        remainder > upper -> quotient + 1
        remainder < upper -> quotient
        quotient % 2 == 0L -> quotient // exactly .5 → nearest even
        else -> quotient + 1
    }
}
