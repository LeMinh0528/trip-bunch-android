package com.capybanana.tripbunch.feature.prep

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.CheckboxRow
import com.capybanana.tripbunch.designsystem.component.ChipRow
import com.capybanana.tripbunch.designsystem.component.FullScreenSheet
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.SegmentedControl
import com.capybanana.tripbunch.designsystem.component.SheetFooter
import com.capybanana.tripbunch.designsystem.component.TripBottomSheet
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripFilterChip
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.format.formatDayMonth
import com.capybanana.tripbunch.designsystem.format.searchKey
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.prep.domain.PrepDraft
import com.capybanana.tripbunch.prep.domain.PrepKind
import com.capybanana.tripbunch.prep.domain.PrepRules
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

/**
 * Add / edit (SCR-036 §1.1). "Thêm" saves and clears the name for the next item (kind, taker, due stay); "Xong"
 * saves what is typed and closes. A Participant only picks "Chưa ai" / "Tôi"; an item someone else holds stays theirs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PrepItemSheet(sheet: PrepSheet, state: PrepUiState, onIntent: (PrepIntent) -> Unit) {
    val start = (sheet as? PrepSheet.Edit)?.item
    val key = start?.id
    var kind by remember(key) { mutableStateOf(start?.kind ?: (sheet as PrepSheet.Add).kind) }
    var title by remember(key) { mutableStateOf(start?.title.orEmpty()) }
    var note by remember(key) { mutableStateOf(start?.note.orEmpty()) }
    var showNote by remember(key) { mutableStateOf(!start?.note.isNullOrEmpty()) }
    var assignee by remember(key) { mutableStateOf(start?.assigneeId) }
    var due by remember(key) { mutableStateOf(start?.dueDate) }
    var pickDate by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(key) { focus.requestFocus() }

    fun draft() = PrepDraft(kind, title.trim(), note.trim().ifEmpty { null }, assignee, due.takeIf { kind == PrepKind.TASK })
    val valid = title.isNotBlank()
    val close = { onIntent(PrepIntent.CloseSheet) }
    TripBottomSheet(
        onDismiss = close,
        title = stringResource(if (start == null) R.string.prp_add_title else R.string.prp_edit_title),
        onClose = close,
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.md)) {
            TripTextField(
                value = title,
                onValueChange = { if (it.length <= PrepRules.MAX_TITLE) title = it },
                modifier = Modifier.focusRequester(focus),
                label = stringResource(R.string.prp_field_name),
                placeholder = stringResource(R.string.prp_field_name_hint),
            )
            SegmentedControl(
                options = listOf(stringResource(R.string.prp_sec_tasks), stringResource(R.string.prp_sec_items)),
                selectedIndex = if (kind == PrepKind.TASK) 0 else 1,
                onSelect = { kind = if (it == 0) PrepKind.TASK else PrepKind.ITEM },
                small = true,
            )
            Text(stringResource(R.string.prp_field_assignee), style = TripTheme.typography.labelLarge, color = TripTheme.colors.onSurfaceVariant)
            AssigneeChips(state, start?.assigneeId, assignee) { assignee = it }
            ChipRow {
                if (kind == PrepKind.TASK) {
                    TripFilterChip(
                        text = due?.let { stringResource(R.string.prp_due, it.formatDayMonth()) } ?: stringResource(R.string.prp_add_due),
                        selected = due != null,
                        onClick = { if (due == null) pickDate = true else due = null },
                        leadingIcon = TripIcons.Event,
                        trailingIcon = if (due != null) TripIcons.Close else null,
                    )
                }
                if (!showNote) TripFilterChip(stringResource(R.string.prp_field_note), false, { showNote = true }, leadingIcon = TripIcons.Plus)
            }
            if (showNote) {
                TripTextField(
                    value = note,
                    onValueChange = { if (it.length <= PrepRules.MAX_NOTE) note = it },
                    label = stringResource(R.string.prp_field_note),
                    singleLine = false,
                    minLines = 2,
                )
            }
            Row(Modifier.fillMaxWidth().padding(bottom = TripTheme.spacing.md), horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm, Alignment.End)) {
                if (start != null) {
                    if (state.canDelete(start)) {
                        TripButton(stringResource(R.string.prp_delete), { onIntent(PrepIntent.Delete(start)) }, style = TripButtonStyle.Text)
                    }
                    TripButton(stringResource(R.string.prp_save), { if (valid) onIntent(PrepIntent.Save(draft())) }, enabled = valid)
                } else {
                    TripButton(stringResource(R.string.prp_done), {
                        if (valid) onIntent(PrepIntent.Save(draft()))
                        close()
                    }, style = TripButtonStyle.Secondary)
                    TripButton(stringResource(R.string.prp_add), {
                        onIntent(PrepIntent.Save(draft()))
                        title = ""
                        focus.requestFocus()
                    }, enabled = valid && !state.atLimit)
                }
            }
        }
    }
    if (pickDate) {
        val initial = due ?: state.startDate?.minus(DatePeriod(days = 1))?.takeIf { d -> state.today == null || d >= state.today } ?: state.today
        val picker = rememberDatePickerState(initialSelectedDateMillis = initial?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds())
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { due = Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date }
                    pickDate = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text(stringResource(R.string.action_cancel)) } },
        ) { DatePicker(picker) }
    }
}

@Composable
private fun AssigneeChips(state: PrepUiState, held: MemberId?, selected: MemberId?, onSelect: (MemberId?) -> Unit) {
    val me = state.me
    // Someone else's item, opened by a Participant: shown, not changeable (FR-02).
    if (!state.isOwner && held != null && held != me) {
        state.member(held)?.let { ChipRow { TripFilterChip(it.displayName, true, {}) } }
        return
    }
    val others = if (state.isOwner) state.members.filter { it.id != me } else emptyList()
    ChipRow {
        TripFilterChip(stringResource(R.string.prp_assignee_none), selected == null, { onSelect(null) })
        TripFilterChip(stringResource(R.string.prp_assignee_me), selected != null && selected == me, { onSelect(me) })
        others.forEach { m -> TripFilterChip(m.displayName, selected == m.id, { onSelect(m.id) }) }
    }
}

// ── Gợi ý (Owner): built-in sets, SRS §1.3 ──

private enum class TripType(@StringRes val label: Int) {
    BEACH(R.string.prp_type_beach), COLD(R.string.prp_type_cold), CAMPING(R.string.prp_type_camping),
    ABROAD(R.string.prp_type_abroad), CITY(R.string.prp_type_city),
}

private class Suggestion(@StringRes val title: Int, val kind: PrepKind)

private fun task(@StringRes t: Int) = Suggestion(t, PrepKind.TASK)
private fun thing(@StringRes t: Int) = Suggestion(t, PrepKind.ITEM)

/** "Cơ bản": always in, no chip. */
private val BASIC = listOf(
    task(R.string.prp_sg_book_stay), task(R.string.prp_sg_book_transport), task(R.string.prp_sg_meetup),
    thing(R.string.prp_sg_first_aid), thing(R.string.prp_sg_power_bank), thing(R.string.prp_sg_extension),
)

