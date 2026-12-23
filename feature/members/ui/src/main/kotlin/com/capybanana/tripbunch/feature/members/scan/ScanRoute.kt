package com.capybanana.tripbunch.feature.members.scan

import androidx.compose.runtime.getValue
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.component.ContentTray
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps
import com.capybanana.tripbunch.feature.members.scan.components.CameraFeed
import com.capybanana.tripbunch.feature.members.scan.components.ScanWindow
import com.capybanana.tripbunch.feature.members.scan.components.decodeQrFromImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ScanRoute(deps: MembersDeps, onClose: () -> Unit, onOpenLink: () -> Unit, onOpenJoin: (String) -> Unit) {
    val viewModel = viewModel { ScanViewModel(deps.inviteLinks, deps.connectivity) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = appLocale()
    val snackbar = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onIntent(ScanIntent.CameraChecked(if (granted) CameraState.READY else CameraState.PERMISSION_DENIED))
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            scope.launch {
                val text = withContext(Dispatchers.Default) { decodeQrFromImage(context, it) }
                viewModel.onIntent(ScanIntent.QrRead(text, fromImage = true))
            }
        }
    }
    // Ask on first entry; re-check when coming back from system settings (SRS-SCR-031-AC-12).
    LaunchedEffect(Unit) {
        when (cameraState(context)) {
            CameraState.READY -> viewModel.onIntent(ScanIntent.CameraChecked(CameraState.READY))
            CameraState.NO_CAMERA -> viewModel.onIntent(ScanIntent.CameraChecked(CameraState.NO_CAMERA))
            else -> permission.launch(Manifest.permission.CAMERA)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (state.camera == CameraState.PERMISSION_DENIED && cameraState(context) == CameraState.READY) {
            viewModel.onIntent(ScanIntent.CameraChecked(CameraState.READY))
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ScanUiEffect.OpenJoin -> {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onOpenJoin(effect.token)
                }
                is ScanUiEffect.Toast -> snackbar.showActionMessage(effect.message.resolve(context, locale))
            }
        }
    }
    ScanScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onClose = onClose,
        onOpenLink = onOpenLink,
        onPickImage = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onOpenSettings = {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
        },
    )
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        TripSnackbarHost(snackbar, Modifier.navigationBarsPadding())
    }
}

@Composable
internal fun ScanScreen(
    state: ScanUiState,
    onIntent: (ScanIntent) -> Unit,
    onClose: () -> Unit,
    onOpenLink: () -> Unit,
    onPickImage: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    when (state.camera) {
        CameraState.CHECKING, CameraState.READY -> CameraLayout(state, onIntent, onClose, onOpenLink, onPickImage)
        CameraState.PERMISSION_DENIED, CameraState.NO_CAMERA -> Column(Modifier.fillMaxSize().background(TripTheme.colors.headerBand)) {
            TripTopBar(stringResource(R.string.jsc_title), onClose, navigation = TopBarNavigation.Close)
            ContentTray(Modifier.weight(1f)) {
                // Wireframe `.empty`: centred in the tray.
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    EmptyState(
                        illustration = R.drawable.illo_camera_denied,
                        title = stringResource(R.string.jsc_permission_title),
                        body = stringResource(R.string.jsc_permission_body),
                        primaryAction = if (state.camera == CameraState.PERMISSION_DENIED) {
                            StateAction(stringResource(R.string.jsc_open_settings), onOpenSettings, TripIcons.Settings)
                        } else {
                            null
                        },
                        secondaryAction = StateAction(stringResource(R.string.jsc_paste_link), onOpenLink, TripIcons.Link),
                    )
                }
            }
        }
    }
}

