package com.capybanana.tripbunch.feature.expense.detail.components

import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.ListRowKind
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.BlockError
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.MemberRow
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SyncBadge
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.format.is24HourClock
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.designsystem.theme.labelRes
import com.capybanana.tripbunch.expense.domain.isSinglePerson
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.ExpenseShare
import com.capybanana.tripbunch.expense.domain.model.RevisionField
import com.capybanana.tripbunch.expense.domain.model.SplitMethod
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.SEP
import com.capybanana.tripbunch.feature.expense.detail.ExpenseDetailUiState
import com.capybanana.tripbunch.feature.expense.detail.RevisionsState
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Category / kind tag, date-time, sync state, then the amount and the frozen exchange rate (FR-EXP-06). */
@Composable
internal fun DetailHeader(expense: Expense, zone: TimeZone) {
    val locale = appLocale()
    val local = expense.spentAt.toLocalDateTime(zone)
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            TripTag(
                if (expense.kind == ExpenseKind.TRANSFER) {
                    stringResource(R.string.exd_kind_transfer)
                } else {
                    expense.category?.let { stringResource(it.labelRes()) }.orEmpty()
                },
            )
            Text(
                TripDateFormat.dayMonth(local.date, locale) + SEP + TripDateFormat.time(local.time, locale, is24HourClock()),
                style = TripTheme.typography.moneySmall,
                color = TripTheme.colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            SyncBadge(expense.syncStatus)
        }
        // Wireframe `.big`: 28/36 700.
        MoneyText(expense.amount, style = TripTheme.typography.amountLarge)
        if (expense.amount.currency != expense.amountBase.currency) {
            Text(
                stringResource(
                    R.string.exd_fx_line,
                    expense.amount.currency.code,
                    MoneyFormat.formatRate(expense.fxRate, expense.amountBase.currency, locale),
                    expense.amountBase.format(),
                ),
                style = TripTheme.typography.bodySmall,
                color = TripTheme.colors.onSurfaceVariant,
            )
        }
    }
}

/** Payers then splits; foreign amounts show both currencies. Members who left stay visible (BR-EXP-02). */
@Composable
internal fun SharesSections(state: ExpenseDetailUiState, expense: Expense) {
    SectionHeader(stringResource(if (expense.kind == ExpenseKind.TRANSFER) R.string.exf_transfer_from else R.string.exd_payers))
    ShareList(state, expense, expense.payers, showInput = false, bare = true)
    // Heading follows the split method (exd_split_*_n / exd_split_one, localization 0.1.13).
    SectionHeader(if (expense.kind == ExpenseKind.TRANSFER) stringResource(R.string.exf_transfer_to) else splitTitle(state, expense))
    ShareList(state, expense, expense.splits, showInput = true)
}

@Composable
private fun splitTitle(state: ExpenseDetailUiState, expense: Expense): String {
    val n = expense.splits.size
    return when {
        expense.isSinglePerson -> stringResource(R.string.exd_split_one, state.nameOf(expense.splits.first().memberId))
        expense.splitMethod == SplitMethod.EQUAL -> pluralStringResource(R.plurals.exd_split_equal_n, n, n)
        expense.splitMethod == SplitMethod.EXACT -> pluralStringResource(R.plurals.exd_split_exact_n, n, n)
        expense.splitMethod == SplitMethod.PERCENT -> pluralStringResource(R.plurals.exd_split_percent_n, n, n)
        else -> pluralStringResource(R.plurals.exd_split_shares_n, n, n)
    }
}

