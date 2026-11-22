package com.capybanana.tripbunch.core.money

internal data class QuotRem(val quotient: Long, val remainder: Long)

/**
 * floor(a × b / c) and its remainder with a 128-bit intermediate product, so `amount × weight` never overflows.
 * Requires a, b ≥ 0 and c > 0; throws when the quotient does not fit in Long.
 */
internal fun mulDivRem(a: Long, b: Long, c: Long): QuotRem {
    require(a >= 0 && b >= 0 && c > 0) { "mulDivRem expects a, b >= 0 and c > 0" }
    val mask = 0xFFFFFFFFUL
    val ua = a.toULong()
    val ub = b.toULong()
    val aLo = ua and mask
    val aHi = ua shr 32
    val bLo = ub and mask
    val bHi = ub shr 32

    val loLo = aLo * bLo
    val cross = aHi * bLo + aLo * bHi // each term < 2^63, sum < 2^64
    val low = loLo + (cross shl 32)
    val carry = if (low < loLo) 1UL else 0UL
    val high = aHi * bHi + (cross shr 32) + carry

    val divisor = c.toULong()
    var remainder = 0UL
    var quotient = 0UL
    for (bit in 127 downTo 0) {
        val next = if (bit >= 64) (high shr (bit - 64)) and 1UL else (low shr bit) and 1UL
        remainder = (remainder shl 1) or next // remainder < c < 2^63, so the shift cannot overflow
        if (remainder >= divisor) {
            remainder -= divisor
            check(bit < 63) { "Quotient overflows Long" }
            quotient = quotient or (1UL shl bit)
        }
    }
    return QuotRem(quotient.toLong(), remainder.toLong())
}
