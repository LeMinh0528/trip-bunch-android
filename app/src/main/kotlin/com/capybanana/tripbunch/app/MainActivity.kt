package com.capybanana.tripbunch.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.capybanana.tripbunch.app.navigation.TripBunchApp
import com.capybanana.tripbunch.trip.domain.InviteLinkParser
import kotlinx.coroutines.flow.MutableStateFlow

/** Single activity. AppCompat (not ComponentActivity) so per-app language works below Android 13. */
class MainActivity : AppCompatActivity() {

    /** Join token from an App Link (`https://tripbunchapp.com/i/{token}`), consumed once by the nav host. */
    private val pendingInvite = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) readInvite(intent)
        val container = (application as TripBunchApplication).container
        setContent {
            TripBunchApp(
                container = container,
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
        InviteLinkParser.parse(link)?.let { pendingInvite.value = it }
    }
}
