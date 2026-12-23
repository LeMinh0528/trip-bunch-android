package com.capybanana.tripbunch.feature.expense.form.components

import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.capybanana.tripbunch.designsystem.component.SoftPanel
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.format.appLocale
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

/**
 * Exchange rate, only for a foreign currency (FR-EXP-06, wireframe 05 ".fxbox"): a soft block "1 USD = 25.400đ"
 * + source tag, bold "= 635.000đ", "Sửa" on the right. The rate field shows when editing or when a rate is
 * still needed (none on the trip, no reference).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FxRow(state: ExpenseFormUiState, onFxChange: (String) -> Unit, onEditEnd: () -> Unit) {
    val locale = appLocale()
    var editing by rememberSaveable { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    // Keyboard closed by Back / swipe keeps Compose focus: drop it so the blur below runs.
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(imeVisible) { if (!imeVisible && focused) focusManager.clearFocus() }
    val ok = state.preview as? ExpensePreview.Ok
    val missing = state.preview is ExpensePreview.FxRateRequired && state.amountMinor > 0
    val converted = ok?.let { stringResource(R.string.exf_fx_converted, Money(it.amounts.amountBase, state.base).format()) }
    if (editing || state.fxText.isBlank() || missing) {
        Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
            TripTextField(
                value = state.fxText,
                onValueChange = onFxChange,
                label = stringResource(R.string.exf_fx_label, state.currency.code),
                labelTrailing = state.base.code,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                // Blur (tap outside, keyboard closed, Done): back to the card; a cleared / invalid rate is restored.
                modifier = Modifier.onFocusChanged {
                    if (focused && !it.hasFocus) {
                        editing = false
                        onEditEnd()
                    }
                    focused = it.hasFocus
                },
                error = if (missing) stringResource(R.string.exf_err_fx_required, state.currency.code, state.base.code) else null,
            )
            converted?.let { Text(it, style = TripTheme.typography.moneyStrong, color = TripTheme.colors.onSurface) }
        }
        return
    }
    val rate: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.exf_fx_rate, state.currency.code, MoneyFormat.formatRate(state.fxText, state.base, locale)),
                    style = TripTheme.typography.money,
                    color = TripTheme.colors.onSurfaceVariant,
                )
                TripTag(
                    when (state.fxSource) {
                        FxSource.TRIP -> stringResource(R.string.exf_fx_from_trip)
                        FxSource.REFERENCE -> stringResource(R.string.exf_fx_reference, state.fxReferenceDate?.formatDayMonth().orEmpty())
                        FxSource.MANUAL -> stringResource(R.string.exf_fx_manual)
                    },
                    compact = true,
                )
            }
            converted?.let { Text(it, style = TripTheme.typography.moneyStrong, color = TripTheme.colors.onSurface) }
        }
    }
    val editLabel = stringResource(R.string.exf_fx_edit_a11y)
    val edit: @Composable () -> Unit = {
        TripButton(
            stringResource(R.string.exf_fx_edit),
            { editing = true },
            Modifier.semantics { contentDescription = editLabel },
            style = TripButtonStyle.Text,
            size = TripButtonSize.Small,
            icon = TripIcons.Edit,
        )
    }
    SoftPanel {
        // 200% font: "Sửa" drops below the rate lines (wireframe 11).
        if (TripTheme.isLargeFont) {
            Column(verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.xs)) {
                rate(Modifier)
                edit()
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm)) {
                rate(Modifier.weight(1f))
                edit()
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

/** "{name} (bạn)" for the current user. */
@Composable
internal fun Member?.label(): String = when {
    this == null -> ""
    isMe -> stringResource(R.string.ds_member_you, displayName)
    else -> displayName
}

@Composable
private fun PickerRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    ListRow(
        title = title,
        onClick = onClick,
        leading = { Icon(icon, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant) },
        trailing = {
            // Wireframe: value `.m` (12/16), 20dp chevron.
            Text(value, style = TripTheme.typography.moneySmall, color = TripTheme.colors.onSurfaceVariant, maxLines = 1)
            Icon(TripIcons.ChevronRight, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        },
    )
}

/** One-of-members picker (payer, giver, receiver). */
@Composable
internal fun MemberPickerSheet(title: String, members: List<Member>, selected: MemberId?, onSelect: (MemberId) -> Unit, onDismiss: () -> Unit) {
    // Wireframe 05 "Chọn người trả": full-screen sheet, avatar + name (+ "tên giữ chỗ"), radio at the end; tap = select + close.
    // `members` is already active-only (ExpenseFormViewModel).
    FullScreenSheet(title = title, onClose = onDismiss, subtitle = pluralStringResource(R.plurals.exf_member_sheet_count, members.size, members.size.toString())) {
        GroupedSection {
            members.forEachIndexed { i, m ->
                if (i > 0) ListDivider()
                RadioRow(
                    selected = m.id == selected,
                    onClick = { onSelect(m.id) },
                    title = m.label(),
                    subtitle = if (m.isPlaceholder) stringResource(R.string.mem_placeholder_label) else null,
                    leading = { MemberAvatar(m.displayName, m.id.value, size = AvatarSize.Small, isPlaceholder = m.isPlaceholder) },
                    radioAtEnd = true,
                )
            }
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
        FxRow(state, {}, {})
        WhenWhoSection(state, {}, {}, {})
    }
}
