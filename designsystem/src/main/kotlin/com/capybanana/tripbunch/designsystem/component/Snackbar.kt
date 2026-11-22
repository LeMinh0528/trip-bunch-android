package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** Ink snackbar with white text; the action (Thử lại / Hoàn tác / Xem) uses the teal-mist role. */
@Composable
fun TripSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState, modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(TripTheme.radius.md),
            containerColor = TripTheme.colors.onSurface,
            contentColor = TripTheme.colors.surface,
            actionColor = TripTheme.colors.primaryContainer,
            actionContentColor = TripTheme.colors.primaryContainer,
        )
    }
}

/**
 * E3: failed online action — keeps state, offers "Thử lại", auto-hides (Long ≈ 10 s; spec asks 8 s).
 * Returns true when the user tapped the action.
 */
suspend fun SnackbarHostState.showActionMessage(message: String, actionLabel: String? = null): Boolean =
    showSnackbar(
        message = message,
        actionLabel = actionLabel,
        duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
    ) == SnackbarResult.ActionPerformed
