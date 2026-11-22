package com.capybanana.tripbunch.feature.expense.common

import android.content.Context
import androidx.annotation.StringRes
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

/** Text chosen by a ViewModel, resolved in the UI (ViewModels never touch resources). Money args are formatted here. */
internal data class UiText(@StringRes val id: Int, val args: List<Any> = emptyList()) {
    fun resolve(context: Context, locale: Locale): String =
        context.getString(id, *args.map { if (it is Money) MoneyFormat.format(it, locale) else it }.toTypedArray())
}

/** E3 sentence: "{what}. Kiểm tra mạng rồi thử lại." etc. (error-states.md). */
internal fun e3Message(context: Context, locale: Locale, what: UiText, code: ErrorCode): String {
    val template = when (code) {
        ErrorCode.NETWORK -> R.string.err_e3_network
        ErrorCode.RATE_LIMITED -> R.string.err_e3_rate_limited
        else -> R.string.err_e3_server
    }
    return context.getString(template, what.resolve(context, locale))
}

/** Maps any failure to an [ErrorCode]; rethrows cancellation (CODING_RULES §5.2). */
internal fun Throwable.errorCode(): ErrorCode = when (this) {
    is CancellationException -> throw this
    is AppException -> code
    else -> ErrorCode.SERVER
}

@StringRes
internal fun RejectReason.labelRes(): Int = when (this) {
    RejectReason.TRIP_LOCKED -> R.string.err_reject_reason_trip_locked
    RejectReason.ARCHIVED -> R.string.err_reject_reason_archived
    RejectReason.FORBIDDEN -> R.string.err_reject_reason_forbidden
    RejectReason.VALIDATION -> R.string.err_reject_reason_validation
    RejectReason.NOT_MEMBER -> R.string.err_reject_reason_not_member
}

/** Typographic separator between inline facts ("Đồ ăn · Minh trả"); punctuation, not copy. */
internal const val SEP = " · "

/** Direction arrow between two people ("Lan → Minh"); punctuation, not copy. */
internal const val ARROW = " → "
