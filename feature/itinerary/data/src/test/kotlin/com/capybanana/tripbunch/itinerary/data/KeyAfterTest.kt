package com.capybanana.tripbunch.itinerary.data

import kotlin.test.Test
import kotlin.test.assertTrue

class KeyAfterTest {
    /** Every key sorts strictly after the previous one in byte order, across digit rollovers and foreign keys. */
    @Test
    fun keysAlwaysGrow() {
        var key: String? = null
        repeat(300) {
            val next = keyAfter(key)
            assertTrue(key == null || next > key!!, "$next should sort after $key")
            key = next
        }
        for (serverKey in listOf("a0", "az", "zz", "a0~", "Zz")) assertTrue(keyAfter(serverKey) > serverKey)
    }
}
