package com.capybanana.tripbunch.settlement.data

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.SettlementId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.settlement.domain.SettlementRepository
import com.capybanana.tripbunch.settlement.domain.model.ReportJob
import com.capybanana.tripbunch.settlement.domain.model.Settlement
import com.capybanana.tripbunch.settlement.domain.model.SettlementStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/**
 * ponytail: in-memory `settlements` with the official plan of "Nha Trang" (PDS §7.1 example, Huy already paid).
 * Real plans are created by the server on `/end`; replace with Room + API (online-only writes).
 */
internal class InMemorySettlementRepository(private val clock: Clock) : SettlementRepository {

    private val settlements = MutableStateFlow(seed())

    // TODO(api): getSettlementPlan (+ Room `settlements` Flow)
    override fun observeSettlements(tripId: TripId): Flow<List<Settlement>> =
        settlements.map { all -> all.filter { it.tripId == tripId } }

    // TODO(api): markSettlementPaid
    override suspend fun markPaid(settlementId: SettlementId) = setStatus(settlementId, SettlementStatus.PENDING, SettlementStatus.PAID)

    // TODO(api): unmarkSettlementPaid
    override suspend fun unmarkPaid(settlementId: SettlementId) = setStatus(settlementId, SettlementStatus.PAID, SettlementStatus.PENDING)

    // TODO(api): requestTripReport + getTripReport (poll)
    override fun generateReport(tripId: TripId): Flow<ReportJob> = flow {
        emit(ReportJob.Generating)
        delay(REPORT_DELAY)
        emit(ReportJob.Ready(url = "https://tripbunchapp.com/reports/${tripId.value}.pdf", expiresAt = clock.now() + 24.hours))
    }

    private suspend fun setStatus(id: SettlementId, from: SettlementStatus, to: SettlementStatus) {
        delay(WRITE_DELAY)
        val current = settlements.value.firstOrNull { it.id == id } ?: throw AppException(ErrorCode.NOT_FOUND)
        if (current.status != from) throw AppException(ErrorCode.INVALID_TRANSITION)
        settlements.update { all ->
            all.map {
                if (it.id == id) it.copy(status = to, paidAt = if (to == SettlementStatus.PAID) clock.now() else null, version = it.version + 1) else it
            }
        }
    }

    private fun seed(): List<Settlement> {
        val trip = TripId("trip-nhatrang")
        fun row(id: String, from: String, amount: Long, status: SettlementStatus) = Settlement(
            id = SettlementId(id), tripId = trip, planRound = 1, from = MemberId(from), to = MemberId("nt-minh"),
            amount = Money(amount, CurrencyCode.VND), status = status,
            paidAt = if (status == SettlementStatus.PAID) clock.now() - 2.days else null, version = 1,
        )
        return listOf(
            row("set-nt-1", "nt-trang", 1_300_000, SettlementStatus.PENDING),
            row("set-nt-2", "nt-huy", 600_000, SettlementStatus.PAID),
            row("set-nt-3", "nt-lan", 600_000, SettlementStatus.PENDING),
        )
    }

    private companion object {
        const val WRITE_DELAY = 400L
        const val REPORT_DELAY = 2_000L
    }
}

fun settlementRepository(clock: Clock = Clock.System): SettlementRepository = InMemorySettlementRepository(clock)
