package com.capybanana.tripbunch.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Local mirror tables of LOCAL_DATA_MODEL §12. Column names = JSON field names of api/openapi.yaml (Trip.me.* flattened
// to my_member_id, my_role, is_favorite, favorited_at). Times are ISO-8601 UTC text, dates YYYY-MM-DD, decimals text.
// Every 1.0.0 table is here (chat: text only); Sau 1.0.0 tables (check-in) join in their phase.

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val color: String,
    @ColumnInfo(name = "start_date") val startDate: String?,
    @ColumnInfo(name = "end_date") val endDate: String?,
    @ColumnInfo(name = "destination_name") val destinationName: String?,
    val timezone: String,
    @ColumnInfo(name = "base_currency") val baseCurrency: String,
    val status: String,
    @ColumnInfo(name = "member_count") val memberCount: Int,
    /** JSON Trip.member_preview[] (≤ 3: member_id, display_name, is_placeholder). */
    @ColumnInfo(name = "member_preview") val memberPreview: String?,
    @ColumnInfo(name = "my_member_id") val myMemberId: String,
    @ColumnInfo(name = "my_role") val myRole: String,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean,
    @ColumnInfo(name = "favorited_at") val favoritedAt: String?,
    /** Cached so the invite can be shared offline (FR-MEM-19). */
    @ColumnInfo(name = "join_url") val joinUrl: String?,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
    @ColumnInfo(name = "archived_at") val archivedAt: String?,
    @ColumnInfo(name = "deleted_at") val deletedAt: String?,
    val version: Int,
    /** Trip.chat_enabled (FR-CHAT-13): SCR-028 shows the chat FAB. */
    @ColumnInfo(name = "chat_enabled", defaultValue = "0") val chatEnabled: Boolean = false,
)

@Entity(tableName = "trip_members", indices = [Index(value = ["trip_id"], name = "trip_members_trip_idx")])
data class TripMemberEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    @ColumnInfo(name = "user_id") val userId: String?,
    @ColumnInfo(name = "display_name") val displayName: String,
    val nickname: String?,
    val role: String,
    @ColumnInfo(name = "is_placeholder") val isPlaceholder: Boolean,
    @ColumnInfo(name = "claimed_at") val claimedAt: String?,
    @ColumnInfo(name = "joined_at") val joinedAt: String,
    @ColumnInfo(name = "left_at") val leftAt: String?,
    @ColumnInfo(name = "merged_into_member_id") val mergedIntoMemberId: String?,
    val version: Int,
)

/** No version, no tombstone: the whole table of a trip is replaced on every receipt (LOCAL_DATA_MODEL §2). */
@Entity(tableName = "trip_fx_rates", primaryKeys = ["trip_id", "currency"])
data class TripFxRateEntity(
    @ColumnInfo(name = "trip_id") val tripId: String,
    val currency: String,
    @ColumnInfo(name = "rate_to_base") val rateToBase: String,
    @ColumnInfo(name = "updated_by_member_id") val updatedByMemberId: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

/** Client outbox (LOCAL_DATA_MODEL §5.1). status: queued / sending / rejected (checked in code: Room has no CHECK). */
@Entity(
    tableName = "pending_mutations",
    indices = [Index(value = ["trip_id", "created_at"], name = "pending_mutations_trip_idx")],
)
data class PendingMutationEntity(
    @PrimaryKey @ColumnInfo(name = "op_id") val opId: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    val entity: String,
    @ColumnInfo(name = "entity_id") val entityId: String,
    val op: String,
    val payload: String,
    @ColumnInfo(name = "base_version") val baseVersion: Int?,
    @ColumnInfo(name = "client_at") val clientAt: String,
    val status: String = "queued",
    val attempts: Int = 0,
    @ColumnInfo(name = "last_error") val lastError: String? = null,
    @ColumnInfo(name = "next_attempt_at") val nextAttemptAt: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: String,
)

/** Delta pull cursor per trip (LOCAL_DATA_MODEL §5.2). */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey @ColumnInfo(name = "trip_id") val tripId: String,
    val cursor: Long?,
    @ColumnInfo(name = "last_synced_at") val lastSyncedAt: String?,
)

// Itinerary (LOCAL_DATA_MODEL §12): trip_days, places (estimated_costs as JSON), place_votes (no version: replaced per place).

@Entity(tableName = "trip_days", indices = [Index(value = ["trip_id", "date"], unique = true, name = "trip_days_trip_date_uq")])
data class TripDayEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    val date: String,
    val note: String?,
    val version: Int,
)

@Entity(tableName = "places", indices = [Index(value = ["trip_id", "day_id", "position"], name = "places_trip_day_pos_idx")])
data class PlaceEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    @ColumnInfo(name = "day_id") val dayId: String?,
    /** Fractional index, compared byte-wise (ASCII keys, so String order is byte order). */
    val position: String,
    val name: String,
    val kind: String,
    @ColumnInfo(name = "planned_start_time") val plannedStartTime: String?,
    @ColumnInfo(name = "planned_duration_min") val plannedDurationMin: Int?,
    /** JSON array of openapi EstimatedCost. */
    @ColumnInfo(name = "estimated_costs") val estimatedCosts: String,
    val note: String?,
    val url: String?,
    val category: String,
    val address: String?,
    @ColumnInfo(name = "from_wishlist") val fromWishlist: Boolean,
    @ColumnInfo(name = "created_by_member_id") val createdByMemberId: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
    /** Set by a local delete still in the outbox; the row goes once the server accepts it. */
    @ColumnInfo(name = "deleted_at") val deletedAt: String?,
    val version: Int,
    /** Both null = no location on the map (FR-MAP-30). */
    val lat: Double? = null,
    val lng: Double? = null,
    /** API `location.manual`: a hand-placed pin, kept when the address changes. */
    @ColumnInfo(name = "location_manual") val locationManual: Boolean = false,
)

