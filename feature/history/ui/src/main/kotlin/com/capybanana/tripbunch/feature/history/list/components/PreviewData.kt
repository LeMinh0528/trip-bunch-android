package com.capybanana.tripbunch.feature.history.list.components

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.feature.history.list.HistoryActorOption
import com.capybanana.tripbunch.feature.history.list.HistoryDay
import com.capybanana.tripbunch.feature.history.list.HistoryError
import com.capybanana.tripbunch.feature.history.list.HistoryUiState
import com.capybanana.tripbunch.history.domain.model.HistoryActor
import com.capybanana.tripbunch.history.domain.model.HistoryEntry
import com.capybanana.tripbunch.history.domain.model.HistoryRow
import com.capybanana.tripbunch.history.domain.model.HistoryTarget
import com.capybanana.tripbunch.history.domain.model.HistoryTargetKind
import com.capybanana.tripbunch.history.domain.model.HistoryType
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.minutes

internal object PreviewData {
    val zone = TimeZone.of("Asia/Ho_Chi_Minh")
    private val at = Instant.parse("2026-12-13T12:31:00Z")
    private val trip = TripId("t")
    private val minh = HistoryActor(MemberId("m"), "Minh")
    private val lan = HistoryActor(MemberId("l"), "Lan Nguyễn Thị Thanh Hương")

    private fun place(id: String, name: String, minutesAgo: Int) = HistoryEntry(
        id, trip, HistoryType.PLACE_CREATED, lan, at - minutesAgo.minutes,
        HistoryTarget(HistoryTargetKind.PLACE, id, true), title = name, dayIndex = 2,
    )

    val rows = listOf(
        HistoryRow(listOf(HistoryEntry("e1", trip, HistoryType.EXPENSE_CREATED, minh, at, HistoryTarget(HistoryTargetKind.EXPENSE, "x", true),
            title = "Ăn tối hải sản", amount = Money(800_000, CurrencyCode.VND)))),
        HistoryRow(listOf(HistoryEntry("e2", trip, HistoryType.SETTLEMENT_PAID, lan, at - 60.minutes, amount = Money(600_000, CurrencyCode.VND),
            counterpartName = "Minh"))),
        HistoryRow(listOf(place("p1", "Đồi chè", 180), place("p2", "Cafe", 182), place("p3", "Chợ đêm", 184))),
        HistoryRow(listOf(HistoryEntry("e3", trip, HistoryType.TRIP_STARTED, HistoryActor(null, ""), at - 900.minutes))),
    )

    private val actors = listOf(HistoryActorOption(MemberId("m"), "Minh"), HistoryActorOption(MemberId("l"), "Lan"))

    val content = HistoryUiState(
        isLoading = false,
        timeZone = zone,
        actors = actors,
        days = listOf(HistoryDay(LocalDate(2026, 12, 13), rows.take(3)), HistoryDay(LocalDate(2026, 12, 12), rows.drop(3))),
        nextCursor = "c",
        expanded = setOf("p1"),
    )
    val offline = content.copy(isOnline = false, isStale = true, nextCursor = null)
    val empty = HistoryUiState(isLoading = false, timeZone = zone, actors = actors)
    val error = HistoryUiState(isLoading = false, error = HistoryError.OFFLINE, isOnline = false)
}
