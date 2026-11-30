package com.capybanana.tripbunch.feature.expense.form

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AmountField
import com.capybanana.tripbunch.designsystem.component.CategoryField
import com.capybanana.tripbunch.designsystem.component.CategoryPickerSheet
import com.capybanana.tripbunch.designsystem.component.CurrencyPickerSheet
import com.capybanana.tripbunch.designsystem.component.DiscardDialog
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.ErrorText
import com.capybanana.tripbunch.designsystem.component.FooterBar
import com.capybanana.tripbunch.designsystem.component.HelpText
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.SegmentedControl
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TopBarNavigation
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripScaffold
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.form.components.FxRow
import com.capybanana.tripbunch.feature.expense.form.components.MemberPickerSheet
import com.capybanana.tripbunch.feature.expense.form.components.SpentAtPicker
import com.capybanana.tripbunch.feature.expense.form.components.SplitSection
import com.capybanana.tripbunch.feature.expense.form.components.WhenWhoSection
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseFormDestination
import kotlinx.datetime.LocalTime

@Composable
internal fun ExpenseFormRoute(destination: ExpenseFormDestination, deps: ExpenseDeps, onClose: () -> Unit) {
    val locale = appLocale()
    val viewModel = viewModel {
        ExpenseFormViewModel(
            destination, deps.observeTripMembers, deps.expenseRepository, deps.previewSplit, deps.saveExpense,
            deps.resolveDefaultFxRate, deps.clock,
        )
    }
    LaunchedEffect(locale) { viewModel.onIntent(ExpenseFormIntent.LocaleChanged(locale)) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val retry = stringResource(R.string.action_retry)
    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                ExpenseFormUiEffect.Saved, ExpenseFormUiEffect.Closed -> onClose()
                is ExpenseFormUiEffect.ShowError ->
                    if (snackbar.showActionMessage(effect.text.resolve(context, locale), retry)) viewModel.onIntent(ExpenseFormIntent.Save)
            }
        }
    }
    ExpenseFormScreen(state, snackbar, viewModel::onIntent)
}

