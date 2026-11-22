package com.capybanana.tripbunch.core.model

/** ISO 4217 code, upper case, 3 letters. Exponents live in :core:money (CODING_RULES §6.1). */
@JvmInline
value class CurrencyCode(val code: String) {
    init {
        require(code.length == 3 && code.all { it in 'A'..'Z' }) { "Invalid ISO 4217 code: $code" }
    }

    companion object {
        val VND = CurrencyCode("VND")
        val USD = CurrencyCode("USD")
    }
}

/** Amount in minor units (VND: đồng, USD: cent). Never Float/Double (Data Contracts §1.2). */
data class Money(val amount: Long, val currency: CurrencyCode) {
    operator fun plus(other: Money): Money = Money(Math.addExact(amount, sameCurrency(other).amount), currency)

    operator fun minus(other: Money): Money = Money(Math.subtractExact(amount, sameCurrency(other).amount), currency)

    operator fun unaryMinus(): Money = Money(Math.negateExact(amount), currency)

    val isZero: Boolean get() = amount == 0L
    val isPositive: Boolean get() = amount > 0L
    val isNegative: Boolean get() = amount < 0L

    private fun sameCurrency(other: Money): Money {
        require(other.currency == currency) { "Currency mismatch: $currency vs ${other.currency}" }
        return other
    }

    companion object {
        fun zero(currency: CurrencyCode) = Money(0L, currency)
    }
}

fun Iterable<Money>.sum(currency: CurrencyCode): Money = fold(Money.zero(currency)) { acc, m -> acc + m }
