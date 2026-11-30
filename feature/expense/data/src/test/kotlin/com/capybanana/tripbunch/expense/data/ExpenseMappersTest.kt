package com.capybanana.tripbunch.expense.data

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.network.generated.models.FxSource
import com.capybanana.tripbunch.core.network.generated.models.SplitMethod as ApiSplitMethod
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.ExpenseShare
import com.capybanana.tripbunch.expense.domain.model.SplitMethod
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExpenseMappersTest {
    private val a = MemberId("018f0000-0000-7000-8000-00000000000a")
    private val b = MemberId("018f0000-0000-7000-8000-00000000000b")
    private val vnd = CurrencyCode("VND")

    private fun expense(kind: ExpenseKind, method: SplitMethod, currency: CurrencyCode = vnd, splits: List<ExpenseShare>) = Expense(
        id = ExpenseId("018f0000-0000-7000-8000-0000000000e1"),
        tripId = TripId("018f0000-0000-7000-8000-0000000000f1"),
        kind = kind,
        title = "Ăn tối",
        amount = Money(900_000, currency),
        fxRate = if (currency == vnd) "1" else "720",
        amountBase = Money(900_000, vnd),
        category = if (kind == ExpenseKind.TRANSFER) null else Category.FOOD,
        spentAt = Instant.parse("2026-12-12T12:00:00Z"),
        splitMethod = method,
        payers = listOf(ExpenseShare(a, 900_000, 900_000)),
        splits = splits,
        note = null,
        createdBy = a,
        version = 1,
    )

    @Test
    fun transferGoesOutAsExactWithTheWholeAmount() {
        val create = expense(ExpenseKind.TRANSFER, SplitMethod.EQUAL, splits = listOf(ExpenseShare(b, 900_000, 900_000))).toCreate(null)
        assertEquals(ApiSplitMethod.EXACT, create.splitMethod)
        assertEquals("900000", create.splits.single().inputValue)
        assertEquals("other", create.category.value)
    }

    @Test
    fun fxFieldsOnlyForForeignCurrency() {
        val base = expense(ExpenseKind.EXPENSE, SplitMethod.EQUAL, splits = listOf(ExpenseShare(a, 450_000, 450_000), ExpenseShare(b, 450_000, 450_000)))
        assertNull(base.toCreate(FxSource.TRIP).fxRate)
        assertNull(base.toCreate(FxSource.TRIP).fxSource)
        assertNull(base.toCreate(null).splits.first().inputValue) // equal: no input
        val thb = expense(ExpenseKind.EXPENSE, SplitMethod.EQUAL, CurrencyCode("THB"), listOf(ExpenseShare(a, 900_000, 900_000)))
        assertEquals("720", thb.toCreate(FxSource.MANUAL).fxRate)
        assertEquals(FxSource.MANUAL, thb.toCreate(FxSource.MANUAL).fxSource)
    }

    @Test
    fun percentKeepsTypedInputThroughRoom() {
        val e = expense(ExpenseKind.EXPENSE, SplitMethod.PERCENT, splits = listOf(ExpenseShare(a, 600_000, 600_000, "66.67"), ExpenseShare(b, 300_000, 300_000, "33.33")))
        val rows = e.toRows(null, createdAt = "t", updatedAt = "t", version = 1)
        val back = rows.expense.toDomain(vnd, rows.payers, rows.splits, SyncStatus.PENDING, null)
        assertEquals(e.splits, back.splits)
        assertEquals(e.payers, back.payers)
        assertEquals(SplitMethod.PERCENT, back.splitMethod)
        assertEquals(e.amount, back.amount)
        // Exact keeps no domain input; the wire carries the minor amount.
        val exact = expense(ExpenseKind.EXPENSE, SplitMethod.EXACT, splits = listOf(ExpenseShare(b, 900_000, 900_000)))
        val exactRows = exact.toRows(null, "t", "t", 1)
        assertEquals("900000", exactRows.splits.single().inputValue)
        assertNull(exactRows.expense.toDomain(vnd, exactRows.payers, exactRows.splits, SyncStatus.SYNCED, null).splits.single().inputValue)
    }
}
