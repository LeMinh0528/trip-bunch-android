package com.capybanana.tripbunch.chat.data

import android.content.Context
import com.capybanana.tripbunch.chat.domain.ChatRepository
import com.capybanana.tripbunch.chat.domain.model.ChatMessage
import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.database.ChatMessageEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.UuidV7
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.network.generated.apis.ChatApi
import com.capybanana.tripbunch.core.network.generated.models.ChatMessage as ApiChatMessage
import com.capybanana.tripbunch.core.network.generated.models.MessageCreate
import com.capybanana.tripbunch.core.sync.SyncEngine
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncOp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.toJavaInstant
import java.util.UUID

/** Room table + generated API + engine, shared by the repository and the sync participant. */
internal class ChatStore(val network: Network, val db: AppDatabase, val engine: SyncEngine, val clock: Clock) {
    val api = network.api(::ChatApi)
    val dao = db.chat()
    val json = network.json

    companion object {
        const val CHAT_MESSAGE = "chat_message"
        const val PAGE = 50
    }
}

internal fun ApiChatMessage.toEntity() = ChatMessageEntity(
    id = id.toString(),
    tripId = tripId.toString(),
    senderMemberId = senderMemberId.toString(),
    body = body,
    version = version,
    createdAt = dbTime(createdAt.toInstant()),
)

/** Per-trip "chat last read" time, on this device only (14-notify: no "seen" for others); survives restarts. */
internal class ChatReadMarks(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("chat_read", Context.MODE_PRIVATE)
    private val marks = MutableStateFlow(prefs.all.mapValues { Instant.parse(it.value.toString()) })

    fun observe(tripId: String): Flow<Instant?> = marks.map { it[tripId] }.distinctUntilChanged()

    /** Only moves forward. */
    fun set(tripId: String, at: Instant) {
        val now = marks.updateAndGet { old -> if ((old[tripId] ?: Instant.DISTANT_PAST) >= at) old else old + (tripId to at) }
        if (now[tripId] == at) prefs.edit().putString(tripId, at.toString()).apply()
    }
}

/** Reads observe Room (offline); pages are online reads cached in Room; sending is offline-capable (outbox). */
internal class RoomChatRepository(private val s: ChatStore, private val reads: ChatReadMarks) : ChatRepository {
    private val dao = s.dao

    override fun observeMessages(tripId: TripId): Flow<List<ChatMessage>> = combine(
        dao.observeMessages(tripId.value),
        s.db.trips().observeMembers(tripId.value),
        s.db.outbox().observeAll(),
    ) { rows, members, outbox ->
        val names = members.associate { it.id to it.displayName }
        // Outbox order = the order I wrote them in (FR-SYNC-03); its status is the message's send state.
        val unsent = outbox.filter { it.entity == ChatStore.CHAT_MESSAGE && it.tripId == tripId.value }
        val order = unsent.mapIndexed { i, row -> row.entityId to i }.toMap()
        val status = unsent.associate { it.entityId to if (it.status == "rejected") SyncStatus.REJECTED else SyncStatus.PENDING }
        val (pending, sent) = rows.partition { it.id in order }
        (sent + pending.sortedBy { order[it.id] }).map { row ->
            ChatMessage(
                id = row.id,
                tripId = tripId,
                senderMemberId = MemberId(row.senderMemberId),
                senderName = names[row.senderMemberId],
                body = row.body,
                createdAt = Instant.parse(row.createdAt),
                syncStatus = status[row.id] ?: SyncStatus.SYNCED,
            )
        }
    }

    override suspend fun loadPage(tripId: TripId, cursor: String?): String? {
        val page = s.network.call { s.api.listMessages(UUID.fromString(tripId.value), cursor, ChatStore.PAGE) }
        dao.upsert(page.items.map { it.toEntity() })
        return page.nextCursor?.takeIf { page.hasMore != false }
    }

    override suspend fun send(tripId: TripId, sender: MemberId, body: String) {
        val now = s.clock.now()
        val id = UuidV7.generate(now.toEpochMilliseconds())
        val payload = s.json.encodeToString(MessageCreate.serializer(), MessageCreate(UUID.fromString(id), body))
        s.engine.record(tripId.value, SyncEntity.CHAT_MESSAGE, id, SyncOp.CREATE, payload) {
            dao.upsert(listOf(ChatMessageEntity(id, tripId.value, sender.value, body, version = 1, createdAt = dbTime(now.toJavaInstant()))))
        }
    }

    /** No mark yet: start at the newest message seen now (old history is no news; an empty room counts everything). */
    override fun observeHasUnread(tripId: TripId): Flow<Boolean> = combine(
        dao.observeMessages(tripId.value),
        s.db.trips().observeTrip(tripId.value),
        reads.observe(tripId.value),
    ) { rows, trip, read ->
        if (read == null) {
            reads.set(tripId.value, rows.lastOrNull()?.let { Instant.parse(it.createdAt) } ?: Instant.fromEpochMilliseconds(0))
            return@combine false
        }
        val me = trip?.myMemberId ?: return@combine false
        rows.any { it.senderMemberId != me && Instant.parse(it.createdAt) > read }
    }.distinctUntilChanged()

    override fun markRead(tripId: TripId, at: Instant) = reads.set(tripId.value, at)
}

/** Public builder: the Room repository, plugged into the sync engine. */
fun chatRepository(context: Context, network: Network, db: AppDatabase, engine: SyncEngine, clock: Clock = Clock.System): ChatRepository {
    val store = ChatStore(network, db, engine, clock)
    engine.register(ChatSync(store))
    return RoomChatRepository(store, ChatReadMarks(context))
}
