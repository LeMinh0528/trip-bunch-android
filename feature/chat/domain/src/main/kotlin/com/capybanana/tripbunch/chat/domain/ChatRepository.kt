package com.capybanana.tripbunch.chat.domain

import com.capybanana.tripbunch.chat.domain.model.ChatMessage
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Instant

/** Group chat messages: Room is the source of reads; pages come from `GET /messages`, new ones from the sync engine. */
interface ChatRepository {
    /** Oldest first, my unsent messages last in the order I wrote them (R9). */
    fun observeMessages(tripId: TripId): Flow<List<ChatMessage>>

    /** Loads 50 messages older than [cursor] (null = the newest) into Room; returns the cursor of the next older page. */
    suspend fun loadPage(tripId: TripId, cursor: String?): String?

    /** Local row + outbox row in one transaction; the sync engine sends it in the trip's order (CHT-04). */
    suspend fun send(tripId: TripId, sender: MemberId, body: String)

    /** Red dot on the chat button: a message from someone else newer than the last read mark (kept on this device). */
    fun observeHasUnread(tripId: TripId): Flow<Boolean>

    /** The chat is on screen showing messages up to [at]: moves the read mark forward. */
    fun markRead(tripId: TripId, at: Instant)
}
