package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.feature.prep.navigation.PrepDeps

/** PrepDeps for :feature:prep:ui, built from the shared [AppData]. */
internal fun prepDeps(data: AppData): PrepDeps = with(data) {
    PrepDeps(prepRepository = prepRepository, observeTripMembers = observeTripMembers, clock = clock)
}
