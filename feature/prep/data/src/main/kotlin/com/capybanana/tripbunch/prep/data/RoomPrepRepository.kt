package com.capybanana.tripbunch.prep.data

import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.database.PrepItemEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.UuidV7
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.network.generated.apis.PrepApi
import com.capybanana.tripbunch.core.network.generated.models.PrepAssignee
import com.capybanana.tripbunch.core.network.generated.models.PrepItem as ApiPrepItem
import com.capybanana.tripbunch.core.network.generated.models.PrepItemCreate
import com.capybanana.tripbunch.core.network.generated.models.PrepItemKind
import com.capybanana.tripbunch.core.sync.ChangeItem
import com.capybanana.tripbunch.core.sync.Mutation
import com.capybanana.tripbunch.core.sync.SyncEngine
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncOp
import com.capybanana.tripbunch.core.sync.SyncParticipant
import com.capybanana.tripbunch.prep.domain.PrepDraft
import com.capybanana.tripbunch.prep.domain.PrepItem
import com.capybanana.tripbunch.prep.domain.PrepKind
import com.capybanana.tripbunch.prep.domain.PrepRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaInstant
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/** Room table + generated API + engine, shared by the repository and the sync participant. */
internal class PrepStore(val network: Network, val db: AppDatabase, val engine: SyncEngine, val clock: Clock) {
    val api = network.api(::PrepApi)
    val dao = db.prep()
    val json = network.json
    val claimLost = MutableSharedFlow<Pair<TripId, MemberId?>>(extraBufferCapacity = 4)

    /** Outbox rows of item [id] other than [exceptOpId]. */
    suspend fun pending(id: String, exceptOpId: String? = null): Boolean =
        db.outbox().all().any { it.entity == PREP && it.entityId == id && it.opId != exceptOpId }

    companion object {
        val PREP = SyncEntity.PREP_ITEM.name.lowercase()
    }
}

internal fun ApiPrepItem.toEntity() = PrepItemEntity(
    id = id.toString(),
    tripId = tripId.toString(),
    kind = kind.value,
    title = title,
    note = note,
    assigneeMemberId = assigneeMemberId?.toString(),
    dueDate = dueDate?.toString(),
    doneAt = doneAt?.let { dbTime(it.toInstant()) },
    doneByMemberId = doneByMemberId?.toString(),
    createdByMemberId = createdByMemberId.toString(),
    createdAt = dbTime(createdAt.toInstant()),
    version = version,
)

private fun PrepKind.api() = if (this == PrepKind.TASK) PrepItemKind.TASK else PrepItemKind.ITEM

/**
 * Chuẩn bị on Room: reads observe Room (offline), every write is a Room change + an outbox row in one transaction.
 * UPDATE payloads say what they are: `{"action": "edit", "fields": {…}}`, `done`, `undone`, `{"action": "assign", "member_id"}`.
 */
internal class RoomPrepRepository(private val s: PrepStore) : PrepRepository {
    private val dao = s.dao

    override val claimLost: Flow<Pair<TripId, MemberId?>> = s.claimLost

    override fun observeItems(tripId: TripId): Flow<List<PrepItem>> = combine(dao.observeItems(tripId.value), s.db.outbox().observeAll()) { rows, outbox ->
        val status = outbox.filter { it.entity == PrepStore.PREP && it.tripId == tripId.value }.groupBy { it.entityId }
            .mapValues { (_, list) -> if (list.any { it.status == "rejected" }) SyncStatus.REJECTED else SyncStatus.PENDING }
        rows.map { r ->
            PrepItem(
                id = r.id, tripId = TripId(r.tripId), kind = if (r.kind == "item") PrepKind.ITEM else PrepKind.TASK, title = r.title,
                note = r.note, assigneeId = r.assigneeMemberId?.let(::MemberId), dueDate = r.dueDate?.let(LocalDate::parse),
                doneAt = r.doneAt?.let(Instant::parse), doneById = r.doneByMemberId?.let(::MemberId), createdById = MemberId(r.createdByMemberId),
                createdAt = Instant.parse(r.createdAt), syncStatus = status[r.id] ?: SyncStatus.SYNCED,
            )
        }
    }

