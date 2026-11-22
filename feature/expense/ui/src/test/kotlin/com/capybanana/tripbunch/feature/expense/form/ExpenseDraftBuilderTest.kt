package com.capybanana.tripbunch.feature.expense.form

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.money.SplitRule
import com.capybanana.tripbunch.trip.domain.model.Member
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExpenseDraftBuilderTest {
    private val builder = ExpenseDraftBuilder(Locale("vi"))
    private val members = listOf("m1", "m2", "m3").map { Member(MemberId(it), TripId("t"), it, MemberRole.PARTICIPANT, false, false, false) }
    private val base = ExpenseFormUiState(
        loading = false,
        members = members,
        amountMinor = 1_200_000,
        splitMode = SplitMode.CUSTOM,
        currency = CurrencyCode.VND,
    )

    @Test
    fun percentRemainingAndShareValue() {
        val percent = base.copy(customMode = CustomMode.PERCENT, customInputs = mapOf(MemberId("m1") to "50", MemberId("m2") to "30"))
        assertEquals(RemainStatus.Percent(20_00, Money(1_200_000, CurrencyCode.VND)), builder.remain(percent))

        val shares = base.copy(customMode = CustomMode.SHARES, customInputs = mapOf(MemberId("m1") to "2", MemberId("m2") to "1", MemberId("m3") to "1"))
        assertEquals(RemainStatus.Shares(8, Money(300_000, CurrencyCode.VND)), builder.remain(shares))
    }

    @Test
    fun exactParsesLocaleGroupingAndCountsOverAllocation() {
        val exact = base.copy(customMode = CustomMode.EXACT, customInputs = mapOf(MemberId("m1") to "1.000.000", MemberId("m2") to "300.000"))
        val remain = builder.remain(exact) as RemainStatus.Amount
        assertEquals(-100_000, remain.remaining.amount)
        assertTrue(!remain.isBalanced)
        assertEquals(null, builder.build(exact, null)) // no date yet → no draft
        val dated = exact.copy(spentDate = kotlinx.datetime.LocalDate(2026, 12, 13), spentTime = kotlinx.datetime.LocalTime(8, 0), payerId = MemberId("m1"))
        val rule = builder.build(dated, null)?.split as SplitRule.Exact
        assertEquals(0L, rule.amounts.getValue(MemberId("m3")))
    }
}
