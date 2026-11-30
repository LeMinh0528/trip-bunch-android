package com.capybanana.tripbunch.feature.trips.qr

import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.trips.navigation.TripQrDestination
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.feature.trips.navigation.TripsDeps
import androidx.compose.runtime.getValue
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.capybanana.tripbunch.designsystem.component.FooterBar
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.QrCodeImage
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripThumb
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.trips.common.dateText
import com.capybanana.tripbunch.feature.trips.common.findActivity
import com.capybanana.tripbunch.feature.trips.common.shareText
import com.capybanana.tripbunch.feature.trips.detail.components.PreviewData

@Composable
internal fun TripQrRoute(destination: TripQrDestination, deps: TripsDeps, onClose: () -> Unit) {
    val viewModel = viewModel { TripQrViewModel(TripId(destination.tripId), deps.tripRepository, deps.memberRepository, deps.clock) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                // TODO(setup): share a PNG (QR + trip name) through a FileProvider; the link text is shared meanwhile.
                is TripQrUiEffect.Share ->
                    context.shareText(context.getString(R.string.inv_message, effect.tripTitle, effect.url), context.getString(R.string.inv_share_qr_image))
                TripQrUiEffect.Close -> onClose()
            }
        }
    }
    // Full brightness while the QR is shown, restored on close (SCR-028 §1.2).
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        val previous = window?.attributes?.screenBrightness
        window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL } }
        onDispose {
            if (window != null && previous != null) window.attributes = window.attributes.apply { screenBrightness = previous }
        }
    }
    TripQrScreen(state, viewModel::onIntent)
}

@Composable
internal fun TripQrScreen(state: TripQrUiState, onIntent: (TripQrIntent) -> Unit) {
    val trip = state.trip
    Column(Modifier.fillMaxSize().background(TripTheme.colors.surface).statusBarsPadding()) {
        if (trip == null) {
            LoadingState(Modifier.weight(1f))
        } else {
            // Wireframe: QR 220dp with a 1dp outline-variant ring, 40dp trip icon tile + 18/400 name, `.m` dates.
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(TripTheme.spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md, Alignment.CenterVertically),
            ) {
                val url = state.joinUrl
                if (url != null) {
                    QrCodeImage(
                        url,
                        stringResource(R.string.gap_inv_qr_description, trip.title),
                        size = QR_SIZE,
                        modifier = Modifier.border(1.dp, TripTheme.colors.outlineVariant, RoundedCornerShape(TripTheme.radius.sm)),
                    )
                } else if (state.linkUnavailable) {
                    OfflineNote(stringResource(R.string.inv_need_network))
                }
                Row(
                    Modifier.padding(top = TripTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
                ) {
                    TripThumb(trip.icon, trip.color)
                    Text(trip.title, style = TripTheme.typography.titleLarge.copy(fontSize = 18.sp), color = TripTheme.colors.onSurface)
                }
                state.today?.let { Text(trip.dateText(it), style = TripTheme.typography.moneySmall, color = TripTheme.colors.onSurfaceVariant) }
            }
        }
        FooterBar {
            TripButton(
                stringResource(R.string.inv_share_qr_image),
                { onIntent(TripQrIntent.Share) },
                icon = TripIcons.Share,
                enabled = state.joinUrl != null,
                modifier = Modifier.fillMaxWidth(),
            )
            TripButton(stringResource(R.string.inv_qr_close), { onIntent(TripQrIntent.Close) }, style = TripButtonStyle.Ghost, modifier = Modifier.fillMaxWidth())
        }
    }
}

private val QR_SIZE = 220.dp

@TripPreviews
@Composable
private fun TripQrPreview() = TripPreview {
    TripQrScreen(TripQrUiState(PreviewData.trip, PreviewData.owner.today, PreviewData.trip.joinUrl), {})
}

@TripPreviews
@Composable
private fun TripQrOfflinePreview() = TripPreview {
    TripQrScreen(TripQrUiState(PreviewData.trip.copy(joinUrl = null), PreviewData.owner.today, null, linkUnavailable = true), {})
}
