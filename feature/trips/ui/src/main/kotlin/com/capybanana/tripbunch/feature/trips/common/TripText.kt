package com.capybanana.tripbunch.feature.trips.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.designsystem.component.StatusChipTone
import com.capybanana.tripbunch.designsystem.text.UiText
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

/** Colour of the trip status chip (tokens `component.statusChip`). */
internal fun TripStatusLabel.chipTone(): StatusChipTone = when (this) {
    TripStatusLabel.UPCOMING -> StatusChipTone.Upcoming
    TripStatusLabel.ONGOING -> StatusChipTone.Ongoing
    TripStatusLabel.SETTLING -> StatusChipTone.Settling
    TripStatusLabel.ENDED, TripStatusLabel.SETTLED, TripStatusLabel.ARCHIVED -> StatusChipTone.Ended
}

@StringRes
internal fun MemberRole.labelRes(): Int = when (this) {
    MemberRole.OWNER -> R.string.mem_role_owner
    MemberRole.PARTICIPANT -> R.string.mem_role_participant
}

/**
 * Body of the 409 INVALID_TRANSITION E4: "{actor} đã {change} ngay trước bạn…" when the server names who
 * (InvalidTransitionDetails), else the generic line. [before] = the status this device showed, to tell a reopen
 * (back to ongoing / settling) from a start / end.
 */
internal fun AppException.tripChangedText(before: TripStatus?): UiText {
    val generic = UiText(R.string.err_trip_changed_unknown)
    val actor = details["actor_display_name"]?.takeIf { it.isNotBlank() } ?: return generic
    val change = when (details["to_status"]) {
        "ongoing" -> if (before == TripStatus.SETTLING) R.string.err_trip_change_reopened else R.string.err_trip_change_started
        "settling" -> if (before == TripStatus.SETTLED) R.string.err_trip_change_reopened else R.string.err_trip_change_ended
        "settled" -> R.string.err_trip_change_ended
        "archived" -> R.string.err_trip_change_archived
        "unarchived" -> R.string.err_trip_change_unarchived
        else -> return generic
    }
    return UiText(R.string.err_trip_changed_by, listOf(actor, UiText(change)))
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

internal fun Context.shareText(text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
