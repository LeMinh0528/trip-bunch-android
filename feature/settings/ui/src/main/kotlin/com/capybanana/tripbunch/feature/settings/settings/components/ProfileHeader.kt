package com.capybanana.tripbunch.feature.settings.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BrandRootHeader
import com.capybanana.tripbunch.designsystem.component.GoogleSignInButton
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.TagTone
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.user.domain.model.UserProfile

/**
 * Settings band (same frame as Chuyến đi / Thống kê): avatar, name (tap → edit), sign-in status.
 * Guest: "Chưa đăng nhập" + tag, warning line and "Đăng nhập bằng Google" (FR-USER-12).
 */
@Composable
internal fun ProfileHeader(profile: UserProfile?, onEditName: () -> Unit, onUpgrade: () -> Unit) {
    BrandRootHeader(title = stringResource(R.string.nav_settings)) {
        if (profile == null) return@BrandRootHeader
        val colors = TripTheme.colors
        val status = if (profile.isGuest) {
            stringResource(R.string.prf_not_signed_in)
        } else {
            stringResource(R.string.prf_signed_in_with, GOOGLE, profile.email.orEmpty())
        }
        Row(
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { }
                .clickable(role = Role.Button, onClick = onEditName)
                .padding(vertical = TripTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
        ) {
            MemberAvatar(profile.displayName, profile.id.value)
            Column(Modifier.weight(1f)) {
                Text(profile.displayName, style = TripTheme.typography.bodyStrong, color = colors.onPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(status, style = TripTheme.typography.caption, color = colors.onPrimaryMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (profile.isGuest) TripTag(stringResource(R.string.prf_guest_tag), tone = TagTone.OnBrand)
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = colors.onPrimary)
        }
        if (profile.isGuest) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                Icon(TripIcons.Warning, contentDescription = null, tint = colors.onPrimaryMuted, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.prf_guest_warning), style = TripTheme.typography.caption, color = colors.onPrimaryMuted)
            }
            GoogleSignInButton(stringResource(R.string.prf_guest_sign_in_google), onUpgrade, Modifier.fillMaxWidth())
        }
    }
}

/** Provider name is a brand, not translated. */
private const val GOOGLE = "Google"

@TripPreviews
@Composable
private fun ProfileHeaderPreview() = TripPreview { ProfileHeader(SettingsPreviewData.registered, {}, {}) }

@TripPreviews
@Composable
private fun ProfileHeaderGuestPreview() = TripPreview { ProfileHeader(SettingsPreviewData.guest, {}, {}) }
