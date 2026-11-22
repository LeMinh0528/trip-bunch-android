package com.capybanana.tripbunch.feature.expense.form.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.money.ShareLine
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.CheckboxRow
import com.capybanana.tripbunch.designsystem.component.ErrorText
import com.capybanana.tripbunch.designsystem.component.FieldLabel
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.MemberRow
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.SegmentedControl
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.ExpensePreview
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.SEP
import com.capybanana.tripbunch.feature.expense.form.CustomMode
import com.capybanana.tripbunch.feature.expense.form.ExpenseFormIntent
import com.capybanana.tripbunch.feature.expense.form.ExpenseFormUiState
import com.capybanana.tripbunch.feature.expense.form.RemainStatus
import com.capybanana.tripbunch.feature.expense.form.SplitMode
import com.capybanana.tripbunch.trip.domain.model.Member

/** "Cách chia": equal / one person / custom (amount, percent, shares) with live per-person preview. */
@Composable
internal fun SplitSection(state: ExpenseFormUiState, onIntent: (ExpenseFormIntent) -> Unit) {
    val shares = (state.preview as? ExpensePreview.Ok)?.amounts?.splits.orEmpty().associateBy { it.memberId }
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
        FieldLabel(stringResource(R.string.exd_splits))
        SegmentedControl(
            options = listOf(
                stringResource(R.string.exf_split_equal),
                stringResource(R.string.exf_split_one_person),
                stringResource(R.string.exf_split_custom),
            ),
            selectedIndex = state.splitMode.ordinal,
            onSelect = { onIntent(ExpenseFormIntent.SetSplitMode(SplitMode.entries[it])) },
        )
        when (state.splitMode) {
            SplitMode.EQUAL -> {
                GroupedList(state.members) { m ->
                    CheckboxRow(
                        checked = m.id in state.participants,
                        onCheckedChange = { onIntent(ExpenseFormIntent.ToggleParticipant(m.id)) },
                        title = m.displayName,
                        trailing = { ShareText(state, shares[m.id]) },
                    )
                }
                if (state.participants.isEmpty()) ErrorText(stringResource(R.string.exf_err_no_split_member))
            }
            SplitMode.ONE -> {
                HelpText(stringResource(R.string.exf_split_one_hint))
                GroupedList(state.members) { m ->
                    RadioRow(
                        selected = m.id == state.onePersonId,
                        onClick = { onIntent(ExpenseFormIntent.SelectOnePerson(m.id)) },
                        title = m.displayName,
                        leading = { MemberAvatar(m.displayName, m.id.value, size = AvatarSize.Small, isPlaceholder = m.isPlaceholder) },
                        trailing = { ShareText(state, shares[m.id]) },
                    )
                }
            }
            SplitMode.CUSTOM -> CustomSplit(state, shares, onIntent)
        }
    }
}

@Composable
private fun CustomSplit(state: ExpenseFormUiState, shares: Map<MemberId, ShareLine>, onIntent: (ExpenseFormIntent) -> Unit) {
    SegmentedControl(
        options = listOf(
            stringResource(R.string.exf_split_exact),
            stringResource(R.string.exf_split_percent),
            stringResource(R.string.exf_split_shares),
        ),
        selectedIndex = state.customMode.ordinal,
        onSelect = { onIntent(ExpenseFormIntent.SetCustomMode(CustomMode.entries[it])) },
    )
    GroupedList(state.members) { m -> CustomRow(state, m, shares[m.id], onIntent) }
    state.remain?.let { RemainBar(it) }
}

@Composable
private fun CustomRow(state: ExpenseFormUiState, member: Member, share: ShareLine?, onIntent: (ExpenseFormIntent) -> Unit) {
    val unit = when (state.customMode) {
        CustomMode.EXACT -> null
        CustomMode.PERCENT -> stringResource(R.string.exf_unit_percent)
        CustomMode.SHARES -> stringResource(R.string.exf_unit_shares)
    }
    MemberRow(
        name = member.displayName,
        memberKey = member.id.value,
        isPlaceholder = member.isPlaceholder,
        avatarSize = AvatarSize.Small,
        // Percent / shares: the computed amount sits under the name.
        subtitle = if (state.customMode != CustomMode.EXACT && share != null) Money(share.amount, state.currency).format() else null,
    ) {
        TripTextField(
            value = state.customInputs[member.id].orEmpty(),
            onValueChange = { onIntent(ExpenseFormIntent.SetCustomInput(member.id, it)) },
            placeholder = "0",
            modifier = Modifier.width(INPUT_WIDTH),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            trailing = unit?.let { u -> @Composable { Text(u, style = TripTheme.typography.caption, color = TripTheme.colors.onSurfaceMuted) } },
        )
    }
}

/** "$8.34 · 211.836đ" for a foreign expense, "266.667đ" otherwise. */
@Composable
private fun ShareText(state: ExpenseFormUiState, share: ShareLine?) {
    val text = when {
        share == null -> ""
        state.isForeign -> Money(share.amount, state.currency).format() + SEP + Money(share.amountBase, state.base).format()
        else -> Money(share.amountBase, state.base).format()
    }
    Text(text, style = TripTheme.typography.money, color = TripTheme.colors.onSurfaceMuted, maxLines = 1)
}

private val INPUT_WIDTH = 128.dp

@TripPreviews
@Composable
private fun SplitSectionPreview() = TripPreview {
    val base = ExpenseFormUiState(
        loading = false,
        members = PreviewData.members,
        participants = PreviewData.members.map { it.id }.toSet(),
        amountText = "1.200.000",
        amountMinor = 1_200_000,
        splitMode = SplitMode.CUSTOM,
        customMode = CustomMode.PERCENT,
        customInputs = mapOf(PreviewData.minh.id to "50", PreviewData.lan.id to "30"),
        remain = RemainStatus.Percent(2000, PreviewData.vnd(1_200_000)),
    )
    SplitSection(base) {}
}
