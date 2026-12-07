package com.capybanana.tripbunch.core.network

import android.content.Context
import com.capybanana.tripbunch.core.model.AppException
import com.capybanana.tripbunch.core.model.ErrorCode
import com.capybanana.tripbunch.core.network.generated.apis.AuthApi
import com.capybanana.tripbunch.core.network.generated.infrastructure.ClientError
import com.capybanana.tripbunch.core.network.generated.infrastructure.ClientException
import com.capybanana.tripbunch.core.network.generated.infrastructure.Serializer
import com.capybanana.tripbunch.core.network.generated.infrastructure.ServerException
import com.capybanana.tripbunch.core.network.generated.models.GuestAuthRequest
import com.capybanana.tripbunch.core.network.generated.models.RefreshRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Authenticator
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * The generated OpenAPI client wired for TripBunch (MOBILE §2): base URL of the flavor, `X-App-Platform` /
 * `X-App-Version` on every call, bearer access token, one shared refresh on 401, 426 → [upgradeRequired].
 * Data modules build the generated APIs with [api] and call them through [call].
 */
class Network(context: Context, val baseUrl: String, appVersion: String) {
    val session = SessionStore(context)

    private val _upgradeRequired = MutableStateFlow(false)

    /** Set by any 426 UPGRADE_REQUIRED; root navigation then shows only SCR-030 (FR-USER-17). */
    val upgradeRequired: StateFlow<Boolean> = _upgradeRequired

    private val _guestReset = MutableStateFlow(false)

    /**
     * Set when the guest of this device was deleted (90 days inactive, FR-USER-15) and the app silently started a new
     * guest: root shows the "Dữ liệu dùng thử đã bị xoá" dialog until [consumeGuestReset].
     */
    val guestReset: StateFlow<Boolean> = _guestReset

    fun consumeGuestReset() {
        _guestReset.value = false
    }

