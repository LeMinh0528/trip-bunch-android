package com.capybanana.tripbunch.feature.trips.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.TripDateFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripStatusLabel
import kotlinx.datetime.LocalDate

@StringRes
internal fun TripStatusLabel.labelRes(): Int = when (this) {
    TripStatusLabel.UPCOMING -> R.string.trd_status_planning
    TripStatusLabel.ONGOING -> R.string.trd_status_ongoing
    // "Đã kết thúc" (past by date, not settled yet) reuses the list section label.
    TripStatusLabel.ENDED -> R.string.trl_section_past
    TripStatusLabel.SETTLING -> R.string.trd_status_settling
    TripStatusLabel.SETTLED -> R.string.trd_status_settled
    TripStatusLabel.ARCHIVED -> R.string.trd_status_archived
}

@StringRes
internal fun MemberRole.labelRes(): Int = when (this) {
    MemberRole.OWNER -> R.string.mem_role_owner
    MemberRole.PARTICIPANT -> R.string.mem_role_participant
}

/** "12/12 – 14/12", "10/03/2025 – 13/03/2025" when an end is outside this year (FR-17), or "Chưa có ngày". */
@Composable
@ReadOnlyComposable
internal fun Trip.dateText(today: LocalDate): String {
    val start = startDate ?: return stringResource(R.string.trl_no_date)
    return TripDateFormat.range(start, endDate, appLocale(), today.year)
}

/** First detail line of a trip card: dates · destination. */
@Composable
@ReadOnlyComposable
internal fun Trip.dateDestinationLine(today: LocalDate): String =
    listOfNotNull(dateText(today), destinationName?.takeIf { it.isNotBlank() }).joinToString(" · ")

/**
 * E3 message parts: "{what}. Kiểm tra mạng rồi thử lại." The screen formats it, since the ViewModel has no Context.
 */
internal data class ErrorMessage(@StringRes val what: Int, val args: List<Any> = emptyList(), val code: ErrorCode)

@StringRes
internal fun ErrorCode.e3Res(): Int = when (this) {
    ErrorCode.NETWORK -> R.string.err_e3_network
    ErrorCode.RATE_LIMITED -> R.string.err_e3_rate_limited
    else -> R.string.err_e3_server
}

internal fun ErrorMessage.resolve(context: Context): String =
    context.getString(code.e3Res(), context.getString(what, *args.toTypedArray()))

internal fun Context.shareText(text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
