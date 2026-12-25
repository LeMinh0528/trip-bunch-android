package com.capybanana.tripbunch.feature.prep.navigation

import androidx.compose.runtime.Composable
import com.capybanana.tripbunch.feature.prep.PrepRoute
import com.capybanana.tripbunch.prep.domain.PrepRepository
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import kotlinx.datetime.Clock

/** Everything the Chuẩn bị tab needs, built by hand in :app (ADR-014 §2.4). */
class PrepDeps(
    val prepRepository: PrepRepository,
    val observeTripMembers: ObserveTripMembersUseCase,
    val clock: Clock,
)

/** Content of the "Chuẩn bị" tab inside SCR-028 (renders its own FAB). */
@Composable
fun PrepTab(tripId: String, deps: PrepDeps) = PrepRoute(tripId, deps)
