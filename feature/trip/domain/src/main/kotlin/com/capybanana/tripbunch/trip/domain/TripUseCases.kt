package com.capybanana.tripbunch.trip.domain

import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.UuidV7
import com.capybanana.tripbunch.trip.domain.model.Trip
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import com.capybanana.tripbunch.trip.domain.model.TripPhase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

/** SCR-003 read model: sections per FR-TRIP-04, favourites, archived. */
data class TripList(
    val ongoing: List<Trip>,
    val upcoming: List<Trip>,
    val past: List<Trip>,
    val favorites: List<Trip>,
    val archived: List<Trip>,
) {
    val isEmpty: Boolean get() = ongoing.isEmpty() && upcoming.isEmpty() && past.isEmpty() && archived.isEmpty()
}

class ObserveTripListUseCase(private val repository: TripRepository, private val clock: Clock) {
    operator fun invoke(): Flow<TripList> = repository.observeTrips().map { trips ->
        val active = trips.filterNot { it.isArchived }
        val byPhase = active.groupBy { it.phase(it.today(clock)) }
        TripList(
            ongoing = byPhase[TripPhase.ONGOING].orEmpty().sortedBy { it.startDate },
            // Undated planning trips go last ("Chưa có ngày").
            upcoming = byPhase[TripPhase.UPCOMING].orEmpty()
                .sortedWith(compareBy<Trip> { it.startDate == null }.thenBy { it.startDate }),
            past = byPhase[TripPhase.PAST].orEmpty().sortedByDescending { it.endDate ?: it.startDate },
            favorites = trips.filter { it.isFavorite }.sortedByDescending { it.favoritedAt },
            archived = trips.filter { it.isArchived }.sortedByDescending { it.archivedAt },
        )
    }
}

class CreateTripUseCase(private val repository: TripRepository) {
    /** Throws AppException(VALIDATION_FAILED) when [TripRules.validate] fails; the form validates first. */
    suspend operator fun invoke(draft: TripDraft): Trip {
        if (TripRules.validate(draft).isNotEmpty()) throw AppException(ErrorCode.VALIDATION_FAILED)
        return repository.createTrip(TripId(UuidV7.generate()), draft.copy(title = draft.title.trim()))
    }
}

class UpdateTripUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId, draft: TripDraft): List<String> {
        if (TripRules.validate(draft).isNotEmpty()) throw AppException(ErrorCode.VALIDATION_FAILED)
        return repository.updateTrip(tripId, draft.copy(title = draft.title.trim()))
    }
}

class DeleteTripUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId) = repository.deleteTrip(tripId)
}

class SetTripFavoriteUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId, favorite: Boolean) = repository.setFavorite(tripId, favorite)
}

class StartTripUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId) = repository.startTrip(tripId)
}

class EndTripUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId) = repository.endTrip(tripId)
}

class ReopenTripUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId) = repository.reopenTrip(tripId)
}

class ArchiveTripUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId) = repository.archiveTrip(tripId)
}

class UnarchiveTripUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId) = repository.unarchiveTrip(tripId)
}

class LeaveTripUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId) = repository.leaveTrip(tripId)
}

class TransferOwnerUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId, to: MemberId) = repository.transferOwner(tripId, to)
}

class UpdateFxRateUseCase(private val repository: TripRepository) {
    suspend operator fun invoke(tripId: TripId, currency: CurrencyCode, rate: String) {
        val normalized = rate.trim().replace(',', '.')
        if (normalized.toBigDecimalOrNull()?.signum() != 1) throw AppException(ErrorCode.VALIDATION_FAILED)
        repository.updateFxRate(tripId, currency, normalized)
    }
}