    /** Headers + 426, no auth: also used for the refresh call itself. */
    private val bare = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val response = chain.proceed(
                chain.request().newBuilder()
                    .header("X-App-Platform", "android")
                    .header("X-App-Version", appVersion)
                    .build(),
            )
            if (response.code == 426) _upgradeRequired.value = true
            response
        }
        .build()

    private val client = bare.newBuilder()
        .addInterceptor(BearerInterceptor())
        .authenticator(RefreshAuthenticator())
        .build()

    /** `api(::TripsApi)`: a generated API bound to the authenticated client. */
    fun <T> api(factory: (String, OkHttpClient) -> T): T = factory(baseUrl, client)

    /** Runs a blocking generated call off the main thread; failures become [AppException] (BACKEND_CONTRACTS §1). */
    suspend fun <T> call(block: () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ClientException) {
            throw (e.response as? ClientError<*>)?.body.toAppException(e.statusCode)
        } catch (e: ServerException) {
            throw AppException(ErrorCode.SERVER, e.message ?: "server error")
        } catch (e: IOException) {
            throw AppException(ErrorCode.NETWORK, e.message ?: "network error")
        }
    }

    /**
     * Authenticated GET returning the JSON body, for responses the generator cannot model: `ChangeItem.data` is a
     * `oneOf` that openapi-generator (kotlin) flattens into one class with every field required. Callers decode `data`
     * per entity with [json] and the generated model serializers. Same error mapping as [call].
     */
    suspend fun getJson(path: String, query: Map<String, String> = emptyMap()): JsonObject =
        requestJson("GET", path, query, null, emptyMap())!!

    /**
     * Authenticated PATCH with a raw JSON body: "send only the changed fields" (PlaceUpdate, BR-MAP-02). The generated
     * models encode every absent field as `null`, which the server reads as "clear it". Returns the JSON body (null on 204).
     */
    suspend fun patchJson(path: String, body: JsonObject, headers: Map<String, String> = emptyMap()): JsonObject? =
        requestJson("PATCH", path, emptyMap(), body, headers)

    private suspend fun requestJson(
        method: String,
        path: String,
        query: Map<String, String>,
        body: JsonObject?,
        headers: Map<String, String>,
    ): JsonObject? = withContext(Dispatchers.IO) {
        val url = (baseUrl.trimEnd('/') + path).toHttpUrl().newBuilder()
            .apply { query.forEach { (k, v) -> addQueryParameter(k, v) } }
            .build()
        val request = Request.Builder().url(url)
            .method(method, body?.toString()?.toRequestBody("application/json".toMediaType()))
            .apply { headers.forEach { (k, v) -> header(k, v) } }
            .build()
        try {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                when {
                    response.isSuccessful -> text.takeIf { it.isNotBlank() }?.let { errorJson.parseToJsonElement(it).jsonObject }
                    response.code >= 500 -> throw AppException(ErrorCode.SERVER, "HTTP ${response.code}")
                    else -> throw text.toAppException(response.code)
                }
            }
        } catch (e: IOException) {
            throw AppException(ErrorCode.NETWORK, e.message ?: "network error")
        }
    }

    /**
     * Realtime channel `/v1/ws` (BACKEND §8) on the authenticated client: bearer at the handshake, 401 refreshed like any
     * call. OkHttp answers the server's pings itself.
     */
    fun webSocket(listener: WebSocketListener): WebSocket =
        client.newWebSocket(Request.Builder().url(baseUrl.trimEnd('/') + "/ws").build(), listener)

    /** The generated Json (contextual UUID / date adapters, unknown keys ignored) for decoding generated models. */
    val json: Json get() = Serializer.kotlinxSerializationJson

    private inner class BearerInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val token = session.currentBlocking()?.accessToken ?: return chain.proceed(chain.request())
            return chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer $token").build())
        }
    }

    /**
     * On 401 of an authenticated call: one refresh at a time (the refresh token rotates, so a second caller must not
     * reuse the old one, BACKEND §7). A caller that arrives after another thread already refreshed just retries with
     * the new access token. Refresh rejected (401, error-states §4.1): a guest signs in again with its device_id; a
     * Google account is marked expired (root shows SCR-002, no more refresh until the user signs in).
     */
    private inner class RefreshAuthenticator : Authenticator {
        private val lock = Any()

        override fun authenticate(route: Route?, response: Response): Request? {
            val sent = response.request.header("Authorization")?.removePrefix("Bearer ") ?: return null
            if (response.priorResponse != null) return null // the retried call failed too
            val access = synchronized(lock) {
                val current = session.currentBlocking()?.takeUnless { it.expired } ?: return null
                if (current.accessToken != sent) {
                    current.accessToken
                } else {
                    refresh(current)
                }
            } ?: return null
            return response.request.newBuilder().header("Authorization", "Bearer $access").build()
        }

        /** New access token, or null (network error → caller sees the original 401 and a later call tries again). */
        private fun refresh(current: StoredSession): String? = try {
            val fresh = AuthApi(baseUrl, bare).authRefresh(RefreshRequest(current.refreshToken))
            runBlocking { session.save(fresh) }
            fresh.accessToken
        } catch (e: ClientException) {
            when {
                e.statusCode != 401 -> null
                current.user.isGuest -> guestAgain(current)
                else -> {
                    runBlocking { session.markExpired() }
                    null
                }
            }
        } catch (e: ServerException) {
            null
        } catch (e: IOException) {
            null
        }

        /**
         * POST /auth/guest with this device_id: the same guest comes back while it exists (refresh token unused 30+
         * days, FR-USER-11), so nothing is shown. A different user = the old guest was deleted (FR-USER-15): keep the
         * new guest (its local data is wiped by SyncEngine) and raise [guestReset]; the failed call is not retried.
         */
        private fun guestAgain(current: StoredSession): String? = try {
            val deviceId = runBlocking { session.deviceId() }
            val locale = GuestAuthRequest.Locale.entries.firstOrNull { it.value == current.user.locale.value }
            val fresh = AuthApi(baseUrl, bare).authGuest(GuestAuthRequest(deviceId, current.user.displayName, locale))
            runBlocking { session.save(fresh) }
            if (fresh.user.id == current.user.id) fresh.accessToken else null.also { _guestReset.value = true }
        } catch (e: ClientException) {
            runBlocking { session.clear() } // e.g. 422 on a name the server no longer accepts → SCR-001
            null
        } catch (e: ServerException) {
            null
        } catch (e: IOException) {
            null
        }
    }
}

private val errorJson = Json { ignoreUnknownKeys = true }

/** `{"error":{"code","message","details"}}` → [AppException]; details flattened to strings (e.g. VERSION_CONFLICT current). */
private fun Any?.toAppException(status: Int): AppException {
    val error = runCatching { errorJson.parseToJsonElement(this as String).jsonObject["error"]!!.jsonObject }.getOrNull()
    val code = error?.get("code")?.jsonPrimitive?.content
        ?.let { name -> ErrorCode.entries.firstOrNull { it.name == name } }
        ?: when (status) {
            401 -> ErrorCode.UNAUTHENTICATED
            426 -> ErrorCode.UPGRADE_REQUIRED
            429 -> ErrorCode.RATE_LIMITED
            else -> ErrorCode.SERVER
        }
    val details = (error?.get("details") as? JsonObject).orEmpty()
        .mapValues { (_, v) -> (v as? JsonPrimitive)?.content ?: v.toString() }
    return AppException(code, error?.get("message")?.jsonPrimitive?.content ?: code.name, details)
}
