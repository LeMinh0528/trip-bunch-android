package com.capybanana.tripbunch.trip.domain

/**
 * SCR-031 §1.3: extracts the join token from a pasted link, QR content or a whole chat message.
 * Accepts with or without scheme; returns the first `{web host}/i/{token}` match, else null.
 * [webBaseUrl] is the environment's web origin (alpha / prod), injected from :app; links of another environment are rejected.
 */
class InviteLinkParser(val webBaseUrl: String) {
    private val link = Regex(
        """(?<![\w.-])(?:https?://)?(?:www\.)?${Regex.escape(webBaseUrl.substringAfter("://"))}/i/([A-Za-z0-9_-]{8,64})""",
        RegexOption.IGNORE_CASE,
    )

    fun parse(text: String): String? = link.find(text)?.groupValues?.get(1)

    fun linkFor(token: String): String = "$webBaseUrl/i/$token"
}
