package com.capybanana.tripbunch.expense.data

import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.database.ExpenseEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.money.Currencies
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.network.generated.apis.ExpensesApi
import com.capybanana.tripbunch.core.network.generated.models.ExpenseCreate
import com.capybanana.tripbunch.core.network.generated.models.FxSource
import com.capybanana.tripbunch.core.network.generated.models.Expense as ApiExpense
import com.capybanana.tripbunch.core.sync.SyncEngine
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncOp
import com.capybanana.tripbunch.expense.domain.ExpenseRepository
import com.capybanana.tripbunch.expense.domain.StatsPeriods
import com.capybanana.tripbunch.expense.domain.model.CategoryTotal
import com.capybanana.tripbunch.expense.domain.model.CurrencySpending
import com.capybanana.tripbunch.expense.domain.model.DayTotal
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.ExpenseRevision
import com.capybanana.tripbunch.expense.domain.model.ExpenseStats
import com.capybanana.tripbunch.expense.domain.model.MemberTotal
import com.capybanana.tripbunch.expense.domain.model.RevisionChange
import com.capybanana.tripbunch.expense.domain.model.RevisionField
import com.capybanana.tripbunch.expense.domain.model.SpendingBucket
import com.capybanana.tripbunch.expense.domain.model.SpendingOverview
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import com.capybanana.tripbunch.expense.domain.model.TravelStats
import com.capybanana.tripbunch.expense.domain.model.TripSpending
import com.capybanana.tripbunch.core.network.generated.apis.ExpensesApi.PeriodGetMyStats
import com.capybanana.tripbunch.core.network.generated.apis.ExpensesApi.WeekStartGetMyStats
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.datetime.toJavaInstant
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toKotlinInstant
import kotlinx.datetime.toKotlinLocalDate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

/** Room tables + generated API + engine, shared by the repository and the sync participant. */
internal class ExpenseStore(val network: Network, val db: AppDatabase, val engine: SyncEngine, val clock: Clock) {
    val api = network.api(::ExpensesApi)
    val dao = db.expenses()
    val json = network.json

    fun now(): String = dbTime(clock.now().toJavaInstant())

    /** Expenses with rows still in the outbox (their local draft wins over pulls). */
    suspend fun pendingIds(): Set<String> = db.outbox().all().filter { it.entity == EXPENSE }.map { it.entityId }.toSet()

    companion object {
        const val EXPENSE = "expense"
    }
}

