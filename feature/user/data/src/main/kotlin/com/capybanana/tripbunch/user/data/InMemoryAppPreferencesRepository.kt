package com.capybanana.tripbunch.user.data

import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.user.domain.AppPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** ponytail: memory only, resets on restart; move to DataStore when persistence matters. */
internal class InMemoryAppPreferencesRepository(updateRequired: Flow<Boolean>) : AppPreferencesRepository {
    private val themeState = MutableStateFlow(ThemePreference.SYSTEM)

    override val theme: Flow<ThemePreference> = themeState

    override suspend fun setTheme(theme: ThemePreference) {
        themeState.value = theme
    }

    // Flipped by the 426 interceptor in :core:network.
    override val isUpdateRequired: Flow<Boolean> = updateRequired
}
