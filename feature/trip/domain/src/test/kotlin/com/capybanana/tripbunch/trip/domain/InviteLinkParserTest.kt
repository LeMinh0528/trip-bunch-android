package com.capybanana.tripbunch.trip.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InviteLinkParserTest {
    private val token = "k3P9xQ2mZ7vT1bW4nR8yLq"
    private val prod = InviteLinkParser("https://tripbunchapp.com")
    private val alpha = InviteLinkParser("https://alpha.tripbunchapp.com")

    @Test
    fun parsesOwnEnvironment() {
        assertEquals(token, prod.parse("Vào nhóm nhé: https://tripbunchapp.com/i/$token ok"))
        assertEquals(token, prod.parse("www.tripbunchapp.com/i/$token"))
        assertEquals(token, alpha.parse("alpha.tripbunchapp.com/i/$token"))
        assertEquals(token, alpha.parse(alpha.linkFor(token)))
    }

    @Test
    fun rejectsOtherEnvironmentAndLookalikes() {
        assertNull(prod.parse("https://alpha.tripbunchapp.com/i/$token"))
        assertNull(prod.parse("https://eviltripbunchapp.com/i/$token"))
        assertNull(alpha.parse("https://tripbunchapp.com/i/$token"))
    }
}
