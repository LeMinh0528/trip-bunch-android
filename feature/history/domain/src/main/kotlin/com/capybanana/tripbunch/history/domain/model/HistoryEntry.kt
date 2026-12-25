package com.capybanana.tripbunch.history.domain.model

import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripId
import kotlinx.datetime.Instant

enum class HistoryCategory { EXPENSE, SETTLEMENT, TRIP, MEMBER, ITINERARY, WISHLIST, PREP }

/** One `his_*` sentence per type (localization keys); the UI turns type + fields into text in the viewer's locale. */
enum class HistoryType(val category: HistoryCategory) {
    EXPENSE_CREATED(HistoryCategory.EXPENSE),
    EXPENSE_UPDATED(HistoryCategory.EXPENSE),
    SETTLEMENT_PAID(HistoryCategory.SETTLEMENT),
    SETTLEMENT_UNPAID(HistoryCategory.SETTLEMENT),
    PLAN_CREATED(HistoryCategory.SETTLEMENT),
    PLAN_ALL_PAID(HistoryCategory.SETTLEMENT),
    TRIP_STARTED(HistoryCategory.TRIP),
    TRIP_ENDED(HistoryCategory.TRIP),
    TRIP_REOPENED(HistoryCategory.TRIP),
    TRIP_DATES_CHANGED(HistoryCategory.TRIP),
    MEMBER_JOINED(HistoryCategory.MEMBER),
    MEMBER_APPROVED(HistoryCategory.MEMBER),
    MEMBER_PLACEHOLDER_ADDED(HistoryCategory.MEMBER),
    MEMBER_REMOVED(HistoryCategory.MEMBER),
    MEMBER_OWNER_TRANSFERRED(HistoryCategory.MEMBER),
    PLACE_CREATED(HistoryCategory.ITINERARY),
    PLACE_DELETED(HistoryCategory.ITINERARY),
    WISHLIST_ADDED(HistoryCategory.WISHLIST),
    WISHLIST_SCHEDULED(HistoryCategory.WISHLIST),
    WISHLIST_UNSCHEDULED(HistoryCategory.WISHLIST),
    PREP_CREATED(HistoryCategory.PREP),
    PREP_CLAIMED(HistoryCategory.PREP),
    PREP_ASSIGNED(HistoryCategory.PREP),
    PREP_UNASSIGNED(HistoryCategory.PREP),
    PREP_DONE(HistoryCategory.PREP),
    PREP_UNDONE(HistoryCategory.PREP),
    PREP_DELETED(HistoryCategory.PREP),
}

/** System events have no actor ("Hệ thống"). Names are resolved by the server, incl. "Người dùng đã xoá". */
data class HistoryActor(val memberId: MemberId?, val displayName: String) {
    val isSystem: Boolean get() = memberId == null
}

enum class HistoryTargetKind { EXPENSE, SETTLEMENT, MEMBER, PLACE }

data class HistoryTarget(val kind: HistoryTargetKind, val entityId: String, val isOpenable: Boolean)

/** One event. Only the fields its [type] needs are set (title/amount for expenses, place + dayIndex for places…). */
data class HistoryEntry(
    val eventId: String,
    val tripId: TripId,
    val type: HistoryType,
    val actor: HistoryActor,
    val occurredAt: Instant,
    val target: HistoryTarget? = null,
    val title: String? = null,
    val amount: Money? = null,
    /** `expense.updated`: amount before the edit ([amount] is the new one); the UI formats both. */
    val oldAmount: Money? = null,
    val oldValue: String? = null,
    val newValue: String? = null,
    /** Other person in the sentence: settlement receiver, approved / removed member. */
    val counterpartName: String? = null,
    val dayIndex: Int? = null,
)

/** A row on SCR-020: one entry, or a group of consecutive itinerary entries (FR-HIS-08), expandable. */
data class HistoryRow(val entries: List<HistoryEntry>) {
    val first: HistoryEntry get() = entries.first()
    val isGroup: Boolean get() = entries.size > 1
}

data class HistoryFilter(val category: HistoryCategory? = null, val actorMemberId: MemberId? = null)

data class HistoryPage(val entries: List<HistoryEntry>, val nextCursor: String?, val isStale: Boolean = false)
