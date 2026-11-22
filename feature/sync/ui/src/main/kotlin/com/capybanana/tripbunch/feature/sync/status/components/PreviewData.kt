package com.capybanana.tripbunch.feature.sync.status.components

import com.capybanana.tripbunch.core.model.RejectReason
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.sync.MutationStatus
import com.capybanana.tripbunch.core.sync.PendingChange
import com.capybanana.tripbunch.core.sync.SyncEntity
import com.capybanana.tripbunch.core.sync.SyncOp
import com.capybanana.tripbunch.core.sync.TripSyncState
import com.capybanana.tripbunch.feature.sync.status.SyncStatusUiState
import com.capybanana.tripbunch.feature.sync.status.SyncTripUi
import kotlinx.datetime.Instant

/** Wireframe 08 (SCR-025). */
internal object PreviewData {
    private val dalat = TripId("trip-dalat")
    private val at = Instant.parse("2026-11-22T10:00:00Z")

    val rejected = PendingChange(
        "op-1", dalat, SyncEntity.EXPENSE, "exp-1", "Chợ đêm — một cái tên rất dài để thử xuống dòng", SyncOp.CREATE,
        MutationStatus.REJECTED, at, 1, RejectReason.TRIP_LOCKED,
    )
    val pending = PendingChange("op-2", dalat, SyncEntity.EXPENSE, "exp-2", "Taxi", SyncOp.CREATE, MutationStatus.QUEUED, at, 0)
    private val place = PendingChange("op-3", dalat, SyncEntity.PLACE, "place-1", "Cafe", SyncOp.UPDATE, MutationStatus.QUEUED, at, 0)
    private val favorite = PendingChange(
        "op-4", TripId("trip-phuquoc"), SyncEntity.TRIP_FAVORITE, "trip-phuquoc", "Phú Quốc", SyncOp.UPDATE, MutationStatus.QUEUED, at, 0,
    )

    val content = SyncStatusUiState(
        isLoading = false,
        trips = listOf(
            SyncTripUi(TripSyncState(dalat, listOf(rejected, pending, place)), "Đà Lạt cuối tuần", TripIcon.PLANE, TripColor.BLUE),
            SyncTripUi(TripSyncState(TripId("trip-phuquoc"), listOf(favorite)), "Phú Quốc", TripIcon.BEACH, TripColor.ORANGE),
        ),
    )

    val orphan = SyncStatusUiState(
        isLoading = false,
        trips = listOf(SyncTripUi(TripSyncState(TripId("trip-gone"), listOf(pending, place), isOrphan = true), null, null, null)),
    )
}
