package com.capybanana.tripbunch.core.money

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/** Runs the shared money vectors (ADR-014 §5): results must match Go and iOS exactly. */
class MoneyVectorsTest {

    @Test
    fun split() = cases("split").forEach { case ->
        val input = case.obj("input")
        val expected = case.obj("expected")
        val amount = input.long("amount")
        val payers = input.array("payers").map { MemberAmount(MemberId(it.str("member_id")), it.long("amount")) }
        val splits = input.array("splits")
        val rule = when (input.str("split_method")) {
            "equal" -> SplitRule.Equal(splits.map { MemberId(it.str("member_id")) })
            "exact" -> SplitRule.Exact(splits.associate { MemberId(it.str("member_id")) to it.str("input_value").toLong() })
            "percent" -> SplitRule.Percent(splits.associate { MemberId(it.str("member_id")) to decimal(it.str("input_value")) })
            "shares" -> SplitRule.Shares(splits.associate { MemberId(it.str("member_id")) to decimal(it.str("input_value")) })
            else -> fail("Unknown split_method in ${case.str("name")}")
        }
        val result = computeExpense(
            amount = amount,
            currency = CurrencyCode(input.str("currency")),
            base = CurrencyCode(input.str("base_currency")),
            fxRate = decimal(input.str("fx_rate")),
            payers = payers,
            rule = rule,
        )
        val ok = result as? ExpenseCalcResult.Ok ?: fail("${case.str("name")}: $result")
        assertEquals(expected.long("amount_base"), ok.amounts.amountBase, case.str("name"))
        assertEquals(expected.array("payers").map(::shareLine), ok.amounts.payers, case.str("name"))
        assertEquals(expected.array("splits").map(::shareLine), ok.amounts.splits, case.str("name"))
    }

    @Test
    fun convert() = cases("convert").forEach { case ->
        val input = case.obj("input")
        val actual = convertToBase(
            amount = input.long("amount"),
            currency = CurrencyCode(input.str("currency")),
            base = CurrencyCode(input.str("base_currency")),
            fxRate = decimal(input.str("fx_rate")),
        )
        assertEquals(case.obj("expected").long("amount_base"), actual, case.str("name"))
    }

    @Test
    fun settle() = cases("settle").forEach { case ->
        val balances = case.obj("input").obj("balances").mapKeys { MemberId(it.key) }
            .mapValues { it.value.jsonPrimitive.long }
        val expected = case.obj("expected").array("settlements").map {
            Transfer(MemberId(it.str("from_member_id")), MemberId(it.str("to_member_id")), it.long("amount"))
        }
        assertEquals(expected, minimizeTransfers(balances), case.str("name"))
    }

    private fun cases(folder: String): List<JsonObject> {
        val text = requireNotNull(javaClass.getResource("/vectors/$folder/basic.json")) { "missing vectors/$folder" }.readText()
        return Json.parseToJsonElement(text).jsonObject.array("cases")
    }

    private fun shareLine(o: JsonObject) = ShareLine(MemberId(o.str("member_id")), o.long("amount"), o.long("amount_base"))

    private fun decimal(text: String) = requireNotNull(Decimal.parse(text)) { "bad decimal $text" }

    private fun JsonObject.obj(key: String) = getValue(key).jsonObject
    private fun JsonObject.array(key: String) = getValue(key).jsonArray.map { it.jsonObject }
    private fun JsonObject.str(key: String) = getValue(key).jsonPrimitive.content
    private fun JsonObject.long(key: String) = getValue(key).jsonPrimitive.long
}
