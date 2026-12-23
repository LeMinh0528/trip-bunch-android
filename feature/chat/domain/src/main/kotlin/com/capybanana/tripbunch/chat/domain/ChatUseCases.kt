package com.capybanana.tripbunch.chat.domain

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId

/** R5: text, 1–2.000 Unicode code points after trim; stored trimmed at both ends (inner line breaks kept). */
object ChatRules {
    const val MAX_LENGTH = 2000

    fun isSendable(body: String): Boolean {
        val trimmed = body.trim()
        return trimmed.isNotEmpty() && trimmed.codePointCount(0, trimmed.length) <= MAX_LENGTH
    }
}

class SendChatMessageUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(tripId: TripId, sender: MemberId, body: String) {
        if (!ChatRules.isSendable(body)) throw AppException(ErrorCode.VALIDATION_FAILED)
        repository.send(tripId, sender, body.trim())
    }
}

/** First page (cursor null) or the next older one; returns the cursor after it, null = no older messages. */
class LoadChatPageUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(tripId: TripId, cursor: String?): String? = repository.loadPage(tripId, cursor)
}
