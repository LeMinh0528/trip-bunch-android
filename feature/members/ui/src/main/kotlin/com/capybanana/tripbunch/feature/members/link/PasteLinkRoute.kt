package com.capybanana.tripbunch.feature.members.link

import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.StateIllustration
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripScaffold
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps

@Composable
internal fun PasteLinkRoute(deps: MembersDeps, onBack: () -> Unit, onOpenScan: () -> Unit, onOpenJoin: (String) -> Unit) {
    val viewModel = viewModel { PasteLinkViewModel(deps.inviteLinks, deps.connectivity) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is PasteLinkUiEffect.OpenJoin -> onOpenJoin(effect.token)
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
    TripScaffold(
        topBar = { TripTopBar(stringResource(R.string.jsc_link_title), onBack) },
        bottomBar = {
            FooterBar {
                TripButton(
                    stringResource(R.string.jsc_continue),
                    { onIntent(PasteLinkIntent.Continue) },
                    Modifier.fillMaxWidth(),
                    size = TripButtonSize.Medium,
                    enabled = state.token != null,
                )
            }
        },
    ) { padding ->
        // Wireframe `.joinlink`: 16dp sides, 34dp top, 10dp gaps; title 22/28; body `.m`; field 10dp lower;
        // "Có mã QR? ⌗ Quét mã QR" as a 13px line with a primary link at the bottom.
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = TripTheme.spacing.lg)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StateIllustration(R.drawable.illo_paste_link)
                Text(stringResource(R.string.jsc_link_heading), style = TripTheme.typography.titleLarge, color = TripTheme.colors.onSurface)
                Text(
                    stringResource(R.string.jsc_link_body),
                    style = TripTheme.typography.bodySmall,
                    color = TripTheme.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 260.dp),
                )
                Box(Modifier.padding(top = 10.dp)) { LinkField(state, onIntent, onPaste) }
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = TripTheme.spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val alt = TripTheme.typography.bodyMedium.copy(fontSize = 14.sp, letterSpacing = 0.sp)
                Text(stringResource(R.string.jsc_link_have_qr), style = alt, color = TripTheme.colors.onSurfaceVariant)
                Row(
                    Modifier.clickable(role = Role.Button, onClick = onOpenScan).padding(vertical = TripTheme.spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(TripIcons.ScanQr, contentDescription = null, tint = TripTheme.colors.primary, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.jsc_link_scan), style = alt.copy(fontWeight = FontWeight.Medium), color = TripTheme.colors.primary)
                }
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
                            Icon(TripIcons.Check, contentDescription = stringResource(R.string.jsc_link_valid), tint = TripTheme.colors.success)
                        }
                        IconButton(onClick = { onIntent(PasteLinkIntent.Clear) }) {
                            Icon(TripIcons.Clear, contentDescription = stringResource(R.string.jsc_link_clear), tint = TripTheme.colors.onSurfaceVariant)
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
