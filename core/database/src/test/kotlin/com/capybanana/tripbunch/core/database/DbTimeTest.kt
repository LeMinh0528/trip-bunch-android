package com.capybanana.tripbunch.core.database

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Outbox order = string order of created_at (LOCAL_DATA_MODEL §12): it must match time order. */
class DbTimeTest {
    @Test
    fun sortsLikeTime() {
        val times = listOf("2026-11-29T10:00:00Z", "2026-11-29T10:00:00.5Z", "2026-11-29T10:00:01Z", "2026-11-29T09:59:59.999Z")
            .map(Instant::parse)
        assertEquals(times.sorted(), times.sortedBy(::dbTime))
        assertTrue(times.map(::dbTime).all { it.length == 24 })
    }
}
