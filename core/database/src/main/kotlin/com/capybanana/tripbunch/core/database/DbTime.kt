package com.capybanana.tripbunch.core.database

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Fixed-width UTC text (always millis): rows are ordered by these strings (`created_at` of the outbox, LOCAL_DATA_MODEL
 * §12), and Instant.toString() drops zero fractions, which would sort `…00.5Z` before `…00Z`.
 */
fun dbTime(instant: Instant): String = FORMAT.format(instant)

private val FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)
