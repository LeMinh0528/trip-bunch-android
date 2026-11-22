package com.capybanana.tripbunch.feature.expense.common

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.money.Currencies
import com.capybanana.tripbunch.core.money.Decimal
import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import java.util.Locale

/** "25400" in a VND trip → "25.400đ"; rates finer than the base exponent keep their raw digits + code. */
internal fun formatRate(rate: String, base: CurrencyCode, locale: Locale): String {
    val decimal = Decimal.parse(rate) ?: return rate
    val exponent = Currencies.exponent(base)
    return if (decimal.scale <= exponent) MoneyFormat.format(Money(decimal.rescale(exponent), base), locale) else "$rate ${base.code}"
}
