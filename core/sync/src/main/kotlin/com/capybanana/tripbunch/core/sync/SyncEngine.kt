package com.capybanana.tripbunch.core.sync

import android.content.Context
import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.database.PendingMutationEntity
import com.capybanana.tripbunch.core.database.SyncStateEntity
import com.capybanana.tripbunch.core.database.dbTime
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.network.Network
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.toJavaInstant
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** One delta-pull item (`ChangeItem`, openapi): [data] is the latest entity as JSON, null on delete. */
data class ChangeItem(val seq: Long, val entity: String, val op: String, val id: String, val version: Int?, val data: JsonObject?) {
    val isDelete: Boolean get() = op == "delete"
}

/** One outbox row (`pending_mutations`) as the data module that owns [entity] sees it. */
data class Mutation(
    val opId: String,
    val tripId: String,
    val entity: SyncEntity,
    val entityId: String,
    val op: SyncOp,
    /** JSON of the openapi request body. */
    val payload: String,
    val baseVersion: Int?,
    val clientAt: Instant,
)

/**
 * What a domain data module plugs into the engine (CODING_RULES §2.2 "<D>MutationHandler"): the change_log entities it
 * stores and the outbox entities it sends. Called inside the engine's Room transaction except [send].
 */
interface SyncParticipant {
    /** `ChangeEntity` names this module stores (e.g. trips, trip_members). */
    val entities: Set<String>

    /** Outbox entities this module sends (Domain Requirements §9.2). */
    val outbox: Set<SyncEntity> get() = emptySet()

    /** Applies one change (version rules: LOCAL_DATA_MODEL §2). */
    suspend fun apply(item: ChangeItem)

    /** Deletes this module's rows of the trip: before a full reload ([gone] = false), or when I left / it was deleted. */
    suspend fun clearTrip(tripId: String, gone: Boolean)

    /** Sends one outbox row; returns the local write of its 2xx response, committed with the row's deletion. */
    suspend fun send(mutation: Mutation): suspend () -> Unit = error("${mutation.entity} has no sender")

    /** 409 VERSION_CONFLICT: overwrite the local row with `details.current` (JSON text), server wins (FR-SYNC-04). */
    suspend fun applyCurrent(mutation: Mutation, current: String?) {}

    /** Outbox entities whose 409 this module explains itself (its own snackbar instead of `sync_taken_latest`). */
    val explainsConflicts: Set<SyncEntity> get() = emptySet()

    /** What SCR-025 shows for the row. */
    suspend fun label(mutation: Mutation): String = mutation.entityId

    /** "Huỷ" in SCR-025 dropped the row: undo local-only state (a chat message that was never sent). */
    suspend fun discarded(mutation: Mutation) {}
}

/**
 * The sync engine of MOBILE §2.1 / Domain Requirements §9: outbox sent in order per trip, delta pull per trip with a
 * cursor, every received page applied to Room in one transaction. Runs on start, after each write ([record]), when the
 * app comes to the foreground or the network returns ([requestSync]), from the periodic worker ([syncNow]), and for
 * one trip when the realtime socket says it changed ([requestTrip]).
 *
 * ponytail: one loop for all trips, trips one after another (docs allow trips in parallel); a full run pulls every trip.
 * Fine for the handful of trips a user has.
 * A participant added in a later phase must reset cursors (bump the Room version: destructive migration = full reload),
 * or changes of its entities already skipped by old cursors are never pulled.
 */