/** Local only, never synced: a place saved offline with an address but no point, geocoded once online (SCR-007). */
@Entity(tableName = "pending_geocodes")
data class PendingGeocodeEntity(
    @PrimaryKey @ColumnInfo(name = "place_id") val placeId: String,
    val address: String,
)

@Entity(tableName = "place_votes", primaryKeys = ["place_id", "member_id"])
data class PlaceVoteEntity(
    @ColumnInfo(name = "place_id") val placeId: String,
    @ColumnInfo(name = "member_id") val memberId: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
)

// Expense (LOCAL_DATA_MODEL §12): expenses + child payer / split lines, replaced together on every receipt.

@Entity(tableName = "expenses", indices = [Index(value = ["trip_id", "spent_at"], name = "expenses_trip_spent_idx")])
data class ExpenseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    val kind: String,
    val title: String,
    val amount: Long,
    val currency: String,
    @ColumnInfo(name = "fx_rate") val fxRate: String,
    @ColumnInfo(name = "fx_source") val fxSource: String?,
    @ColumnInfo(name = "amount_base") val amountBase: Long,
    val category: String,
    @ColumnInfo(name = "spent_at") val spentAt: String,
    @ColumnInfo(name = "split_method") val splitMethod: String,
    val note: String?,
    @ColumnInfo(name = "created_by_member_id") val createdByMemberId: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
    /** Set by a local delete still in the outbox; the row goes once the server accepts it. */
    @ColumnInfo(name = "deleted_at") val deletedAt: String?,
    val version: Int,
)

@Entity(tableName = "expense_payers", primaryKeys = ["expense_id", "member_id"])
data class ExpensePayerEntity(
    @ColumnInfo(name = "expense_id") val expenseId: String,
    @ColumnInfo(name = "member_id") val memberId: String,
    val amount: Long,
    @ColumnInfo(name = "amount_base") val amountBase: Long,
)

@Entity(tableName = "expense_splits", primaryKeys = ["expense_id", "member_id"])
data class ExpenseSplitEntity(
    @ColumnInfo(name = "expense_id") val expenseId: String,
    @ColumnInfo(name = "member_id") val memberId: String,
    @ColumnInfo(name = "input_value") val inputValue: String?,
    val amount: Long,
    @ColumnInfo(name = "amount_base") val amountBase: Long,
)

/** Read-only offline (mark-paid needs the network); no tombstone, a cancelled row has `status = cancelled`. */
@Entity(tableName = "settlements", indices = [Index(value = ["trip_id"], name = "settlements_trip_idx")])
data class SettlementEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    @ColumnInfo(name = "plan_round") val planRound: Int,
    @ColumnInfo(name = "from_member_id") val fromMemberId: String,
    @ColumnInfo(name = "to_member_id") val toMemberId: String,
    /** Minor units, trip base currency. */
    val amount: Long,
    val status: String,
    @ColumnInfo(name = "paid_at") val paidAt: String?,
    @ColumnInfo(name = "cancelled_at") val cancelledAt: String?,
    val version: Int,
)

/** The last loaded first history page of each trip (FR-HIS-09), replaced whole on every load; `data` is JSON text. */
@Entity(tableName = "history_page", indices = [Index(value = ["trip_id", "occurred_at"], name = "history_page_trip_idx")])
data class HistoryEntryEntity(
    @PrimaryKey @ColumnInfo(name = "event_id") val eventId: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    val category: String,
    val type: String,
    @ColumnInfo(name = "actor_member_id") val actorMemberId: String?,
    @ColumnInfo(name = "entity_id") val entityId: String,
    val data: String,
    @ColumnInfo(name = "occurred_at") val occurredAt: String,
)

/**
 * Group chat text messages (CHAT.md §4.1): pages loaded via `/messages`, delta-pulled ones, and my unsent ones (their
 * send state lives in `pending_mutations`). A pending message has the device time as `created_at` until the 2xx.
 */
@Entity(tableName = "chat_messages", indices = [Index(value = ["trip_id", "created_at", "id"], name = "chat_messages_trip_idx")])
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    @ColumnInfo(name = "sender_member_id") val senderMemberId: String,
    val body: String,
    val version: Int,
    @ColumnInfo(name = "created_at") val createdAt: String,
)

/**
 * Chuẩn bị (SCR-036): the trip's shared list. Mirrors `PrepItem`; my unsent changes are applied here at once (their
 * send state lives in `pending_mutations`), pulls skip rows with pending changes.
 */
@Entity(tableName = "prep_items", indices = [Index(value = ["trip_id"], name = "prep_items_trip_idx")])
data class PrepItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    /** `task` | `item`. */
    val kind: String,
    val title: String,
    val note: String?,
    @ColumnInfo(name = "assignee_member_id") val assigneeMemberId: String?,
    /** ISO date, task only. */
    @ColumnInfo(name = "due_date") val dueDate: String?,
    @ColumnInfo(name = "done_at") val doneAt: String?,
    @ColumnInfo(name = "done_by_member_id") val doneByMemberId: String?,
    @ColumnInfo(name = "created_by_member_id") val createdByMemberId: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
    val version: Int,
)
