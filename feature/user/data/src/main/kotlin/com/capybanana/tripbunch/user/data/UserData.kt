package com.capybanana.tripbunch.user.data

import com.capybanana.tripbunch.user.domain.AppPreferencesRepository
import com.capybanana.tripbunch.user.domain.UserRepository
import kotlinx.datetime.Clock

fun userRepository(clock: Clock = Clock.System): UserRepository = InMemoryUserRepository(clock)

fun appPreferencesRepository(): AppPreferencesRepository = InMemoryAppPreferencesRepository()
