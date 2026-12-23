package com.capybanana.tripbunch.feature.settings.settings.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BrandRootHeader
import com.capybanana.tripbunch.designsystem.component.GoogleSignInButton
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.IconTileTone
import com.capybanana.tripbunch.designsystem.component.Panel
import com.capybanana.tripbunch.designsystem.component.TagTone
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.cardSurface
import com.capybanana.tripbunch.designsystem.component.initialsOf
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.user.domain.model.UserProfile
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * Settings large top app bar (same frame as Chuyến đi / Thống kê) holding the profile card (DESIGN signature):
 * primary, 20dp corners, dashed route + pin motif at 16–18%, 52dp avatar (on-primary disc, white 28% ring), name
 * Title Large, sign-in status at on-primary 78%, chevron → edit name. Guest: "Chưa đăng nhập" + "Khách" tag.
 */
@Composable
internal fun ProfileHeader(profile: UserProfile?, onEditName: () -> Unit) {
    BrandRootHeader(title = stringResource(R.string.nav_settings)) {
        if (profile == null) return@BrandRootHeader
        val colors = TripTheme.colors
        // Dark: primary is a light teal, too loud for a big block → primary container + on-primary-container.
        val fill = if (colors.isDark) colors.primaryContainer else colors.primary
        val ink = if (colors.isDark) colors.onPrimaryContainer else colors.onPrimary
        val status = if (profile.isGuest) {
            stringResource(R.string.prf_not_signed_in)
        } else {
            stringResource(R.string.prf_signed_in_with, GOOGLE, profile.email.orEmpty())
        }
        Box(
            Modifier
                .fillMaxWidth()
                .cardSurface(shape = RoundedCornerShape(TripTheme.radius.profileCard), color = fill, outline = false, onClick = onEditName)
                .semantics(mergeDescendants = true) { },
        ) {
            RouteMotif(Modifier.align(Alignment.BottomEnd).offset(x = TripComponents.ProfileCard.motifOffsetX, y = TripComponents.ProfileCard.motifOffsetY))
            Row(
                Modifier.fillMaxWidth().padding(TripTheme.spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.lg),
            ) {
                Box(
                    Modifier
                        .size(TripComponents.ProfileCard.avatar)
                        .border(TripComponents.ProfileCard.avatarRing, ink.copy(alpha = TripComponents.ProfileCard.ringAlpha), CircleShape)
                        .padding(TripComponents.ProfileCard.avatarRing)
                        .clip(CircleShape)
                        .background(ink),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(initialsOf(profile.displayName), style = TripTheme.typography.titleLarge, color = fill)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        profile.displayName,
                        style = TripTheme.typography.titleLarge,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        status,
                        style = TripTheme.typography.bodySmall,
                        color = ink.copy(alpha = TripComponents.ProfileCard.mutedMix).compositeOver(fill),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // Wireframe: the "Khách" tag sits at the right, before the chevron.
                if (profile.isGuest) TripTag(stringResource(R.string.prf_guest_tag), tone = TagTone.Warning)
                Icon(TripIcons.ChevronRight, contentDescription = null, tint = ink)
            }
        }
    }
}

/** Dashed route with a waypoint and a map pin, white at 16–18% (decorative). */
@Composable
private fun RouteMotif(modifier: Modifier) {
    val ink = TripTheme.colors.run { if (isDark) onPrimaryContainer else onPrimary }
    Canvas(modifier.size(TripComponents.ProfileCard.motifWidth, TripComponents.ProfileCard.motifHeight)) {
        val sx = size.width / VIEW_W
        val sy = size.height / VIEW_H
        val route = Path().apply {
            moveTo(6 * sx, 86 * sy)
            cubicTo(48 * sx, 86 * sy, 40 * sx, 40 * sy, 88 * sx, 46 * sy)
            cubicTo(136 * sx, 52 * sy, 140 * sx, 16 * sy, 172 * sx, 10 * sy)
        }
        val stroke = 2.dp.toPx()
        drawPath(
            route,
            ink.copy(alpha = TripComponents.ProfileCard.routeAlpha),
            style = Stroke(stroke, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * sx, 7 * sx))),
        )
        drawCircle(ink.copy(alpha = TripComponents.ProfileCard.routeAlpha), radius = 4 * sx, center = Offset(88 * sx, 46 * sy), style = Stroke(stroke))
        drawCircle(ink.copy(alpha = TripComponents.ProfileCard.pinAlpha), radius = 8 * sx, center = Offset(172 * sx, 10 * sy))
    }
}

/**
 * Guest sign-in card in the tray (SCR-024): warning container 45% over white, round warning tile, explanation and
 * the Google button inside the card (no standalone button under the profile any more).
 */
@Composable
internal fun GuestSignInCard(onUpgrade: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TripTheme.colors
    Panel(modifier, color = colors.warningContainer.copy(alpha = TripComponents.GuestCard.warningMix).compositeOver(colors.surfaceContainerLowest)) {
        Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
                IconTile(TripIcons.Warning, tone = IconTileTone.Warning)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.prf_guest_warning), style = TripTheme.typography.titleSmall, color = colors.onSurface)
                    Text(stringResource(R.string.prf_guest_warning_body), style = TripTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            GoogleSignInButton(stringResource(R.string.prf_guest_sign_in_google), onUpgrade, Modifier.fillMaxWidth())
        }
    }
}

/** Provider name is a brand, not translated. */
private const val GOOGLE = "Google"

private const val VIEW_W = 180f
private const val VIEW_H = 96f

@TripPreviews
@Composable
private fun ProfileHeaderPreview() = TripPreview { ProfileHeader(SettingsPreviewData.registered, {}) }

@TripPreviews
@Composable
private fun ProfileHeaderGuestPreview() = TripPreview {
    Column {
        ProfileHeader(SettingsPreviewData.guest, {})
        GuestSignInCard({}, Modifier.padding(TripTheme.spacing.lg))
    }
}
