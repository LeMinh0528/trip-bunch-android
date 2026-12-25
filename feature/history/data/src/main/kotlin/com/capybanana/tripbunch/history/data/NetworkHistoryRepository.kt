package com.capybanana.tripbunch.history.data

import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.database.HistoryEntryEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.network.generated.apis.HistoryApi
import com.capybanana.tripbunch.core.network.generated.models.HistoryCategory as ApiCategory
import com.capybanana.tripbunch.history.domain.HistoryRepository
import com.capybanana.tripbunch.history.domain.model.HistoryActor
import com.capybanana.tripbunch.history.domain.model.HistoryCategory
import com.capybanana.tripbunch.history.domain.model.HistoryEntry
import com.capybanana.tripbunch.history.domain.model.HistoryFilter
import com.capybanana.tripbunch.history.domain.model.HistoryPage
import com.capybanana.tripbunch.history.domain.model.HistoryTarget
import com.capybanana.tripbunch.history.domain.model.HistoryTargetKind
import com.capybanana.tripbunch.history.domain.model.HistoryType
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Instant
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import java.util.UUID

/**
 * `GET /trips/{id}/history`, online only (not in change_log). The unfiltered first page is kept in Room `history_page`
 * (replaced on every load) and shown, marked stale, when the network is gone (FR-HIS-09).
 */
internal class NetworkHistoryRepository(private val network: Network, private val db: AppDatabase) : HistoryRepository {
    private val api = network.api(::HistoryApi)
    private val dao = db.history()

    override suspend fun loadPage(tripId: TripId, filter: HistoryFilter, cursor: String?): HistoryPage {
        val rows = try {
            val page = network.call {
                api.listHistory(
                    UUID.fromString(tripId.value), filter.category?.let { c -> ApiCategory.entries.first { it.value == c.api } },
                    filter.actorMemberId?.let { UUID.fromString(it.value) }, cursor,
                )
            }
            val rows = page.items.map {
                HistoryEntryEntity(
                    eventId = it.eventId.toString(), tripId = it.tripId.toString(), category = it.category.value,
                    type = it.type, actorMemberId = it.actorMemberId?.toString(), entityId = it.entityId.toString(),
                    data = JsonObject(it.data).toString(), occurredAt = dbTime(it.occurredAt.toInstant()),
                )
            }
            if (cursor == null && filter == HistoryFilter()) dao.replacePage(tripId.value, rows)
            return HistoryPage(rows.mapNotNull { toDomain(it) }, page.nextCursor)
        } catch (e: AppException) {
            if (e.code != ErrorCode.NETWORK || cursor != null) throw e
            dao.page(tripId.value).ifEmpty { throw e }
        }
        val entries = rows.mapNotNull { toDomain(it) }.filter {
            (filter.category == null || it.type.category == filter.category) &&
                (filter.actorMemberId == null || it.actor.memberId == filter.actorMemberId)
        }
        return HistoryPage(entries, nextCursor = null, isStale = true)
    }

    /** Resolves names, days and the openable flag from Room, then builds the entry ([parseEntry]). */
    private suspend fun toDomain(row: HistoryEntryEntity): HistoryEntry? {
        val members = db.trips().observeMembers(row.tripId).first().associate { it.id to it.displayName }
        val days = db.itinerary().days(row.tripId).mapIndexed { i, d -> d.id to i + 1 }.toMap()
        val openable = when (row.category) {
            "expense" -> db.expenses().expense(row.entityId)?.let { it.deletedAt == null } == true
            "itinerary", "wishlist" -> db.itinerary().place(row.entityId) != null
            else -> true
        }
        val data = network.json.parseToJsonElement(row.data).jsonObject
        return parseEntry(row, data, { members[it].orEmpty() }, { days[it] }, db.trips().trip(row.tripId)?.baseCurrency, openable)
    }
}

/**
 * One server entry → the screen's entry, by the `type` / `data` table of BACKEND_CONTRACTS §12.6.1 (BR-HIS-01):
 * people are `*_member_id` resolved by [name], days are `*day_id` resolved to "Ngày n" by [dayIndex], `amount` is minor
 * units of `currency` (settlements: the trip's [baseCurrency]). Types the screen has no sentence for return null.
 * ponytail: no sentence yet for expense.deleted, trip.status_changed settling→settled, trip.updated other than dates,
 * trip.archived / unarchived / deleted, member.left / unassigned / merged, place.updated / moved, wishlist.updated /
 * deleted; add HistoryType + his_* strings to show them.
 */
