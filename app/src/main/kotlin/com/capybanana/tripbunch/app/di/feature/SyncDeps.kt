package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.core.sync.DiscardPendingChangeUseCase
import com.capybanana.tripbunch.core.sync.ResendPendingChangeUseCase
import com.capybanana.tripbunch.core.sync.syncRepository
import com.capybanana.tripbunch.feature.sync.navigation.SyncDeps

/** SyncDeps for :feature:sync:ui, built from the shared [AppData]. */
internal fun syncDeps(data: AppData): SyncDeps = with(data) {
    SyncDeps(
        syncRepository = syncRepository,
        tripRepository = tripRepository,
        discardPendingChange = DiscardPendingChangeUseCase(syncRepository),
        resendPendingChange = ResendPendingChangeUseCase(syncRepository),
        connectivity = connectivity,
    )
}
