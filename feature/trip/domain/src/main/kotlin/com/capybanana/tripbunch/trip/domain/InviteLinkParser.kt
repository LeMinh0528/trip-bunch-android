package com.capybanana.tripbunch.trip.domain

/**
 * SCR-031 §1.3: extracts the join token from a pasted link, QR content or a whole chat message.
 * Accepts with or without scheme; returns the first `tripbunchapp.com/i/{token}` match, else null.
 */
object InviteLinkParser {
    private val LINK = Regex("""(?:https?://)?(?:www\.)?tripbunchapp\.com/i/([A-Za-z0-9_-]{8,64})""", RegexOption.IGNORE_CASE)

    fun parse(text: String): String? = LINK.find(text)?.groupValues?.get(1)

    fun linkFor(token: String): String = "https://tripbunchapp.com/i/$token"
}
