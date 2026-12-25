package com.capybanana.tripbunch.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Query("SELECT * FROM trips WHERE deleted_at IS NULL")
    fun observeTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE id = :id AND deleted_at IS NULL")
    fun observeTrip(id: String): Flow<TripEntity?>

    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun trip(id: String): TripEntity?

    @Query("SELECT id FROM trips")
    suspend fun tripIds(): List<String>

    @Query("SELECT id, title FROM trips")
    suspend fun titles(): List<TripTitle>

    @Upsert
    suspend fun upsertTrip(trip: TripEntity)

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteTrip(id: String)

    @Query("UPDATE trips SET is_favorite = :favorite, favorited_at = :at WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, at: String?)

    @Query("UPDATE trips SET join_url = :url WHERE id = :id")
    suspend fun setJoinUrl(id: String, url: String)

    @Query("SELECT * FROM trip_members WHERE trip_id = :tripId")
    fun observeMembers(tripId: String): Flow<List<TripMemberEntity>>

    @Query("SELECT * FROM trip_members WHERE id = :id")
    suspend fun member(id: String): TripMemberEntity?

    @Upsert
    suspend fun upsertMembers(members: List<TripMemberEntity>)

    @Query("DELETE FROM trip_members WHERE id = :id")
    suspend fun deleteMember(id: String)

    @Query("DELETE FROM trip_members WHERE trip_id = :tripId")
    suspend fun deleteMembers(tripId: String)

    /** listMembers is the whole list of the trip: replace it. */
    @Transaction
    suspend fun replaceMembers(tripId: String, members: List<TripMemberEntity>) {
        deleteMembers(tripId)
        upsertMembers(members)
    }

    @Query("SELECT * FROM trip_fx_rates WHERE trip_id = :tripId")
    fun observeFxRates(tripId: String): Flow<List<TripFxRateEntity>>

    @Query("DELETE FROM trip_fx_rates WHERE trip_id = :tripId")
    suspend fun deleteFxRates(tripId: String)

    @Insert
    suspend fun insertFxRates(rates: List<TripFxRateEntity>)

    @Transaction
    suspend fun replaceFxRates(tripId: String, rates: List<TripFxRateEntity>) {
        deleteFxRates(tripId)
        insertFxRates(rates)
    }
}

data class TripTitle(val id: String, val title: String)

@Dao
interface OutboxDao {
    @Insert
    suspend fun insert(mutation: PendingMutationEntity)

    @Query("SELECT * FROM pending_mutations ORDER BY created_at, op_id")
    fun observeAll(): Flow<List<PendingMutationEntity>>

    @Query("SELECT * FROM pending_mutations ORDER BY created_at, op_id")
    suspend fun all(): List<PendingMutationEntity>

    /** Queue head of a trip: the oldest row in any status (LOCAL_DATA_MODEL §12). */
    @Query("SELECT * FROM pending_mutations WHERE trip_id = :tripId ORDER BY created_at, op_id LIMIT 1")
    suspend fun head(tripId: String): PendingMutationEntity?

    @Query("SELECT DISTINCT trip_id FROM pending_mutations")
    suspend fun tripIds(): List<String>

    @Query("SELECT * FROM pending_mutations WHERE op_id = :opId")
    suspend fun get(opId: String): PendingMutationEntity?

    @Query("SELECT COUNT(*) FROM pending_mutations WHERE trip_id = :tripId AND entity = :entity")
    suspend fun count(tripId: String, entity: String): Int

    @Query("UPDATE pending_mutations SET status = 'sending', attempts = attempts + 1 WHERE op_id = :opId")
    suspend fun markSending(opId: String)

    @Query("UPDATE pending_mutations SET status = 'queued', next_attempt_at = :nextAttemptAt, last_error = :error WHERE op_id = :opId")
    suspend fun markQueued(opId: String, nextAttemptAt: String?, error: String?)

    @Query("UPDATE pending_mutations SET status = 'rejected', last_error = :error WHERE op_id = :opId")
    suspend fun markRejected(opId: String, error: String)

    /** App killed while sending (AC-SYNC-03): back to queued before the engine runs. */
    @Query("UPDATE pending_mutations SET status = 'queued' WHERE status = 'sending'")
    suspend fun resetStuckSending()

    @Query("DELETE FROM pending_mutations WHERE op_id = :opId")
    suspend fun delete(opId: String)
}