class SyncEngine(
    context: Context,
    internal val db: AppDatabase,
    private val network: Network,
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.System,
) {
    private val prefs = context.applicationContext.getSharedPreferences("sync", Context.MODE_PRIVATE)
    internal val participants = mutableListOf<SyncParticipant>()
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val fullRun = AtomicBoolean(false)
    private val dirtyTrips: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val mutex = Mutex()
    private var retryJob: Job? = null
    private val lastCreatedAt = AtomicLong(0)

    private val _conflicts = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** A queued change lost to a newer server copy (409): :app shows `sync_taken_latest` (FR-SYNC-04). */
    val conflicts: SharedFlow<Unit> = _conflicts

    private val remote = RemoteEvents(db)

    /** What other members just did, emitted after the pull that brought it committed: :app shows a banner (14-notify). */
    val events: SharedFlow<RemoteEvent> = remote.events

    /** A banner found outside a pull (a new join request). */
    fun emit(event: RemoteEvent) = remote.emit(event)

    /** Set by the trip data module: realtime `join_request.changed` (trip id, request id), Owner only, not in the pull. */
    var joinRequestChanged: (suspend (String, String) -> Unit)? = null

    /** Set by the trip data module: refreshes the list of my trips into Room (listTrips) and forgets trips I left. */
    var tripIndex: (suspend () -> Unit)? = null

    fun register(participant: SyncParticipant) {
        participants += participant
    }

    /** Starts the loop. Local data belongs to one account: a different (or no) signed-in user wipes it. */
    fun start() {
        scope.launch(Dispatchers.IO) {
            db.outbox().resetStuckSending()
            // Expired session (error-states §4.1): same owner, data kept, sync paused until signed in again.
            network.session.session.map { it?.user?.id?.toString() to (it?.expired == true) }.distinctUntilChanged().collect { (user, expired) ->
                val owner = prefs.getString(OWNER, null)
                if (owner != user) {
                    if (owner != null) db.clearAllTables()
                    prefs.edit().putString(OWNER, user).apply()
                }
                if (user != null && !expired) requestSync()
            }
        }
        scope.launch(Dispatchers.IO) {
            for (signal in wake) {
                try {
                    runOnce(full = fullRun.getAndSet(false))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Next trigger retries; per-row failures are already recorded in the outbox.
                }
            }
        }
    }

    /** Non-blocking: coalesces into one run over every trip. */
    fun requestSync() {
        fullRun.set(true)
        wake.trySend(Unit)
    }

    /** Non-blocking: send the outbox of and pull only [tripId] (a realtime message for it); joins any pending run. */
    fun requestTrip(tripId: String) {
        dirtyTrips += tripId
        wake.trySend(Unit)
    }

    /** One full run, for the periodic background worker. */
    suspend fun syncNow() = runOnce(full = true)

    /**
     * Offline-capable write (FR-SYNC-02): [localWrite] and the outbox row in one transaction, then a sync is requested.
     * [payload] is the JSON of the openapi request body.
     */
    suspend fun record(
        tripId: String,
        entity: SyncEntity,
        entityId: String,
        op: SyncOp,
        payload: String,
        baseVersion: Int? = null,
        localWrite: suspend () -> Unit,
    ) {
        val clientAt = clock.now()
        db.transaction {
            localWrite()
            db.outbox().insert(
                PendingMutationEntity(
                    opId = UUID.randomUUID().toString(),
                    tripId = tripId,
                    entity = entity.name.lowercase(),
                    entityId = entityId,
                    op = op.name.lowercase(),
                    payload = payload,
                    baseVersion = baseVersion,
                    clientAt = dbTime(clientAt.toJavaInstant()),
                    createdAt = nextCreatedAt(clientAt),
                ),
            )
        }
        requestSync()
    }

    /** Strictly increasing within the process, so two writes in the same millisecond keep their order (FR-SYNC-03). */
    private fun nextCreatedAt(now: Instant): String {
        val millis = lastCreatedAt.updateAndGet { last -> maxOf(now.toEpochMilliseconds(), last + 1) }
        return dbTime(java.time.Instant.ofEpochMilli(millis))
    }

    private suspend fun runOnce(full: Boolean) = mutex.withLock {
        // Taken before the checks below: trips dropped by an early return are covered by the full run that follows
        // sign-in / account switch (start() requests one).
        val only = dirtyTrips.toSet().also { dirtyTrips.removeAll(it) }
        val session = network.session.currentBlocking()
        if (session == null || session.expired || network.upgradeRequired.value) return@withLock
        // Account switch in flight: the local data still belongs to the old owner. The session collector in start()
        // wipes it, records the new owner, then requests a sync; never send the old outbox with the new account.
        if (prefs.getString(OWNER, null) != session.user.id.toString()) return@withLock
        // Trip rows before tripIndex / pull refresh them: status and archive transitions are read against these.
        val before = db.trips().observeTrips().first().associateBy { it.id }
        val trips = if (full) {
            try {
                tripIndex?.invoke()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Offline / server error: sync what is already local.
            }
            (db.trips().tripIds() + db.outbox().tripIds()).distinct()
        } else {
            only.filter { db.trips().trip(it) != null } // a trip forgotten since the message: nothing to pull
        }
        for (tripId in trips) {
            if (!sendOutbox(tripId)) return@withLock
            val changed = pull(tripId)
            remote.resolve(tripId, before[tripId], changed)
        }
        scheduleRetry()
    }

    /** Sends the trip's queue head until it is empty, waiting, or rejected. False = stop the whole run (401 / 426). */
    private suspend fun sendOutbox(tripId: String): Boolean {
        val outbox = db.outbox()
        while (true) {
            val head = outbox.head(tripId) ?: return true
            if (head.status == REJECTED) return true // head-of-line blocks the trip until SCR-025 (FR-SYNC-03)
            if (head.nextAttemptAt != null && Instant.parse(head.nextAttemptAt!!) > clock.now()) return true
            val mutation = head.toMutation()
            val owner = participants.firstOrNull { mutation.entity in it.outbox }
            if (owner == null) {
                outbox.markRejected(head.opId, "UNSUPPORTED")
                return true
            }
            outbox.markSending(head.opId)
            try {
                val applyLocal = owner.send(mutation)
                db.transaction {
                    applyLocal()
                    outbox.delete(head.opId)
                }
            } catch (e: CancellationException) {
                outbox.markQueued(head.opId, null, null)
                throw e
            } catch (e: AppException) {
                when (e.code) {
                    ErrorCode.NETWORK, ErrorCode.SERVER, ErrorCode.RATE_LIMITED -> {
                        outbox.markQueued(head.opId, backoff(head.attempts + 1), e.code.name)
                        return true
                    }
                    ErrorCode.UNAUTHENTICATED, ErrorCode.UPGRADE_REQUIRED -> {
                        outbox.markQueued(head.opId, null, e.code.name)
                        return false
                    }
                    // Server wins: take its copy, drop the row, go on with the next one (FR-SYNC-04).
                    ErrorCode.VERSION_CONFLICT -> {
                        db.transaction {
                            owner.applyCurrent(mutation, e.details["current"])
                            outbox.delete(head.opId)
                        }
                        if (mutation.entity !in owner.explainsConflicts) _conflicts.tryEmit(Unit)
                    }
                    else -> {
                        outbox.markRejected(head.opId, e.code.name)
                        return true
                    }
                }
            } catch (e: Exception) {
                outbox.markQueued(head.opId, backoff(head.attempts + 1), ErrorCode.SERVER.name)
                return true
            }
        }
    }

    /** Exponential backoff 1 s → 5 min (FR-SYNC-03, AC-SYNC-07). */
    private fun backoff(attempts: Int): String {
        val wait = (1.seconds * (1L shl (attempts - 1).coerceIn(0, 20)).toDouble()).coerceAtMost(5.minutes)
        return dbTime((clock.now() + wait).toJavaInstant())
    }

    /** Wakes the loop when the earliest waiting queue head may be sent again. */
    private fun scheduleRetry() {
        retryJob?.cancel()
        retryJob = scope.launch(Dispatchers.IO) {
            val next = db.outbox().all().groupBy { it.tripId }.values
                .mapNotNull { rows -> rows.first().takeIf { it.status == QUEUED }?.nextAttemptAt }
                .minOrNull() ?: return@launch
            delay((Instant.parse(next) - clock.now()).inWholeMilliseconds.coerceAtLeast(0))
            requestSync()
        }
    }

    /**
     * Delta pull from the stored cursor; no cursor = the whole trip (FR-SYNC-06, FR-SYNC-24). Returns the committed
     * items that may be another member's news ([RemoteEvents.isNew]); a full reload returns none.
     */
    private suspend fun pull(tripId: String, retried: Boolean = false): List<ChangeItem> {
        var cursor = db.syncState().get(tripId)?.cursor
        val changed = mutableListOf<ChangeItem>()
        try {
            do {
                val page = network.getJson("/trips/$tripId/changes", cursor?.let { mapOf("since" to it.toString()) }.orEmpty())
                val items = page["items"]!!.jsonArray.map { changeItem(it.jsonObject) }
                val next = page["next_cursor"]!!.jsonPrimitive.long
                val full = cursor == null
                val fresh = db.transaction {
                    if (full) participants.forEach { it.clearTrip(tripId, gone = false) }
                    items.filter { item ->
                        val new = !full && remote.isNew(item)
                        participants.firstOrNull { item.entity in it.entities }?.apply(item)
                        if (item.entity == "trips" && item.isDelete) forgetInTransaction(tripId)
                        new
                    }.also {
                        if (db.trips().trip(tripId) != null) {
                            db.syncState().upsert(SyncStateEntity(tripId, next, dbTime(clock.now().toJavaInstant())))
                        }
                    }
                }
                changed += fresh
                cursor = next
            } while (page["has_more"]!!.jsonPrimitive.boolean)
        } catch (e: AppException) {
            when (e.code) {
                // Cursor too old / ahead of a restored server: reload the whole trip, outbox kept (LOCAL_DATA_MODEL §11).
                ErrorCode.CURSOR_EXPIRED -> if (!retried) {
                    db.syncState().delete(tripId)
                    return changed + pull(tripId, retried = true)
                }
                // Not a member any more (FR-SYNC-08, FR-SYNC-23): local data goes, pending rows stay for SCR-025.
                ErrorCode.FORBIDDEN_ROLE, ErrorCode.NOT_FOUND -> db.transaction { forgetInTransaction(tripId) }
                else -> Unit // offline / server error: try again on the next trigger
            }
        }
        return changed
    }

    /** Trip left, removed or deleted: every module's rows of it and its cursor; outbox rows stay (orphans in SCR-025). */
    suspend fun forget(tripId: String) = db.transaction { forgetInTransaction(tripId) }

    private suspend fun forgetInTransaction(tripId: String) {
        participants.forEach { it.clearTrip(tripId, gone = true) }
        db.syncState().delete(tripId)
    }

    private fun changeItem(o: JsonObject) = ChangeItem(
        seq = o["seq"]!!.jsonPrimitive.long,
        entity = o["entity"]!!.jsonPrimitive.content,
        op = o["op"]!!.jsonPrimitive.content,
        id = o["id"]!!.jsonPrimitive.content,
        version = o["version"]?.jsonPrimitive?.intOrNull,
        data = o["data"] as? JsonObject,
    )

    internal companion object {
        const val QUEUED = "queued"
        const val REJECTED = "rejected"
        private const val OWNER = "owner_user_id"
    }
}

internal fun PendingMutationEntity.toMutation() = Mutation(
    opId = opId,
    tripId = tripId,
    entity = SyncEntity.valueOf(entity.uppercase()),
    entityId = entityId,
    op = SyncOp.valueOf(op.uppercase()),
    payload = payload,
    baseVersion = baseVersion,
    clientAt = Instant.parse(clientAt),
)
