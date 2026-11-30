package com.capybanana.tripbunch.feature.expense.common

import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.ExpenseId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.core.model.SettlementId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.expense.domain.ExpenseSummary
import com.capybanana.tripbunch.expense.domain.model.Expense
import com.capybanana.tripbunch.expense.domain.model.ExpenseKind
import com.capybanana.tripbunch.expense.domain.model.ExpenseShare
import com.capybanana.tripbunch.expense.domain.model.SplitMethod
import com.capybanana.tripbunch.itinerary.domain.BudgetLine
import com.capybanana.tripbunch.itinerary.domain.DayBudget
import com.capybanana.tripbunch.itinerary.domain.PlaceBudget
import com.capybanana.tripbunch.itinerary.domain.PlannedBudget
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import com.capybanana.tripbunch.settlement.domain.TripMoney
import com.capybanana.tripbunch.settlement.domain.model.MemberBalance
import com.capybanana.tripbunch.settlement.domain.model.PlanMode
import com.capybanana.tripbunch.settlement.domain.model.PlanRow
import com.capybanana.tripbunch.settlement.domain.model.SettlementPlan
import com.capybanana.tripbunch.settlement.domain.model.SettlementStatus
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

/** Sample domain models for previews only (CODING_RULES §4.4: real models, no fakes). */
internal object PreviewData {
    private val VND = CurrencyCode.VND
    val zone = TimeZone.of("Asia/Ho_Chi_Minh")
    val today = LocalDate(2026, 12, 13)
    val now = Instant.parse("2026-12-13T12:30:00Z")
    fun vnd(amount: Long) = Money(amount, VND)

    val minh = member("dl-minh", "Minh", MemberRole.OWNER, isMe = true)
    val lan = member("dl-lan", "Lan")
    val phuc = member("dl-phuc", "Phúc Nguyễn Hoàng Thiên Ân rất dài", placeholder = true)
    val members = listOf(minh, lan, phuc)

    fun trip(status: TripStatus = TripStatus.ONGOING, owner: Boolean = true, archived: Boolean = false) = Trip(
        id = TripId("trip-dalat"), title = "Đà Lạt cuối tuần", icon = TripIcon.PLANE, color = TripColor.BLUE,
        description = "", startDate = LocalDate(2026, 12, 12), endDate = LocalDate(2026, 12, 14), destinationName = "Đà Lạt",
        timeZone = zone, baseCurrency = VND, status = status, archivedAt = if (archived) now else null,
        myMemberId = minh.id, myRole = if (owner) MemberRole.OWNER else MemberRole.PARTICIPANT, isFavorite = false,
        favoritedAt = null, joinUrl = null, hasExpenses = true, version = 1,
    )

    val dinner = expense("exp-1", "Ăn tối hải sản", Category.FOOD, 800_000, minh.id, listOf(minh.id, lan.id, phuc.id))
    val coffeeUsd = Expense(
        id = ExpenseId("exp-2"), tripId = TripId("trip-dalat"), kind = ExpenseKind.EXPENSE, title = "Cafe sáng",
        amount = Money(2_500, CurrencyCode.USD), fxRate = "25400", amountBase = vnd(635_000), category = Category.COFFEE,
        spentAt = now, splitMethod = SplitMethod.EQUAL,
        payers = listOf(ExpenseShare(lan.id, 2_500, 635_000)),
        splits = listOf(ExpenseShare(lan.id, 834, 211_836), ExpenseShare(minh.id, 833, 211_582), ExpenseShare(phuc.id, 833, 211_582)),
        note = null, createdBy = lan.id, version = 1,
    )
    val fund = Expense(
        id = ExpenseId("exp-3"), tripId = TripId("trip-dalat"), kind = ExpenseKind.TRANSFER, title = "Góp quỹ",
        amount = vnd(500_000), fxRate = "1", amountBase = vnd(500_000), category = null, spentAt = now,
        splitMethod = SplitMethod.EQUAL, payers = listOf(ExpenseShare(lan.id, 500_000, 500_000)),
        splits = listOf(ExpenseShare(minh.id, 500_000, 500_000)), note = null, createdBy = lan.id, version = 1,
        syncStatus = SyncStatus.PENDING,
    )
    val rejected = expense("exp-4", "Chợ đêm", Category.FOOD, 320_000, minh.id, listOf(minh.id, lan.id))
        .copy(syncStatus = SyncStatus.REJECTED, rejectReason = RejectReason.TRIP_LOCKED)
    val expenses = listOf(dinner, coffeeUsd, fund, rejected)

