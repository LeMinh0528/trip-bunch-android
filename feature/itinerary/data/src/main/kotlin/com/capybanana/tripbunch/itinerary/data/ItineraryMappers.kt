package com.capybanana.tripbunch.itinerary.data

import com.capybanana.tripbunch.core.database.PlaceEntity
import com.capybanana.tripbunch.core.database.TripDayEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.Category
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.DayId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.Money
import com.capybanana.tripbunch.core.model.PlaceId
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.network.generated.models.EstType
import com.capybanana.tripbunch.core.network.generated.models.ExpenseCategory
import com.capybanana.tripbunch.core.network.generated.models.PlaceKind as ApiPlaceKind
import com.capybanana.tripbunch.core.network.generated.models.EstimatedCost as ApiEstimatedCost
import com.capybanana.tripbunch.core.network.generated.models.LatLng as ApiLatLng
import com.capybanana.tripbunch.core.network.generated.models.Place as ApiPlace
import com.capybanana.tripbunch.core.network.generated.models.TripDay as ApiTripDay
import com.capybanana.tripbunch.itinerary.domain.model.CostType
import com.capybanana.tripbunch.itinerary.domain.model.EstimatedCost
import com.capybanana.tripbunch.itinerary.domain.model.LatLng
import com.capybanana.tripbunch.itinerary.domain.model.Place
import com.capybanana.tripbunch.itinerary.domain.model.PlaceKind
import com.capybanana.tripbunch.itinerary.domain.model.TripDay
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val costList = ListSerializer(ApiEstimatedCost.serializer())

internal fun ApiTripDay.toEntity() = TripDayEntity(id.toString(), tripId.toString(), date.toString(), note, version)

internal fun ApiPlace.toEntity(json: Json) = PlaceEntity(
    id = id.toString(),
    tripId = tripId.toString(),
    dayId = dayId?.toString(),
    position = position,
    name = name,
    kind = kind.value,
    plannedStartTime = plannedStartTime,
    plannedDurationMin = plannedDurationMin,
    estimatedCosts = json.encodeToString(costList, estimatedCosts),
    note = note,
    url = url?.toString(),
    category = category.value,
    address = address,
    fromWishlist = fromWishlist,
    createdByMemberId = createdByMemberId.toString(),
    lat = location?.lat,
    lng = location?.lng,
    locationManual = location?.manual ?: false,
    createdAt = dbTime(createdAt.toInstant()),
    updatedAt = dbTime(updatedAt.toInstant()),
    deletedAt = deletedAt?.let { dbTime(it.toInstant()) },
    version = version,
)

/** Days are numbered by date order: "Ngày n" (rows come sorted by date). */
internal fun List<TripDayEntity>.toDomain() = mapIndexed { i, d ->
    TripDay(DayId(d.id), TripId(d.tripId), LocalDate.parse(d.date), index = i + 1, note = d.note)
}

/**
 * [rank]: order of the place among the trip's places by fractional-index key; the domain only needs an ordering.
 * [names]: shown name of each member id (Member.display_name).
 */
internal fun PlaceEntity.toDomain(
    rank: Int,
    voters: List<MemberId>,
    names: Map<String, String>,
    status: SyncStatus,
    json: Json,
) = Place(
    id = PlaceId(id),
    tripId = TripId(tripId),
    dayId = dayId?.let(::DayId),
    position = rank.toLong(),
    name = name,
    note = note,
    url = url,
    category = categoryOf(category),
    address = address,
    location = location(),
    kind = if (kind == ApiPlaceKind.BUDGET_ITEM.value) PlaceKind.BUDGET_ITEM else PlaceKind.PLACE,
    plannedStart = plannedStartTime?.let(LocalTime::parse),
    durationMin = plannedDurationMin,
    estimatedCosts = json.decodeFromString(costList, estimatedCosts).map { it.toDomain() },
    fromWishlist = fromWishlist,
    createdBy = MemberId(createdByMemberId),
    createdByName = names[createdByMemberId].orEmpty(),
    createdAt = Instant.parse(createdAt),
    voterIds = voters,
    version = version,
    syncStatus = status,
)

private fun ApiEstimatedCost.toDomain() = EstimatedCost(
    label = label,
    amount = Money(amount, CurrencyCode(currency)),
    type = if (type == EstType.PER_PERSON) CostType.PER_PERSON else CostType.TOTAL,
)

internal fun EstimatedCost.toApi() = ApiEstimatedCost(
    amount = amount.amount,
    currency = amount.currency.code,
    type = if (type == CostType.PER_PERSON) EstType.PER_PERSON else EstType.TOTAL,
    label = label,
)

internal fun LatLng.toApi() = ApiLatLng(lat = lat, lng = lng, manual = manual)

/** The row's point; both columns are set together (CHECK on the server). */
internal fun PlaceEntity.location(): LatLng? {
    val la = lat ?: return null
    val ln = lng ?: return null
    return LatLng(la, ln, locationManual)
}

internal fun List<EstimatedCost>.toJson(json: Json): String = json.encodeToString(costList, map { it.toApi() })

internal fun PlaceKind.toApi() = if (this == PlaceKind.BUDGET_ITEM) ApiPlaceKind.BUDGET_ITEM else ApiPlaceKind.PLACE

internal fun Category.toApi() = ExpenseCategory.entries.firstOrNull { it.value == key } ?: ExpenseCategory.OTHER

private fun categoryOf(key: String) = Category.entries.firstOrNull { it.key == key } ?: Category.DEFAULT

/** `ClockTime` of openapi: HH:MM. */
internal fun LocalTime.hhmm() = "%02d:%02d".format(hour, minute)

private const val KEY_DIGITS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"

/**
 * A fractional-index key strictly after [last] (FR-MAP-05), ASCII so String order = the server's byte order: bump the
 * last digit, or append one when it cannot be bumped (a longer string with [last] as prefix sorts after it).
 * ponytail: append-only (new place goes last); keys grow by one char per 62 appends at the end, add insert-between
 * when the UI gets drag-to-reorder.
 */
internal fun keyAfter(last: String?): String {
    if (last.isNullOrEmpty()) return "a0"
    val i = KEY_DIGITS.indexOf(last.last())
    return if (i in 0 until KEY_DIGITS.lastIndex) last.dropLast(1) + KEY_DIGITS[i + 1] else last + "V"
}
