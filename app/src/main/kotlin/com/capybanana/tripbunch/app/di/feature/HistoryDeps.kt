package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.feature.history.navigation.HistoryDeps
import com.capybanana.tripbunch.history.data.historyRepository
import com.capybanana.tripbunch.history.domain.LoadHistoryPageUseCase

/** HistoryDeps for :feature:history:ui, built from the shared [AppData]. */
internal fun historyDeps(data: AppData): HistoryDeps = with(data) {
    HistoryDeps(
        observeTripMembers = observeTripMembers,
        loadHistoryPage = LoadHistoryPageUseCase(historyRepository),
        connectivity = connectivity,
    )
}
