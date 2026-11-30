package com.capybanana.tripbunch.history.data

import com.capybanana.tripbunch.core.database.HistoryEntryEntity
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.history.domain.model.HistoryType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Rows of BACKEND_CONTRACTS §12.6.1 → screen entries. */
class HistoryTypeTest {
    private val names = mapOf("m-lan" to "Lan", "m-minh" to "Minh")
    private val days = mapOf("d-2" to 2)

    private fun parse(type: String, data: String, actor: String? = "m-minh", category: String = "expense") = parseEntry(
        HistoryEntryEntity("e1", "t1", category, type, actor, "x1", data, "2026-11-29T10:00:00.000Z"),
        Json.parseToJsonElement(data).jsonObject, { names[it].orEmpty() }, { days[it] }, baseCurrency = "VND", openable = true,
    )

    @Test
    fun expenseUpdatedCarriesBothAmounts() {
        val e = parse(
            "expense.updated",
            """{"title":"Ăn tối","kind":"expense","amount":900000,"currency":"VND","amount_base":900000,
               "before":{"title":"Ăn tối","kind":"expense","amount":800000,"currency":"VND","amount_base":800000}}""",
        )!!
        assertEquals(HistoryType.EXPENSE_UPDATED, e.type)
        assertEquals(Money(800_000, CurrencyCode("VND")), e.oldAmount)
        assertEquals(Money(900_000, CurrencyCode("VND")), e.amount)
        assertEquals("Minh", e.actor.displayName)
    }

    @Test
    fun settlementPaidUsesBaseCurrencyAndReceiver() {
        val e = parse("settlement.paid", """{"from_member_id":"m-minh","to_member_id":"m-lan","amount":1300000}""", category = "settlement")!!
        assertEquals(HistoryType.SETTLEMENT_PAID, e.type)
        assertEquals(Money(1_300_000, CurrencyCode("VND")), e.amount)
        assertEquals("Lan", e.counterpartName)
    }

    @Test
    fun scheduledResolvesTargetDay() {
        val e = parse("wishlist.scheduled", """{"name":"Chợ đêm","from_day_id":null,"to_day_id":"d-2"}""", category = "wishlist")!!
        assertEquals(HistoryType.WISHLIST_SCHEDULED, e.type)
        assertEquals("Chợ đêm", e.title)
        assertEquals(2, e.dayIndex)
    }

    @Test
    fun statusChangeAndDatesAndUnknown() {
        assertEquals(HistoryType.TRIP_REOPENED, parse("trip.status_changed", """{"from":"settling","to":"ongoing"}""")!!.type)
        assertNull(parse("trip.status_changed", """{"from":"settling","to":"settled"}""", actor = null))
        val dates = parse("trip.updated", """{"changed":{"start_date":{"before":"2026-10-12","after":"2026-10-14"}}}""")!!
        assertEquals("2026-10-12" to "2026-10-14", dates.oldValue to dates.newValue)
        assertNull(parse("trip.updated", """{"changed":{"title":{"before":"A","after":"B"}}}"""))
        assertNull(parse("expense.deleted", """{"title":"x","kind":"expense","amount":1,"currency":"VND","amount_base":1}"""))
    }
}