/** Full-screen form: closes with X / Back only, never by swipe (CODING_RULES §7.3). Saves offline. */
@Composable
internal fun ExpenseFormScreen(state: ExpenseFormUiState, snackbar: SnackbarHostState, onIntent: (ExpenseFormIntent) -> Unit) {
    var currencySheet by rememberSaveable { mutableStateOf(false) }
    var categorySheet by rememberSaveable { mutableStateOf(false) }
    var dateDialog by rememberSaveable { mutableStateOf(false) }
    var payerSheet by rememberSaveable { mutableStateOf(false) }
    var receiverSheet by rememberSaveable { mutableStateOf(false) }
    BackHandler { onIntent(ExpenseFormIntent.Close) }

    TripScaffold(
        topBar = {
            TripTopBar(
                title = stringResource(if (state.isEdit) R.string.exf_title_edit else R.string.exf_title_add),
                navigation = TopBarNavigation.Close,
                onNavigate = { onIntent(ExpenseFormIntent.Close) },
            )
        },
        bottomBar = {
            if (!state.loading && !state.unavailable) {
                FooterBar {
                    TripButton(
                        text = stringResource(R.string.exf_save),
                        onClick = { onIntent(ExpenseFormIntent.Save) },
                        enabled = state.canSave,
                        loading = state.saving,
                        size = TripButtonSize.Medium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        snackbarHost = { TripSnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.loading -> LoadingState(Modifier.padding(padding))
            state.unavailable -> ErrorState(
                title = stringResource(R.string.exf_err_unavailable_title),
                body = stringResource(R.string.exf_err_unavailable_body),
                modifier = Modifier.padding(padding),
                secondaryAction = StateAction(stringResource(R.string.action_back), { onIntent(ExpenseFormIntent.Close) }),
            )
            else -> FormBody(
                state = state,
                onIntent = onIntent,
                onCurrency = { currencySheet = true },
                onCategory = { categorySheet = true },
                onDate = { dateDialog = true },
                onPayer = { payerSheet = true },
                onReceiver = { receiverSheet = true },
                modifier = Modifier.padding(padding),
            )
        }
    }

    if (currencySheet) {
        CurrencyPickerSheet(selected = state.currency, onSelect = {
            currencySheet = false
            onIntent(ExpenseFormIntent.SelectCurrency(it))
        }, frequent = state.frequentCurrencies, onDismiss = { currencySheet = false })
    }
    if (categorySheet) {
        CategoryPickerSheet(selected = state.category, onSelect = { picked ->
            categorySheet = false
            picked?.let { onIntent(ExpenseFormIntent.SelectCategory(it)) }
        }, onDismiss = { categorySheet = false })
    }
    val date = state.spentDate
    val time = state.spentTime
    if (dateDialog && date != null && time != null) {
        SpentAtPicker(date, time, { onIntent(ExpenseFormIntent.SetDate(it)) }, { onIntent(ExpenseFormIntent.SetTime(it)) }, { dateDialog = false })
    }
    if (payerSheet) {
        val title = stringResource(if (state.isTransfer) R.string.exf_transfer_from else R.string.exf_payers)
        MemberPickerSheet(title, state.members, state.payerId, onSelect = {
            payerSheet = false
            onIntent(ExpenseFormIntent.SelectPayer(it))
        }, onDismiss = { payerSheet = false })
    }
    if (receiverSheet) {
        MemberPickerSheet(stringResource(R.string.exf_transfer_to), state.members, state.receiverId, onSelect = {
            receiverSheet = false
            onIntent(ExpenseFormIntent.SelectReceiver(it))
        }, onDismiss = { receiverSheet = false })
    }
    if (state.showDiscard) {
        DiscardDialog(
            title = stringResource(if (state.isEdit) R.string.form_discard_title_edit else R.string.exf_discard_title),
            onKeepEditing = { onIntent(ExpenseFormIntent.KeepEditing) },
            onDiscard = { onIntent(ExpenseFormIntent.Discard) },
        )
    }
}

@Composable
private fun FormBody(
    state: ExpenseFormUiState,
    onIntent: (ExpenseFormIntent) -> Unit,
    onCurrency: () -> Unit,
    onCategory: () -> Unit,
    onDate: () -> Unit,
    onPayer: () -> Unit,
    onReceiver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        SegmentedControl(
            options = listOf(stringResource(R.string.exf_kind_expense), stringResource(R.string.exf_kind_transfer)),
            selectedIndex = if (state.isTransfer) 1 else 0,
            onSelect = { onIntent(ExpenseFormIntent.SetKind(if (it == 1) ExpenseKind.TRANSFER else ExpenseKind.EXPENSE)) },
            enabled = !state.isEdit,
        )
        if (state.isTransfer) HelpText(stringResource(R.string.exf_kind_transfer_hint))
        TripTextField(
            value = state.title,
            onValueChange = { onIntent(ExpenseFormIntent.SetTitle(it)) },
            label = stringResource(R.string.exf_field_title),
            error = if (state.titleError) stringResource(R.string.exf_err_title) else null,
        )
        AmountField(
            text = state.amountText,
            onTextChange = { onIntent(ExpenseFormIntent.SetAmount(it)) },
            currency = state.currency,
            onCurrencyClick = onCurrency,
            label = stringResource(R.string.exf_field_amount),
            error = if (state.amountError) stringResource(R.string.exf_err_amount) else null,
        )
        if (state.isForeign) FxRow(state, { onIntent(ExpenseFormIntent.SetFx(it)) }, { onIntent(ExpenseFormIntent.FxEditEnded) })
        if (!state.isTransfer) {
            CategoryField(
                selected = state.category,
                onSelect = { onIntent(ExpenseFormIntent.SelectCategory(it)) },
                onSeeAll = onCategory,
                label = stringResource(R.string.flt_category),
            )
        }
        WhenWhoSection(state, onDate, onPayer, onReceiver)
        if (state.samePersonError) ErrorText(stringResource(R.string.exf_err_same_person))
        if (!state.isTransfer) SplitSection(state, onIntent)
        TripTextField(
            value = state.note,
            onValueChange = { onIntent(ExpenseFormIntent.SetNote(it)) },
            placeholder = stringResource(R.string.exf_note),
            singleLine = false,
            minLines = 2,
        )
    }
}

@TripPreviews
@Composable
private fun ExpenseFormEqualPreview() = TripPreview {
    ExpenseFormScreen(
        ExpenseFormUiState(
            loading = false, title = "Ăn tối hải sản", amountText = "800.000", amountMinor = 800_000,
            members = PreviewData.members, payerId = PreviewData.minh.id, participants = PreviewData.members.map { it.id }.toSet(),
            spentDate = PreviewData.today, spentTime = LocalTime(19, 30),
        ),
        SnackbarHostState(),
    ) {}
}

@TripPreviews
@Composable
private fun ExpenseFormTransferUsdPreview() = TripPreview {
    ExpenseFormScreen(
        ExpenseFormUiState(
            loading = false, kind = ExpenseKind.TRANSFER, title = "Góp quỹ", amountText = "25.00", amountMinor = 2_500,
            currency = CurrencyCode.USD, fxText = "", members = PreviewData.members,
            payerId = PreviewData.lan.id, receiverId = PreviewData.minh.id,
            spentDate = PreviewData.today, spentTime = LocalTime(8, 0),
        ),
        SnackbarHostState(),
    ) {}
}

@TripPreviews
@Composable
private fun ExpenseFormUnavailablePreview() = TripPreview {
    ExpenseFormScreen(ExpenseFormUiState(loading = false, unavailable = true), SnackbarHostState()) {}
}
