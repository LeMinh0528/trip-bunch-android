package com.capybanana.tripbunch.app.di

import android.content.Context
import com.capybanana.tripbunch.app.di.feature.authDeps
import com.capybanana.tripbunch.app.di.feature.updateDeps
import com.capybanana.tripbunch.app.di.feature.settingsDeps
import com.capybanana.tripbunch.app.di.feature.tripsDeps
import com.capybanana.tripbunch.app.di.feature.itineraryDeps
import com.capybanana.tripbunch.app.di.feature.expenseDeps
import com.capybanana.tripbunch.app.di.feature.membersDeps
import com.capybanana.tripbunch.app.di.feature.historyDeps
import com.capybanana.tripbunch.app.di.feature.statsDeps
import com.capybanana.tripbunch.app.di.feature.syncDeps
import com.capybanana.tripbunch.app.di.feature.chatDeps
import com.capybanana.tripbunch.app.di.feature.prepDeps
import kotlinx.coroutines.CoroutineScope

/**
 * Composition root (ADR-014 §2.4): [AppData] (repositories + shared use cases), then one deps builder per feature in
 * `di/feature/<Feature>Deps.kt`. Adding a feature = one builder file + one line here. No DI framework.
 */
class AppContainer(context: Context, scope: CoroutineScope, environment: AppEnvironment) {
    private val data = AppData(context, scope, environment)
    val environment: AppEnvironment get() = data.environment
    val inviteLinks get() = data.inviteLinks
    val userRepository get() = data.userRepository
    val preferences get() = data.preferences
    val syncEngine get() = data.syncEngine
    val syncRepository get() = data.syncRepository
    val realtime get() = data.realtime

    val authDeps = authDeps(data)
    val updateDeps = updateDeps(data)
    val settingsDeps = settingsDeps(data)
    val tripsDeps = tripsDeps(data)
    val itineraryDeps = itineraryDeps(data)
    val expenseDeps = expenseDeps(data)
    val membersDeps = membersDeps(data)
    val historyDeps = historyDeps(data)
    val statsDeps = statsDeps(data)
    val syncDeps = syncDeps(data)
    val chatDeps = chatDeps(data)
    val prepDeps = prepDeps(data)
}
