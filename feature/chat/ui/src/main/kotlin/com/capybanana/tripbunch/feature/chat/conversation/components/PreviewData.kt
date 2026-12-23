package com.capybanana.tripbunch.feature.chat.conversation.components

import com.capybanana.tripbunch.chat.domain.model.ChatMessage
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.chat.conversation.ChatUiState
import kotlinx.datetime.Instant

internal object PreviewData {
    private val trip = TripId("t1")
    private val me = MemberId("m1")
    private fun message(id: String, sender: String, name: String?, body: String, status: SyncStatus = SyncStatus.SYNCED) =
        ChatMessage(id, trip, MemberId(sender), name, body, Instant.parse("2026-12-12T01:12:00Z"), status)

    val conversation = ChatUiState(
        cacheLoaded = true,
        isLoadingFirst = false,
        myMemberId = me,
        memberCount = 4,
        memberPreview = listOf("m1" to "Minh", "m2" to "Hùng", "m3" to "Lan"),
        messages = listOf(
            message("1", "m2", "Hùng", "Mấy giờ xuất phát vậy mọi người?"),
            message("2", "m1", "Minh", "6h sáng nhé, tập trung ở nhà Minh 👍"),
            message("3", "m3", "Lan", "Ok, nhớ mang áo khoác, tối lạnh lắm"),
            message("4", "m1", "Minh", "Cảm ơn cả nhà", SyncStatus.REJECTED),
            message("5", "m1", "Minh", "Mình mang thêm áo mưa", SyncStatus.PENDING),
        ),
    )
}
