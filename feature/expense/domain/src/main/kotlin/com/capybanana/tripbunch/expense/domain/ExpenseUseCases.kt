package com.capybanana.tripbunch.expense.domain

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.flow.first
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.UuidV7
import com.capybanana.tripbunch.core.money.Decimal
import com.capybanana.tripbunch.core.money.ExpenseAmounts
import com.capybanana.tripbunch.core.money.ExpenseCalcResult
import com.capybanana.tripbunch.core.money.SplitError
import com.capybanana.tripbunch.core.money.SplitRule
import com.capybanana.tripbunch.core.money.computeExpense
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseDraft
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.ExpenseShare
import com.capybanana.tripbunch.expense.domain.model.SplitMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Result of computing a draft (live preview in SCR-011 and the save precondition). */
sealed interface ExpensePreview {
    data class Ok(val amounts: ExpenseAmounts, val fxRate: String) : ExpensePreview
    data object AmountRequired : ExpensePreview

    /** Foreign currency without a trip rate or a typed rate (exf_err_fx_required). */
    data object FxRateRequired : ExpensePreview
    data class PayerSumMismatch(val payerSum: Long, val amount: Long) : ExpensePreview
    data class InvalidSplit(val error: SplitError) : ExpensePreview
}

/** Data Contracts §5.4.1–5.4.2 through :core:money (same vectors as Go and iOS). */
class PreviewSplitUseCase {
    operator fun invoke(draft: ExpenseDraft, base: CurrencyCode): ExpensePreview {
        if (draft.amount <= 0) return ExpensePreview.AmountRequired
        val rateText = if (draft.currency == base) "1" else draft.fxRate
        val rate = rateText?.let { Decimal.parse(it) }?.takeIf { !it.isZero } ?: return ExpensePreview.FxRateRequired
        return when (val result = computeExpense(draft.amount, draft.currency, base, rate, draft.payers, draft.split)) {
            is ExpenseCalcResult.Ok -> ExpensePreview.Ok(result.amounts, requireNotNull(rateText))
            is ExpenseCalcResult.PayerSumMismatch -> ExpensePreview.PayerSumMismatch(result.payerSum, result.amount)
            is ExpenseCalcResult.InvalidSplit -> ExpensePreview.InvalidSplit(result.error)
        }
    }
}

object ExpenseRules {
    const val TITLE_MAX = 200
    const val NOTE_MAX = 2000
}

/** Create or edit one expense / transfer: validate, compute shares, write locally + outbox (one transaction). */
class SaveExpenseUseCase(
    private val repository: ExpenseRepository,
    private val preview: PreviewSplitUseCase,
) {
    suspend operator fun invoke(
        tripId: TripId,
        base: CurrencyCode,
        draft: ExpenseDraft,
        createdBy: MemberId,
        existing: Expense? = null,
    ): ExpenseId {
        val title = draft.title.trim()
        if (title.isEmpty() || title.length > ExpenseRules.TITLE_MAX || (draft.note?.length ?: 0) > ExpenseRules.NOTE_MAX) {
            throw AppException(ErrorCode.VALIDATION_FAILED)
        }
        val ok = preview(draft, base) as? ExpensePreview.Ok ?: throw AppException(ErrorCode.SPLIT_SUM_MISMATCH)
        val inputs = splitInputs(draft)
        val expense = Expense(
            id = existing?.id ?: ExpenseId(UuidV7.generate()),
            tripId = tripId,
            kind = draft.kind,
            title = title,
            amount = Money(draft.amount, draft.currency),
            fxRate = ok.fxRate,
            amountBase = Money(ok.amounts.amountBase, base),
            category = draft.category.takeIf { draft.kind == ExpenseKind.EXPENSE },
            spentAt = draft.spentAt,
            splitMethod = draft.splitMethod,
            payers = ok.amounts.payers.map { ExpenseShare(it.memberId, it.amount, it.amountBase) },
            splits = ok.amounts.splits.map { ExpenseShare(it.memberId, it.amount, it.amountBase, inputs[it.memberId]) },
            note = draft.note?.trim()?.ifEmpty { null },
            createdBy = existing?.createdBy ?: createdBy,
            version = existing?.version ?: 0,
            syncStatus = SyncStatus.PENDING,
        )
        if (existing == null) repository.createExpense(expense) else repository.updateExpense(expense)
        return expense.id
    }

    private fun splitInputs(draft: ExpenseDraft): Map<MemberId, String> = when (val rule = draft.split) {
        is SplitRule.Percent -> rule.percents.mapValues { (_, d) -> d.toPlainString() }
        is SplitRule.Shares -> rule.shares.mapValues { (_, d) -> d.toPlainString() }
        else -> emptyMap()
    }
}

