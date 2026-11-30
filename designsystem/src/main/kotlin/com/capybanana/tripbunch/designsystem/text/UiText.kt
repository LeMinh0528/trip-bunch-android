package com.capybanana.tripbunch.designsystem.text

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.MoneyFormat
import com.capybanana.tripbunch.designsystem.format.appLocale
import java.util.Locale

/**
 * Text chosen by a ViewModel, resolved in the UI (ViewModels never touch resources).
 * [Money] args are formatted with the app locale; [UiText] args resolve recursively (E3 "{what}. …").
 */
data class UiText(@StringRes val id: Int, val args: List<Any> = emptyList()) {
    fun resolve(context: Context, locale: Locale): String =
        context.getString(id, *args.map { arg ->
            when (arg) {
                is Money -> MoneyFormat.format(arg, locale)
                is UiText -> arg.resolve(context, locale)
                else -> arg
            }
        }.toTypedArray())

    /** In composition: current context + app locale. */
    @Composable
    @ReadOnlyComposable
    fun resolve(): String = resolve(LocalContext.current, appLocale())
}

/** E3 template by failure cause: "{what}. Kiểm tra mạng rồi thử lại." etc. (error-states.md). */
@StringRes
fun ErrorCode.e3Res(): Int = when (this) {
    ErrorCode.NETWORK -> R.string.err_e3_network
    ErrorCode.RATE_LIMITED -> R.string.err_e3_rate_limited
    else -> R.string.err_e3_server
}

/** [what] wrapped in its E3 sentence for [code]. */
fun e3(what: UiText, code: ErrorCode): UiText = UiText(code.e3Res(), listOf(what))