    fun money(status: TripStatus = TripStatus.ONGOING, owner: Boolean = true, empty: Boolean = false): TripMoney {
        val trip = trip(status, owner)
        val balances = listOf(
            balance(minh, 800_000, 478_249, 0),
            balance(lan, 635_000, 478_249, 0),
            balance(phuc, 0, 478_502, 0),
        )
        val official = status == TripStatus.SETTLING || status == TripStatus.SETTLED
        val mode = when (status) {
            TripStatus.SETTLING -> PlanMode.OFFICIAL
            TripStatus.SETTLED -> PlanMode.READONLY
            else -> PlanMode.PROVISIONAL
        }
        val plan = SettlementPlan(
            mode,
            listOf(
                PlanRow(phuc, minh, vnd(321_751), SettlementId("s1").takeIf { official }, SettlementStatus.PENDING.takeIf { official },
                    canMarkPaid = mode == PlanMode.OFFICIAL, canUnmark = false),
                PlanRow(phuc, lan, vnd(156_751), SettlementId("s2").takeIf { official }, SettlementStatus.PAID.takeIf { official },
                    canMarkPaid = false, canUnmark = mode == PlanMode.OFFICIAL),
            ),
        )
        return TripMoney(
            trip = trip,
            members = members,
            summary = if (empty) ExpenseSummary(vnd(0), vnd(0), vnd(0)) else ExpenseSummary(vnd(1_435_000), vnd(500_000), vnd(478_333)),
            balances = if (empty) emptyList() else balances,
            plan = if (empty) SettlementPlan(PlanMode.PROVISIONAL, emptyList()) else plan,
            hasActivity = !empty,
        )
    }

    val budget: PlannedBudget = run {
        val day = TripDay(DayId("d2"), TripId("trip-dalat"), LocalDate(2026, 12, 13), 2, null)
        val gate = EstimatedCost("Vé vào cổng", vnd(30_000), CostType.PER_PERSON)
        val bike = EstimatedCost(null, vnd(400_000), CostType.TOTAL)
        val place = Place(
            id = PlaceId("p1"), tripId = TripId("trip-dalat"), dayId = day.id, position = 1, name = "Đỉnh Langbiang",
            note = null, url = null, category = Category.SIGHT, address = null, kind = PlaceKind.PLACE,
            plannedStart = LocalTime(9, 0), durationMin = 180, estimatedCosts = listOf(gate), fromWishlist = false,
            createdBy = minh.id, createdByName = "Minh", createdAt = now, voterIds = emptyList(), version = 1,
        )
        val item = place.copy(id = PlaceId("p2"), name = "Thuê xe máy", kind = PlaceKind.BUDGET_ITEM, estimatedCosts = listOf(bike))
        val lines = listOf(
            PlaceBudget(place, listOf(BudgetLine(gate, vnd(90_000), vnd(90_000)))),
            PlaceBudget(item, listOf(BudgetLine(bike, vnd(400_000), vnd(400_000)))),
        )
        PlannedBudget(vnd(490_000), 2, emptySet(), listOf(DayBudget(day, vnd(490_000), lines)), activeMembers = 4)
    }

    private fun balance(m: Member, paid: Long, share: Long, settled: Long) =
        MemberBalance(m, vnd(paid), vnd(share), vnd(settled), vnd(paid - share + settled))

    private fun member(id: String, name: String, role: MemberRole = MemberRole.PARTICIPANT, isMe: Boolean = false, placeholder: Boolean = false) =
        Member(MemberId(id), TripId("trip-dalat"), name, role, isPlaceholder = placeholder, isClaimed = false, isMe = isMe)

    private fun expense(id: String, title: String, category: Category, amount: Long, payer: MemberId, splitWith: List<MemberId>): Expense {
        val each = amount / splitWith.size
        val first = amount - each * (splitWith.size - 1)
        return Expense(
            id = ExpenseId(id), tripId = TripId("trip-dalat"), kind = ExpenseKind.EXPENSE, title = title,
            amount = vnd(amount), fxRate = "1", amountBase = vnd(amount), category = category, spentAt = now,
            splitMethod = SplitMethod.EQUAL, payers = listOf(ExpenseShare(payer, amount, amount)),
            splits = splitWith.mapIndexed { i, m -> (if (i == 0) first else each).let { ExpenseShare(m, it, it) } },
            note = "Gọi thêm cua", createdBy = payer, version = 1,
        )
    }
}
