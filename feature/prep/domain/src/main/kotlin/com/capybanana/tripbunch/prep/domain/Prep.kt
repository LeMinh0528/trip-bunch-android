package com.capybanana.tripbunch.prep.domain

import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** `task` = Việc cần làm (may have a due date), `item` = Đồ mang chung (SCR-036). */
enum class PrepKind { TASK, ITEM }

/** One row of the trip's Chuẩn bị list. [assigneeId] is null when nobody took it (or its taker left the trip). */
data class PrepItem(
    val id: String,
    val tripId: TripId,
    val kind: PrepKind,
    val title: String,
    val note: String?,
    val assigneeId: MemberId?,
    val dueDate: LocalDate?,
    val doneAt: Instant?,
    val doneById: MemberId?,
    val createdById: MemberId,
    val createdAt: Instant,
    /** PENDING while my change is in the outbox ("Chờ đồng bộ"), REJECTED when SCR-025 has to sort it out. */
    val syncStatus: SyncStatus,
) {
    val isDone: Boolean get() = doneAt != null
}

/** What the add / edit sheet produces. [dueDate] is dropped for [PrepKind.ITEM]. */
data class PrepDraft(
    val kind: PrepKind,
    val title: String,
    val note: String? = null,
    val assigneeId: MemberId? = null,
    val dueDate: LocalDate? = null,
)

/** Room-first, offline-capable (outbox): every write shows at once; the sync engine sends it in order. */
interface PrepRepository {
    fun observeItems(tripId: TripId): Flow<List<PrepItem>>

    suspend fun create(tripId: TripId, draft: PrepDraft)

    /** Sends only what changed: the fields, then the assignee. */
    suspend fun update(item: PrepItem, draft: PrepDraft)

    suspend fun setDone(item: PrepItem, done: Boolean, by: MemberId)

    suspend fun assign(item: PrepItem, memberId: MemberId?)

    suspend fun delete(item: PrepItem)

    /** Someone else took the item first (409 on "Tôi nhận"): the trip and who holds it now. */
    val claimLost: Flow<Pair<TripId, MemberId?>>
}

/** Rules of SCR-036 §1.1, §1.2 that need no Android. */
object PrepRules {
    const val MAX_TITLE = 80
    const val MAX_NOTE = 300
    const val MAX_ITEMS = 300
    private const val DUE_SOON_DAYS = 3

    /** Not done first by due date (none last), then the order they were added. */
    fun sorted(items: List<PrepItem>): List<PrepItem> =
        items.sortedWith(compareBy<PrepItem>({ it.dueDate == null }, { it.dueDate }, { it.createdAt }, { it.id }))

    /** "Đã xong": newest done first. */
    fun doneFirst(items: List<PrepItem>): List<PrepItem> = items.sortedByDescending { it.doneAt }

    /** The progress card's one line: the first that holds (SCR-036 §1.2). */
    fun hint(items: List<PrepItem>, me: MemberId, today: LocalDate): PrepHint? {
        val open = items.filter { !it.isDone }
        if (open.isEmpty()) return null
        open.filter { it.dueDate != null && it.dueDate < today }.minByOrNull { it.dueDate!! }?.let { return PrepHint.Overdue(it.title) }
        open.count { it.assigneeId == null }.takeIf { it > 0 }?.let { return PrepHint.Unclaimed(it) }
        open.count { it.assigneeId == me }.takeIf { it > 0 }?.let { return PrepHint.Mine(it) }
        val soon = today.plus(DatePeriod(days = DUE_SOON_DAYS))
        open.filter { it.dueDate != null && it.dueDate <= soon }.minByOrNull { it.dueDate!! }?.let { return PrepHint.DueSoon(it.title, it.dueDate!!) }
        return PrepHint.Left(open.size)
    }
}

sealed interface PrepHint {
    data class Overdue(val title: String) : PrepHint
    data class Unclaimed(val count: Int) : PrepHint
    data class Mine(val count: Int) : PrepHint
    data class DueSoon(val title: String, val date: LocalDate) : PrepHint
    data class Left(val count: Int) : PrepHint
}