private val BY_TYPE = mapOf(
    TripType.BEACH to listOf(
        task(R.string.prp_sg_tide), thing(R.string.prp_sg_sunscreen), thing(R.string.prp_sg_float),
        thing(R.string.prp_sg_wp_speaker), thing(R.string.prp_sg_phone_pouch),
    ),
    TripType.COLD to listOf(
        task(R.string.prp_sg_weather), task(R.string.prp_sg_rent_bike), thing(R.string.prp_sg_kettle),
        thing(R.string.prp_sg_snacks), thing(R.string.prp_sg_flashlight),
    ),
    TripType.CAMPING to listOf(
        task(R.string.prp_sg_book_camp), task(R.string.prp_sg_rent_tent), thing(R.string.prp_sg_tent), thing(R.string.prp_sg_stove),
        thing(R.string.prp_sg_lighter), thing(R.string.prp_sg_trash_bags), thing(R.string.prp_sg_lantern),
    ),
    TripType.ABROAD to listOf(
        task(R.string.prp_sg_passport), task(R.string.prp_sg_visa), task(R.string.prp_sg_insurance), task(R.string.prp_sg_cash),
        task(R.string.prp_sg_sim), thing(R.string.prp_sg_adapter),
    ),
    TripType.CITY to listOf(task(R.string.prp_sg_book_table), task(R.string.prp_sg_tickets), thing(R.string.prp_sg_umbrella)),
)

