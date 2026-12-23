package com.capybanana.tripbunch.core.sync

import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.database.TripEntity
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first

/** What another member just did, seen in a delta pull; :app shows it as an in-app banner (14-notify). Names null = member gone. */
sealed interface RemoteEvent {
    val tripId: String
    val tripTitle: String

    data class ChatMessage(
        override val tripId: String,
        override val tripTitle: String,
        val senderMemberId: String,
        val senderName: String?,
        val text: String,
    ) : RemoteEvent

    /** [myShare]: my split line (zero when I only paid). */
    data class ExpenseCreated(
        override val tripId: String,
        override val tripTitle: String,
        val expenseId: String,
        val actorName: String?,
        val title: String,
        val amount: Money,
        val myShare: Money,
    ) : RemoteEvent

    /** Pending plan after the end: [owe] / [receive] are my totals, [oweTo] is set when I owe exactly one person. */
    data class TripEnded(
        override val tripId: String,
        override val tripTitle: String,
        val ownerName: String?,
        val owe: Money,
        val oweTo: String?,
        val receive: Money,
    ) : RemoteEvent

    data class PaidToMe(override val tripId: String, override val tripTitle: String, val fromName: String?, val amount: Money) : RemoteEvent

    data class TripSettled(override val tripId: String, override val tripTitle: String) : RemoteEvent

    data class TripArchived(override val tripId: String, override val tripTitle: String, val ownerName: String?) : RemoteEvent

    /** Someone asked to join a trip I own (realtime, not a pull): as the placeholder [claimName] or with [newName]. */
    data class JoinRequested(
        override val tripId: String,
        override val tripTitle: String,
        val requesterName: String,
        val claimName: String?,
        val newName: String?,
    ) : RemoteEvent
}

/**
 * Turns pulled changes into [RemoteEvent]s by comparing the local row before and after apply: what this device wrote
 * itself is already local, so its echo is no transition. [isNew] runs inside the pull transaction before apply;
 * [resolve] runs after the trip's pull committed and reads the payload from Room.
 */
internal class RemoteEvents(private val db: AppDatabase) {
    private val _events = MutableSharedFlow<RemoteEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<RemoteEvent> = _events

    fun emit(event: RemoteEvent) {
        _events.tryEmit(event)
    }

    /** Before apply: a row this device did not have yet (chat, expense) or a settlement not yet paid. */
    suspend fun isNew(item: ChangeItem): Boolean = !item.isDelete && when (item.entity) {
        "chat_messages" -> db.chat().message(item.id) == null
        "expenses" -> db.expenses().expense(item.id) == null
        "settlements" -> db.settlements().settlement(item.id)?.status != PAID
        else -> false
    }

    /** After the trip's pull: emits the events of [items] (from [isNew]) and of the trip row's change since [before]. */
    suspend fun resolve(tripId: String, before: TripEntity?, items: List<ChangeItem>) {
        val trip = db.trips().trip(tripId)?.takeIf { it.deletedAt == null } ?: return
        val me = trip.myMemberId
        val members = db.trips().observeMembers(tripId).first()
        fun name(id: String) = members.firstOrNull { it.id == id }?.displayName
        val ownerName = members.firstOrNull { it.role == OWNER && it.leftAt == null }?.displayName
        val base = CurrencyCode(trip.baseCurrency)
        val title = trip.title
        val events = mutableListOf<RemoteEvent>()
        for (item in items) {
            when (item.entity) {
                "chat_messages" -> db.chat().message(item.id)?.takeIf { it.senderMemberId != me }?.let {
                    events += RemoteEvent.ChatMessage(tripId, title, it.senderMemberId, name(it.senderMemberId), it.body)
                }
                "expenses" -> {
                    val e = db.expenses().expense(item.id)?.takeIf { it.deletedAt == null && it.kind != TRANSFER && it.createdByMemberId != me } ?: continue
                    val share = db.expenses().splits(e.id).firstOrNull { it.memberId == me }
                    if (share == null && db.expenses().payers(e.id).none { it.memberId == me }) continue
                    events += RemoteEvent.ExpenseCreated(tripId, title, e.id, name(e.createdByMemberId), e.title, Money(e.amountBase, base), Money(share?.amountBase ?: 0, base))
                }
                "settlements" -> db.settlements().settlement(item.id)?.takeIf { it.status == PAID && it.toMemberId == me }?.let {
                    events += RemoteEvent.PaidToMe(tripId, title, name(it.fromMemberId), Money(it.amount, base))
                }
            }
        }
        if (before != null) {
            val notOwner = trip.myRole != OWNER
            if (before.status == ONGOING && trip.status == SETTLING && notOwner) {
                val open = db.settlements().observeSettlements(tripId).first().filter { it.status == PENDING }
                val mine = open.filter { it.fromMemberId == me }
                events += RemoteEvent.TripEnded(
                    tripId, title, ownerName,
                    owe = Money(mine.sumOf { it.amount }, base),
                    oweTo = mine.map { it.toMemberId }.distinct().singleOrNull()?.let { name(it) },
                    receive = Money(open.filter { it.toMemberId == me }.sumOf { it.amount }, base),
                )
            }
            if (before.status != SETTLED && trip.status == SETTLED) events += RemoteEvent.TripSettled(tripId, title)
            if (before.archivedAt == null && trip.archivedAt != null && notOwner) events += RemoteEvent.TripArchived(tripId, title, ownerName)
        }
        events.forEach { _events.tryEmit(it) }
    }

    private companion object {
        const val PAID = "paid"
        const val PENDING = "pending"
        const val OWNER = "owner"
        const val ONGOING = "ongoing"
        const val SETTLING = "settling"
        const val SETTLED = "settled"
        const val TRANSFER = "transfer"
    }
}
