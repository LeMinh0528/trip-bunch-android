package com.capybanana.tripbunch.feature.expense.tab.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ChipRow
import com.capybanana.tripbunch.designsystem.component.ExpenseRow
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripFilterChip
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.labelRes
import com.capybanana.tripbunch.expense.domain.ExpenseFilter
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.ExpenseShare
import com.capybanana.tripbunch.expense.domain.myDelta
import com.capybanana.tripbunch.feature.expense.common.ARROW
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.labelRes
import com.capybanana.tripbunch.trip.domain.model.Member

/** "Danh mục ▾" · "Người trả ▾" · "Có tôi"; an active filter shows its value with ×. */
@Composable
internal fun FeedFilters(
    filter: ExpenseFilter,
    members: List<Member>,
    onCategoryClick: () -> Unit,
    onClearCategory: () -> Unit,
    onPayerClick: () -> Unit,
    onClearPayer: () -> Unit,
    onToggleInvolvesMe: () -> Unit,
) {
    ChipRow {
        val category = filter.category
        if (category == null) {
            TripFilterChip(stringResource(R.string.flt_category), selected = false, onClick = onCategoryClick, trailingIcon = TripIcons.ChevronDown)
        } else {
            TripFilterChip(stringResource(category.labelRes()), selected = true, onClick = onClearCategory, trailingIcon = TripIcons.Close)
        }
        val payer = filter.payer?.let { id -> members.firstOrNull { it.id == id } }
        if (payer == null) {
            TripFilterChip(stringResource(R.string.exf_payers), selected = false, onClick = onPayerClick, trailingIcon = TripIcons.ChevronDown)
        } else {
            TripFilterChip(payer.displayName, selected = true, onClick = onClearPayer, trailingIcon = TripIcons.Close)
        }
        TripFilterChip(stringResource(R.string.ext_filter_involves_me), selected = filter.involvesMe, onClick = onToggleInvolvesMe)
    }
}

/** One line of "Mọi khoản chi": subtitle, "Bạn: +x / −y", transfer tag, sync state and reject reason (E5). */
@Composable
internal fun ExpenseFeedItem(expense: Expense, members: List<Member>, me: MemberId, onClick: () -> Unit) {
    fun name(id: MemberId) = members.firstOrNull { it.id == id }?.displayName.orEmpty()
    val transfer = expense.kind == ExpenseKind.TRANSFER
    // Biggest payer first, ties A–Z (SRS-SCR-010-FR-13).
    val payers = expense.payers.sortedWith(compareByDescending<ExpenseShare> { it.amountBase }.thenBy { name(it.memberId) }).map { name(it.memberId) }
    val subtitle = if (transfer) {
        payers.joinToString(", ") + ARROW + expense.splits.joinToString(", ") { name(it.memberId) }
    } else {
        val category = expense.category?.let { stringResource(it.labelRes()) }.orEmpty()
        when (payers.size) {
            0, 1 -> stringResource(R.string.ext_row_meta, category, payers.firstOrNull().orEmpty())
            2 -> stringResource(R.string.ext_row_meta_two_payers, category, payers[0], payers[1])
            else -> stringResource(R.string.ext_row_meta_many_payers, category, payers[0], (payers.size - 1).toString())
        }
    }
    // Zero parts are hidden; not involved → no line (FR-13).
    val delta = expense.takeIf { !transfer }?.myDelta(me)?.let {
        when {
            it.paid.isZero && it.share.isZero -> null
            it.paid.isZero -> stringResource(R.string.ext_row_my_delta_share_only, it.share.format())
            it.share.isZero -> stringResource(R.string.ext_row_my_delta_paid_only, it.paid.format())
            else -> stringResource(R.string.ext_row_my_delta, it.paid.format(), it.share.format())
        }
    }
    ExpenseRow(
        title = expense.title,
        amount = expense.amount,
        subtitle = subtitle,
        onClick = onClick,
        category = expense.category,
        myDelta = delta,
        kindTag = if (transfer) stringResource(R.string.ext_kind_transfer) else null,
        syncStatus = expense.syncStatus,
        rejectReason = expense.rejectReason?.let { stringResource(it.labelRes()) },
    )
}

/** Payer filter: everyone or one member. */
@Composable
internal fun PayerFilterSheet(members: List<Member>, selected: MemberId?, onSelect: (MemberId?) -> Unit, onDismiss: () -> Unit) {
    TripBottomSheet(onDismiss = onDismiss, title = stringResource(R.string.exf_payers)) {
        RadioRow(selected = selected == null, onClick = { onSelect(null) }, title = stringResource(R.string.trl_filter_all))
        members.forEach { m ->
            RadioRow(selected = selected == m.id, onClick = { onSelect(m.id) }, title = m.displayName)
        }
    }
}

@TripPreviews
@Composable
private fun ExpenseFeedItemPreview() = TripPreview {
    Column {
        FeedFilters(ExpenseFilter(), PreviewData.members, {}, {}, {}, {}, {})
        PreviewData.expenses.forEach { ExpenseFeedItem(it, PreviewData.members, PreviewData.minh.id, onClick = {}) }
    }
}
