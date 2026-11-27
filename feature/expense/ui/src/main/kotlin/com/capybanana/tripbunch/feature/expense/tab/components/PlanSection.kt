package com.capybanana.tripbunch.feature.expense.tab.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.SettlementId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.ListRowKind
import com.capybanana.tripbunch.designsystem.component.MoneyText
import com.capybanana.tripbunch.designsystem.component.OfflineNote
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.TagTone
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.expense.common.ARROW
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.settlement.domain.model.PlanMode
import com.capybanana.tripbunch.settlement.domain.model.PlanRow
import com.capybanana.tripbunch.settlement.domain.model.SettlementPlan
import com.capybanana.tripbunch.settlement.domain.model.SettlementStatus

/**
 * "Cách chia": provisional plan with the "tạm tính" tag, or the official plan with status and
 * Mark complete / unmark (online only, E2) — SRS-SCR-010-FR-06..10.
 */
@Composable
internal fun PlanSection(
    plan: SettlementPlan,
    isOnline: Boolean,
    busy: Set<SettlementId>,
    onMarkPaid: (PlanRow) -> Unit,
    onUnmark: (PlanRow) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        SectionHeader(stringResource(R.string.ext_plan_title)) {
            if (plan.mode == PlanMode.PROVISIONAL) TripTag(stringResource(R.string.ext_plan_provisional))
        }
        GroupedList(plan.rows) { row -> PlanRowItem(row, isOnline, row.settlementId in busy, onMarkPaid, onUnmark) }
        if (!isOnline && plan.rows.any { it.canMarkPaid || it.canUnmark }) OfflineNote(stringResource(R.string.ext_need_network))
    }
}

@Composable
private fun PlanRowItem(row: PlanRow, isOnline: Boolean, busy: Boolean, onMarkPaid: (PlanRow) -> Unit, onUnmark: (PlanRow) -> Unit) {
    ListRow(
        title = row.from.displayName + ARROW + row.to.displayName,
        kind = ListRowKind.List,
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                MoneyText(row.amount)
                when {
                    row.canMarkPaid -> TripButton(
                        stringResource(R.string.ext_mark_complete),
                        onClick = { onMarkPaid(row) },
                        size = TripButtonSize.Small,
                        enabled = isOnline,
                        loading = busy,
                    )
                    row.status == SettlementStatus.PAID -> {
                        TripTag(stringResource(R.string.ext_plan_status_paid), icon = TripIcons.Check)
                        if (row.canUnmark) {
                            TripButton(
                                stringResource(R.string.ext_unmark),
                                onClick = { onUnmark(row) },
                                style = TripButtonStyle.Ghost,
                                size = TripButtonSize.Small,
                                enabled = isOnline,
                                loading = busy,
                            )
                        }
                    }
                    row.status == SettlementStatus.PENDING -> TripTag(stringResource(R.string.ext_plan_status_pending), tone = TagTone.Warning)
                }
            }
        },
    )
}

@TripPreviews
@Composable
private fun PlanSectionPreview() = TripPreview {
    Column {
        PlanSection(PreviewData.money().plan, isOnline = true, busy = emptySet(), onMarkPaid = {}, onUnmark = {})
        PlanSection(PreviewData.money(TripStatus.SETTLING).plan, isOnline = false, busy = emptySet(), onMarkPaid = {}, onUnmark = {})
    }
}