@Dao
interface SyncStateDao {
    @Query("SELECT * FROM sync_state WHERE trip_id = :tripId")
    suspend fun get(tripId: String): SyncStateEntity?

    @Upsert
    suspend fun upsert(state: SyncStateEntity)

    @Query("DELETE FROM sync_state WHERE trip_id = :tripId")
    suspend fun delete(tripId: String)
}

@Dao
interface ItineraryDao {
    @Query("SELECT * FROM trip_days WHERE trip_id = :tripId ORDER BY date")
    fun observeDays(tripId: String): Flow<List<TripDayEntity>>

    @Query("SELECT * FROM trip_days WHERE trip_id = :tripId ORDER BY date")
    suspend fun days(tripId: String): List<TripDayEntity>

    @Query("SELECT * FROM trip_days WHERE id = :id")
    suspend fun day(id: String): TripDayEntity?

    @Upsert
    suspend fun upsertDay(day: TripDayEntity)

    @Query("DELETE FROM trip_days WHERE id = :id")
    suspend fun deleteDay(id: String)

    @Query("SELECT * FROM places WHERE trip_id = :tripId AND deleted_at IS NULL")
    fun observePlaces(tripId: String): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places WHERE id = :id AND deleted_at IS NULL")
    fun observePlace(id: String): Flow<PlaceEntity?>

    @Query("SELECT * FROM places WHERE trip_id = :tripId AND deleted_at IS NULL")
    suspend fun places(tripId: String): List<PlaceEntity>

    @Query("SELECT * FROM places WHERE id = :id")
    suspend fun place(id: String): PlaceEntity?

    @Query("SELECT name FROM places WHERE id IN (:ids)")
    suspend fun names(ids: List<String>): List<String>

    @Upsert
    suspend fun upsertPlace(place: PlaceEntity)

    @Query("DELETE FROM places WHERE id = :id")
    suspend fun deletePlace(id: String)

    @Upsert
    suspend fun upsertPendingGeocode(row: PendingGeocodeEntity)

    @Query("SELECT * FROM pending_geocodes")
    suspend fun pendingGeocodes(): List<PendingGeocodeEntity>

    @Query("DELETE FROM pending_geocodes WHERE place_id = :placeId")
    suspend fun deletePendingGeocode(placeId: String)

    @Query("SELECT * FROM place_votes WHERE place_id IN (SELECT id FROM places WHERE trip_id = :tripId)")
    fun observeTripVotes(tripId: String): Flow<List<PlaceVoteEntity>>

    @Query("SELECT * FROM place_votes WHERE place_id = :placeId")
    fun observeVotes(placeId: String): Flow<List<PlaceVoteEntity>>

    @Insert(onConflict = androidx.room.OnConflictStrategy.IGNORE)
    suspend fun insertVotes(votes: List<PlaceVoteEntity>)

    @Query("DELETE FROM place_votes WHERE place_id = :placeId AND member_id = :memberId")
    suspend fun deleteVote(placeId: String, memberId: String)

    @Query("DELETE FROM place_votes WHERE place_id = :placeId")
    suspend fun deleteVotes(placeId: String)

    @Transaction
    suspend fun replaceVotes(placeId: String, votes: List<PlaceVoteEntity>) {
        deleteVotes(placeId)
        insertVotes(votes)
    }

    /** A full reload or a trip I left: votes first (they have no trip_id), then places and days. */
    @Transaction
    suspend fun clearTrip(tripId: String) {
        clearTripVotes(tripId)
        clearTripPlaces(tripId)
        clearTripDays(tripId)
    }

    @Query("DELETE FROM place_votes WHERE place_id IN (SELECT id FROM places WHERE trip_id = :tripId)")
    suspend fun clearTripVotes(tripId: String)

    @Query("DELETE FROM places WHERE trip_id = :tripId")
    suspend fun clearTripPlaces(tripId: String)