internal fun parseEntry(
    row: HistoryEntryEntity,
    data: JsonObject,
    name: (String) -> String,
    dayIndex: (String) -> Int?,
    baseCurrency: String?,
    openable: Boolean,
): HistoryEntry? {
    fun money(o: JsonObject?, currency: String? = o?.str("currency")) =
        o?.long("amount")?.let { a -> currency?.let { Money(a, CurrencyCode(it)) } }
    fun person(key: String) = data.str(key)?.let(name)?.ifEmpty { null }
    fun day(key: String) = data.str(key)?.let(dayIndex)
    val base = HistoryEntry(
        eventId = row.eventId, tripId = TripId(row.tripId), type = HistoryType.PLAN_CREATED,
        actor = HistoryActor(row.actorMemberId?.let(::MemberId), row.actorMemberId?.let(name).orEmpty()),
        occurredAt = Instant.parse(row.occurredAt),
    )
    fun target(kind: HistoryTargetKind) = HistoryTarget(kind, row.entityId, openable)
    return when (row.type) {
        "expense.created" -> base.copy(
            type = HistoryType.EXPENSE_CREATED, target = target(HistoryTargetKind.EXPENSE), title = data.str("title"), amount = money(data),
        )
        "expense.updated" -> {
            val before = data["before"] as? JsonObject
            val amountChanged = money(before) != money(data)
            base.copy(
                type = HistoryType.EXPENSE_UPDATED, target = target(HistoryTargetKind.EXPENSE), title = data.str("title"),
                amount = money(data), oldAmount = if (amountChanged) money(before) else null,
                // Same amount: the edit is the title (or kind); show old → new title.
                oldValue = before?.str("title"), newValue = data.str("title"),
            )
        }
        "settlement.paid", "settlement.unpaid" -> base.copy(
            type = if (row.type == "settlement.paid") HistoryType.SETTLEMENT_PAID else HistoryType.SETTLEMENT_UNPAID,
            target = target(HistoryTargetKind.SETTLEMENT), amount = money(data, baseCurrency), counterpartName = person("to_member_id"),
        )
        "settlement.plan_created" -> base.copy(type = HistoryType.PLAN_CREATED)
        "settlement.all_paid" -> base.copy(type = HistoryType.PLAN_ALL_PAID)
        "trip.status_changed" -> when {
            data.str("to") == "settling" -> base.copy(type = HistoryType.TRIP_ENDED)
            data.str("to") == "ongoing" && data.str("from") == "settling" -> base.copy(type = HistoryType.TRIP_REOPENED)
            data.str("to") == "ongoing" -> base.copy(type = HistoryType.TRIP_STARTED)
            else -> null
        }
        "trip.updated" -> {
            val changed = data["changed"] as? JsonObject ?: return null
            val start = changed["start_date"] as? JsonObject
            val end = changed["end_date"] as? JsonObject
            if (start == null && end == null) return null
            // Only the changed ends, ISO as sent ("2026-10-12 – 2026-10-14"; "" = no date).
            // ponytail: dates are not locale-formatted; format in the UI if testers ask.
            fun side(key: String) = listOfNotNull(start?.str(key), end?.str(key)).filter { it.isNotEmpty() }.joinToString(" – ")
            base.copy(type = HistoryType.TRIP_DATES_CHANGED, oldValue = side("before"), newValue = side("after"))
        }
        "member.joined", "member.claimed" -> base.copy(
            type = HistoryType.MEMBER_APPROVED, target = target(HistoryTargetKind.MEMBER), counterpartName = person("member_id"),
        )
        "member.placeholder_added" -> base.copy(
            type = HistoryType.MEMBER_PLACEHOLDER_ADDED, target = target(HistoryTargetKind.MEMBER), counterpartName = data.str("name"),
        )
        "member.removed" -> base.copy(
            type = HistoryType.MEMBER_REMOVED, target = target(HistoryTargetKind.MEMBER), counterpartName = person("member_id"),
        )
        "member.owner_transferred" -> base.copy(
            type = HistoryType.MEMBER_OWNER_TRANSFERRED, target = target(HistoryTargetKind.MEMBER), counterpartName = person("to_member_id"),
        )
        "place.created" -> base.copy(
            type = HistoryType.PLACE_CREATED, target = target(HistoryTargetKind.PLACE), title = data.str("name"), dayIndex = day("day_id"),
        )
        "place.deleted" -> base.copy(
            type = HistoryType.PLACE_DELETED, target = target(HistoryTargetKind.PLACE), title = data.str("name"), dayIndex = day("day_id"),
        )
        "wishlist.added" -> base.copy(type = HistoryType.WISHLIST_ADDED, target = target(HistoryTargetKind.PLACE), title = data.str("name"))
        "wishlist.scheduled" -> base.copy(
            type = HistoryType.WISHLIST_SCHEDULED, target = target(HistoryTargetKind.PLACE), title = data.str("name"), dayIndex = day("to_day_id"),
        )
        "wishlist.unscheduled" -> base.copy(
            type = HistoryType.WISHLIST_UNSCHEDULED, target = target(HistoryTargetKind.PLACE), title = data.str("name"), dayIndex = day("from_day_id"),
        )
        // Chuẩn bị (SCR-036): no target to open; "assigned" to myself = took it, to nobody = dropped it.
        "prep.created" -> base.copy(type = HistoryType.PREP_CREATED, title = data.str("title"))
        "prep.assigned" -> when (val to = data.str("assignee_member_id")) {
            null -> base.copy(type = HistoryType.PREP_UNASSIGNED, title = data.str("title"))
            row.actorMemberId -> base.copy(type = HistoryType.PREP_CLAIMED, title = data.str("title"))
            else -> base.copy(type = HistoryType.PREP_ASSIGNED, title = data.str("title"), counterpartName = name(to).ifEmpty { null })
        }
        "prep.done" -> base.copy(type = HistoryType.PREP_DONE, title = data.str("title"))
        "prep.undone" -> base.copy(type = HistoryType.PREP_UNDONE, title = data.str("title"))
        "prep.deleted" -> base.copy(type = HistoryType.PREP_DELETED, title = data.str("title"))
        else -> null
    }
}

private val HistoryCategory.api: String get() = name.lowercase()

private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull

fun historyRepository(network: Network, db: AppDatabase): HistoryRepository = NetworkHistoryRepository(network, db)
