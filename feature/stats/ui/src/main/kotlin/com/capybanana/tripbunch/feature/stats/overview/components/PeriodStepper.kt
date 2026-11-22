package com.capybanana.tripbunch.feature.stats.overview.components

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.BandIconButton
import com.capybanana.tripbunch.designsystem.component.BrandBand
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.expense.domain.model.StatsPeriod
import kotlinx.datetime.LocalDate

/** "‹ Tháng 11/2026 ›" inside the band; tapping the label jumps back to the current period. */
@Composable
internal fun PeriodStepper(
    label: String,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onLabelClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BandIconButton(TripIcons.ChevronLeft, stringResource(R.string.spo_prev_period), onPrevious)
        Text(
            text = label,
            style = TripTheme.typography.bodyStrong.copy(fontFeatureSettings = "tnum"),
            color = TripTheme.colors.onPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).clickable(role = Role.Button, onClick = onLabelClick),
        )
        BandIconButton(TripIcons.ChevronRight, stringResource(R.string.spo_next_period), onNext, enabled = canGoNext)
    }
}

/** "09/11–15/11/2026" · "Tháng 11/2026" · "Năm 2026" in the app language. Non-composable: also used for snackbars. */
internal fun periodLabel(context: Context, period: StatsPeriod, start: LocalDate, end: LocalDate): String {
    val locale = context.resources.configuration.locales[0]
    return when (period) {
        StatsPeriod.WEEK -> context.getString(R.string.spo_range_week, TripDateFormat.dayMonth(start, locale), TripDateFormat.fullDate(end, locale))
        StatsPeriod.MONTH -> context.getString(R.string.spo_range_month, start.monthNumber, start.year)
        StatsPeriod.YEAR -> context.getString(R.string.spo_range_year, start.year)
    }
}

@TripPreviews
@Composable
private fun PeriodStepperPreview() = TripPreview {
    BrandBand {
        PeriodStepper("Tháng 11/2026", canGoNext = false, onPrevious = {}, onNext = {}, onLabelClick = {})
    }
}
