package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.chat.domain.LoadChatPageUseCase
import com.capybanana.tripbunch.chat.domain.SendChatMessageUseCase
import com.capybanana.tripbunch.feature.chat.navigation.ChatDeps

/** ChatDeps for :feature:chat:ui, built from the shared [AppData]. */
internal fun chatDeps(data: AppData): ChatDeps = with(data) {
    ChatDeps(
        chatRepository = chatRepository,
        sendMessage = SendChatMessageUseCase(chatRepository),
        loadPage = LoadChatPageUseCase(chatRepository),
        observeTripMembers = observeTripMembers,
        connectivity = connectivity,
    )
}
