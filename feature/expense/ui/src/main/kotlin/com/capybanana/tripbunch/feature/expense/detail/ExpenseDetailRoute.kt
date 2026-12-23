package com.capybanana.tripbunch.feature.expense.detail

import com.capybanana.tripbunch.designsystem.component.TripMenuItem
import com.capybanana.tripbunch.designsystem.component.TripMenu
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.ConfirmDialog
import com.capybanana.tripbunch.designsystem.component.ErrorState
import com.capybanana.tripbunch.designsystem.component.LoadingState
import com.capybanana.tripbunch.designsystem.component.StateAction
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TripScaffold
import com.capybanana.tripbunch.designsystem.component.TripSnackbarHost
import com.capybanana.tripbunch.designsystem.component.TripTopBar
import com.capybanana.tripbunch.designsystem.component.showActionMessage
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.expense.common.PreviewData
import com.capybanana.tripbunch.feature.expense.common.SEP
import com.capybanana.tripbunch.feature.expense.detail.components.DetailHeader
import com.capybanana.tripbunch.feature.expense.detail.components.RevisionsBlock
import com.capybanana.tripbunch.feature.expense.detail.components.SharesSections
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDetailDestination
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.TripId

@Composable
internal fun ExpenseDetailRoute(destination: ExpenseDetailDestination, deps: ExpenseDeps, onBack: () -> Unit, onEdit: () -> Unit) {
    val viewModel = viewModel {
        ExpenseDetailViewModel(
            TripId(destination.tripId), ExpenseId(destination.expenseId), deps.expenseRepository, deps.observeTripMembers,
            deps.deleteExpense, deps.connectivity,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val locale = appLocale()
    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                ExpenseDetailUiEffect.Deleted -> onBack()
                is ExpenseDetailUiEffect.ShowError -> snackbar.showActionMessage(effect.text.resolve(context, locale))
            }
        }
    }
    ExpenseDetailScreen(state, snackbar) { intent ->
        when (intent) {
            ExpenseDetailIntent.Back -> onBack()
            ExpenseDetailIntent.Edit -> onEdit()
            else -> viewModel.onIntent(intent)
        }
    }
}

/** SCR-012: read-only detail; edit / delete only for the creator while expenses are open. */
@Composable
internal fun ExpenseDetailScreen(state: ExpenseDetailUiState, snackbar: SnackbarHostState, onIntent: (ExpenseDetailIntent) -> Unit) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val expense = state.expense
    TripScaffold(
        topBar = {
            TripTopBar(
                title = expense?.title.orEmpty(),
                onNavigate = { onIntent(ExpenseDetailIntent.Back) },
                actions = {
                    if (state.canEdit && !state.deleted) {
                        TopBarIconButton(TripIcons.Edit, stringResource(R.string.exd_edit), { onIntent(ExpenseDetailIntent.Edit) })
                        // Delete sits in ⋯ (wireframe 05 SCR-012: pencil + ⋯ Xoá).
                        var menuOpen by remember { mutableStateOf(false) }
                        Box {
                            TopBarIconButton(TripIcons.More, stringResource(R.string.ds_more_actions), { menuOpen = true }, enabled = !state.deleting)
                            TripMenu(expanded = menuOpen, onDismiss = { menuOpen = false }) {
                                TripMenuItem(TripIcons.Delete, stringResource(R.string.exd_delete), {
                                    menuOpen = false
                                    confirmDelete = true
                                }, danger = true)
                            }
                        }
                    }
                },
            )
        },
        snackbarHost = { TripSnackbarHost(snackbar) },
    ) { padding ->
        val trip = state.trip
        when {
            state.loading -> LoadingState(Modifier.padding(padding))
            state.deleted || expense == null || trip == null -> ErrorState(
                title = stringResource(R.string.exd_err_deleted),
                body = stringResource(R.string.exd_err_deleted_body),
                illustration = R.drawable.illo_empty_expenses,
                modifier = Modifier.padding(padding),
                secondaryAction = StateAction(stringResource(R.string.action_back), { onIntent(ExpenseDetailIntent.Back) }),
            )
            else -> Column(
                Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(TripTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
            ) {
                DetailHeader(expense, trip.timeZone)
                SharesSections(state, expense)
                val meta = listOfNotNull(
                    stringResource(R.string.exd_created_by, state.nameOf(expense.createdBy)),
                    expense.note?.let { stringResource(R.string.exd_note_line, it) },
                ).joinToString(SEP)
                Text(meta, style = TripTheme.typography.bodySmall, color = TripTheme.colors.onSurfaceVariant)
                RevisionsBlock(state.revisions, trip.timeZone) { onIntent(ExpenseDetailIntent.RetryRevisions) }
            }
        }
    }
    if (confirmDelete && expense != null) {
        ConfirmDialog(
            title = stringResource(R.string.exd_delete_confirm),
            text = expense.title,
            confirmText = stringResource(R.string.exd_delete),
            destructive = true,
            icon = TripIcons.Delete,
            onConfirm = {
                confirmDelete = false
                onIntent(ExpenseDetailIntent.Delete)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@TripPreviews
@Composable
private fun ExpenseDetailUsdPreview() = TripPreview {
    ExpenseDetailScreen(
        ExpenseDetailUiState(
            loading = false, expense = PreviewData.coffeeUsd, trip = PreviewData.trip(), members = PreviewData.members,
            revisions = RevisionsState.Offline,
        ),
        SnackbarHostState(),
    ) {}
}

@TripPreviews
@Composable
private fun ExpenseDetailOwnPreview() = TripPreview {
    ExpenseDetailScreen(
        ExpenseDetailUiState(
            loading = false, expense = PreviewData.dinner, trip = PreviewData.trip(), members = PreviewData.members,
            revisions = RevisionsState.Loaded(emptyList()), canEdit = true,
        ),
        SnackbarHostState(),
    ) {}
}

@TripPreviews
@Composable
private fun ExpenseDetailDeletedPreview() = TripPreview {
    ExpenseDetailScreen(ExpenseDetailUiState(loading = false, deleted = true), SnackbarHostState()) {}
}
