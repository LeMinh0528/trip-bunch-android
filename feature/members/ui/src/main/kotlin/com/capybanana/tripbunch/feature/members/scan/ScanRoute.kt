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
import com.capybanana.tripbunch.feature.members.scan.components.ScanWindow

@Composable
internal fun ScanRoute(deps: MembersDeps, onClose: () -> Unit, onOpenLink: () -> Unit, onOpenJoin: (String) -> Unit) {
    val viewModel = viewModel { ScanViewModel(deps.inviteLinks, deps.connectivity) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locale = appLocale()
    val snackbar = remember { SnackbarHostState() }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onIntent(ScanIntent.CameraChecked(if (granted) CameraState.READY else CameraState.PERMISSION_DENIED))
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.onIntent(ScanIntent.QrRead(decodeQrFromImage(context, it), fromImage = true)) }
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
                is ScanUiEffect.OpenJoin -> onOpenJoin(effect.token)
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

/**
 * Camera-style layout: dark feed, scan frame, hint, "Chọn ảnh" / "Dán link".
 * TODO(setup): CameraX Preview + ImageAnalysis with zxing-core QR decode → onIntent(QrRead(text, fromImage = false)),
 * light haptic on success, torch via CameraControl (hide when !hasFlashUnit), "camera busy" E6 (jsc_err_camera_busy).
 */
@Composable
private fun CameraLayout(
    state: ScanUiState,
    onIntent: (ScanIntent) -> Unit,
    onClose: () -> Unit,
    onOpenLink: () -> Unit,
    onPickImage: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(CameraFeed).windowInsetsPadding(WindowInsets.statusBars)) {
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
        ScanWindow(Modifier.align(Alignment.CenterHorizontally))
        Column(
            Modifier.fillMaxWidth().padding(TripTheme.spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
        ) {
            Text(stringResource(R.string.jsc_hint_title), style = TripTheme.typography.titleSmall, color = Color.White, textAlign = TextAlign.Center)
            Text(stringResource(R.string.jsc_hint_body), style = TripTheme.typography.bodySmall, color = Color.White, textAlign = TextAlign.Center)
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
private val CameraFeed = Color(0xFF0B1514)

private fun cameraState(context: Context): CameraState = when {
    !context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) -> CameraState.NO_CAMERA
    context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> CameraState.READY
    else -> CameraState.CHECKING
}

/**
 * Reads a QR from a picked image, on device only.
 * TODO(setup): decode the bitmap with zxing-core (MultiFormatReader + RGBLuminanceSource); returns null for now,
 * which shows "Không tìm thấy mã QR trong ảnh".
 */
@Suppress("UNUSED_PARAMETER")
private fun decodeQrFromImage(context: Context, uri: Uri): String? = null

@TripPreviews
@Composable
private fun ScanCameraPreview() = TripPreview { ScanScreen(ScanUiState(camera = CameraState.READY, hasTorch = true), {}, {}, {}, {}, {}) }

@TripPreviews
@Composable
private fun ScanDeniedPreview() = TripPreview { ScanScreen(ScanUiState(camera = CameraState.PERMISSION_DENIED), {}, {}, {}, {}, {}) }

@TripPreviews
@Composable
private fun ScanNoCameraPreview() = TripPreview { ScanScreen(ScanUiState(camera = CameraState.NO_CAMERA), {}, {}, {}, {}, {}) }
