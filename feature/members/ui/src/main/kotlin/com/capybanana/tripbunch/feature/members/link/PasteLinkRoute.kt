package com.capybanana.tripbunch.feature.members.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.Satellite
import com.capybanana.tripbunch.designsystem.component.StateIllustration
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps

@Composable
internal fun PasteLinkRoute(deps: MembersDeps, onBack: () -> Unit, onOpenScan: () -> Unit, onOpenJoin: (String) -> Unit) {
    val viewModel = viewModel { PasteLinkViewModel(deps) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is PasteLinkEffect.OpenJoin -> onOpenJoin(effect.token)
            }
        }
    }
    // Clipboard is read only when the user taps "Dán" (never on open, SCR-031 §1.2).
    PasteLinkScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onPaste = { viewModel.onIntent(PasteLinkIntent.Pasted(clipboard.getText()?.text)) },
        onBack = onBack,
        onOpenScan = onOpenScan,
    )
}

@Composable
internal fun PasteLinkScreen(
    state: PasteLinkUiState,
    onIntent: (PasteLinkIntent) -> Unit,
    onPaste: () -> Unit,
    onBack: () -> Unit,
    onOpenScan: () -> Unit,
) {
    Scaffold(
        topBar = { TripTopBar(stringResource(R.string.jsc_link_title), onBack) },
        containerColor = TripTheme.colors.background,
        bottomBar = {
            TripButton(
                stringResource(R.string.jsc_continue),
                { onIntent(PasteLinkIntent.Continue) },
                Modifier.fillMaxWidth().padding(TripTheme.spacing.lg).navigationBarsPadding(),
                enabled = state.token != null,
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(TripTheme.spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
        ) {
            StateIllustration(
                TripIcons.Link,
                satellites = listOf(Satellite(TripIcons.Plane, TripColor.ORANGE), Satellite(TripIcons.Users, TripColor.BLUE)),
            )
            Text(stringResource(R.string.jsc_link_heading), style = TripTheme.typography.title, color = TripTheme.colors.onSurface)
            Text(
                stringResource(R.string.jsc_link_body),
                style = TripTheme.typography.body,
                color = TripTheme.colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
            )
            LinkField(state, onIntent, onPaste)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.jsc_link_have_qr), style = TripTheme.typography.body, color = TripTheme.colors.onSurfaceMuted)
                TripButton(
                    stringResource(R.string.jsc_link_scan),
                    onOpenScan,
                    style = TripButtonStyle.Ghost,
                    size = TripButtonSize.Small,
                    icon = TripIcons.ScanQr,
                    modifier = Modifier.padding(start = TripTheme.spacing.sm),
                )
            }
        }
    }
}

@Composable
private fun LinkField(state: PasteLinkUiState, onIntent: (PasteLinkIntent) -> Unit, onPaste: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        TripTextField(
            value = state.input,
            onValueChange = { onIntent(PasteLinkIntent.InputChanged(it)) },
            modifier = Modifier.onFocusChanged { if (!it.hasFocus) onIntent(PasteLinkIntent.FocusLost) },
            placeholder = stringResource(R.string.jsc_link_placeholder),
            leadingIcon = TripIcons.Link,
            error = if (state.showFormatError) stringResource(R.string.jsc_paste_invalid) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            trailing = {
                if (state.input.isEmpty()) {
                    TripButton(stringResource(R.string.jsc_link_paste), onPaste, style = TripButtonStyle.Ghost, size = TripButtonSize.Small, icon = TripIcons.Paste)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.token != null) {
                            Icon(TripIcons.Check, contentDescription = stringResource(R.string.jsc_link_valid), tint = TripTheme.colors.positive)
                        }
                        IconButton(onClick = { onIntent(PasteLinkIntent.Clear) }) {
                            Icon(TripIcons.Clear, contentDescription = stringResource(R.string.jsc_link_clear), tint = TripTheme.colors.onSurfaceMuted)
                        }
                    }
                }
            },
        )
        if (state.clipboardEmpty) HelpText(stringResource(R.string.jsc_link_clipboard_empty))
        if (state.showOffline) OfflineNote(stringResource(R.string.jsc_offline))
    }
}

private val previewToken = "k3P9xQ2mZ7vT1bW4nR8yLq"

@TripPreviews
@Composable
private fun PasteLinkEmptyPreview() = TripPreview { PasteLinkScreen(PasteLinkUiState(), {}, {}, {}, {}) }

@TripPreviews
@Composable
private fun PasteLinkValidPreview() = TripPreview {
    PasteLinkScreen(PasteLinkUiState(input = "tripbunchapp.com/i/$previewToken", token = previewToken), {}, {}, {}, {})
}

@TripPreviews
@Composable
private fun PasteLinkInvalidPreview() = TripPreview {
    PasteLinkScreen(PasteLinkUiState(input = "facebook.com/groups/dalat", showFormatError = true), {}, {}, {}, {})
}

@TripPreviews
@Composable
private fun PasteLinkOfflinePreview() = TripPreview {
    PasteLinkScreen(PasteLinkUiState(input = "tripbunchapp.com/i/$previewToken", token = previewToken, isOnline = false, showOffline = true), {}, {}, {}, {})
}