@Composable
private fun ShareList(state: ExpenseDetailUiState, expense: Expense, lines: List<ExpenseShare>, showInput: Boolean, bare: Boolean = false) {
    val foreign = expense.amount.currency != expense.amountBase.currency
    val unit = when (expense.splitMethod) {
        SplitMethod.PERCENT -> stringResource(R.string.exf_unit_percent)
        SplitMethod.SHARES -> stringResource(R.string.exf_unit_shares)
        else -> null
    }
    if (bare) {
        // Wireframe payer: bare `.row`, 40dp avatar, "$25.00 · 635.000đ" in 500.
        lines.forEach { line ->
            val member = state.members.firstOrNull { it.id == line.memberId }
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
                MemberAvatar(state.nameOf(line.memberId), line.memberId.value, isPlaceholder = member?.isPlaceholder == true)
                Text(state.nameOf(line.memberId), style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurface, modifier = Modifier.weight(1f))
                val amount = Money(line.amount, expense.amount.currency).format()
                Text(
                    if (foreign) amount + SEP + Money(line.amountBase, expense.amountBase.currency).format() else amount,
                    style = TripTheme.typography.moneyStrong,
                    color = TripTheme.colors.onSurface,
                )
            }
        }
        return
    }
    GroupedList(lines) { line ->
        val member = state.members.firstOrNull { it.id == line.memberId }
        MemberRow(
            name = state.nameOf(line.memberId),
            memberKey = line.memberId.value,
            isMe = member?.isMe == true,
            isPlaceholder = member?.isPlaceholder == true,
            avatarSize = AvatarSize.Small,
            subtitle = line.inputValue?.takeIf { showInput && unit != null }?.let { "$it $unit" },
            kind = ListRowKind.List, // wireframe `.list > .row`
        ) {
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(Money(line.amount, expense.amount.currency))
                if (foreign) MoneyText(Money(line.amountBase, expense.amountBase.currency), color = TripTheme.colors.onSurfaceVariant)
            }
        }
    }
}

/** "Lịch sử sửa": E6 in the block only; offline shows "Cần mạng…" without a retry (loads when back online). */
@Composable
internal fun RevisionsBlock(revisions: RevisionsState, zone: TimeZone, onRetry: () -> Unit) {
    SectionHeader(stringResource(R.string.exd_revisions))
    when (revisions) {
        RevisionsState.Loading -> LoadingState()
        RevisionsState.Offline -> OfflineNote(stringResource(R.string.exd_revisions_need_network))
        RevisionsState.Error -> BlockError(stringResource(R.string.exd_err_revisions), body = stringResource(R.string.err_block_server_body), onRetry = onRetry)
        is RevisionsState.Loaded -> revisions.revisions.forEach { revision ->
            revision.changes.forEach { change ->
                // Category values arrive as keys: show their labels.
                val from = if (change.field == RevisionField.CATEGORY) stringResource(Category.fromKey(change.from).labelRes()) else change.from
                val to = if (change.field == RevisionField.CATEGORY) stringResource(Category.fromKey(change.to).labelRes()) else change.to
                Text(
                    stringResource(R.string.exd_revision_row, revision.actorName, stringResource(fieldLabel(change.field)), from, to, revision.createdAt.formatTime(zone)),
                    style = TripTheme.typography.bodySmall,
                    color = TripTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

private fun fieldLabel(field: RevisionField): Int = when (field) {
    RevisionField.TITLE -> R.string.exd_field_title
    RevisionField.AMOUNT -> R.string.exd_field_amount
    RevisionField.CATEGORY -> R.string.exd_field_category
    RevisionField.SPENT_AT -> R.string.exd_field_spent_at
    RevisionField.PAYERS -> R.string.exd_field_payers
    RevisionField.SPLITS -> R.string.exd_field_splits
    RevisionField.NOTE -> R.string.exd_field_note
}

@TripPreviews
@Composable
private fun DetailSectionsPreview() = TripPreview {
    val state = ExpenseDetailUiState(loading = false, expense = PreviewData.coffeeUsd, trip = PreviewData.trip(), members = PreviewData.members)
    Column {
        DetailHeader(PreviewData.coffeeUsd, PreviewData.zone)
        SharesSections(state, PreviewData.coffeeUsd)
        RevisionsBlock(RevisionsState.Error, PreviewData.zone) {}
    }
}
