package com.capybanana.tripbunch.expense.domain

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.SplitMethod
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone

internal val TRIP_ID = TripId("t1")
internal val ME = MemberId("me")
internal val OTHER = MemberId("other")

internal fun trip(
    role: MemberRole = MemberRole.PARTICIPANT,
    status: TripStatus = TripStatus.ONGOING,
    base: CurrencyCode = CurrencyCode.VND,
) = Trip(
    id = TRIP_ID, title = "Đà Lạt", icon = TripIcon.entries.first(), color = TripColor.entries.first(), description = "",
    startDate = null, endDate = null, destinationName = null, timeZone = TimeZone.UTC, baseCurrency = base,
    status = status, archivedAt = null, myMemberId = ME, myRole = role, isFavorite = false, favoritedAt = null,
    joinUrl = null, hasExpenses = false, version = 1,
)

internal fun member(id: MemberId, left: Boolean = false) = Member(
    id = id, tripId = TRIP_ID, displayName = id.value, role = MemberRole.PARTICIPANT, isPlaceholder = false,
    isClaimed = false, isMe = id == ME, leftAt = if (left) Instant.fromEpochSeconds(0) else null,
)

internal fun expense(createdBy: MemberId) = Expense(
    id = ExpenseId("e1"), tripId = TRIP_ID, kind = ExpenseKind.EXPENSE, title = "Cà phê",
    amount = Money(100, CurrencyCode.VND), fxRate = "1", amountBase = Money(100, CurrencyCode.VND), category = null,
    spentAt = Instant.fromEpochSeconds(0), splitMethod = SplitMethod.EQUAL, payers = emptyList(), splits = emptyList(),
    note = null, createdBy = createdBy, version = 1,
)
