package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.trip.domain.InviteLinkParser
import com.capybanana.tripbunch.trip.domain.model.FxRate
import com.capybanana.tripbunch.trip.domain.model.JoinRequest
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Sample data from the wireframes. The current user is Minh in every trip.
 * Ids are shared with the seeds of :feature:expense:data, :feature:settlement:data,
 * :feature:itinerary:data, :feature:history:data and :core:sync — keep them in sync.
 */
internal object TripSeed {
    private val VN = TimeZone.of("Asia/Ho_Chi_Minh")
    const val DALAT_TOKEN = "k3P9xQ2mZ7vT1bW4nR8yLq"

    /** [debugSamples] (debug builds only): adds two long settled trips for SCR-013 "Theo ngày" QA (14 and 40 days). */
    fun trips(clock: Clock, links: InviteLinkParser, debugSamples: Boolean = false): List<Trip> {
        val today = clock.todayIn(VN)
        val now = clock.now()
        fun d(offset: Int): LocalDate = today.plus(DatePeriod(days = offset))
        return listOf(
            trip(links, "trip-dalat", "Đà Lạt cuối tuần", TripIcon.PLANE, TripColor.BLUE, d(-1), d(1), "Đà Lạt",
                TripStatus.ONGOING, MemberRole.OWNER, "dl-minh", joinToken = DALAT_TOKEN,
                description = "Hẹn 6h sáng ở bến xe Miền Đông. Mang áo ấm."),
            trip(links, "trip-nhatrang", "Nha Trang", TripIcon.BEACH, TripColor.ORANGE, d(-17), d(-14), "Nha Trang",
                TripStatus.SETTLING, MemberRole.OWNER, "nt-minh"),
            trip(links, "trip-phuquoc", "Phú Quốc", TripIcon.ISLAND, TripColor.AMBER, d(7), d(9), "Phú Quốc",
                TripStatus.PLANNING, MemberRole.PARTICIPANT, "pq-minh", hasExpenses = false)
                .copy(isFavorite = true, favoritedAt = now - 1.days, favoriteSyncStatus = SyncStatus.PENDING),
            trip(links, "trip-hagiang", "Hà Giang mùa hoa", TripIcon.MOTORBIKE, TripColor.RED, null, null, null,
                TripStatus.PLANNING, MemberRole.OWNER, "hg-minh", hasExpenses = false),
            trip(links, "trip-bavi", "Cắm trại Ba Vì", TripIcon.CAMPING, TripColor.TEAL, d(-8), d(-7), "Ba Vì",
                TripStatus.SETTLED, MemberRole.OWNER, "bv-minh")
                .copy(isFavorite = true, favoritedAt = now - 3.days),
            trip(links, "trip-hoian", "Hội An", TripIcon.CITY, TripColor.PURPLE, d(-14), d(-12), "Hội An",
                TripStatus.SETTLED, MemberRole.PARTICIPANT, "ha-minh"),
            trip(links, "trip-sapa", "Sapa 2025", TripIcon.MOUNTAIN, TripColor.GREEN, LocalDate(2025, 3, 3), LocalDate(2025, 3, 6),
                "Sapa", TripStatus.SETTLED, MemberRole.PARTICIPANT, "sp-minh")
                .copy(archivedAt = now - 7.days, isFavorite = true, favoritedAt = now - 30.days),
        ) + if (!debugSamples) emptyList() else listOf(
            trip(links, "trip-mientay", "Miền Tây 14 ngày", TripIcon.BEACH, TripColor.TEAL, d(-60), d(-47), "Cần Thơ",
                TripStatus.SETTLED, MemberRole.OWNER, "mt-minh"),
            trip(links, "trip-xuyenviet", "Xuyên Việt 40 ngày", TripIcon.MOTORBIKE, TripColor.ORANGE, d(-120), d(-81), "Hà Nội",
                TripStatus.SETTLED, MemberRole.OWNER, "xv-minh"),
        )
    }

