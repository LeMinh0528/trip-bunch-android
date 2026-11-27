package com.capybanana.tripbunch.designsystem.preview

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import com.capybanana.tripbunch.designsystem.theme.TripBunchTheme
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Light, dark and English previews for every screen state and component (CODING_RULES §4.4). */
@Preview(name = "Light", showBackground = true, locale = "vi")
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, locale = "vi")
@Preview(name = "English", showBackground = true, locale = "en")
annotation class TripPreviews

/** Theme + ground colour wrapper for previews. */
@Composable
fun TripPreview(darkTheme: Boolean? = null, content: @Composable () -> Unit) {
    val dark = darkTheme ?: ((LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)
    TripBunchTheme(darkTheme = dark) {
        Box(Modifier.background(TripTheme.colors.contentTray)) { content() }
    }
}
