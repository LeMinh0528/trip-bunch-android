package com.capybanana.tripbunch.core.money

/**
 * Exact non-negative decimal parsed from a string such as "33.33" or "25400" (fx rates, percents, shares).
 * value = unscaled / 10^scale. No Float/Double anywhere (CODING_RULES §8.4).
 */
data class Decimal(val unscaled: Long, val scale: Int) {
    /** Same value expressed with [newScale] ≥ [scale] decimals. */
    fun rescale(newScale: Int): Long {
        require(newScale >= scale) { "Cannot reduce scale without rounding" }
        return Math.multiplyExact(unscaled, pow10(newScale - scale))
    }

    val isZero: Boolean get() = unscaled == 0L

    /** "33.33", "1.5", "25400" — the canonical text stored in `input_value` / `fx_rate`. */
    fun toPlainString(): String {
        if (scale == 0) return unscaled.toString()
        val digits = unscaled.toString().padStart(scale + 1, '0')
        return digits.dropLast(scale) + "." + digits.takeLast(scale)
    }

    companion object {
        private val PATTERN = Regex("""^\d+(\.\d+)?$""")

        /** Returns null for blank, negative or malformed input. Accepts "," as decimal separator. */
        fun parse(text: String): Decimal? {
            val normalized = text.trim().replace(',', '.')
            if (!PATTERN.matches(normalized)) return null
            val dot = normalized.indexOf('.')
            val digits = normalized.replace(".", "")
            val scale = if (dot < 0) 0 else normalized.length - dot - 1
            if (scale > MAX_SCALE) return null
            return digits.toLongOrNull()?.let { Decimal(it, scale) }
        }

        const val MAX_SCALE = 18
    }
}

internal fun pow10(exp: Int): Long {
    require(exp in 0..18) { "10^$exp does not fit in Long" }
    var result = 1L
    repeat(exp) { result *= 10 }
    return result
}
