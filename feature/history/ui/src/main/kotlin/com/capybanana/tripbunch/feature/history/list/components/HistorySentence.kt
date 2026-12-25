package com.capybanana.tripbunch.feature.history.list.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.history.domain.model.HistoryEntry
import com.capybanana.tripbunch.history.domain.model.HistoryType

/** Display name of the actor: "Hệ thống" for system events (FR-HIS-06). */
@Composable
@ReadOnlyComposable
internal fun HistoryEntry.actorName(): String =
    if (actor.isSystem) stringResource(R.string.his_actor_system) else actor.displayName

/**
 * Sentence for one entry, or for a group of [count] entries of the same type (FR-HIS-08), built on the client
 * from type + fields in the viewer's language (BR-HIS-01).
 */
@Composable
@ReadOnlyComposable
internal fun HistoryEntry.sentence(count: Int = 1): String {
    val who = actorName()
    val place = title.orEmpty()
    val day = dayIndex?.toString().orEmpty()
    val amountText = amount?.format().orEmpty()
    val other = counterpartName.orEmpty()
    return when (type) {
        HistoryType.EXPENSE_CREATED -> stringResource(R.string.his_expense_created, who, place, amountText)
        HistoryType.EXPENSE_UPDATED -> stringResource(
            R.string.his_expense_updated, who, place,
            oldAmount?.format() ?: oldValue.orEmpty(), if (oldAmount != null) amountText else newValue.orEmpty(),
        )
        HistoryType.SETTLEMENT_PAID -> stringResource(R.string.his_settlement_paid, who, amountText, other)
        HistoryType.SETTLEMENT_UNPAID -> stringResource(R.string.his_settlement_unpaid, who, amountText, other)
        HistoryType.PLAN_CREATED -> stringResource(R.string.his_plan_created)
        HistoryType.PLAN_ALL_PAID -> stringResource(R.string.his_plan_all_paid)
        HistoryType.TRIP_STARTED -> stringResource(R.string.his_trip_started)
        HistoryType.TRIP_ENDED -> stringResource(R.string.his_trip_ended, who)
        HistoryType.TRIP_REOPENED -> stringResource(R.string.his_trip_reopened, who)
        HistoryType.TRIP_DATES_CHANGED -> stringResource(R.string.his_trip_dates_changed, who, oldValue.orEmpty(), newValue.orEmpty())
        HistoryType.MEMBER_JOINED -> stringResource(R.string.his_member_joined, who)
        HistoryType.MEMBER_APPROVED -> stringResource(R.string.his_member_approved, who, other)
        HistoryType.MEMBER_PLACEHOLDER_ADDED -> stringResource(R.string.his_member_placeholder_added, who, other)
        HistoryType.MEMBER_REMOVED -> stringResource(R.string.his_member_removed, who, other)
        HistoryType.MEMBER_OWNER_TRANSFERRED -> stringResource(R.string.his_member_owner_transferred, who, other)
        HistoryType.PLACE_CREATED ->
            if (count > 1) pluralStringResource(R.plurals.his_place_created_group, count, count, who) else stringResource(R.string.his_place_created, who, place, day)
        HistoryType.PLACE_DELETED -> stringResource(R.string.his_place_deleted, who, place, day)
        HistoryType.WISHLIST_ADDED -> stringResource(R.string.his_wishlist_added, who, place)
        HistoryType.WISHLIST_SCHEDULED ->
            if (count > 1) {
                pluralStringResource(R.plurals.his_wishlist_scheduled_group, count, count, who, day)
            } else {
                stringResource(R.string.his_wishlist_scheduled, who, place, day)
            }
        HistoryType.WISHLIST_UNSCHEDULED -> stringResource(R.string.his_wishlist_unscheduled, who, place, day)
        HistoryType.PREP_CREATED -> stringResource(R.string.his_prep_created, who, place)
        HistoryType.PREP_CLAIMED -> stringResource(R.string.his_prep_claimed, who, place)
        HistoryType.PREP_ASSIGNED -> stringResource(R.string.his_prep_assigned, who, place, other)
        HistoryType.PREP_UNASSIGNED -> stringResource(R.string.his_prep_unassigned, who, place)
        HistoryType.PREP_DONE -> stringResource(R.string.his_prep_done, who, place)
        HistoryType.PREP_UNDONE -> stringResource(R.string.his_prep_undone, who, place)
        HistoryType.PREP_DELETED -> stringResource(R.string.his_prep_deleted, who, place)
    }
}
