package com.capybanana.tripbunch.feature.auth.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.capybanana.tripbunch.designsystem.component.StateIllustration
import com.capybanana.tripbunch.designsystem.icon.TripIcons

/** Launcher icon of the app (owned by :app), squircle-ish corners. Falls back to an illustration in previews. */
@Composable
internal fun AppLogo(modifier: Modifier = Modifier, size: Dp = 88.dp) {
    val context = LocalContext.current
    val bitmap = remember(context) {
        runCatching { context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap() }.getOrNull()
    }
    if (bitmap == null) {
        StateIllustration(TripIcons.PlaneTakeoff, modifier)
    } else {
        Image(bitmap, contentDescription = null, modifier = modifier.size(size).clip(RoundedCornerShape(percent = 22)))
    }
}