/** Camera-style layout: live feed, scan frame (dimmed outside), hint, "Chọn ảnh" / "Dán link"; E6 when the camera is busy. */
@Composable
private fun CameraLayout(
    state: ScanUiState,
    onIntent: (ScanIntent) -> Unit,
    onClose: () -> Unit,
    onOpenLink: () -> Unit,
    onPickImage: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(CameraFeedBackdrop)) {
        if (state.camera == CameraState.READY && !state.cameraBusy && !LocalInspectionMode.current) {
            CameraFeed(
                torchOn = state.torchOn,
                onBound = { onIntent(ScanIntent.CameraBound(it)) },
                onQr = { onIntent(ScanIntent.QrRead(it, fromImage = false)) },
                onBusy = { onIntent(ScanIntent.CameraBusy(true)) },
                onTorchFailed = { onIntent(ScanIntent.TorchFailed) },
            )
        }
        CameraControls(state, onIntent, onClose, onOpenLink, onPickImage)
    }
}

@Composable
private fun CameraControls(
    state: ScanUiState,
    onIntent: (ScanIntent) -> Unit,
    onClose: () -> Unit,
    onOpenLink: () -> Unit,
    onPickImage: () -> Unit,
) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Row(Modifier.fillMaxWidth().padding(TripTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            TopBarIconButton(TripIcons.Close, stringResource(R.string.jsc_close), onClose, tint = Color.White)
            Text(
                stringResource(R.string.jsc_title),
                style = TripTheme.typography.titleCard,
                color = Color.White,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (state.hasTorch) {
                TopBarIconButton(
                    TripIcons.Flashlight,
                    stringResource(if (state.torchOn) R.string.jsc_torch_off else R.string.jsc_torch_on),
                    { onIntent(ScanIntent.ToggleTorch) },
                    tint = Color.White,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (state.cameraBusy) {
            Column(
                Modifier.fillMaxWidth().padding(TripTheme.spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.lg),
            ) {
                Text(stringResource(R.string.jsc_err_camera_busy), style = TripTheme.typography.bodyMedium, color = Color.White, textAlign = TextAlign.Center)
                TripButton(stringResource(R.string.action_retry), { onIntent(ScanIntent.CameraBusy(false)) }, style = TripButtonStyle.OnBrand)
            }
        } else {
            // Lower zIndex: the window's feed dimming is drawn under the other controls.
            ScanWindow(Modifier.align(Alignment.CenterHorizontally).zIndex(-1f))
            Column(
                Modifier.fillMaxWidth().padding(TripTheme.spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
            ) {
                Text(stringResource(R.string.jsc_hint_title), style = TripTheme.typography.titleSmall, color = Color.White, textAlign = TextAlign.Center)
                Text(stringResource(R.string.jsc_hint_body), style = TripTheme.typography.bodySmall, color = Color.White, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.fillMaxWidth().padding(TripTheme.spacing.lg).navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
        ) {
            TripButton(stringResource(R.string.jsc_pick_image), onPickImage, Modifier.weight(1f), style = TripButtonStyle.OnBrand, icon = TripIcons.Images)
            TripButton(stringResource(R.string.jsc_paste_link), onOpenLink, Modifier.weight(1f), style = TripButtonStyle.OnBrand, icon = TripIcons.Link)
        }
    }
}

/** Camera feed backdrop: always dark like a camera, independent of the app theme. */
private val CameraFeedBackdrop = Color(0xFF0B1514)

private fun cameraState(context: Context): CameraState = when {
    !context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) -> CameraState.NO_CAMERA
    context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> CameraState.READY
    else -> CameraState.CHECKING
}

@TripPreviews
@Composable
private fun ScanCameraPreview() = TripPreview { ScanScreen(ScanUiState(camera = CameraState.READY, hasTorch = true), {}, {}, {}, {}, {}) }

@TripPreviews
@Composable
private fun ScanCameraBusyPreview() = TripPreview { ScanScreen(ScanUiState(camera = CameraState.READY, cameraBusy = true), {}, {}, {}, {}, {}) }

@TripPreviews
@Composable
private fun ScanDeniedPreview() = TripPreview { ScanScreen(ScanUiState(camera = CameraState.PERMISSION_DENIED), {}, {}, {}, {}, {}) }

@TripPreviews
@Composable
private fun ScanNoCameraPreview() = TripPreview { ScanScreen(ScanUiState(camera = CameraState.NO_CAMERA), {}, {}, {}, {}, {}) }
