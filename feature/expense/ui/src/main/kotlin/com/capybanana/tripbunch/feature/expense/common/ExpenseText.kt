package com.capybanana.tripbunch.feature.expense.common

import androidx.annotation.StringRes
import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.designsystem.R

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
