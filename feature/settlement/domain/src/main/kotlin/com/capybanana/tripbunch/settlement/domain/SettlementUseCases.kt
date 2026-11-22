package com.capybanana.tripbunch.settlement.domain

import com.capybanana.tripbunch.core.model.SettlementId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.settlement.domain.model.ReportJob
import kotlinx.coroutines.flow.Flow

/** "Đã chuyển" (Mark complete), online only. */
class MarkSettlementPaidUseCase(private val repository: SettlementRepository) {
    suspend operator fun invoke(settlementId: SettlementId) = repository.markPaid(settlementId)
}

class UnmarkSettlementPaidUseCase(private val repository: SettlementRepository) {
    suspend operator fun invoke(settlementId: SettlementId) = repository.unmarkPaid(settlementId)
}

/** "Xuất PDF" (SCR-013): server job, link valid 24 h. Online only. */
class GenerateTripReportUseCase(private val repository: SettlementRepository) {
    operator fun invoke(tripId: TripId): Flow<ReportJob> = repository.generateReport(tripId)
}
