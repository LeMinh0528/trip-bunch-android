package com.capybanana.tripbunch.user.data

import android.content.Context
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.user.domain.AppPreferencesRepository
import com.capybanana.tripbunch.user.domain.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock

fun userRepository(network: Network, clock: Clock = Clock.System): UserRepository = NetworkUserRepository(network, clock)

/** [updateRequired]: :core:network's 426 flag (FR-USER-17). */
fun appPreferencesRepository(context: Context, updateRequired: Flow<Boolean>): AppPreferencesRepository =
    InMemoryAppPreferencesRepository(context, updateRequired)
