package com.capybanana.tripbunch.chat.data

import com.capybanana.tripbunch.core.network.generated.models.ChatMessage as ApiChatMessage
import com.capybanana.tripbunch.core.network.generated.models.MessageCreate
import com.capybanana.tripbunch.core.sync.ChangeItem
import com.capybanana.tripbunch.core.sync.Mutation
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncParticipant
import kotlinx.datetime.toJavaInstant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

/**
 * The chat part of the sync engine: `chat_messages` from delta pull (realtime `chat.upserted` → pull of that trip), the
 * `chat_message` outbox (POST, idempotent by id; 429 stays queued with backoff, 409 / 403 / 422 → rejected: engine rules).
 */
internal class ChatSync(private val s: ChatStore) : SyncParticipant {
    private val dao = s.dao

    override val entities = setOf("chat_messages")
    override val outbox = setOf(SyncEntity.CHAT_MESSAGE)

    /** Messages are never edited (version stays 1): the server copy simply replaces the row. */
    override suspend fun apply(item: ChangeItem) {
        val data = item.data
        if (data == null) dao.delete(item.id) else dao.upsert(listOf(s.json.decodeFromJsonElement(ApiChatMessage.serializer(), data).toEntity()))
    }

    /** A full reload carries no chat (it comes from `/messages`): keep the rows; drop them only when the trip is gone. */
    override suspend fun clearTrip(tripId: String, gone: Boolean) {
        if (gone) dao.deleteTrip(tripId)
    }

    override suspend fun send(mutation: Mutation): suspend () -> Unit {
        val body = s.json.decodeFromString(MessageCreate.serializer(), mutation.payload)
        val at = OffsetDateTime.ofInstant(mutation.clientAt.toJavaInstant(), ZoneOffset.UTC)
        val sent = s.network.call { s.api.sendMessage(UUID.fromString(mutation.tripId), body, at) }
        return { dao.upsert(listOf(sent.toEntity())) } // server created_at replaces the device time (FR-SYNC-04)
    }

    /** SCR-025 shows the text itself: the local row may already be gone (trip archived). */
    override suspend fun label(mutation: Mutation): String =
        runCatching { s.json.decodeFromString(MessageCreate.serializer(), mutation.payload).body }.getOrDefault(mutation.entityId)

    /** "Huỷ" (SYN-06): the message was never sent, so it leaves the room too. */
    override suspend fun discarded(mutation: Mutation) = dao.delete(mutation.entityId)
}