/**
 * Expenses on Room (LOCAL_DATA_MODEL): reads observe Room and work offline; create / edit / delete are offline-capable
 * (Room + outbox in one transaction, Domain Requirements §9.2). Revisions and stats are online server reads.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RoomExpenseRepository(private val s: ExpenseStore) : ExpenseRepository {
    private val dao = s.dao

    /** Outbox state of each expense → PENDING / REJECTED badge + reason (FR-SYNC-05). */
    private val outboxState = s.db.outbox().observeAll().map { rows ->
        rows.filter { it.entity == ExpenseStore.EXPENSE }.groupBy { it.entityId }.mapValues { (_, list) ->
            list.firstOrNull { it.status == "rejected" }?.let { SyncStatus.REJECTED to rejectReason(it.lastError) }
                ?: (SyncStatus.PENDING to null)
        }
    }

    override fun observeExpenses(tripId: TripId): Flow<List<Expense>> = combine(
        dao.observeExpenses(tripId.value),
        dao.observePayers(tripId.value),
        dao.observeSplits(tripId.value),
        s.db.trips().observeTrip(tripId.value),
        outboxState,
    ) { expenses, payers, splits, trip, sync ->
        val base = CurrencyCode(trip?.baseCurrency ?: return@combine emptyList())
        val payersOf = payers.groupBy { it.expenseId }
        val splitsOf = splits.groupBy { it.expenseId }
        expenses.sortedByDescending { it.spentAt }.map { e ->
            val (status, reason) = sync[e.id] ?: (SyncStatus.SYNCED to null)
            e.toDomain(base, payersOf[e.id].orEmpty(), splitsOf[e.id].orEmpty(), status, reason)
        }
    }

    override fun observeExpense(expenseId: ExpenseId): Flow<Expense?> = dao.observeTripOf(expenseId.value).flatMapLatest { trip ->
        if (trip == null) flowOf(null) else observeExpenses(TripId(trip)).map { all -> all.firstOrNull { it.id == expenseId } }
    }

    override suspend fun createExpense(expense: Expense) {
        val source = fxSource(expense, current = null)
        val now = s.now()
        val payload = s.json.encodeToString(ExpenseCreate.serializer(), expense.toCreate(source))
        s.engine.record(expense.tripId.value, SyncEntity.EXPENSE, expense.id.value, SyncOp.CREATE, payload) {
            put(expense.toRows(source, createdAt = now, updatedAt = now, version = 1))
        }
    }

    /** Only the changed fields go out (ExpenseUpdate); payers, splits and split_method travel together. */
    override suspend fun updateExpense(expense: Expense) {
        val cur = current(expense.id)
        val source = fxSource(expense, cur)
        val before = fields(dao.toDomainOf(cur).toCreate(cur.fxSource?.let { v -> FxSource.entries.first { it.value == v } }))
        val after = fields(expense.toCreate(source))
        var changed = after.filter { (key, value) -> before[key] != value }.keys
        if (changed.isEmpty()) return
        if (changed.any { it in LINES }) changed = changed + LINES
        if (changed.any { it in FX }) changed = changed + FX
        val payload = JsonObject(after.filterKeys { it in changed }).toString()
        s.engine.record(cur.tripId, SyncEntity.EXPENSE, cur.id, SyncOp.UPDATE, payload, baseVersion = cur.version) {
            put(expense.toRows(source, createdAt = cur.createdAt, updatedAt = s.now(), version = cur.version))
        }
    }

    override suspend fun deleteExpense(expenseId: ExpenseId) {
        val cur = current(expenseId)
        s.engine.record(cur.tripId, SyncEntity.EXPENSE, cur.id, SyncOp.DELETE, "{}", baseVersion = cur.version) {
            dao.upsertExpense(cur.copy(deletedAt = s.now())) // tombstone until the server accepts the delete
        }
    }

    /** Server snapshots, diffed pairwise into the "Lịch sử sửa" rows (SCR-012). */
    override suspend fun getRevisions(expenseId: ExpenseId): List<ExpenseRevision> {
        val revisions = s.network.call { s.api.listExpenseRevisions(UUID.fromString(expenseId.value)) }.items.sortedBy { it.version }
        val trip = revisions.firstOrNull()?.snapshot?.tripId?.toString()?.let { s.db.trips().trip(it) } ?: return emptyList()
        val zone = runCatching { ZoneId.of(trip.timezone) }.getOrDefault(ZoneId.systemDefault())
        val names = mutableMapOf<String, String>()
        suspend fun name(id: String) = names.getOrPut(id) { s.db.trips().member(id)?.displayName ?: "" }
        return revisions.zipWithNext { prev, cur ->
            ExpenseRevision(
                version = cur.version,
                actorName = name(cur.actorMemberId.toString()),
                createdAt = cur.createdAt.toInstant().toKotlinInstant(),
                changes = diff(prev.snapshot, cur.snapshot, zone) { name(it) },
            )
        }.filter { it.changes.isNotEmpty() }.reversed()
    }

    /** `/expense-stats` totals; counts and member names come from Room. */
    override suspend fun getStats(tripId: TripId): ExpenseStats {
        val stats = s.network.call { s.api.getExpenseStats(UUID.fromString(tripId.value)) }
        val base = CurrencyCode(stats.currency)
        val live = dao.expenses(tripId.value).filter { it.deletedAt == null && it.kind == "expense" }
        val members = live.flatMap { dao.splits(it.id).map { s -> s.memberId } }.distinct()
        fun percent(part: Long) = if (stats.totalSpent == 0L) 0 else ((part * 100 + stats.totalSpent / 2) / stats.totalSpent).toInt()
        return ExpenseStats(
            totalSpent = Money(stats.totalSpent, base),
            estimatedBudget = Money(stats.estimatedBudget, base).takeIf { stats.estimatedBudget > 0 },
            expenseCount = live.size,
            memberCount = members.size,
            byCategory = stats.byCategory.map { CategoryTotal(Category.fromKey(it.category.value), Money(it.amount, base), percent(it.amount)) }
                .sortedByDescending { it.amount.amount },
            byDay = stats.byDay.map { DayTotal(it.date.toKotlinLocalDate(), Money(it.amount, base)) }.sortedBy { it.date },
            byMember = stats.byMember.map {
                MemberTotal(MemberId(it.memberId.toString()), s.db.trips().member(it.memberId.toString())?.displayName ?: "", Money(it.amount, base))
            }.sortedByDescending { it.amount.amount },
        )
    }

    // ponytail: in-memory cache of the last 12 periods (SCR-026 offline), lost on restart; move to Room if testers need it.
    private val overviews = object : LinkedHashMap<String, SpendingOverview>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SpendingOverview>?) = size > 12
    }

    /** `/me/stats` (SCR-026), grouped by base currency. */
    override suspend fun getSpendingOverview(period: StatsPeriod, anchor: LocalDate, weekStart: DayOfWeek): SpendingOverview {
        val key = "$period|$anchor|$weekStart"
        val stats = try {
            s.network.call {
                s.api.getMyStats(
                    PeriodGetMyStats.entries.first { it.name == period.name },
                    anchor.toJavaLocalDate(),
                    WeekStartGetMyStats.entries.first { it.name == weekStart.name.take(3) },
                )
            }
        } catch (e: AppException) {
            synchronized(overviews) { overviews[key] } ?.let { return it }
            throw e
        }
        val range = StatsPeriods.range(period, anchor, weekStart)
        val starts = StatsPeriods.bucketStarts(period, range)
        val currencies = stats.totalsByCurrency.map { total ->
            val cur = CurrencyCode(total.currency)
            val paidByStart = stats.buckets.filter { it.currency == total.currency }.associate { it.start.toKotlinLocalDate() to it.myPaid }
            val share = stats.byCategory.filter { it.currency == total.currency }
            val shareSum = share.sumOf { it.myShare }
            CurrencySpending(
                currency = cur,
                myPaid = Money(total.myPaid, cur),
                myShare = Money(total.myShare, cur),
                tripTotal = Money(total.tripTotal, cur),
                buckets = starts.map { SpendingBucket(it, Money(paidByStart[it] ?: 0, cur)) },
                byCategory = share.map {
                    CategoryTotal(Category.fromKey(it.category.value), Money(it.myShare, cur), if (shareSum == 0L) 0 else ((it.myShare * 100 + shareSum / 2) / shareSum).toInt())
                }.sortedByDescending { it.amount.amount },
                trips = stats.trips.filter { it.baseCurrency == total.currency }.map {
                    TripSpending(
                        tripId = TripId(it.tripId.toString()),
                        title = it.title,
                        icon = TripIcon.fromKey(it.icon.value),
                        color = TripColor.fromKey(it.color.value),
                        isFavorite = it.isFavorite,
                        startDate = it.startDate?.toKotlinLocalDate(),
                        endDate = it.endDate?.toKotlinLocalDate(),
                        destinationName = it.destinationName,
                        daysInPeriod = it.daysInPeriod,
                        myPaid = Money(it.myPaid, cur),
                        myShare = Money(it.myShare, cur),
                    )
                },
            )
        }
        val overview = SpendingOverview(
            period = period,
            start = range.start,
            end = range.endInclusive,
            canGoNext = StatsPeriods.canGoNext(period, anchor, weekStart, s.clock.todayIn(TimeZone.currentSystemDefault())),
            travel = with(stats.travel) { TravelStats(tripCount, dayCount, destinationCount, favoriteCount) },
            currencies = currencies,
            fetchedAt = s.clock.now(),
        )
        synchronized(overviews) { overviews[key] = overview }
        return overview
    }

    private suspend fun put(rows: ExpenseRows) = dao.put(rows.expense, rows.payers, rows.splits)

    private suspend fun current(id: ExpenseId): ExpenseEntity =
        dao.expense(id.value)?.takeIf { it.deletedAt == null } ?: throw AppException(ErrorCode.NOT_FOUND)

    /** Domain view of a row (for diffing an edit against what is stored). */
    private suspend fun com.capybanana.tripbunch.core.database.ExpenseDao.toDomainOf(e: ExpenseEntity): Expense {
        val base = s.db.trips().trip(e.tripId)?.baseCurrency ?: e.currency
        return e.toDomain(CurrencyCode(base), payers(e.id), splits(e.id), SyncStatus.SYNCED, null)
    }

    /**
     * FR-EXP-06: unchanged currency + rate keep the stored source; else the trip's locked rate → `trip`, anything typed
     * → `manual`. ponytail: a prefilled reference rate is sent as `manual` (the form does not pass its source yet).
     */
    private suspend fun fxSource(e: Expense, current: ExpenseEntity?): FxSource? {
        if (e.amount.currency == e.amountBase.currency) return null
        if (current != null && current.currency == e.amount.currency.code && same(current.fxRate, e.fxRate)) {
            current.fxSource?.let { v -> return FxSource.entries.first { it.value == v } }
        }
        val trip = dao.tripRate(e.tripId.value, e.amount.currency.code)
        return if (trip != null && same(trip, e.fxRate)) FxSource.TRIP else FxSource.MANUAL
    }

    private fun same(a: String, b: String) = runCatching { BigDecimal(a).compareTo(BigDecimal(b)) == 0 }.getOrDefault(a == b)

    /** ExpenseCreate JSON without id / kind: the editable fields of ExpenseUpdate. */
    private fun fields(create: ExpenseCreate): JsonObject =
        JsonObject(s.json.encodeToJsonElement(ExpenseCreate.serializer(), create).jsonObject - "id" - "kind")

    /** Field-level changes between two server snapshots, as display strings (SCR-012). */
    private suspend fun diff(a: ApiExpense, b: ApiExpense, zone: ZoneId, name: suspend (String) -> String): List<RevisionChange> {
        val out = mutableListOf<RevisionChange>()
        fun add(field: RevisionField, from: String, to: String) { if (from != to) out += RevisionChange(field, from, to) }
        add(RevisionField.TITLE, a.title, b.title)
        add(RevisionField.AMOUNT, money(a.amount, a.currency), money(b.amount, b.currency))
        // Category key: the UI shows its localized label.
        add(RevisionField.CATEGORY, a.category.value, b.category.value)
        val time = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(zone)
        add(RevisionField.SPENT_AT, time.format(a.spentAt), time.format(b.spentAt))
        suspend fun lines(list: List<Pair<String, Long>>, currency: String) =
            list.map { (id, amount) -> "${name(id)} ${money(amount, currency)}" }.joinToString(", ")
        add(RevisionField.PAYERS, lines(a.payers.map { it.memberId.toString() to it.amount }, a.currency), lines(b.payers.map { it.memberId.toString() to it.amount }, b.currency))
        add(RevisionField.SPLITS, lines(a.splits.map { it.memberId.toString() to it.amount }, a.currency), lines(b.splits.map { it.memberId.toString() to it.amount }, b.currency))
        add(RevisionField.NOTE, a.note.orEmpty(), b.note.orEmpty())
        return out
    }

    private fun money(minor: Long, currency: String): String {
        val exponent = Currencies.exponent(CurrencyCode(currency))
        val format = NumberFormat.getNumberInstance().apply { minimumFractionDigits = exponent; maximumFractionDigits = exponent }
        return format.format(BigDecimal(minor).movePointLeft(exponent)) + " " + currency
    }

    private companion object {
        val LINES = setOf("payers", "splits", "split_method")
        val FX = setOf("currency", "fx_rate", "fx_source")
    }
}
