package com.capybanana.tripbunch.trip.data

import com.capybanana.tripbunch.core.database.TripEntity
import com.capybanana.tripbunch.core.database.TripFxRateEntity
import com.capybanana.tripbunch.core.database.TripMemberEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.SyncStatus
import com.capybanana.tripbunch.core.model.TripColor
import com.capybanana.tripbunch.core.model.TripIcon
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.core.model.TripStatus
import com.capybanana.tripbunch.core.network.generated.models.JoinRequest as ApiJoinRequest
import com.capybanana.tripbunch.core.network.generated.models.Member as ApiMember
import com.capybanana.tripbunch.core.network.generated.models.Trip as ApiTrip
import com.capybanana.tripbunch.core.network.generated.models.TripColor as ApiTripColor
import com.capybanana.tripbunch.core.network.generated.models.TripFxRates as ApiTripFxRates
import com.capybanana.tripbunch.core.network.generated.models.TripIcon as ApiTripIcon
import com.capybanana.tripbunch.trip.domain.model.JoinRequest
import com.capybanana.tripbunch.trip.domain.model.JoinRequestStatus
import com.capybanana.tripbunch.trip.domain.model.Member
import com.capybanana.tripbunch.trip.domain.model.MemberPreview
import com.capybanana.tripbunch.trip.domain.model.MyJoinRequest
import com.capybanana.tripbunch.trip.domain.model.Trip
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toKotlinInstant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.OffsetDateTime
import java.util.UUID

// API (generated) → Room row → domain. Room columns follow LOCAL_DATA_MODEL §12.

/** [keep]: the local row, for what the payload does not carry (join_url). */
internal fun ApiTrip.toEntity(keep: TripEntity?) = TripEntity(
    id = id.toString(),
    title = title,
    description = description,
    icon = icon.value,
    color = color.value,
    startDate = startDate?.toString(),
    endDate = endDate?.toString(),
    destinationName = destinationName,
    timezone = timezone,
    baseCurrency = baseCurrency,
    status = status.value,
    memberCount = memberCount ?: 1,
    memberPreview = memberPreview?.let { list ->
        buildJsonArray {
            list.forEach {
                add(buildJsonObject {
                    put("member_id", it.memberId.toString())
                    put("display_name", it.displayName)
                    put("is_placeholder", it.isPlaceholder)
                })
            }
        }.toString()
    },
    myMemberId = me.memberId.toString(),
    myRole = me.role.value,
    isFavorite = me.isFavorite,
    favoritedAt = me.favoritedAt?.db(),
    joinUrl = keep?.joinUrl,
    createdAt = createdAt.db(),
    updatedAt = updatedAt.db(),
    archivedAt = archivedAt?.db(),
    deletedAt = deletedAt?.db(),
    version = version,
    chatEnabled = chatEnabled,
)

internal fun ApiMember.toEntity() = TripMemberEntity(
    id = id.toString(),
    tripId = tripId.toString(),
    userId = userId?.toString(),
    displayName = displayName,
    nickname = nickname,
    role = role.value,
    isPlaceholder = isPlaceholder,
    claimedAt = claimedAt?.db(),
    joinedAt = joinedAt.db(),
    leftAt = leftAt?.db(),
    mergedIntoMemberId = mergedIntoMemberId?.toString(),
    version = version,
)

internal fun ApiTripFxRates.toEntities(tripId: String) = items.map {
    TripFxRateEntity(tripId, it.currency, it.rateToBase, it.updatedByMemberId.toString(), it.updatedAt.db())
}

internal fun TripEntity.toDomain(favoriteSync: SyncStatus, hasExpenses: Boolean) = Trip(
    id = TripId(id),
    title = title,
    icon = TripIcon.fromKey(icon),
    color = TripColor.fromKey(color),
    description = description,
    startDate = startDate?.let(LocalDate::parse),
    endDate = endDate?.let(LocalDate::parse),
    destinationName = destinationName,
    timeZone = runCatching { TimeZone.of(timezone) }.getOrDefault(TimeZone.currentSystemDefault()),
    baseCurrency = CurrencyCode(baseCurrency),
    status = TripStatus.valueOf(status.uppercase()),
    archivedAt = archivedAt?.let(Instant::parse),
    myMemberId = MemberId(myMemberId),
    myRole = MemberRole.valueOf(myRole.uppercase()),
    isFavorite = isFavorite,
    favoritedAt = favoritedAt?.let(Instant::parse),
    joinUrl = joinUrl,
    // The API Trip has no has_expenses: read from local expenses (the server still refuses with 422).
    hasExpenses = hasExpenses,
    version = version,
    favoriteSyncStatus = favoriteSync,
    memberCount = memberCount,
    chatEnabled = chatEnabled,
    memberPreview = memberPreview?.let { json ->
        Json.parseToJsonElement(json).jsonArray.map {
            val o = it.jsonObject
            MemberPreview(
                MemberId(o["member_id"]!!.jsonPrimitive.content),
                o["display_name"]!!.jsonPrimitive.content,
                o["is_placeholder"]!!.jsonPrimitive.boolean,
            )
        }
    }.orEmpty(),
)

internal fun TripMemberEntity.toDomain(me: String?) = Member(
    id = MemberId(id),
    tripId = TripId(tripId),
    displayName = displayName,
    role = MemberRole.valueOf(role.uppercase()),
    isPlaceholder = isPlaceholder,
    isClaimed = claimedAt != null,
    isMe = userId != null && userId == me,
    // A merged placeholder has left too (FR-MEM-05).
    leftAt = (leftAt ?: mergedIntoMemberId?.let { joinedAt })?.let(Instant::parse),
)

internal fun ApiJoinRequest.toDomain() = JoinRequest(
    id = JoinRequestId(id.toString()),
    tripId = TripId(tripId.toString()),
    requesterName = requesterName,
    claimMemberId = claimMemberId?.let { MemberId(it.toString()) },
    claimName = placeholderName,
    newDisplayName = displayName,
    createdAt = createdAt.toInstant().toKotlinInstant(),
)

internal fun ApiJoinRequest.toMine() = MyJoinRequest(
    id = JoinRequestId(id.toString()),
    status = JoinRequestStatus.valueOf(status.name),
    claimMemberId = claimMemberId?.let { MemberId(it.toString()) },
    displayName = displayName ?: placeholderName.orEmpty(),
    createdAt = createdAt.toInstant().toKotlinInstant(),
    isPlaceholderTaken = rejectReason == ApiJoinRequest.RejectReason.PLACEHOLDER_TAKEN,
)

internal fun TripIcon.toApi(): ApiTripIcon = ApiTripIcon.entries.first { it.value == key }

internal fun TripColor.toApi(): ApiTripColor = ApiTripColor.entries.first { it.value == key }

private fun OffsetDateTime.db(): String = dbTime(toInstant())

/** Server ids are UUIDs; anything else (sample ids of other in-memory domains) cannot exist on the server. */
internal fun TripId.uuid(): UUID = uuidOf(value)

internal fun uuidOf(value: String): UUID =
    runCatching { UUID.fromString(value) }.getOrElse {
        throw com.capybanana.tripbunch.core.model.AppException(com.capybanana.tripbunch.core.model.ErrorCode.NOT_FOUND)
    }
