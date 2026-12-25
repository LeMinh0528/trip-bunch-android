package com.capybanana.tripbunch.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction

/** The app's only RoomDatabase (MOBILE §2): local mirror of the signed-in user's trips + outbox + sync cursors. */
@Database(
    entities = [
        TripEntity::class,
        TripMemberEntity::class,
        TripFxRateEntity::class,
        PendingMutationEntity::class,
        SyncStateEntity::class,
        TripDayEntity::class,
        PlaceEntity::class,
        PlaceVoteEntity::class,
        ExpenseEntity::class,
        ExpensePayerEntity::class,
        ExpenseSplitEntity::class,
        SettlementEntity::class,
        HistoryEntryEntity::class,
        ChatMessageEntity::class,
        PrepItemEntity::class,
        PendingGeocodeEntity::class,
    ],
    // 2: itinerary, 3: expense, 4: settlements + history_page, 5: trips.chat_enabled + chat_messages, 6: places.lat/lng,
    // 7: prep_items, 8: places.location_manual + pending_geocodes. Destructive migration resets every sync cursor, so new
    // entities get pulled in full.
    version = 8,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trips(): TripDao
    abstract fun outbox(): OutboxDao
    abstract fun syncState(): SyncStateDao
    abstract fun itinerary(): ItineraryDao
    abstract fun expenses(): ExpenseDao
    abstract fun settlements(): SettlementDao
    abstract fun history(): HistoryDao
    abstract fun chat(): ChatDao
    abstract fun prep(): PrepDao

    /** One SQLite transaction: domain rows + outbox / cursor together (CODING_RULES §8.1). */
    suspend fun <R> transaction(block: suspend () -> R): R = withTransaction(block)
}

/**
 * ponytail: unreleased app, no migrations — a schema change wipes the local mirror (it re-downloads; the outbox is lost
 * too). Add Room migrations before the first store release.
 */
fun appDatabase(context: Context): AppDatabase =
    Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "tripbunch.db")
        .fallbackToDestructiveMigration()
        .build()
