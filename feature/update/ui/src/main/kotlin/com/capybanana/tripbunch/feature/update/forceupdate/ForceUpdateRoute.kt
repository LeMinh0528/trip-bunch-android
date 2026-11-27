package com.capybanana.tripbunch.feature.update.forceupdate

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.StateIllustration
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import kotlinx.coroutines.launch

/**
 * SCR-030: replaces the whole navigation; Back does nothing, only "Cập nhật" (FR-USER-17).
 * No ViewModel: the screen has no state besides the one-shot "store not found" message.
 */
@Composable
internal fun ForceUpdateRoute(packageName: String) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val storeError = stringResource(R.string.upd_err_store, stringResource(R.string.upd_store_name))
    BackHandler(enabled = true) { /* SCR-030 cannot be left (SRS-SCR-030-FR-03). */ }
    ForceUpdateScreen(
        onUpdate = { if (!openStore(context, packageName)) scope.launch { snackbar.showSnackbar(storeError) } },
        snackbar = snackbar,
    )
}

@Composable
internal fun ForceUpdateScreen(onUpdate: () -> Unit, snackbar: SnackbarHostState = remember { SnackbarHostState() }) {
    Box(Modifier.fillMaxSize().background(TripTheme.colors.surface).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md, Alignment.CenterVertically),
            ) {
                AppLogo()
                Text(
                    stringResource(R.string.upd_title),
                    style = TripTheme.typography.titleLarge,
                    color = TripTheme.colors.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.upd_body), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            FooterBar { TripButton(stringResource(R.string.upd_button), onUpdate, Modifier.fillMaxWidth()) }
        }
        TripSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun AppLogo() {
    val context = LocalContext.current
    val bitmap = remember(context) {
        runCatching { context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap() }.getOrNull()
    }
    if (bitmap == null) {
        StateIllustration(R.drawable.illo_empty_trips)
    } else {
        val shape = RoundedCornerShape(percent = 22)
        Image(bitmap, contentDescription = null, modifier = Modifier.size(88.dp).tripShadow(TripTheme.elevation.appIcon, shape).clip(shape))
    }
}

/** Play Store app, else the Play web page. Returns false when nothing can open either. */
private fun openStore(context: Context, packageName: String): Boolean {
    val uris = listOf("market://details?id=$packageName", "https://play.google.com/store/apps/details?id=$packageName")
    return uris.any { uri ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}

@TripPreviews
@Composable
private fun ForceUpdatePreview() = TripPreview { ForceUpdateScreen(onUpdate = {}) }
