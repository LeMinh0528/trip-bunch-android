package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import com.capybanana.tripbunch.designsystem.R
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.theme.tripShadow
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/**
 * Snackbar (wireframe `.snack.act`): inverse surface, 4dp corners, 12dp from the screen sides, Body Medium, elevation 3.
 * E3 messages ("Thử lại") lead with an alert icon (#FFB4AB); the action is an inverse-primary text pill.
 */
@Composable
fun TripSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    SnackbarHost(hostState, modifier) { data ->
        val action = data.visuals.actionLabel
        val retry = stringResource(R.string.action_retry)
        Row(
            Modifier
                .padding(horizontal = TripTheme.spacing.md, vertical = TripTheme.spacing.lg)
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .tripShadow(TripTheme.elevation.level3, RoundedCornerShape(TripTheme.radius.xs))
                .clip(RoundedCornerShape(TripTheme.radius.xs))
                .background(colors.inverseSurface)
                .padding(start = TripTheme.spacing.lg, end = TripTheme.spacing.sm, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
        ) {
            // E3 (action "Thử lại") carries the alert icon; plain messages / undo have none (wireframe `.snack`).
            if (action == retry) Icon(TripIcons.Alert, contentDescription = null, tint = TripTheme.colors.inverseError, modifier = Modifier.size(20.dp))
            Text(
                data.visuals.message,
                style = TripTheme.typography.bodyMedium,
                color = colors.inverseOnSurface,
                modifier = Modifier.weight(1f).padding(vertical = TripTheme.spacing.sm),
            )
            action?.let {
                Text(
                    it,
                    style = TripTheme.typography.labelLarge,
                    color = colors.inversePrimary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { data.performAction() }
                        .padding(horizontal = TripTheme.spacing.md, vertical = 10.dp),
                )
            }
        }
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
