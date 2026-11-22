package com.capybanana.tripbunch.feature.expense.common

import android.content.Context
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.theme.labelRes
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.settlement.domain.CsvLabels

/** Localised `csv_*` labels for [com.capybanana.tripbunch.settlement.domain.BuildExpenseCsvUseCase]. */
internal fun Context.csvLabels(base: CurrencyCode) = CsvLabels(
    date = getString(R.string.csv_col_date),
    item = getString(R.string.csv_col_item),
    category = getString(R.string.csv_col_category),
    kind = getString(R.string.csv_col_kind),
    originalAmount = getString(R.string.csv_col_original_amount),
    originalCurrency = getString(R.string.csv_col_original_currency),
    fx = getString(R.string.csv_col_fx),
    amountBase = getString(R.string.csv_col_amount_base, base.code),
    paid = { name -> getString(R.string.csv_col_paid, name) },
    share = { name -> getString(R.string.csv_col_share, name) },
    total = getString(R.string.csv_row_total),
    settled = getString(R.string.csv_row_settled),
    remaining = getString(R.string.csv_row_remaining),
    categoryName = { getString(it.labelRes()) },
    kindName = { kind ->
        getString(if (kind == ExpenseKind.TRANSFER) R.string.ext_kind_transfer else R.string.exf_kind_expense)
    },
)
