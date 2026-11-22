package com.capybanana.tripbunch.settlement.domain

import com.capybanana.tripbunch.core.model.SettlementId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.settlement.domain.model.ReportJob
import com.capybanana.tripbunch.settlement.domain.model.Settlement
import kotlinx.coroutines.flow.Flow

/** Settlements are online-only writes (mark-paid); the PDF report is a server job (FR-SET-30). */
interface SettlementRepository {
    fun observeSettlements(tripId: TripId): Flow<List<Settlement>>

    suspend fun markPaid(settlementId: SettlementId)

    suspend fun unmarkPaid(settlementId: SettlementId)

    /** Starts the PDF job and emits until the signed URL (24 h) is ready or the job failed. */
    fun generateReport(tripId: TripId): Flow<ReportJob>
}