    fun members(debugSamples: Boolean = false): List<Member> = listOf(
        member("trip-dalat", "dl-minh", "Minh", MemberRole.OWNER, isMe = true),
        member("trip-dalat", "dl-huy", "Huy"),
        member("trip-dalat", "dl-lan", "Lan", placeholder = true),
        member("trip-dalat", "dl-phuc", "Phúc", placeholder = true),
        member("trip-nhatrang", "nt-minh", "Minh", MemberRole.OWNER, isMe = true),
        member("trip-nhatrang", "nt-huy", "Huy"),
        member("trip-nhatrang", "nt-lan", "Lan"),
        member("trip-nhatrang", "nt-trang", "Trang"),
        member("trip-phuquoc", "pq-trang", "Trang", MemberRole.OWNER),
        member("trip-phuquoc", "pq-minh", "Minh", isMe = true),
        member("trip-phuquoc", "pq-lan", "Lan"),
        member("trip-hagiang", "hg-minh", "Minh", MemberRole.OWNER, isMe = true),
        member("trip-bavi", "bv-minh", "Minh", MemberRole.OWNER, isMe = true),
        member("trip-bavi", "bv-phuc", "Phúc"),
        member("trip-hoian", "ha-lan", "Lan", MemberRole.OWNER),
        member("trip-hoian", "ha-minh", "Minh", isMe = true),
        member("trip-sapa", "sp-huy", "Huy", MemberRole.OWNER),
        member("trip-sapa", "sp-minh", "Minh", isMe = true),
    ) + if (!debugSamples) emptyList() else listOf("mt", "xv").flatMap { p ->
        val trip = if (p == "mt") "trip-mientay" else "trip-xuyenviet"
        listOf(member(trip, "$p-minh", "Minh", MemberRole.OWNER, isMe = true), member(trip, "$p-lan", "Lan"), member(trip, "$p-phuc", "Phúc"))
    }

    /** [debugSamples]: 5 more Đà Lạt requests (7 in all) to QA the "Chờ duyệt" card / sheet. */
    fun joinRequests(clock: Clock, debugSamples: Boolean = false): List<JoinRequest> {
        val now = clock.now()
        val dalat = TripId("trip-dalat")
        return listOf(
            JoinRequest(JoinRequestId("jr-1"), dalat, "Thảo Nguyễn", MemberId("dl-lan"), "Lan", null, now - 5.minutes),
            JoinRequest(JoinRequestId("jr-2"), dalat, "Khoa Trần", null, null, "Khoa", now - 1.hours),
        ) + if (!debugSamples) emptyList() else listOf(
            JoinRequest(JoinRequestId("jr-3"), dalat, "Duy Phạm", null, null, "Duy", now - 2.hours),
            JoinRequest(JoinRequestId("jr-4"), dalat, "Ngọc Anh", MemberId("dl-phuc"), "Phúc", null, now - 3.hours),
            JoinRequest(JoinRequestId("jr-5"), dalat, "Bảo Lê", null, null, "Bảo", now - 5.hours),
            JoinRequest(JoinRequestId("jr-6"), dalat, "Vy Hoàng", null, null, "Vy", now - 1.days),
            JoinRequest(JoinRequestId("jr-7"), dalat, "Tuấn", null, null, "Tuấn", now - 2.days),
        )
    }

    fun fxRates(): Map<TripId, List<FxRate>> = mapOf(
        TripId("trip-dalat") to listOf(
            FxRate(CurrencyCode("USD"), "25400", "25380"),
            FxRate(CurrencyCode("THB"), "720", "718"),
        ),
    )

    private fun trip(
        links: InviteLinkParser,
        id: String,
        title: String,
        icon: TripIcon,
        color: TripColor,
        start: LocalDate?,
        end: LocalDate?,
        destination: String?,
        status: TripStatus,
        role: MemberRole,
        myMemberId: String,
        joinToken: String = "tok${id.removePrefix("trip-")}0000000",
        description: String = "",
        hasExpenses: Boolean = true,
    ) = Trip(
        id = TripId(id),
        title = title,
        icon = icon,
        color = color,
        description = description,
        startDate = start,
        endDate = end,
        destinationName = destination,
        timeZone = VN,
        baseCurrency = CurrencyCode.VND,
        status = status,
        archivedAt = null,
        myMemberId = MemberId(myMemberId),
        myRole = role,
        isFavorite = false,
        favoritedAt = null,
        joinUrl = links.linkFor(joinToken),
        hasExpenses = hasExpenses,
        version = 1,
    )

    private fun member(
        tripId: String,
        id: String,
        name: String,
        role: MemberRole = MemberRole.PARTICIPANT,
        isMe: Boolean = false,
        placeholder: Boolean = false,
    ) = Member(
        id = MemberId(id),
        tripId = TripId(tripId),
        displayName = name,
        role = role,
        isPlaceholder = placeholder,
        isClaimed = false,
        isMe = isMe,
    )
}