    override suspend fun create(tripId: TripId, draft: PrepDraft) {
        val me = s.db.trips().trip(tripId.value)?.myMemberId ?: return
        val now = s.clock.now()
        val id = UuidV7.generate(now.toEpochMilliseconds())
        val due = draft.dueDate.takeIf { draft.kind == PrepKind.TASK }
        val body = PrepItemCreate(
            id = UUID.fromString(id), title = draft.title.trim(), kind = draft.kind.api(), note = draft.note?.trim()?.ifEmpty { null },
            assigneeMemberId = draft.assigneeId?.let { UUID.fromString(it.value) }, dueDate = due?.let { java.time.LocalDate.parse(it.toString()) },
        )
        s.engine.record(tripId.value, SyncEntity.PREP_ITEM, id, SyncOp.CREATE, s.json.encodeToString(PrepItemCreate.serializer(), body)) {
            dao.upsert(
                PrepItemEntity(
                    id, tripId.value, body.kind!!.value, body.title, body.note, draft.assigneeId?.value, due?.toString(),
                    doneAt = null, doneByMemberId = null, createdByMemberId = me, createdAt = dbTime(now.toJavaInstant()), version = 1,
                ),
            )
        }
    }

    override suspend fun update(item: PrepItem, draft: PrepDraft) {
        val row = dao.item(item.id) ?: return
        val due = draft.dueDate.takeIf { draft.kind == PrepKind.TASK }
        val note = draft.note?.trim()?.ifEmpty { null }
        val fields = buildJsonObject {
            if (draft.kind != item.kind) put("kind", draft.kind.api().value)
            if (draft.title.trim() != item.title) put("title", draft.title.trim())
            if (note != item.note) put("note", note?.let(::JsonPrimitive) ?: JsonNull)
            if (due != item.dueDate) put("due_date", due?.let { JsonPrimitive(it.toString()) } ?: JsonNull)
        }
        if (fields.isNotEmpty()) {
            val payload = buildJsonObject { put("action", "edit"); put("fields", fields) }.toString()
            s.engine.record(item.tripId.value, SyncEntity.PREP_ITEM, item.id, SyncOp.UPDATE, payload) {
                dao.upsert(row.copy(kind = draft.kind.api().value, title = draft.title.trim(), note = note, dueDate = due?.toString()))
            }
        }
        if (draft.assigneeId != item.assigneeId) assign(item, draft.assigneeId)
    }

    override suspend fun setDone(item: PrepItem, done: Boolean, by: MemberId) {
        val row = dao.item(item.id) ?: return
        val payload = buildJsonObject { put("action", if (done) "done" else "undone") }.toString()
        s.engine.record(item.tripId.value, SyncEntity.PREP_ITEM, item.id, SyncOp.UPDATE, payload) {
            dao.upsert(
                if (done) row.copy(doneAt = dbTime(s.clock.now().toJavaInstant()), doneByMemberId = by.value) else row.copy(doneAt = null, doneByMemberId = null),
            )
        }
    }

    override suspend fun assign(item: PrepItem, memberId: MemberId?) {
        val row = dao.item(item.id) ?: return
        val payload = buildJsonObject { put("action", "assign"); put("member_id", memberId?.value) }.toString()
        s.engine.record(item.tripId.value, SyncEntity.PREP_ITEM, item.id, SyncOp.UPDATE, payload) {
            dao.upsert(row.copy(assigneeMemberId = memberId?.value))
        }
    }

    override suspend fun delete(item: PrepItem) {
        s.engine.record(item.tripId.value, SyncEntity.PREP_ITEM, item.id, SyncOp.DELETE, "{}") { dao.delete(item.id) }
    }
}

/**
 * The prep part of the sync engine: `prep_items` from delta pull (realtime `prep_item.*` → pull of that trip) and the
 * `prep_item` outbox. Items with changes still queued keep their local copy (pulls skip them); the 2xx of the last one
 * overwrites it. Last write wins on the server, except "Tôi nhận" on a taken item: 409 with the item as it is.
 */
internal class PrepSync(private val s: PrepStore) : SyncParticipant {
    private val dao = s.dao
    private val json = s.json

    override val entities = setOf("prep_items")
    override val outbox = setOf(SyncEntity.PREP_ITEM)

    /** The lost claim gets its own snackbar ("{tên} đã nhận mục này"), not `sync_taken_latest`. */
    override val explainsConflicts = setOf(SyncEntity.PREP_ITEM)

