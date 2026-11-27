package com.capybanana.tripbunch.feature.expense.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.money.Decimal
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import com.capybanana.tripbunch.expense.domain.isSinglePerson
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.SplitMethod
import com.capybanana.tripbunch.feature.expense.common.UiText
import com.capybanana.tripbunch.feature.expense.common.errorCode
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseFormRoute
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import java.util.Locale

/** SCR-011. [locale] is the app language, needed to parse typed amounts ("1.500.000" vs "1,500,000"). */
internal class ExpenseFormViewModel(
    private val route: ExpenseFormRoute,
    private val deps: ExpenseDeps,
    private val locale: Locale,
) : ViewModel() {
    private val tripId = TripId(route.tripId)
    private val mutableState = MutableStateFlow(ExpenseFormUiState())
    val state: StateFlow<ExpenseFormUiState> = mutableState.asStateFlow()
    private val effects = Channel<ExpenseFormUiEffect>(Channel.BUFFERED)
    val effect: Flow<ExpenseFormUiEffect> = effects.receiveAsFlow()

    private var trip: Trip? = null
    private var existing: Expense? = null
    /** The fx fields when the user started typing a rate; restored by [ExpenseFormIntent.FxEditEnded]. */
    private var fxBeforeEdit: ExpenseFormUiState? = null
    private val drafts = ExpenseDraftBuilder(locale)

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        try {
            val trip = deps.tripRepository.observeTrip(tripId).first()
            val members = deps.memberRepository.observeMembers(tripId).first().filter { it.isActive }
            val existing = route.expenseId?.let { deps.expenseRepository.observeExpense(ExpenseId(it)).first() }
            if (trip == null || trip.lockState.expensesLocked || (route.expenseId != null && !canEdit(trip, existing, members))) {
                mutableState.value = ExpenseFormUiState(loading = false, unavailable = true)
                return
            }
            this.trip = trip
            this.existing = existing
            val now = deps.clock.now().toLocalDateTime(trip.timeZone)
            val base = ExpenseFormUiState(
                loading = false,
                base = trip.baseCurrency,
                currency = trip.baseCurrency,
                members = members,
                payerId = trip.myMemberId,
                participants = members.map { it.id }.toSet(),
                spentDate = now.date,
                spentTime = now.time,
                timeZone = trip.timeZone,
            )
            mutableState.value = recompute(if (existing != null) fromExisting(base, existing, trip) else fromRoute(base))
            if (existing == null && mutableState.value.isForeign) applyDefaultRate(mutableState.value.currency)
        } catch (e: Exception) {
            e.errorCode()
            mutableState.value = ExpenseFormUiState(loading = false, unavailable = true)
        }
    }

    /** FR-EXP-08: only the creator, or the Owner once the creator is no longer an active member. */
    private fun canEdit(trip: Trip, expense: Expense?, active: List<Member>): Boolean =
        expense != null && (expense.createdBy == trip.myMemberId || (trip.isOwner && active.none { it.id == expense.createdBy }))

    private fun fromRoute(s: ExpenseFormUiState): ExpenseFormUiState {
        val currency = route.currency?.let(::CurrencyCode) ?: s.currency
        return s.copy(
            kind = if (route.transfer) ExpenseKind.TRANSFER else ExpenseKind.EXPENSE,
            title = route.title.orEmpty(),
            currency = currency,
            amountText = route.amount?.let { MoneyFormat.formatNumber(it, currency, locale) }.orEmpty(),
            category = route.category?.let(Category::fromKey) ?: Category.DEFAULT,
            receiverId = s.members.firstOrNull { it.id != s.payerId }?.id,
        )
    }

    private fun fromExisting(s: ExpenseFormUiState, e: Expense, trip: Trip): ExpenseFormUiState {
        val local = e.spentAt.toLocalDateTime(trip.timeZone)
        val mode = when {
            e.isSinglePerson && s.members.size > 1 -> SplitMode.ONE
            e.splitMethod == SplitMethod.EQUAL -> SplitMode.EQUAL
            else -> SplitMode.CUSTOM
        }
        return s.copy(
            isEdit = true,
            kind = e.kind,
            title = e.title,
            currency = e.amount.currency,
            amountText = MoneyFormat.formatNumber(e.amount.amount, e.amount.currency, locale),
            fxText = if (e.amount.currency != trip.baseCurrency) e.fxRate else "",
            category = e.category ?: Category.DEFAULT,
            spentDate = local.date,
            spentTime = local.time,
            payerId = e.payers.firstOrNull()?.memberId ?: s.payerId,
            receiverId = e.splits.firstOrNull()?.memberId,
            splitMode = mode,
            customMode = when (e.splitMethod) {
                SplitMethod.PERCENT -> CustomMode.PERCENT
                SplitMethod.SHARES -> CustomMode.SHARES
                else -> CustomMode.EXACT
            },
            participants = e.splits.map { it.memberId }.toSet(),
            onePersonId = e.splits.firstOrNull()?.memberId,
            customInputs = e.splits.associate { split ->
                split.memberId to (split.inputValue ?: MoneyFormat.formatNumber(split.amount, e.amount.currency, locale))
            },
            note = e.note.orEmpty(),
        )
    }

    fun onIntent(intent: ExpenseFormIntent) {
        val isEdit = intent !is ExpenseFormIntent.Save && intent !is ExpenseFormIntent.Close &&
            intent !is ExpenseFormIntent.KeepEditing && intent !is ExpenseFormIntent.Discard &&
            intent !is ExpenseFormIntent.FxEditEnded
        if (isEdit) mutableState.update { it.copy(dirty = true) }
        when (intent) {
            is ExpenseFormIntent.SetKind -> edit { it.copy(kind = intent.kind) }
            is ExpenseFormIntent.SetTitle -> edit { it.copy(title = intent.text, titleTouched = true) }
            is ExpenseFormIntent.SetAmount -> edit { it.copy(amountText = intent.text) }
            is ExpenseFormIntent.SelectCurrency -> {
                fxBeforeEdit = null
                edit { it.copy(currency = intent.currency, fxText = "", fxSource = FxSource.MANUAL, fxReferenceDate = null) }
                applyDefaultRate(intent.currency)
            }
            is ExpenseFormIntent.SetFx -> {
                if (fxBeforeEdit == null) fxBeforeEdit = mutableState.value
                edit { it.copy(fxText = intent.text, fxSource = FxSource.MANUAL, fxReferenceDate = null) }
            }
            ExpenseFormIntent.FxEditEnded -> {
                val before = fxBeforeEdit?.takeIf { isValidRate(it.fxText) }
                fxBeforeEdit = null
                if (before != null && !isValidRate(mutableState.value.fxText)) {
                    edit { it.copy(fxText = before.fxText, fxSource = before.fxSource, fxReferenceDate = before.fxReferenceDate) }
                }
            }
            is ExpenseFormIntent.SelectCategory -> edit { it.copy(category = intent.category) }
            is ExpenseFormIntent.SetDate -> edit { it.copy(spentDate = intent.date) }
            is ExpenseFormIntent.SetTime -> edit { it.copy(spentTime = intent.time) }
            is ExpenseFormIntent.SelectPayer -> edit { it.copy(payerId = intent.memberId) }
            is ExpenseFormIntent.SelectReceiver -> edit { it.copy(receiverId = intent.memberId) }
            is ExpenseFormIntent.SetSplitMode -> edit {
                it.copy(splitMode = intent.mode, onePersonId = it.onePersonId ?: it.payerId)
            }
            is ExpenseFormIntent.SetCustomMode -> edit { it.copy(customMode = intent.mode, customInputs = emptyMap()) }
            is ExpenseFormIntent.ToggleParticipant -> edit {
                it.copy(participants = if (intent.memberId in it.participants) it.participants - intent.memberId else it.participants + intent.memberId)
            }
            is ExpenseFormIntent.SelectOnePerson -> edit { it.copy(onePersonId = intent.memberId) }
            is ExpenseFormIntent.SetCustomInput -> edit { it.copy(customInputs = it.customInputs + (intent.memberId to intent.text)) }
            is ExpenseFormIntent.SetNote -> edit { it.copy(note = intent.text) }
            ExpenseFormIntent.Save -> save()
            ExpenseFormIntent.Close -> {
                val s = mutableState.value
                if (s.dirty && !s.unavailable) mutableState.update { it.copy(showDiscard = true) } else viewModelScope.launch { effects.send(ExpenseFormUiEffect.Closed) }
            }
            ExpenseFormIntent.KeepEditing -> mutableState.update { it.copy(showDiscard = false) }
            ExpenseFormIntent.Discard -> {
                mutableState.update { it.copy(showDiscard = false) }
                viewModelScope.launch { effects.send(ExpenseFormUiEffect.Closed) }
            }
        }
    }

    private fun isValidRate(text: String): Boolean = (Decimal.parse(text)?.unscaled ?: 0L) > 0L

    private fun edit(change: (ExpenseFormUiState) -> ExpenseFormUiState) = mutableState.update { recompute(change(it)) }

    private fun recompute(s: ExpenseFormUiState): ExpenseFormUiState {
        val amount = MoneyFormat.parse(s.amountText, s.currency, locale) ?: 0L
        val withAmount = s.copy(amountMinor = amount)
        val draft = drafts.build(withAmount, existing)
        return withAmount.copy(
            preview = draft?.let { deps.previewSplit(it, s.base) },
            remain = drafts.remain(withAmount),
        )
    }

    /** FR-EXP-06: trip rate first, then the daily reference; otherwise the user must type one. */
    private fun applyDefaultRate(currency: CurrencyCode) {
        val trip = trip ?: return
        if (currency == trip.baseCurrency) return
        viewModelScope.launch {
            try {
                val tripRate = deps.tripRepository.observeFxRates(tripId).first().firstOrNull { it.currency == currency }
                if (tripRate != null) {
                    edit { it.copy(fxText = tripRate.rate, fxSource = FxSource.TRIP) }
                    return@launch
                }
                deps.tripRepository.getFxReference(currency, trip.baseCurrency)?.let { ref ->
                    edit { it.copy(fxText = ref.rate, fxSource = FxSource.REFERENCE, fxReferenceDate = ref.asOf) }
                }
            } catch (e: Exception) {
                e.errorCode() // No reference offline: the rate stays empty and required.
            }
        }
    }

    private fun save() {
        val s = mutableState.value
        val trip = trip ?: return
        if (!s.canSave) return
        val draft = drafts.build(s, existing) ?: return
        viewModelScope.launch {
            mutableState.update { it.copy(saving = true) }
            try {
                deps.saveExpense(trip.id, trip.baseCurrency, draft, trip.myMemberId, existing)
                effects.send(ExpenseFormUiEffect.Saved)
            } catch (e: Exception) {
                e.errorCode()
                effects.send(ExpenseFormUiEffect.ShowError(UiText(R.string.err_local_write_failed)))
            } finally {
                mutableState.update { it.copy(saving = false) }
            }
        }
    }
}
