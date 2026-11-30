package com.capybanana.tripbunch.settlement.data

import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.database.SettlementEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.SettlementId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.network.generated.apis.SettlementsApi
import com.capybanana.tripbunch.core.network.generated.models.ReportStatus
import com.capybanana.tripbunch.core.network.generated.models.Settlement as ApiSettlement
import com.capybanana.tripbunch.core.sync.ChangeItem
import com.capybanana.tripbunch.core.sync.SyncEngine
import com.capybanana.tripbunch.core.sync.SyncParticipant
import com.capybanana.tripbunch.settlement.domain.SettlementRepository
import com.capybanana.tripbunch.settlement.domain.model.ReportJob
import com.capybanana.tripbunch.settlement.domain.model.Settlement
import com.capybanana.tripbunch.settlement.domain.model.SettlementStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.Instant
import kotlinx.datetime.toKotlinInstant
import java.util.UUID

/**
 * Settlements on Room (LOCAL_DATA_MODEL): the server creates the plan on `/end`, rows arrive by delta pull, reads work
 * offline. Balances and the provisional plan are computed on the device by the domain (:core:money, LOCAL_DATA_MODEL
 * §11). Mark-paid / unmark are online only (FR-SET-20, FR-SET-22): the 2xx is written into Room.
 * ponytail: no server `/balances` read; the local ledger uses the same algorithm + vectors. Read it if they ever differ.
 */
internal class RoomSettlementRepository(
    private val network: Network,
    private val db: AppDatabase,
    private val engine: SyncEngine,
) : SettlementRepository, SyncParticipant {
    private val api = network.api(::SettlementsApi)
    private val dao = db.settlements()

    override fun observeSettlements(tripId: TripId): Flow<List<Settlement>> =
        combine(dao.observeSettlements(tripId.value), db.trips().observeTrip(tripId.value)) { rows, trip ->
            val base = CurrencyCode(trip?.baseCurrency ?: return@combine emptyList())
            rows.map { it.toDomain(base) }
        }

    override suspend fun markPaid(settlementId: SettlementId) = write { api.markSettlementPaid(UUID.fromString(settlementId.value)) }

    override suspend fun unmarkPaid(settlementId: SettlementId) = write { api.unmarkSettlementPaid(UUID.fromString(settlementId.value)) }

    /** The last mark-paid can settle the trip (`settlement.plan.all_paid`): pull so its status follows. */
    private suspend fun write(call: () -> ApiSettlement) {
        val settlement = network.call(call)
        dao.upsert(settlement.toEntity())
        engine.requestSync()
    }

    override fun generateReport(tripId: TripId): Flow<ReportJob> = flow {
        emit(ReportJob.Generating)
        val job = network.call { api.requestTripReport(UUID.fromString(tripId.value)) }.jobId
        while (true) {
            val status = network.call { api.getTripReport(job) }
            when (status.status) {
                ReportStatus.Status.PROCESSING -> delay(POLL_MS)
                ReportStatus.Status.FAILED -> return@flow emit(ReportJob.Failed)
                ReportStatus.Status.READY -> {
                    val url = status.downloadUrl?.toString() ?: return@flow emit(ReportJob.Failed)
                    val expires = status.expiresAt?.toInstant()?.toKotlinInstant() ?: return@flow emit(ReportJob.Failed)
                    return@flow emit(ReportJob.Ready(url, expires))
                }
            }
        }
    }

    // ── SyncParticipant: `settlements` ──

    override val entities = setOf("settlements")

    override suspend fun apply(item: ChangeItem) {
        val settlement = item.data?.let { network.json.decodeFromJsonElement(ApiSettlement.serializer(), it) }
        val local = dao.settlement(item.id)
        when {
            settlement == null -> dao.delete(item.id)
            local == null || settlement.version > local.version -> dao.upsert(settlement.toEntity())
        }
    }

    override suspend fun clearTrip(tripId: String, gone: Boolean) = dao.deleteTrip(tripId)

    private companion object {
        const val POLL_MS = 2_000L
    }
}

private fun ApiSettlement.toEntity() = SettlementEntity(
    id = id.toString(), tripId = tripId.toString(), planRound = planRound,
    fromMemberId = fromMemberId.toString(), toMemberId = toMemberId.toString(), amount = amount,
    status = status.value, paidAt = paidAt?.let { dbTime(it.toInstant()) }, cancelledAt = cancelledAt?.let { dbTime(it.toInstant()) },
    version = version,
)

private fun SettlementEntity.toDomain(base: CurrencyCode) = Settlement(
    id = SettlementId(id), tripId = TripId(tripId), planRound = planRound,
    from = MemberId(fromMemberId), to = MemberId(toMemberId), amount = Money(amount, base),
    status = when (status) {
        "paid" -> SettlementStatus.PAID
        "cancelled" -> SettlementStatus.CANCELLED
        else -> SettlementStatus.PENDING
    },
    paidAt = paidAt?.let(Instant::parse), version = version,
)

/** Builds the repository and plugs its `settlements` entity into the sync engine. */
fun settlementRepository(network: Network, db: AppDatabase, engine: SyncEngine): SettlementRepository =
    RoomSettlementRepository(network, db, engine).also(engine::register)
