package com.capybanana.tripbunch.chat.domain.model

import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import kotlinx.datetime.Instant

/** One text message of the trip's group chat (CHAT.md, bản text). */
data class ChatMessage(
    /** UUIDv7 made by the sender's app: a resend keeps it, the server never duplicates it (R10). */
    val id: String,
    val tripId: TripId,
    val senderMemberId: MemberId,
    /** Name in the trip now; null when the member row is gone ("Người dùng đã xoá", BR-CHAT-03). */
    val senderName: String?,
    val body: String,
    /** Server time once sent; device time while pending (R9: pending messages are listed last anyway). */
    val createdAt: Instant,
    /** PENDING while in the outbox ("đang gửi", also on 429), REJECTED on 409 / 403 / 422. */
    val syncStatus: SyncStatus,
)
