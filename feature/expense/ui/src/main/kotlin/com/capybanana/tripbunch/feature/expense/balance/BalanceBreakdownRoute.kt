package com.capybanana.tripbunch.feature.expense.balance

import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BalanceCard
import com.capybanana.tripbunch.designsystem.component.BalanceText
import com.capybanana.tripbunch.designsystem.component.CategoryThumb
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.KeyValueRow
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.ListRowKind
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripScaffold
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.SEP
import com.capybanana.tripbunch.feature.expense.navigation.BalanceBreakdownDestination
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.settlement.domain.model.BalanceBreakdown
import com.capybanana.tripbunch.settlement.domain.model.BreakdownItem
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
internal fun BalanceBreakdownRoute(destination: BalanceBreakdownDestination, deps: ExpenseDeps, onBack: () -> Unit, onOpenExpense: (String) -> Unit) {
    val viewModel = viewModel {
        BalanceBreakdownViewModel(TripId(destination.tripId), MemberId(destination.memberId), deps.observeBalanceBreakdown, deps.tripRepository)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    BalanceBreakdownScreen(state) { intent ->
        when (intent) {
            BalanceBreakdownIntent.Back -> onBack()
            is BalanceBreakdownIntent.OpenExpense -> onOpenExpense(intent.expenseId)
        }
    }
}

/** SCR-014: Còn lại = Đã trả − Phải đóng + đã chuyển − đã nhận; the lines add up to the header (FR-SET-02). */
@Composable
internal fun BalanceBreakdownScreen(state: BalanceBreakdownUiState, onIntent: (BalanceBreakdownIntent) -> Unit) {
    val breakdown = state.breakdown
    TripScaffold(
        topBar = {
            TripTopBar(title = breakdown?.balance?.member?.displayName.orEmpty(), onNavigate = { onIntent(BalanceBreakdownIntent.Back) })
        },
    ) { padding ->
        when {
            state.loading -> LoadingState(Modifier.padding(padding))
            breakdown == null -> ErrorState(
                title = stringResource(R.string.err_forbidden_title),
                body = stringResource(R.string.err_forbidden_body),
                illustration = R.drawable.illo_request_declined,
                modifier = Modifier.padding(padding),
                secondaryAction = StateAction(stringResource(R.string.action_back), { onIntent(BalanceBreakdownIntent.Back) }),
            )
            else -> Column(
                Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
            ) { BreakdownContent(breakdown, state.timeZone, onIntent) }
        }
    }
}

@Composable
private fun BreakdownContent(breakdown: BalanceBreakdown, zone: TimeZone, onIntent: (BalanceBreakdownIntent) -> Unit) {
    val b = breakdown.balance
    val member = b.member
    BalanceCard(
        label = balanceLabel(member.isMe, member.displayName, b.balance),
        balance = b.balance,
        leading = { MemberAvatar(member.displayName, member.id.value, isPlaceholder = member.isPlaceholder) },
    )
    GroupedSection {
        // Wireframe `.group > .row`: 56dp rows, a divider under each but the last.
        val row = TripTheme.sizes.listItemOneLine
        KeyValueRow(stringResource(R.string.ext_col_paid), minHeight = row) { MoneyText(b.paid) }
        ListDivider()
        KeyValueRow(stringResource(R.string.ext_col_share), minHeight = row) { MoneyText(b.share) }
        ListDivider()
        KeyValueRow(stringResource(R.string.ext_col_settled), minHeight = row) { BalanceText(b.settledNet, style = TripTheme.typography.money) }
        ListDivider()
        KeyValueRow(stringResource(R.string.ext_col_remaining), strong = true, minHeight = row) { BalanceText(b.balance) }
    }
    if (breakdown.items.isEmpty() && breakdown.settlements.isEmpty()) {
        Text(stringResource(R.string.bal_empty), style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurfaceVariant)
        return
    }
    GroupedList(breakdown.items) { item -> ItemRow(item, zone) { onIntent(BalanceBreakdownIntent.OpenExpense(item.expenseId.value)) } }
    if (breakdown.settlements.isNotEmpty()) {
        GroupedList(breakdown.settlements) { s ->
            ListRow(
                title = stringResource(if (s.isOutgoing) R.string.bal_settlement_row_sent else R.string.bal_settlement_row_other, s.counterpart.displayName),
                subtitle = s.paidAt?.toLocalDateTime(zone)?.date?.formatDayMonth(),
                leading = { IconTile(TripIcons.Transfer) },
                // The payer's balance goes up by what they sent, the receiver's goes down.
                trailing = { BalanceText(if (s.isOutgoing) s.amount else -s.amount) },
            )
        }
    }
    KeyValueRow(stringResource(R.string.csv_row_total), strong = true) { BalanceText(b.balance) }
}

@Composable
private fun ItemRow(item: BreakdownItem, zone: TimeZone, onClick: () -> Unit) {
    val date = item.spentAt.toLocalDateTime(zone).date.formatDayMonth()
    val paidBy = item.payerName?.takeIf { item.paid.isPositive }?.let { stringResource(R.string.exp_paid_by, it) }
    ListRow(
        title = item.title,
        subtitle = listOfNotNull(date, paidBy).joinToString(SEP),
        onClick = onClick,
        kind = ListRowKind.List, // wireframe `.list > .row`
        leading = { item.category?.let { CategoryThumb(it) } ?: IconTile(TripIcons.Transfer) },
        trailing = {
            // `.num`: 14/20 regular.
            Column(horizontalAlignment = Alignment.End) {
                if (item.paid.isPositive) BalanceText(item.paid, style = TripTheme.typography.money)
                if (item.share.isPositive) BalanceText(-item.share, style = TripTheme.typography.money)
            }
        },
    )
}

@Composable
private fun balanceLabel(isMe: Boolean, name: String, balance: Money): String = when {
    isMe && balance.isPositive -> stringResource(R.string.ext_my_balance_owed_caption)
    isMe && balance.isNegative -> stringResource(R.string.ext_my_balance_owe_caption)
    isMe -> stringResource(R.string.ext_my_balance_even)
    balance.isPositive -> stringResource(R.string.bal_member_owed, name)
    balance.isNegative -> stringResource(R.string.bal_member_owes, name)
    else -> stringResource(R.string.bal_member_settled, name)
}

@TripPreviews
@Composable
private fun BalanceBreakdownPreview() = TripPreview {
    val balance = PreviewData.money().balances.first { it.member.id == PreviewData.lan.id }
    val items = listOf(
        BreakdownItem(PreviewData.coffeeUsd.id, "Cafe sáng", PreviewData.coffeeUsd.category, PreviewData.coffeeUsd.kind, PreviewData.now, "Lan",
            PreviewData.vnd(635_000), PreviewData.vnd(211_836)),
        BreakdownItem(PreviewData.dinner.id, "Ăn tối hải sản", PreviewData.dinner.category, PreviewData.dinner.kind, PreviewData.now, "Minh",
            PreviewData.vnd(0), PreviewData.vnd(266_667)),
    )
    BalanceBreakdownScreen(BalanceBreakdownUiState(loading = false, breakdown = BalanceBreakdown(balance, items, emptyList()), timeZone = PreviewData.zone)) {}
}

@TripPreviews
@Composable
private fun BalanceBreakdownGonePreview() = TripPreview {
    BalanceBreakdownScreen(BalanceBreakdownUiState(loading = false, notFound = true)) {}
}
