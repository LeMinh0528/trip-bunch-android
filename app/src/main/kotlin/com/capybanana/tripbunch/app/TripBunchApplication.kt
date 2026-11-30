package com.capybanana.tripbunch.app

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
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
        container = AppContainer(this, appScope, AppEnvironment.fromBuildConfig())
        // Sync triggers (MOBILE §2.1): app back in the foreground, and the periodic background worker.
        // Realtime (/v1/ws) only while in the foreground (FR-SYNC-07).
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                container.syncEngine.requestSync()
                container.realtime.setForeground(true)
            }

            override fun onStop(owner: LifecycleOwner) = container.realtime.setForeground(false)
        })
        SyncWorker.schedule(this)
    }
}
