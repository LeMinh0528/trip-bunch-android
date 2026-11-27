package com.capybanana.tripbunch.expense.data

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.money.MemberAmount
import com.capybanana.tripbunch.core.money.SplitRule
import com.capybanana.tripbunch.expense.domain.ExpensePreview
import com.capybanana.tripbunch.expense.domain.PreviewSplitUseCase
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseDraft
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.ExpenseShare
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.todayIn

/**
 * Sample expenses (wireframe 05). Shares are computed with the real :core:money rules so balances add up.
 * Member/trip ids must match :feature:trip:data; "exp-dl-taxi" and "exp-nt-market" match :core:sync.
 */
internal object ExpenseSeed {
    private val VN = TimeZone.of("Asia/Ho_Chi_Minh")
    private val VND = CurrencyCode.VND
    private val preview = PreviewSplitUseCase()

    fun expenses(clock: Clock): List<Expense> {
        val today = clock.todayIn(VN)
        fun at(dayOffset: Int, hour: Int, minute: Int = 0) =
            today.plus(DatePeriod(days = dayOffset)).atTime(LocalTime(hour, minute)).toInstant(VN)

        val dl = TripId("trip-dalat")
        val dlAll = listOf("dl-huy", "dl-lan", "dl-minh", "dl-phuc")
        val nt = TripId("trip-nhatrang")
        val ntAll = listOf("nt-huy", "nt-lan", "nt-minh", "nt-trang")

        return listOf(
            expense("exp-dl-hotel", dl, "Khách sạn", Category.STAY, 2_400_000, "dl-lan", dlAll, at(-1, 14)),
            expense("exp-dl-bus", dl, "Vé xe", Category.TRANSPORT, 1_200_000, "dl-minh", dlAll, at(-1, 6)),
            expense("exp-dl-coffee", dl, "Cafe sáng", Category.COFFEE, 2_500, "dl-huy", dlAll, at(0, 8),
                currency = CurrencyCode.USD, fxRate = "25400"),
            transfer("exp-dl-fund", dl, "Góp quỹ", 500_000, from = "dl-lan", to = "dl-minh", at(0, 8, 30), SyncStatus.PENDING),
            expense("exp-dl-taxi", dl, "Taxi về khách sạn", Category.TRANSPORT, 150_000, "dl-lan", dlAll, at(0, 18),
                sync = SyncStatus.PENDING),
            expense("exp-dl-dinner", dl, "Ăn tối hải sản", Category.FOOD, 800_000, "dl-minh",
                listOf("dl-lan", "dl-minh", "dl-phuc"), at(0, 19, 30), note = "Gọi thêm cua"),
            expense("exp-nt-hotel", nt, "Khách sạn", Category.STAY, 2_400_000, "nt-minh", ntAll, at(-17, 14)),
            expense("exp-nt-diving", nt, "Lặn biển", Category.ACTIVITY, 1_400_000, "nt-minh", listOf("nt-minh", "nt-trang"), at(-16, 9)),
            expense("exp-nt-dinner", nt, "Ăn tối", Category.FOOD, 700_000, "nt-minh", listOf("nt-minh"), at(-15, 19)),
            expense("exp-nt-market", nt, "Chợ đêm", Category.FOOD, 320_000, "nt-minh", ntAll, at(-14, 20),
                sync = SyncStatus.REJECTED, reject = RejectReason.TRIP_LOCKED),
        )
    }

    /**
     * Debug-only SCR-013 QA: "trip-mientay" (14 days, wireframe bar heights, one day without spending) and
     * "trip-xuyenviet" (40 days, scrolling chart, some empty days). Dates match [TripSeed] in :feature:trip:data.
     */
    fun longTrips(clock: Clock): List<Expense> {
        val today = clock.todayIn(VN)
        fun at(dayOffset: Int) = today.plus(DatePeriod(days = dayOffset)).atTime(LocalTime(12, 0)).toInstant(VN)
        val categories = listOf(Category.FOOD, Category.STAY, Category.TRANSPORT, Category.COFFEE, Category.ACTIVITY)
        fun trip(prefix: String, tripId: String, firstDay: Int, percents: List<Int>) = percents.mapIndexedNotNull { day, pct ->
            if (pct == 0) return@mapIndexedNotNull null
            val payer = listOf("minh", "lan", "phuc")[day % 3]
            expense(
                "exp-$prefix-$day", TripId(tripId), "Ngày ${day + 1}", categories[day % categories.size], pct * 24_500L,
                "$prefix-$payer", listOf("$prefix-minh", "$prefix-lan", "$prefix-phuc"), at(firstDay + day),
            )
        }
        return trip("mt", "trip-mientay", -60, listOf(73, 39, 49, 24, 0, 100, 45, 29, 61, 16, 37, 53, 27, 65)) +
            trip("xv", "trip-xuyenviet", -120, List(40) { if (it % 6 == 4) 0 else 10 + (it * 37) % 90 })
    }

    private fun expense(
        id: String,
        tripId: TripId,
        title: String,
        category: Category,
        amount: Long,
        payer: String,
        participants: List<String>,
        spentAt: Instant,
        currency: CurrencyCode = VND,
        fxRate: String? = null,
        note: String? = null,
        sync: SyncStatus = SyncStatus.SYNCED,
        reject: RejectReason? = null,
    ): Expense {
        val draft = ExpenseDraft(
            kind = ExpenseKind.EXPENSE, title = title, amount = amount, currency = currency, fxRate = fxRate,
            category = category, spentAt = spentAt, payers = listOf(MemberAmount(MemberId(payer), amount)),
            split = SplitRule.Equal(participants.map(::MemberId)), note = note,
        )
        return build(id, tripId, draft, MemberId(payer), sync, reject)
    }

    private fun transfer(
        id: String,
        tripId: TripId,
        title: String,
        amount: Long,
        from: String,
        to: String,
        spentAt: Instant,
        sync: SyncStatus,
    ): Expense {
        val draft = ExpenseDraft.transfer(title, amount, VND, null, spentAt, MemberId(from), MemberId(to), null)
        return build(id, tripId, draft, MemberId(from), sync, null)
    }

    private fun build(id: String, tripId: TripId, draft: ExpenseDraft, createdBy: MemberId, sync: SyncStatus, reject: RejectReason?): Expense {
        val ok = preview(draft, VND) as ExpensePreview.Ok
        return Expense(
            id = ExpenseId(id), tripId = tripId, kind = draft.kind, title = draft.title,
            amount = Money(draft.amount, draft.currency), fxRate = ok.fxRate, amountBase = Money(ok.amounts.amountBase, VND),
            category = draft.category.takeIf { draft.kind == ExpenseKind.EXPENSE }, spentAt = draft.spentAt,
            splitMethod = draft.splitMethod,
            payers = ok.amounts.payers.map { ExpenseShare(it.memberId, it.amount, it.amountBase) },
            splits = ok.amounts.splits.map { ExpenseShare(it.memberId, it.amount, it.amountBase) },
            note = draft.note, createdBy = createdBy, version = 1, syncStatus = sync, rejectReason = reject,
        )
    }
}
