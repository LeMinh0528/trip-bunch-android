package com.capybanana.tripbunch.feature.auth.onboarding.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.tripShadow

/**
 * "Bạn có một lời mời tham gia chuyến đi" over the invite page photo — no trip name: the preview API needs a session
 * (SRS-SCR-001-FR-09). Onboarding card colour, card shadow, tertiary icon tile; read as one element, not tappable.
 */
@Composable
internal fun InviteCard(modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    val shape = RoundedCornerShape(TripTheme.radius.lg)
    Row(
        modifier.fillMaxWidth().tripShadow(TripTheme.elevation.card, shape).clip(shape).background(colors.onboardingCard)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(colors.tertiaryContainer), contentAlignment = Alignment.Center) {
            Icon(TripIcons.MailOpen, contentDescription = null, tint = colors.onTertiaryContainer, modifier = Modifier.size(20.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.onb_invite_title),
                style = TripTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
                color = colors.onOnboarding,
            )
            Text(stringResource(R.string.onb_invite_body), style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@TripPreviews
@Composable
private fun InviteCardPreview() = TripPreview { InviteCard() }
