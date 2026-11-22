package com.capybanana.tripbunch.core.model

// Typed ids so a MemberId can never be passed where a TripId is expected.
// Values are UUID v7 strings, generated on the client for offline writes (Data Contracts §1.1).

@JvmInline value class UserId(val value: String)

@JvmInline value class TripId(val value: String)

@JvmInline value class MemberId(val value: String) : Comparable<MemberId> {
    override fun compareTo(other: MemberId): Int = value.compareTo(other.value)
}

@JvmInline value class DayId(val value: String)

@JvmInline value class PlaceId(val value: String)

@JvmInline value class ExpenseId(val value: String)

@JvmInline value class SettlementId(val value: String)

@JvmInline value class JoinRequestId(val value: String)
