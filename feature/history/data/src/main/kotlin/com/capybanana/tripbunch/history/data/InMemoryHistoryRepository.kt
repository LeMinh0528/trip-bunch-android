package com.capybanana.tripbunch.history.data

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.history.domain.HistoryRepository
import com.capybanana.tripbunch.history.domain.model.HistoryActor
import com.capybanana.tripbunch.history.domain.model.HistoryEntry
import com.capybanana.tripbunch.history.domain.model.HistoryFilter
import com.capybanana.tripbunch.history.domain.model.HistoryPage
import com.capybanana.tripbunch.history.domain.model.HistoryTarget
import com.capybanana.tripbunch.history.domain.model.HistoryTargetKind
import com.capybanana.tripbunch.history.domain.model.HistoryType
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** ponytail: canned history of "Đà Lạt cuối tuần" (wireframe 08), one page, no cursor. */
internal class InMemoryHistoryRepository(private val clock: Clock) : HistoryRepository {

    // TODO(api): listHistory (+ cache of the last first page for offline)
    override suspend fun loadPage(tripId: TripId, filter: HistoryFilter, cursor: String?): HistoryPage {
        delay(READ_DELAY)
        val entries = seed(tripId).filter { e ->
            (filter.category == null || e.type.category == filter.category) &&
                (filter.actorMemberId == null || e.actor.memberId == filter.actorMemberId)
        }
        return HistoryPage(entries, nextCursor = null)
    }

    private fun seed(tripId: TripId): List<HistoryEntry> {
        if (tripId.value != "trip-dalat") return emptyList()
        val now = clock.now()
        val minh = HistoryActor(MemberId("dl-minh"), "Minh")
        val huy = HistoryActor(MemberId("dl-huy"), "Huy")
        val system = HistoryActor(null, "")
        fun vnd(amount: Long) = Money(amount, CurrencyCode.VND)
        var n = 0
        fun e(type: HistoryType, actor: HistoryActor, ago: Duration, target: HistoryTarget? = null) =
            HistoryEntry("ev-${++n}", tripId, type, actor, now - ago, target)
        return listOf(
            e(HistoryType.EXPENSE_CREATED, minh, 30.minutes, HistoryTarget(HistoryTargetKind.EXPENSE, "exp-dl-dinner", true))
                .copy(title = "Ăn tối hải sản", amount = vnd(800_000)),
            e(HistoryType.EXPENSE_UPDATED, minh, 20.minutes, HistoryTarget(HistoryTargetKind.EXPENSE, "exp-dl-dinner", true))
                .copy(title = "Ăn tối hải sản", oldValue = "700.000đ", newValue = "800.000đ"),
            e(HistoryType.PLACE_CREATED, huy, 3.hours, HistoryTarget(HistoryTargetKind.PLACE, "place-dl-teahill", true))
                .copy(title = "Đồi chè", dayIndex = 2),
            e(HistoryType.PLACE_CREATED, huy, 3.hours - 2.minutes, HistoryTarget(HistoryTargetKind.PLACE, "place-dl-cafe2", true))
                .copy(title = "Cafe", dayIndex = 2),
            e(HistoryType.PLACE_CREATED, huy, 3.hours - 4.minutes, HistoryTarget(HistoryTargetKind.PLACE, "place-dl-market", true))
                .copy(title = "Chợ đêm Đà Lạt", dayIndex = 2),
            e(HistoryType.WISHLIST_ADDED, huy, 5.hours, HistoryTarget(HistoryTargetKind.PLACE, "place-dl-dalatmarket", true))
                .copy(title = "Chợ Đà Lạt"),
            e(HistoryType.MEMBER_APPROVED, minh, 6.hours, HistoryTarget(HistoryTargetKind.MEMBER, "dl-huy", true))
                .copy(counterpartName = "Huy"),
            e(HistoryType.TRIP_STARTED, system, 1.days),
            e(HistoryType.MEMBER_PLACEHOLDER_ADDED, minh, 3.days, HistoryTarget(HistoryTargetKind.MEMBER, "dl-phuc", true))
                .copy(counterpartName = "Phúc"),
            e(HistoryType.EXPENSE_CREATED, minh, 3.days, HistoryTarget(HistoryTargetKind.EXPENSE, "exp-deleted", false))
                .copy(title = "Đặt cọc homestay", amount = vnd(500_000)),
        )
    }

    private companion object {
        const val READ_DELAY = 500L
    }
}

fun historyRepository(clock: Clock = Clock.System): HistoryRepository = InMemoryHistoryRepository(clock)
