package com.capybanana.tripbunch.core.money

/**
 * Largest-remainder allocation (Data Contracts §1.2): split [total] proportionally to [weights].
 * floor parts first, then +1 to the parts with the largest fractional remainder; ties go to the lower index,
 * so callers must order items by member_id ascending.
 */
fun allocateLargestRemainder(total: Long, weights: List<Long>): List<Long> {
    require(total >= 0) { "total must be >= 0" }
    require(weights.all { it >= 0 }) { "weights must be >= 0" }
    val weightSum = weights.fold(0L) { acc, w -> Math.addExact(acc, w) }
    require(weightSum > 0) { "Σ weights must be > 0" }

    val parts = weights.map { mulDivRem(total, it, weightSum) }
    val floors = parts.map { it.quotient }.toLongArray()
    var leftover = total - floors.sum()
    // All remainders share the denominator weightSum, so comparing them compares the fractions.
    val order = parts.indices.sortedWith(compareByDescending<Int> { parts[it].remainder }.thenBy { it })
    for (index in order) {
        if (leftover == 0L) break
        floors[index] += 1
        leftover -= 1
    }
    return floors.toList()
}
