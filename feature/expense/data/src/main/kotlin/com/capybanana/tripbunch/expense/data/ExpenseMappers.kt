package com.capybanana.tripbunch.expense.data

import com.capybanana.tripbunch.core.database.ExpenseEntity
import com.capybanana.tripbunch.core.database.ExpensePayerEntity
import com.capybanana.tripbunch.core.database.ExpenseSplitEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.network.generated.models.ExpenseCategory
import com.capybanana.tripbunch.core.network.generated.models.ExpenseCreate
import com.capybanana.tripbunch.core.network.generated.models.FxSource
import com.capybanana.tripbunch.core.network.generated.models.PayerInput
import com.capybanana.tripbunch.core.network.generated.models.SplitInput
import com.capybanana.tripbunch.core.network.generated.models.Expense as ApiExpense
import com.capybanana.tripbunch.core.network.generated.models.ExpenseKind as ApiKind
import com.capybanana.tripbunch.core.network.generated.models.SplitMethod as ApiSplitMethod
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.ExpenseShare
import com.capybanana.tripbunch.expense.domain.model.SplitMethod
import kotlinx.datetime.Instant
import kotlinx.datetime.toJavaInstant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

// Expense rows ↔ openapi Expense / ExpenseCreate ↔ domain Expense. Column names = openapi JSON names (LOCAL_DATA_MODEL §2).

internal data class ExpenseRows(val expense: ExpenseEntity, val payers: List<ExpensePayerEntity>, val splits: List<ExpenseSplitEntity>)

private fun OffsetDateTime.db() = dbTime(toInstant())

internal fun ApiExpense.toRows() = ExpenseRows(
    ExpenseEntity(
        id = id.toString(),
        tripId = tripId.toString(),
        kind = kind.value,
        title = title,
        amount = amount,
        currency = currency,
        fxRate = fxRate,
        fxSource = fxSource?.value,
        amountBase = amountBase,
        category = category.value,
        spentAt = spentAt.db(),
        splitMethod = splitMethod.value,
        note = note,
        createdByMemberId = createdByMemberId.toString(),
        createdAt = createdAt.db(),
        updatedAt = updatedAt.db(),
        deletedAt = deletedAt?.db(),
        version = version,
    ),
    payers.map { ExpensePayerEntity(id.toString(), it.memberId.toString(), it.amount, it.amountBase) },
    splits.map { ExpenseSplitEntity(id.toString(), it.memberId.toString(), it.inputValue, it.amount, it.amountBase) },
)

internal fun ExpenseEntity.toDomain(
    base: CurrencyCode,
    payers: List<ExpensePayerEntity>,
    splits: List<ExpenseSplitEntity>,
    sync: SyncStatus,
    reject: RejectReason?,
): Expense {
    val transfer = kind == ApiKind.TRANSFER.value
    val method = SplitMethod.entries.firstOrNull { it.name.equals(splitMethod, ignoreCase = true) } ?: SplitMethod.EQUAL
    val keepsInput = method == SplitMethod.PERCENT || method == SplitMethod.SHARES
    return Expense(
        id = ExpenseId(id),
        tripId = TripId(tripId),
        kind = if (transfer) ExpenseKind.TRANSFER else ExpenseKind.EXPENSE,
        title = title,
        amount = Money(amount, CurrencyCode(currency)),
        fxRate = fxRate,
        amountBase = Money(amountBase, base),
        category = if (transfer) null else Category.fromKey(category),
        spentAt = Instant.parse(spentAt),
        splitMethod = method,
        payers = payers.map { ExpenseShare(MemberId(it.memberId), it.amount, it.amountBase) },
        splits = splits.map { ExpenseShare(MemberId(it.memberId), it.amount, it.amountBase, it.inputValue.takeIf { keepsInput }) },
        note = note,
        createdBy = MemberId(createdByMemberId),
        version = version,
        syncStatus = sync,
        rejectReason = reject,
    )
}

/** A transfer goes out as `exact` with the whole amount on the receiver (openapi ExpenseCreate, FR-EXP-07). */
private fun Expense.wireMethod(): ApiSplitMethod =
    if (kind == ExpenseKind.TRANSFER) ApiSplitMethod.EXACT else ApiSplitMethod.entries.first { it.name == splitMethod.name }

/** SplitInput.input_value: empty for equal, minor amount for exact, the typed value for percent / shares. */
private fun ExpenseShare.input(method: ApiSplitMethod): String? = when (method) {
    ApiSplitMethod.EQUAL -> null
    ApiSplitMethod.EXACT -> amount.toString()
    ApiSplitMethod.PERCENT, ApiSplitMethod.SHARES -> inputValue
}

private val Expense.isForeign: Boolean get() = amount.currency != amountBase.currency

/** The openapi create body; `fx_rate` / `fx_source` only when the currency is not the trip's base (FR-EXP-06). */
internal fun Expense.toCreate(fxSource: FxSource?): ExpenseCreate {
    val method = wireMethod()
    return ExpenseCreate(
        id = UUID.fromString(id.value),
        kind = if (kind == ExpenseKind.TRANSFER) ApiKind.TRANSFER else ApiKind.EXPENSE,
        title = title,
        amount = amount.amount,
        currency = amount.currency.code,
        category = (category ?: Category.OTHER).toApi(),
        spentAt = OffsetDateTime.ofInstant(spentAt.toJavaInstant(), ZoneOffset.UTC),
        payers = payers.map { PayerInput(UUID.fromString(it.memberId.value), it.amount) },
        splitMethod = method,
        splits = splits.map { SplitInput(UUID.fromString(it.memberId.value), it.input(method)) },
        fxRate = fxRate.takeIf { isForeign },
        fxSource = fxSource.takeIf { isForeign },
        note = note,
    )
}

/** Local rows of an expense written before the server answers (its 2xx then overwrites them). */
internal fun Expense.toRows(fxSource: FxSource?, createdAt: String, updatedAt: String, version: Int): ExpenseRows {
    val method = wireMethod()
    return ExpenseRows(
        ExpenseEntity(
            id = id.value,
            tripId = tripId.value,
            kind = if (kind == ExpenseKind.TRANSFER) ApiKind.TRANSFER.value else ApiKind.EXPENSE.value,
            title = title,
            amount = amount.amount,
            currency = amount.currency.code,
            fxRate = fxRate,
            fxSource = fxSource?.value,
            amountBase = amountBase.amount,
            category = (category ?: Category.OTHER).key,
            spentAt = dbTime(spentAt.toJavaInstant()),
            splitMethod = method.value,
            note = note,
            createdByMemberId = createdBy.value,
            createdAt = createdAt,
            updatedAt = updatedAt,
            deletedAt = null,
            version = version,
        ),
        payers.map { ExpensePayerEntity(id.value, it.memberId.value, it.amount, it.amountBase) },
        splits.map { ExpenseSplitEntity(id.value, it.memberId.value, it.input(method), it.amount, it.amountBase) },
    )
}

internal fun Category.toApi() = ExpenseCategory.entries.firstOrNull { it.value == key } ?: ExpenseCategory.OTHER

/** Server reason of a rejected outbox row (`last_error` = ErrorCode name) → SCR-025 copy. */
internal fun rejectReason(lastError: String?): RejectReason? = when (lastError) {
    "TRIP_LOCKED" -> RejectReason.TRIP_LOCKED
    "FORBIDDEN_ROLE" -> RejectReason.FORBIDDEN
    "VALIDATION_FAILED", "SPLIT_SUM_MISMATCH" -> RejectReason.VALIDATION
    "NOT_FOUND" -> RejectReason.NOT_MEMBER
    else -> null
}
