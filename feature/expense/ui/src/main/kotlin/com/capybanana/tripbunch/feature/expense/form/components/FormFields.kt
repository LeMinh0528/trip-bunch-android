package com.capybanana.tripbunch.feature.expense.form.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.ExpensePreview
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.SEP
import com.capybanana.tripbunch.feature.expense.form.ExpenseFormUiState
import com.capybanana.tripbunch.feature.expense.form.FxSource
import com.capybanana.tripbunch.trip.domain.model.Member
import kotlinx.datetime.LocalTime

/** Exchange rate row, only for a foreign currency (FR-EXP-06): "1 USD = [25400]" + source tag + "= 635.000đ". */
@Composable
internal fun FxRow(state: ExpenseFormUiState, onFxChange: (String) -> Unit) {
    val ok = state.preview as? ExpensePreview.Ok
    val missing = state.preview is ExpensePreview.FxRateRequired && state.amountMinor > 0
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
        TripTextField(
            value = state.fxText,
            onValueChange = onFxChange,
            label = stringResource(R.string.exf_fx_rate),
            labelTrailing = stringResource(R.string.exf_fx_label, state.currency.code),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            error = if (missing) stringResource(R.string.exf_err_fx_required, state.currency.code, state.base.code) else null,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            if (state.fxText.isNotBlank()) {
                TripTag(
                    when (state.fxSource) {
                        FxSource.TRIP -> stringResource(R.string.exf_fx_from_trip)
                        FxSource.REFERENCE -> stringResource(R.string.exf_fx_reference, state.fxReferenceDate?.formatDayMonth().orEmpty())
                        FxSource.MANUAL -> stringResource(R.string.exf_fx_manual)
                    },
                )
            }
            ok?.let {
                Text(
                    stringResource(R.string.exf_fx_converted, Money(it.amounts.amountBase, state.base).format()),
                    style = TripTheme.typography.moneyStrong,
                    color = TripTheme.colors.onSurface,
                )
            }
        }
    }
}

/** "Ngày chi" + "Người trả" (or "Người đưa" / "Người nhận" for transfers). */
@Composable
internal fun WhenWhoSection(
    state: ExpenseFormUiState,
    onDateClick: () -> Unit,
    onPayerClick: () -> Unit,
    onReceiverClick: () -> Unit,
) {
    fun name(id: MemberId?) = state.members.firstOrNull { it.id == id }
    GroupedSection {
        val spentAt = listOfNotNull(state.spentDate?.formatDayMonth(), state.spentTime?.formatTime()).joinToString(SEP)
        PickerRow(TripIcons.CalendarDay, stringResource(R.string.exf_field_spent_at), spentAt, onDateClick)
        ListDivider()
        if (state.isTransfer) {
            PickerRow(TripIcons.ArrowUpRight, stringResource(R.string.exf_transfer_from), name(state.payerId).label(), onPayerClick)
            ListDivider()
            PickerRow(TripIcons.ArrowDownLeft, stringResource(R.string.exf_transfer_to), name(state.receiverId).label(), onReceiverClick)
        } else {
            PickerRow(TripIcons.Wallet, stringResource(R.string.exf_payers), name(state.payerId).label(), onPayerClick)
        }
    }
}

@Composable
private fun Member?.label(): String = when {
    this == null -> ""
    isMe -> stringResource(R.string.ds_member_you, displayName)
    else -> displayName
}

@Composable
private fun PickerRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    ListRow(
        title = title,
        onClick = onClick,
        leading = { Icon(icon, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted) },
        trailing = {
            Text(value, style = TripTheme.typography.body, color = TripTheme.colors.onSurfaceMuted, maxLines = 1)
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceMuted)
        },
    )
}

/** One-of-members picker (payer, giver, receiver). */
@Composable
internal fun MemberPickerSheet(title: String, members: List<Member>, selected: MemberId?, onSelect: (MemberId) -> Unit, onDismiss: () -> Unit) {
    TripBottomSheet(onDismiss = onDismiss, title = title) {
        members.forEach { m ->
            RadioRow(
                selected = m.id == selected,
                onClick = { onSelect(m.id) },
                title = m.label(),
                leading = { MemberAvatar(m.displayName, m.id.value, size = AvatarSize.Small, isPlaceholder = m.isPlaceholder) },
            )
        }
    }
}

@TripPreviews
@Composable
private fun FormFieldsPreview() = TripPreview {
    val state = ExpenseFormUiState(
        loading = false, members = PreviewData.members, payerId = PreviewData.minh.id,
        spentDate = PreviewData.today, spentTime = LocalTime(19, 30),
        currency = CurrencyCode.USD, fxText = "25400", fxSource = FxSource.TRIP,
    )
    Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
        FxRow(state, {})
        WhenWhoSection(state, {}, {}, {})
    }
}
