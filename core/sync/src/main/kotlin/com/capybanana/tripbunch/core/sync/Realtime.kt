package com.capybanana.tripbunch.core.sync

import com.capybanana.tripbunch.core.database.AppDatabase
import com.capybanana.tripbunch.core.network.Network
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import kotlin.math.min

/**
 * Realtime (FR-SYNC-07, BACKEND §8): one `/v1/ws` connection while the app is in the foreground and signed in, subscribed
 * to every trip in Room. A message only says "trip X changed": the engine then delta-pulls that trip alone, so ws payloads
 * never write Room themselves and a missed message costs nothing. `join_request.changed` (Owner only, no pull) goes to
 * [SyncEngine.joinRequestChanged]. Reconnects with backoff 1 s → 60 s, delta pull of every
 * trip after each (re)connect.
 */
class Realtime(
    private val db: AppDatabase,
    private val network: Network,
    private val engine: SyncEngine,
    private val scope: CoroutineScope,
) {
    private val foreground = MutableStateFlow(false)

    /** Called by :app from the process lifecycle (onStart / onStop). */
    fun setForeground(value: Boolean) {
        foreground.value = value
    }

    fun start() {
        scope.launch(Dispatchers.IO) {
            val signedIn = network.session.session.map { it != null && !it.expired }.distinctUntilChanged()
            combine(foreground, signedIn) { fg, user -> fg && user }.distinctUntilChanged().collectLatest { wanted ->
                if (wanted) connectLoop()
            }
        }
    }

    /** Runs until cancelled (background / signed out): connect, stay subscribed, reconnect after a drop. */
    private suspend fun connectLoop() {
        var attempt = 0
        while (true) {
            val closed = Job()
            var socket: WebSocket? = null
            var subscriptions: Job? = null
            try {
                socket = network.webSocket(object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        attempt = 0
                        engine.requestSync() // changes made while disconnected (FR-SYNC-07)
                        subscriptions = scope.launch(Dispatchers.IO) { keepSubscribed(webSocket) }
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        val json = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull()
                        fun field(name: String) = runCatching { json?.get(name)?.jsonPrimitive?.content }.getOrNull()
                        val tripId = field("trip_id")
                        val requestId = field("id")
                        when {
                            tripId == null -> engine.requestSync()
                            field("type") == "join_request.changed" && requestId != null ->
                                scope.launch(Dispatchers.IO) { engine.joinRequestChanged?.invoke(tripId, requestId) }
                            else -> engine.requestTrip(tripId)
                        }
                    }

                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                        closed.complete()
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        closed.complete()
                    }
                })
                closed.join()
            } finally {
                subscriptions?.cancel()
                socket?.cancel()
            }
            attempt++
            delay(min(60_000L, 1_000L shl min(attempt - 1, 6)))
        }
    }

    /** Subscribes to every local trip, and to new ones / unsubscribes left ones as Room changes. */
    private suspend fun keepSubscribed(socket: WebSocket) {
        var subscribed = emptySet<String>()
        db.trips().observeTrips().map { rows -> rows.map { it.id }.toSet() }.distinctUntilChanged().collect { ids ->
            (ids - subscribed).forEach { socket.send(message("subscribe", it)) }
            (subscribed - ids).forEach { socket.send(message("unsubscribe", it)) }
            subscribed = ids
        }
    }

    private fun message(type: String, tripId: String) = buildJsonObject {
        put("type", type)
        put("trip_id", tripId)
    }.toString()
}
