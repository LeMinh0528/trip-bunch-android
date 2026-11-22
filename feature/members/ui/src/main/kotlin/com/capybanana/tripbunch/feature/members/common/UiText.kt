package com.capybanana.tripbunch.feature.members.common

import android.content.Context
import androidx.annotation.StringRes
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.designsystem.R

/** String resource + args resolved by the UI; args may themselves be [UiText] (E3 "{what}. …"). */
internal data class UiText(@StringRes val id: Int, val args: List<Any> = emptyList()) {
    fun resolve(context: Context): String =
        context.getString(id, *args.map { if (it is UiText) it.resolve(context) else it }.toTypedArray())
}

internal fun text(@StringRes id: Int, vararg args: Any) = UiText(id, args.toList())

/** E3 wording by failure cause (network / rate limit / server). */
internal fun e3(what: UiText, error: AppException): UiText = when (error.code) {
    ErrorCode.NETWORK -> text(R.string.err_e3_network, what)
    ErrorCode.RATE_LIMITED -> text(R.string.err_e3_rate_limited, what)
    else -> text(R.string.err_e3_server, what)
}

/** Unknown failures are treated as server errors; cancellation is never swallowed. */
internal fun Throwable.asAppException(): AppException = when (this) {
    is kotlin.coroutines.cancellation.CancellationException -> throw this
    is AppException -> this
    else -> AppException(ErrorCode.SERVER)
}
