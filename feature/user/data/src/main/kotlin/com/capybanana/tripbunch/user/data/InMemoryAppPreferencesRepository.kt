package com.capybanana.tripbunch.user.data

import android.content.Context
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.user.domain.AppPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * ponytail: theme is memory only (resets on restart); move to DataStore when persistence matters. The onboarding flag
 * must survive restarts (SCR-001 once per install), so it sits in SharedPreferences.
 */
internal class InMemoryAppPreferencesRepository(context: Context, updateRequired: Flow<Boolean>) : AppPreferencesRepository {
    private val prefs = context.applicationContext.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    private val themeState = MutableStateFlow(ThemePreference.SYSTEM)

    override val theme: Flow<ThemePreference> = themeState

    override suspend fun setTheme(theme: ThemePreference) {
        themeState.value = theme
    }

    // Flipped by the 426 interceptor in :core:network.
    override val isUpdateRequired: Flow<Boolean> = updateRequired

    override val isOnboardingSeen: Boolean get() = prefs.getBoolean(ONBOARDING_SEEN, false)

    override fun markOnboardingSeen() = prefs.edit().putBoolean(ONBOARDING_SEEN, true).apply()

    private companion object {
        const val ONBOARDING_SEEN = "onboarding_seen"
    }
}
