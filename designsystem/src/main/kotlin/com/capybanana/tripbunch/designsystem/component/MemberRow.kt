package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * Person row: avatar, name ("Minh (bạn)" when [isMe]), optional subtitle and tags, trailing slot
 * (balance, role tag, menu). Placeholders get the dashed avatar.
 */
@Composable
fun MemberRow(
    name: String,
    memberKey: String,
    modifier: Modifier = Modifier,
    isMe: Boolean = false,
    isPlaceholder: Boolean = false,
    subtitle: String? = null,
    avatarSize: AvatarSize = AvatarSize.Medium,
    onClick: (() -> Unit)? = null,
    kind: ListRowKind = ListRowKind.Group,
    below: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    ListRow(
        title = name,
        titleExtra = if (isMe) stringResource(R.string.ds_member_you_suffix) else null,
        subtitle = subtitle,
        modifier = modifier,
        onClick = onClick,
        kind = kind,
        below = below,
        leading = { MemberAvatar(name, memberKey, size = avatarSize, isPlaceholder = isPlaceholder) },
        trailing = trailing,
    )
}

/** Per-person balance row of SCR-010: avatar, name, signed "Còn lại", chevron to SCR-014. */
@Composable
fun MemberBalanceRow(
    name: String,
    memberKey: String,
    balance: Money,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isMe: Boolean = false,
    isPlaceholder: Boolean = false,
) {
    MemberRow(
        name = name,
        memberKey = memberKey,
        modifier = modifier,
        isMe = isMe,
        isPlaceholder = isPlaceholder,
        onClick = onClick,
        kind = ListRowKind.List,
        // Wireframe: placeholder = "tên giữ chỗ" tag under the name.
        below = if (isPlaceholder) {
            { TripTag(stringResource(R.string.mem_placeholder_label)) }
        } else {
            null
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            // `.num.b`: 14/20 500; zero / negatives stay regular weight.
            BalanceText(balance, style = if (balance.isPositive) TripTheme.typography.moneyStrong else TripTheme.typography.money)
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(TripComponents.ListRow.chevron))
        }
    }
}


@TripPreviews
@Composable
private fun MemberRowPreview() = TripPreview {
    GroupedSection {
        MemberBalanceRow("Minh", "dl-minh", Money(350_000, CurrencyCode.VND), {}, isMe = true)
        ListDivider()
        MemberBalanceRow("Phúc", "dl-phuc", Money(-150_000, CurrencyCode.VND), {}, isPlaceholder = true)
        ListDivider()
        MemberRow("Hùng", "dl-hung") { TripTag("Participant") }
    }
}
