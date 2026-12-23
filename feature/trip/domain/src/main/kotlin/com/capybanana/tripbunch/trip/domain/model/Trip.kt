package com.capybanana.tripbunch.trip.domain.model

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.todayIn

/** A trip as seen by the current user (includes "my" columns: role, favourite). */
data class Trip(
    val id: TripId,
    val title: String,
    val icon: TripIcon,
    val color: TripColor,
    val description: String,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val destinationName: String?,
    /** IANA zone; every trip date/time is shown in it, not the device zone (Data Contracts §1.3). */
    val timeZone: TimeZone,
    val baseCurrency: CurrencyCode,
    val status: TripStatus,
    val archivedAt: Instant?,
    val myMemberId: MemberId,
    val myRole: MemberRole,
    val isFavorite: Boolean,
    val favoritedAt: Instant?,
    /** Cached `trips.join_url` (FR-MEM-19). */
    val joinUrl: String?,
    val hasExpenses: Boolean,
    val version: Int,
    /** Sync state of my pending favourite toggle (the only offline write on a trip). */
    val favoriteSyncStatus: SyncStatus = SyncStatus.SYNCED,
    /** `Trip.member_count`: active members, placeholders included. */
    val memberCount: Int = 0,
    /** `Trip.member_preview[]`: ≤ 3 active members, Owner first then `joined_at` (SCR-003 FR-16). */
    val memberPreview: List<MemberPreview> = emptyList(),
    /** Owner's group chat switch (FR-CHAT-13), default off. */
    val chatEnabled: Boolean = false,
) {
    val isArchived: Boolean get() = archivedAt != null

    /** Chat room open: SCR-028 shows the chat FAB, SCR-019 stays open (CHAT.md R2). */
    val isChatOpen: Boolean get() = chatEnabled && !isArchived
    val isOwner: Boolean get() = myRole == MemberRole.OWNER
    val lockState: LockState get() = LockState.of(status, isArchived)

    /** Status transitions the Owner may trigger (Domain Requirements §2.2); none when archived (FR-TRIP-06). */
    val canStart: Boolean get() = canTransitionFrom(TripStatus.PLANNING)
    val canEnd: Boolean get() = canTransitionFrom(TripStatus.PLANNING, TripStatus.ONGOING)
    val canReopen: Boolean get() = canTransitionFrom(TripStatus.SETTLING, TripStatus.SETTLED)

    private fun canTransitionFrom(vararg from: TripStatus): Boolean = isOwner && !isArchived && status in from

    fun today(clock: Clock): LocalDate = clock.todayIn(timeZone)

    /** FR-TRIP-04 grouping, computed with "today" in the trip time zone. */
    fun phase(today: LocalDate): TripPhase = when {
        status == TripStatus.SETTLING || status == TripStatus.SETTLED -> TripPhase.PAST
        status == TripStatus.ONGOING -> TripPhase.ONGOING
        startDate == null -> TripPhase.UPCOMING
        startDate > today -> TripPhase.UPCOMING
        endDate != null && endDate < today -> TripPhase.PAST
        else -> TripPhase.ONGOING
    }

    /** Header label: Sắp tới / Đang diễn ra / Đang tính tiền / Đã xong / Đã lưu trữ. */
    fun statusLabel(today: LocalDate): TripStatusLabel = when {
        isArchived -> TripStatusLabel.ARCHIVED
        status == TripStatus.SETTLING -> TripStatusLabel.SETTLING
        status == TripStatus.SETTLED -> TripStatusLabel.SETTLED
        phase(today) == TripPhase.ONGOING -> TripStatusLabel.ONGOING
        phase(today) == TripPhase.PAST -> TripStatusLabel.ENDED
        else -> TripStatusLabel.UPCOMING
    }

    fun daysUntilStart(today: LocalDate): Int? = startDate?.let { today.daysUntil(it) }?.takeIf { it > 0 }

    /** Owner prompt "Chuyến đi đã qua ngày kết thúc" (FR-TRIP-06). */
    fun isPastEndDate(today: LocalDate): Boolean =
        status == TripStatus.ONGOING && !isArchived && endDate != null && today > endDate
}

data class MemberPreview(val memberId: MemberId, val displayName: String, val isPlaceholder: Boolean)

enum class TripPhase { ONGOING, UPCOMING, PAST }

enum class TripStatusLabel { UPCOMING, ONGOING, ENDED, SETTLING, SETTLED, ARCHIVED }

/** Domain Requirements §2.2: archived ⇒ everything locked; settling ⇒ expenses locked, itinerary notes only. */
data class LockState(
    val expensesLocked: Boolean,
    val itineraryLocked: Boolean,
    val itineraryNotesOnly: Boolean,
    val settlementActionsAllowed: Boolean,
) {
    companion object {
        fun of(status: TripStatus, archived: Boolean): LockState = when {
            archived || status == TripStatus.SETTLED -> LockState(true, true, false, false)
            status == TripStatus.SETTLING -> LockState(true, false, true, true)
            else -> LockState(false, false, false, false)
        }
    }
}

/** Input for create / edit (SCR-004). */
data class TripDraft(
    val title: String,
    val icon: TripIcon,
    val color: TripColor,
    val description: String,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val destinationName: String?,
    val timeZone: TimeZone,
    val baseCurrency: CurrencyCode,
    /** Create mode only: placeholder members added with the trip. */
    val placeholderNames: List<String> = emptyList(),
)

/**
 * What new trip dates do to the itinerary (SCR-004): days follow their order (Day 1 stays Day 1, only its date
 * moves); trailing days past [newDayCount] are dropped and their [placesToWishlist] places go back to the Wishlist.
 */
data class DateChangeImpact(val newDayCount: Int, val droppedDays: Int, val placesToWishlist: Int)

data class FxRate(
    val currency: CurrencyCode,
    /** Decimal string: 1 [currency] = rate × base. */
    val rate: String,
    val referenceRate: String?,
)

data class FxReference(val currency: CurrencyCode, val rate: String, val asOf: LocalDate)
