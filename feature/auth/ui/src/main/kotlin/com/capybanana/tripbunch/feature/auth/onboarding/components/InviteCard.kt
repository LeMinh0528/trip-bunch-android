package com.capybanana.tripbunch.feature.auth.onboarding.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme

/** "Bạn có một lời mời tham gia trip" — no trip name: the preview API needs a session (SRS-SCR-001-FR-09). */
@Composable
internal fun InviteCard(modifier: Modifier = Modifier) {
    Panel(modifier.semantics(mergeDescendants = true) { }) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
            IconTile(TripIcons.MailOpen)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.onb_invite_title), style = TripTheme.typography.bodyStrong, color = TripTheme.colors.onSurface)
                Text(stringResource(R.string.onb_invite_body), style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted)
            }
        }
    }
}

@TripPreviews
@Composable
private fun InviteCardPreview() = TripPreview { InviteCard() }
