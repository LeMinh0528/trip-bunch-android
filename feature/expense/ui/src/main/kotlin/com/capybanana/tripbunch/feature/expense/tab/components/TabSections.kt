package com.capybanana.tripbunch.feature.expense.tab.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BannerTone
import com.capybanana.tripbunch.designsystem.component.EmptyState
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.MemberBalanceRow
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SettingsRow
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TripBanner
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.expense.common.UiText
import com.capybanana.tripbunch.feature.expense.tab.ExpenseTabIntent
import com.capybanana.tripbunch.feature.expense.tab.ExpenseTabUiState
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

/** Sync-paused banner and the lifecycle cards that sit above the overview (FR-EXP-24 order). */
internal fun LazyListScope.headerCards(state: ExpenseTabUiState, onIntent: (ExpenseTabIntent) -> Unit, onEnd: () -> Unit) {
    val trip = state.money?.trip ?: return
    val offline = { onIntent(ExpenseTabIntent.ExplainOffline(UiText(R.string.ext_end_need_network))) }
    if (state.syncPaused) {
        item(key = "sync-paused") {
            TripBanner(
                text = stringResource(R.string.trd_sync_paused_banner, stringResource(R.string.ext_rejected_items, state.rejectedCount)),
                tone = BannerTone.Danger,
                action = stringResource(R.string.trd_sync_paused_action),
                onClick = { onIntent(ExpenseTabIntent.OpenSyncStatus) },
            )
        }
    }
    when {
        trip.isArchived -> item(key = "archived") { ArchivedCard() }
        state.showPastEndPrompt -> item(key = "past-end") {
            PastEndPromptCard(state.isOnline, state.endingTrip, onEnd, { onIntent(ExpenseTabIntent.SnoozePastEnd) }, offline)
        }
        state.canEndTrip -> item(key = "end-trip") { EndTripCard(state.isOnline, state.endingTrip, onEnd, offline) }
    }
    if (trip.status == TripStatus.SETTLING || trip.status == TripStatus.SETTLED) {
        item(key = "settling") {
            val plan = state.money?.plan ?: return@item
            SettlementStatusCard(
                settled = trip.status == TripStatus.SETTLED,
                paidCount = plan.paidCount,
                totalCount = plan.rows.size,
                onExportCsv = { onIntent(ExpenseTabIntent.RequestCsv) },
            )
        }
    }
}

/** Everything under "số dư của bạn": per person, plan, filters + expenses by day, stats entry; or the empty state. */
internal fun LazyListScope.expenseSections(
    state: ExpenseTabUiState,
    onIntent: (ExpenseTabIntent) -> Unit,
    onCategoryFilter: () -> Unit,
    onPayerFilter: () -> Unit,
) {
    val money = state.money ?: return
    if (state.isEmpty) {
        item(key = "empty") {
            EmptyState(
                illustration = R.drawable.illo_empty_expenses,
                title = stringResource(R.string.ext_empty),
                primaryAction = if (state.canAddExpense) {
                    StateAction(stringResource(R.string.ext_empty_add), { onIntent(ExpenseTabIntent.AddExpense) }, TripIcons.Plus)
                } else {
                    null
                },
            )
        }
        return
    }
    item(key = "members-header") {
        // Wireframe: "Còn lại" is a second `.k` (Title Small, primary).
        SectionHeader(stringResource(R.string.ext_section_members)) {
            Text(stringResource(R.string.ext_col_remaining), style = TripTheme.typography.titleSmall, color = TripTheme.colors.primary)
        }
    }
    item(key = "members") {
        GroupedList(money.balances) { b ->
            MemberBalanceRow(
                name = b.member.displayName,
                memberKey = b.member.id.value,
                balance = b.balance,
                isMe = b.member.isMe,
                isPlaceholder = b.member.isPlaceholder,
                onClick = { onIntent(ExpenseTabIntent.OpenBalance(b.member.id)) },
            )
        }
    }
    if (money.plan.rows.isNotEmpty()) {
        item(key = "plan") {
            PlanSection(
                plan = money.plan,
                isOnline = state.isOnline,
                busy = state.busySettlements,
                onMarkPaid = { onIntent(ExpenseTabIntent.MarkPaid(it)) },
                onUnmark = { onIntent(ExpenseTabIntent.Unmark(it)) },
            )
        }
    }
    item(key = "feed-header") {
        Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
            SectionHeader(stringResource(R.string.ext_section_expenses))
            FeedFilters(
                filter = state.filter,
                members = money.members,
                onCategoryClick = onCategoryFilter,
                onClearCategory = { onIntent(ExpenseTabIntent.FilterCategory(null)) },
                onPayerClick = onPayerFilter,
                onClearPayer = { onIntent(ExpenseTabIntent.FilterPayer(null)) },
                onToggleInvolvesMe = { onIntent(ExpenseTabIntent.ToggleInvolvesMe) },
            )
        }
    }
    val zone = money.trip.timeZone
    val byDay = state.feed.groupBy { it.spentAt.toLocalDateTime(zone).date }
    if (byDay.isEmpty()) {
        item(key = "feed-empty") {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.ext_filter_empty), style = TripTheme.typography.bodyMedium, color = TripTheme.colors.onSurfaceVariant)
                TripButton(stringResource(R.string.ext_filter_clear), { onIntent(ExpenseTabIntent.ClearFilters) }, style = TripButtonStyle.Ghost)
            }
        }
    }
    byDay.forEach { (date, items) ->
        item(key = "day-$date") {
            val locale = appLocale()
            val dayMonth = TripDateFormat.dayMonth(date, locale)
            val today = state.today
            // "Hôm nay · 13/12" / "Hôm qua · 12/12" / "T6 11/12", today in the trip zone (FR-13).
            val header = when {
                date == today -> stringResource(R.string.ext_group_today, dayMonth)
                today != null && date == today.minus(DatePeriod(days = 1)) -> stringResource(R.string.ext_group_yesterday, dayMonth)
                else -> stringResource(R.string.ext_group_day, TripDateFormat.weekdayShort(date, locale), dayMonth)
            }
            // Wireframe `.m.b`: 12/16 500, muted.
            Text(
                header,
                style = TripTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = TripTheme.colors.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
        }
        item(key = "day-items-$date") {
            GroupedList(items) { expense ->
                ExpenseFeedItem(expense, money.members, money.trip.myMemberId, onClick = { onIntent(ExpenseTabIntent.OpenExpense(expense)) })
            }
        }
    }
    item(key = "stats") {
        GroupedSection { SettingsRow(TripIcons.Chart, stringResource(R.string.ext_open_stats), { onIntent(ExpenseTabIntent.OpenStats) }) }
    }
}