    @Query("DELETE FROM trip_days WHERE trip_id = :tripId")
    suspend fun clearTripDays(tripId: String)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE trip_id = :tripId AND deleted_at IS NULL")
    fun observeExpenses(tripId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expense_payers WHERE expense_id IN (SELECT id FROM expenses WHERE trip_id = :tripId)")
    fun observePayers(tripId: String): Flow<List<ExpensePayerEntity>>

    @Query("SELECT * FROM expense_splits WHERE expense_id IN (SELECT id FROM expenses WHERE trip_id = :tripId)")
    fun observeSplits(tripId: String): Flow<List<ExpenseSplitEntity>>

    @Query("SELECT trip_id FROM expenses WHERE id = :id")
    fun observeTripOf(id: String): Flow<String?>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun expense(id: String): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE trip_id = :tripId")
    suspend fun expenses(tripId: String): List<ExpenseEntity>

    @Query("SELECT * FROM expense_payers WHERE expense_id = :id")
    suspend fun payers(id: String): List<ExpensePayerEntity>

    @Query("SELECT * FROM expense_splits WHERE expense_id = :id")
    suspend fun splits(id: String): List<ExpenseSplitEntity>

    @Upsert
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Insert
    suspend fun insertPayers(payers: List<ExpensePayerEntity>)

    @Insert
    suspend fun insertSplits(splits: List<ExpenseSplitEntity>)

    @Query("DELETE FROM expense_payers WHERE expense_id = :id")
    suspend fun deletePayers(id: String)

    @Query("DELETE FROM expense_splits WHERE expense_id = :id")
    suspend fun deleteSplits(id: String)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteRow(id: String)

    /** An expense and its lines are always written together (LOCAL_DATA_MODEL §2). */
    @Transaction
    suspend fun put(expense: ExpenseEntity, payers: List<ExpensePayerEntity>, splits: List<ExpenseSplitEntity>) {
        upsertExpense(expense)
        deletePayers(expense.id)
        deleteSplits(expense.id)
        insertPayers(payers)
        insertSplits(splits)
    }

    @Transaction
    suspend fun delete(id: String) {
        deletePayers(id)
        deleteSplits(id)
        deleteRow(id)
    }

    /** The trip's locked rate of [currency] (decides `fx_source` = trip, FR-EXP-06). */
    @Query("SELECT rate_to_base FROM trip_fx_rates WHERE trip_id = :tripId AND currency = :currency")
    suspend fun tripRate(tripId: String, currency: String): String?

    /** Trips that have at least one live expense: the base currency is locked (FR-TRIP-03). */
    @Query("SELECT DISTINCT trip_id FROM expenses WHERE deleted_at IS NULL")
    fun observeTripsWithExpenses(): Flow<List<String>>
}

@Dao
interface SettlementDao {
    @Query("SELECT * FROM settlements WHERE trip_id = :tripId")
    fun observeSettlements(tripId: String): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements WHERE id = :id")
    suspend fun settlement(id: String): SettlementEntity?

    @Upsert
    suspend fun upsert(settlement: SettlementEntity)

    @Query("DELETE FROM settlements WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM settlements WHERE trip_id = :tripId")
    suspend fun deleteTrip(tripId: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_page WHERE trip_id = :tripId ORDER BY occurred_at DESC")
    suspend fun page(tripId: String): List<HistoryEntryEntity>

    @Query("DELETE FROM history_page WHERE trip_id = :tripId")
    suspend fun deleteTrip(tripId: String)

    @Insert
    suspend fun insert(entries: List<HistoryEntryEntity>)

    @Transaction
    suspend fun replacePage(tripId: String, entries: List<HistoryEntryEntity>) {
        deleteTrip(tripId)
        insert(entries)
    }
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages WHERE trip_id = :tripId ORDER BY created_at, id")
    fun observeMessages(tripId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE id = :id")
    suspend fun message(id: String): ChatMessageEntity?

    @Upsert
    suspend fun upsert(messages: List<ChatMessageEntity>)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM chat_messages WHERE trip_id = :tripId")
    suspend fun deleteTrip(tripId: String)
}

@Dao
interface PrepDao {
    @Query("SELECT * FROM prep_items WHERE trip_id = :tripId ORDER BY created_at, id")
    fun observeItems(tripId: String): Flow<List<PrepItemEntity>>

    @Query("SELECT * FROM prep_items WHERE id = :id")
    suspend fun item(id: String): PrepItemEntity?

    @Upsert
    suspend fun upsert(item: PrepItemEntity)

    @Query("DELETE FROM prep_items WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM prep_items WHERE trip_id = :tripId")
    suspend fun items(tripId: String): List<PrepItemEntity>

    @Query("DELETE FROM prep_items WHERE trip_id = :tripId")
    suspend fun deleteTrip(tripId: String)
}
