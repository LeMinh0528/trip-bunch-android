package com.capybanana.tripbunch.app

import android.app.Application
import com.capybanana.tripbunch.app.di.AppContainer
import com.capybanana.tripbunch.app.di.AppEnvironment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TripBunchApplication : Application() {
    /** App-wide scope (connectivity, later the sync engine), owned by :app (CODING_RULES §5.2). */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // TODO(setup): Firebase Crashlytics init (MOBILE §3) once google-services is configured.
        // TODO(setup): WorkManager SyncWorker (network constraint) once :core:sync has a real engine.
        container = AppContainer(this, appScope, AppEnvironment.fromBuildConfig())
    }
}
