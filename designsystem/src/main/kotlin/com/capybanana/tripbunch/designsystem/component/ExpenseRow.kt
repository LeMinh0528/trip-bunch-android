package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.TripComponents

/**
 * Expense / transfer row of "Mọi khoản chi" (SCR-010): category thumb (or transfer icon), title, unsigned total,
 * "Đồ ăn · Minh trả", optional "Bạn: +x / −y", then tags (Chuyển tiền, sync state, reject reason).
 * A rejected row gets the red-soft background (E5).
 */
@Composable
fun ExpenseRow(
    title: String,
    amount: Money,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    category: Category? = null,
    myDelta: String? = null,
    kindTag: String? = null,
    syncStatus: SyncStatus = SyncStatus.SYNCED,
    rejectReason: String? = null,
) {
    val rejected = syncStatus == SyncStatus.REJECTED
    Row(
        modifier
            .fillMaxWidth()
            // `.list > .row.rej`: the wash bleeds over the group's 16dp side padding.
            .bleed(TripTheme.spacing.lg)
            .then(if (rejected) Modifier.background(TripTheme.colors.errorContainer.copy(alpha = REJECTED_WASH)) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = TripTheme.spacing.lg, vertical = TripTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        if (category != null) {
            CategoryThumb(category)
        } else {
            IconTile(TripIcons.Transfer, size = 40.dp)
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = TripTheme.typography.bodyMedium,
                    color = TripTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                MoneyText(amount, style = TripTheme.typography.moneyStrong)
            }
            Text(subtitle, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
            myDelta?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant) }
            if (kindTag != null || syncStatus != SyncStatus.SYNCED) {
                Row(
                    Modifier.padding(top = TripTheme.spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(TripComponents.ListRow.tagGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    kindTag?.let { TripTag(it) }
                    if (syncStatus != SyncStatus.SYNCED) SyncBadge(syncStatus)
                    rejectReason?.let { Text(it, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant) }
                }
            }
        }
    }
}


/** E5: rejected rows are washed with error container at 40% (wireframe ".row.rej"). */
private const val REJECTED_WASH = 0.4f

@TripPreviews
@Composable
private fun ExpenseRowPreview() = TripPreview {
    Column(Modifier.padding(TripTheme.spacing.lg)) {
        ExpenseRow("Ăn tối hải sản", Money(800_000, CurrencyCode.VND), "Đồ ăn · Minh trả", {}, category = Category.FOOD,
            myDelta = "Bạn: +800.000đ / −266.667đ")
        ExpenseRow("Góp quỹ", Money(500_000, CurrencyCode.VND), "Lan → Minh", {}, kindTag = stringResource(R.string.ext_kind_transfer),
            syncStatus = SyncStatus.PENDING)
        ExpenseRow("Chợ đêm", Money(320_000, CurrencyCode.VND), "Đồ ăn · Minh trả", {}, category = Category.FOOD,
            syncStatus = SyncStatus.REJECTED, rejectReason = "Trip đã chốt sổ")
        ExpenseRow("Cafe", Money(2_500, CurrencyCode.USD), "Cà phê · Huy trả", {}, category = Category.COFFEE)
    }
}