    override suspend fun apply(item: ChangeItem) {
        if (s.pending(item.id)) return
        val data = item.data?.let { json.decodeFromJsonElement(ApiPrepItem.serializer(), it) }
        if (data == null || data.deletedAt != null) return dao.delete(item.id)
        val local = dao.item(item.id)
        if (local == null || data.version >= local.version) dao.upsert(data.toEntity())
    }

    override suspend fun clearTrip(tripId: String, gone: Boolean) {
        if (gone) return dao.deleteTrip(tripId)
        dao.items(tripId).filter { !s.pending(it.id) }.forEach { dao.delete(it.id) }
    }

    override suspend fun send(mutation: Mutation): suspend () -> Unit {
        val id = UUID.fromString(mutation.entityId)
        val result: ApiPrepItem? = try {
            when (mutation.op) {
                SyncOp.CREATE -> s.network.call {
                    s.api.createPrepItem(UUID.fromString(mutation.tripId), json.decodeFromString(PrepItemCreate.serializer(), mutation.payload))
                }
                SyncOp.UPDATE -> update(id, json.parseToJsonElement(mutation.payload).jsonObject, mutation)
                SyncOp.DELETE -> {
                    s.network.call { s.api.deletePrepItem(id) }
                    null
                }
            }
        } catch (e: AppException) {
            // Someone deleted it meanwhile: my change has nothing left to change.
            if (e.code != ErrorCode.NOT_FOUND || mutation.op == SyncOp.CREATE) throw e
            null
        }
        return { if (result == null) dao.delete(mutation.entityId) else putOwn(result, mutation.opId) }
    }

    private suspend fun update(id: UUID, p: JsonObject, mutation: Mutation): ApiPrepItem = when (p["action"]?.jsonPrimitive?.content) {
        "done" -> s.network.call { s.api.markPrepItemDone(id, OffsetDateTime.ofInstant(mutation.clientAt.toJavaInstant(), ZoneOffset.UTC)) }
        "undone" -> s.network.call { s.api.markPrepItemUndone(id) }
        "assign" -> s.network.call {
            s.api.setPrepItemAssignee(id, PrepAssignee(p["member_id"]?.jsonPrimitive?.contentOrNull?.let(UUID::fromString)))
        }
        else -> json.decodeFromJsonElement(ApiPrepItem.serializer(), s.network.patchJson("/prep-items/$id", p["fields"]!!.jsonObject)!!)
    }

    /** 409 (only "Tôi nhận" can lose): the server's item, and the snackbar of who holds it. */
    override suspend fun applyCurrent(mutation: Mutation, current: String?) {
        val item = current?.let { json.decodeFromString(ApiPrepItem.serializer(), it) } ?: return
        putOwn(item, mutation.opId)
        s.claimLost.tryEmit(TripId(mutation.tripId) to item.assigneeMemberId?.let { MemberId(it.toString()) })
    }

    override suspend fun label(mutation: Mutation): String = dao.item(mutation.entityId)?.title
        ?: runCatching { json.decodeFromString(PrepItemCreate.serializer(), mutation.payload).title }.getOrDefault(mutation.entityId)

    /**
     * "Huỷ" in SCR-025: an item that never reached the server goes.
     * ponytail: a dropped edit / tick stays on this device until the item changes again (as for places); reset the
     * trip's cursor here if testers see it.
     */
    override suspend fun discarded(mutation: Mutation) {
        if (mutation.op == SyncOp.CREATE) dao.delete(mutation.entityId)
    }

    /** My own 2xx, unless a later change of the same item is still queued (its local copy wins until it is sent). */
    private suspend fun putOwn(item: ApiPrepItem, opId: String) {
        if (s.pending(item.id.toString(), exceptOpId = opId)) return
        if (item.deletedAt != null) dao.delete(item.id.toString()) else dao.upsert(item.toEntity())
    }
}

/** Public builder: the Room repository, plugged into the sync engine. */
fun prepRepository(network: Network, db: AppDatabase, engine: SyncEngine, clock: Clock = Clock.System): PrepRepository {
    val store = PrepStore(network, db, engine, clock)
    engine.register(PrepSync(store))
    return RoomPrepRepository(store)
}
