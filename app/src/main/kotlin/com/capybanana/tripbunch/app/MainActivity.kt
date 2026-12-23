package com.capybanana.tripbunch.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.capybanana.tripbunch.core.model.ThemePreference
import com.capybanana.tripbunch.app.navigation.TripBunchApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking

/** Single activity. AppCompat (not ComponentActivity) so per-app language works below Android 13. */
class MainActivity : AppCompatActivity() {

    /** Join token from an App Link (`{web base url}/i/{token}`, host per flavor), consumed once by the nav host. */
    private val pendingInvite = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) readInvite(intent)
        if (BuildConfig.DEBUG && savedInstanceState == null) debugLaunch(intent)
        setContent {
            TripBunchApp(
                container = container(),
                pendingInvite = pendingInvite,
                onInviteConsumed = { pendingInvite.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readInvite(intent)
    }

    private fun readInvite(intent: Intent?) {
        val link = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString ?: return
        container().inviteLinks.parse(link)?.let { pendingInvite.value = it }
    }

    /**
     * DEBUG ONLY (design QA): `adb shell am start -n <pkg>/com.capybanana.tripbunch.app.MainActivity
     * --es debugTheme light --es debugLocale vi --es debugGuest Minh` forces the app theme / language and signs in a guest
     * (seeds sample trips) through the configured API.
     */
    private fun debugLaunch(intent: Intent?) {
        val theme = intent?.getStringExtra("debugTheme")
        val guest = intent?.getStringExtra("debugGuest")
        intent?.getStringExtra("debugLocale")?.let { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it)) }
        // Window config follows at once (MIUI dims "night" windows); TripBunchApp keeps it in sync afterwards.
        when (theme) {
            "light" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            "dark" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }
        // `--ez debugForceUpdate true`: show SCR-030 (the in-memory flag is a MutableStateFlow until :core:network exists).
        if (intent?.getBooleanExtra("debugForceUpdate", false) == true) {
            (container().preferences.isUpdateRequired as? MutableStateFlow<Boolean>)?.value = true
        }
        // Blocking on purpose: the nav host picks its start destination from the session at first composition.
        runBlocking {
            theme?.let { container().preferences.setTheme(ThemePreference.valueOf(it.uppercase())) }
            // Real backend now: "google" needs a real id_token (sign in through the UI); a guest needs the API reachable.
            guest?.takeIf { it != "google" }?.let { runCatching { container().userRepository.signInAsGuest(it) } }
        }
    }

    private fun container() = (application as TripBunchApplication).container
}
