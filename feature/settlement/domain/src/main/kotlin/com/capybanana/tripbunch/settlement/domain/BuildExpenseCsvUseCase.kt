package com.capybanana.tripbunch.settlement.domain

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.money.Currencies
import com.capybanana.tripbunch.expense.domain.ExpenseRepository
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import kotlinx.coroutines.flow.first
import kotlinx.datetime.toLocalDateTime
import kotlin.math.absoluteValue

/** Localised column / row labels supplied by the UI (`csv_*` keys). */
class CsvLabels(
    val date: String,
    val item: String,
    val category: String,
    val kind: String,
    val originalAmount: String,
    val originalCurrency: String,
    val fx: String,
    /** Already contains the base currency, e.g. "Số tiền (VND)". */
    val amountBase: String,
    val paid: (memberName: String) -> String,
    val share: (memberName: String) -> String,
    val total: String,
    val settled: String,
    val remaining: String,
    val categoryName: (Category) -> String,
    val kindName: (ExpenseKind) -> String,
)

data class ExpenseCsv(val content: String, val unsyncedCount: Int)

/**
 * FR-EXP-23 / Data Contracts §8: one row per expense, two columns per member (paid / share, base),
 * then Total, Settled, Remaining rows. UTF-8 BOM + RFC 4180. Built on device so it works offline.
 */
class BuildExpenseCsvUseCase(
    private val observeMoney: ObserveTripMoneyUseCase,
    private val expenses: ExpenseRepository,
) {
    suspend operator fun invoke(tripId: TripId, labels: CsvLabels): ExpenseCsv {
        val money = observeMoney(tripId).first()
        val list = expenses.observeExpenses(tripId).first().sortedBy { it.spentAt }
        val members = money.members
        val zone = money.trip.timeZone

        val header = listOf(
            labels.date, labels.item, labels.category, labels.kind, labels.originalAmount,
            labels.originalCurrency, labels.fx, labels.amountBase,
        ) + members.flatMap { listOf(labels.paid(it.displayName), labels.share(it.displayName)) }

        val rows = list.map { e ->
            listOf(
                e.spentAt.toLocalDateTime(zone).date.toString(),
                e.title,
                e.category?.let(labels.categoryName).orEmpty(),
                labels.kindName(e.kind),
                plain(e.amount),
                e.amount.currency.code,
                e.fxRate,
                plain(e.amountBase),
            ) + members.flatMap { m -> listOf(plain(e.paidBaseBy(m.id), e.amountBase), plain(e.shareBaseOf(m.id), e.amountBase)) }
        }
        val pad = List(8) { "" }
        val totalRow = listOf(labels.total) + pad.drop(1) + money.balances.flatMap { listOf(plain(it.paid), plain(it.share)) }
        val settledRow = listOf(labels.settled) + pad.drop(1) + money.balances.flatMap { listOf(plain(it.settledNet), "") }
        val remainingRow = listOf(labels.remaining) + pad.drop(1) + money.balances.flatMap { listOf(plain(it.balance), "") }

        val content = (listOf(header) + rows + listOf(totalRow, settledRow, remainingRow))
            .joinToString(separator = "\r\n", postfix = "\r\n") { row -> row.joinToString(",", transform = ::escape) }
        return ExpenseCsv(content = "﻿" + content, unsyncedCount = list.count { it.syncStatus != SyncStatus.SYNCED })
    }

    private fun plain(amount: Long, like: Money): String = plain(Money(amount, like.currency))

    /** Minor units → "1234.50" (no grouping, '.' decimal) so spreadsheets parse it. */
    private fun plain(money: Money): String {
        val exp = Currencies.exponent(money.currency)
        val abs = money.amount.absoluteValue
        val sign = if (money.amount < 0) "-" else ""
        if (exp == 0) return sign + abs
        var divisor = 1L
        repeat(exp) { divisor *= 10 }
        return sign + (abs / divisor) + "." + (abs % divisor).toString().padStart(exp, '0')
    }

    private fun escape(field: String): String =
        if (field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + field.replace("\"", "\"\"") + "\"" else field
}