class DeleteExpenseUseCase(private val repository: ExpenseRepository) {
    suspend operator fun invoke(expenseId: ExpenseId) = repository.deleteExpense(expenseId)
}

/** FR-EXP-24 header numbers. Average is over active members (Owner, Participant, placeholder). */
data class ExpenseSummary(val totalSpent: Money, val totalFund: Money, val averagePerPerson: Money) {
    companion object {
        fun of(expenses: List<Expense>, base: CurrencyCode, activeMembers: Int): ExpenseSummary {
            val spent = expenses.filter { it.kind == ExpenseKind.EXPENSE }.sumOf { it.amountBase.amount }
            val fund = expenses.filter { it.kind == ExpenseKind.TRANSFER }.sumOf { it.amountBase.amount }
            val average = if (activeMembers > 0) spent / activeMembers else 0L
            return ExpenseSummary(Money(spent, base), Money(fund, base), Money(average, base))
        }
    }
}

/** Filters of "Mọi khoản chi" (SCR-010). */
data class ExpenseFilter(val category: Category? = null, val payer: MemberId? = null, val involvesMe: Boolean = false) {
    val isActive: Boolean get() = category != null || payer != null || involvesMe
}

/** SCR-010 "Mọi khoản chi" after the filters; "Có tôi" is me in this trip. */
class ObserveExpenseFeedUseCase(private val expenses: ExpenseRepository, private val trips: TripRepository) {
    operator fun invoke(tripId: TripId, filter: ExpenseFilter): Flow<List<Expense>> =
        combine(
            expenses.observeExpenses(tripId),
            trips.observeTrip(tripId).filterNotNull().map { it.myMemberId }.distinctUntilChanged(),
        ) { list, me ->
            list.filter { e ->
                (filter.category == null || e.category == filter.category) &&
                    (filter.payer == null || e.payers.any { it.memberId == filter.payer }) &&
                    (!filter.involvesMe || e.involves(me))
            }
        }
}

/** "Bạn: +x / −y" line: what I paid and my share of one expense, in base. */
data class MyDelta(val paid: Money, val share: Money)

fun Expense.myDelta(me: MemberId): MyDelta? =
    if (!involves(me)) null else MyDelta(Money(paidBaseBy(me), amountBase.currency), Money(shareBaseOf(me), amountBase.currency))

/** True when the method is "Một người" in the form (EQUAL with a single participant). */
val Expense.isSinglePerson: Boolean get() = splitMethod == SplitMethod.EQUAL && splits.size == 1

/** FR-EXP-06 default rate of a foreign expense, by where it came from. */
sealed interface DefaultFxRate {
    val rate: String

    data class TripRate(override val rate: String) : DefaultFxRate
    data class Reference(override val rate: String, val asOf: LocalDate) : DefaultFxRate
}

/**
 * FR-EXP-06: the trip's own rate first, then the daily reference; null when there is neither (the user types one).
 * Throws when the reference cannot be fetched (offline): callers treat that as "no default".
 */
class ResolveDefaultFxRateUseCase(private val trips: TripRepository) {
    suspend operator fun invoke(tripId: TripId, currency: CurrencyCode, base: CurrencyCode): DefaultFxRate? {
        if (currency == base) return null
        trips.observeFxRates(tripId).first().firstOrNull { it.currency == currency }?.let { return DefaultFxRate.TripRate(it.rate) }
        return trips.getFxReference(currency, base)?.let { DefaultFxRate.Reference(it.rate, it.asOf) }
    }
}
