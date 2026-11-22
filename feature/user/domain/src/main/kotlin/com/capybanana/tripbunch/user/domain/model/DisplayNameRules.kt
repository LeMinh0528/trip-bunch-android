package com.capybanana.tripbunch.user.domain.model

/** Display name: 1–50 characters after trim (SCR-001, SCR-024). */
object DisplayNameRules {
    const val MAX_LENGTH = 50

    /** Trimmed name, or null when invalid. */
    fun normalize(raw: String): String? = raw.trim().takeIf { it.length in 1..MAX_LENGTH }
}