/**
 * Full-screen Gợi ý: Cơ bản + the picked trip types (remembered per trip on this device), all ticked; items whose name
 * is already on the list are dimmed "Đã có" and never added twice. Added items have no taker and no due date.
 */
@Composable
internal fun SuggestionsSheet(state: PrepUiState, onIntent: (PrepIntent) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("prep", Context.MODE_PRIVATE) }
    val typesKey = "types_${state.tripId}"
    var types by remember {
        mutableStateOf(prefs.getStringSet(typesKey, emptySet()).orEmpty().mapNotNull { n -> TripType.entries.firstOrNull { it.name == n } }.toSet())
    }
    var unticked by remember { mutableStateOf(emptySet<Int>()) }
    val existing = remember(state.items) { state.items.map { it.title.searchKey() }.toSet() }
    val shown = (BASIC + TripType.entries.filter { it in types }.flatMap { BY_TYPE[it].orEmpty() }).distinctBy { it.title }
    val has = shown.filter { context.getString(it.title).searchKey() in existing }.map { it.title }.toSet()
    val picked = shown.filter { it.title !in has && it.title !in unticked }.take(PrepRules.MAX_ITEMS - state.items.size)
    FullScreenSheet(
        title = stringResource(R.string.prp_suggest),
        subtitle = stringResource(R.string.prp_suggest_body),
        onClose = { onIntent(PrepIntent.CloseSuggestions) },
        footer = {
            SheetFooter {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.prp_suggest_selected, picked.size.toString()), style = TripTheme.typography.titleSmall)
                    Text(stringResource(R.string.prp_suggest_assignee_note), style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
                }
                TripButton(
                    pluralStringResource(R.plurals.prp_suggest_add, picked.size, picked.size.toString()),
                    { onIntent(PrepIntent.AddSuggestions(picked.map { PrepDraft(it.kind, context.getString(it.title)) })) },
                    enabled = picked.isNotEmpty(),
                )
            }
        },
    ) {
        ChipRow {
            TripType.entries.forEach { t ->
                TripFilterChip(stringResource(t.label), t in types, {
                    types = if (t in types) types - t else types + t
                    prefs.edit().putStringSet(typesKey, types.map { it.name }.toSet()).apply()
                })
            }
        }
        listOf(PrepKind.TASK to R.string.prp_sec_tasks, PrepKind.ITEM to R.string.prp_sec_items).forEach { (kind, label) ->
            val rows = shown.filter { it.kind == kind }
            if (rows.isNotEmpty()) {
                SectionHeader(stringResource(label))
                rows.forEach { s ->
                    val added = s.title in has
                    CheckboxRow(
                        checked = added || s.title !in unticked,
                        onCheckedChange = { unticked = if (s.title in unticked) unticked - s.title else unticked + s.title },
                        title = stringResource(s.title),
                        enabled = !added,
                        modifier = if (added) Modifier.alpha(DIMMED) else Modifier,
                        trailing = if (added) ({ TripTag(stringResource(R.string.prp_suggest_exists), compact = true) }) else null,
                    )
                }
            }
        }
    }
}

private const val DIMMED = 0.6f
