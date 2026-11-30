package com.capybanana.tripbunch.expense.data

import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.network.generated.models.ExpenseCreate
import com.capybanana.tripbunch.core.network.generated.models.Expense as ApiExpense
import com.capybanana.tripbunch.core.sync.ChangeItem
import com.capybanana.tripbunch.core.sync.Mutation
import com.capybanana.tripbunch.core.sync.SyncEngine
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncOp
import com.capybanana.tripbunch.core.sync.SyncParticipant
import com.capybanana.tripbunch.expense.domain.ExpenseRepository
import kotlinx.datetime.Clock
import kotlinx.datetime.toJavaInstant
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/** The expense part of the sync engine: `expenses` (+ payer / split lines) in Room, the `expense` outbox. */
internal class ExpenseSync(private val s: ExpenseStore) : SyncParticipant {
    private val dao = s.dao

    override val entities = setOf("expenses")
    override val outbox = setOf(SyncEntity.EXPENSE)

    /** An expense with rows still in the outbox keeps its local draft; the 2xx of the send overwrites it. */
    override suspend fun apply(item: ChangeItem) {
        if (item.id in s.pendingIds()) return
        val expense = item.data?.let { s.json.decodeFromJsonElement(ApiExpense.serializer(), it) }
        val local = dao.expense(item.id)
        when {
            expense == null || expense.deletedAt != null -> dao.delete(item.id)
            local == null || expense.version > local.version -> put(expense)
        }
    }

    /** Full reload keeps expenses with unsent changes (their local draft is the only copy); leaving drops everything. */
    override suspend fun clearTrip(tripId: String, gone: Boolean) {
        val keep = if (gone) emptySet() else s.pendingIds()
        dao.expenses(tripId).filter { it.id !in keep }.forEach { dao.delete(it.id) }
    }

    override suspend fun send(mutation: Mutation): suspend () -> Unit {
        val id = UUID.fromString(mutation.entityId)
        val at = OffsetDateTime.ofInstant(mutation.clientAt.toJavaInstant(), ZoneOffset.UTC)
        // The local row's version: my previous change's 2xx already moved it, so a second edit does not 409 against my
        // own first one. Pulls skip pending expenses, so it is still the version I edited from.
        val version = dao.expense(mutation.entityId)?.version ?: mutation.baseVersion ?: 1
        return when (mutation.op) {
            SyncOp.CREATE -> {
                val body = s.json.decodeFromString(ExpenseCreate.serializer(), mutation.payload)
                val expense = s.network.call { s.api.createExpense(UUID.fromString(mutation.tripId), body, at) }
                ({ putOwn(expense) })
            }
            SyncOp.UPDATE -> {
                val body = JsonObject(s.json.parseToJsonElement(mutation.payload).jsonObject + ("version" to JsonPrimitive(version)))
                val res = s.network.patchJson("/expenses/$id", body, mapOf("X-Client-At" to at.toString()))
                val expense = s.json.decodeFromJsonElement(ApiExpense.serializer(), res!!)
                ({ putOwn(expense) })
            }
            SyncOp.DELETE -> {
                try {
                    s.network.call { s.api.deleteExpense(id, version, at) }
                } catch (e: AppException) {
                    if (e.code != ErrorCode.NOT_FOUND) throw e // already gone = done
                }
                ({ dao.delete(mutation.entityId) })
            }
        }
    }

    /** 409: the server's expense replaces the local draft (FR-SYNC-04); a delete that lost shows the expense again. */
    override suspend fun applyCurrent(mutation: Mutation, current: String?) {
        val expense = current?.let { s.json.decodeFromString(ApiExpense.serializer(), it) } ?: return
        if (expense.deletedAt != null) dao.delete(mutation.entityId) else put(expense)
    }

    override suspend fun label(mutation: Mutation): String = dao.expense(mutation.entityId)?.title ?: mutation.entityId

    private suspend fun put(expense: ApiExpense) = expense.toRows().let { dao.put(it.expense, it.payers, it.splits) }

    /** My own 2xx overwrites the rows, except a later delete still in the outbox keeps its tombstone. */
    private suspend fun putOwn(expense: ApiExpense) {
        val tombstone = dao.expense(expense.id.toString())?.deletedAt
        val rows = expense.toRows()
        dao.put(rows.expense.let { if (tombstone != null) it.copy(deletedAt = tombstone) else it }, rows.payers, rows.splits)
    }
}

/** Public builder: the Room repository, plugged into the sync engine. */
fun expenseRepository(network: Network, db: AppDatabase, engine: SyncEngine, clock: Clock = Clock.System): ExpenseRepository {
    val store = ExpenseStore(network, db, engine, clock)
    engine.register(ExpenseSync(store))
    return RoomExpenseRepository(store)
}
