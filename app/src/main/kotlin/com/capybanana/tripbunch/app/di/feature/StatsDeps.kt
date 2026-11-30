package com.capybanana.tripbunch.app.di.feature

import com.capybanana.tripbunch.app.di.AppData
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.expense.data.expenseRepository
import com.capybanana.tripbunch.feature.stats.navigation.StatsDeps
import com.capybanana.tripbunch.user.data.userRepository
import kotlinx.coroutines.flow.map

/** StatsDeps for :feature:stats:ui, built from the shared [AppData]. */
internal fun statsDeps(data: AppData): StatsDeps = with(data) {
    StatsDeps(
        expenseRepository = expenseRepository,
        connectivity = connectivity,
        clock = clock,
        defaultCurrency = userRepository.observeCurrentUser().map { it?.defaultCurrency ?: CurrencyCode.VND },
    )
}
